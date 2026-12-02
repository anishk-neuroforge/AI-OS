package com.neural.launcher.data

import android.app.Application
import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.neural.launcher.domain.batteryPercent
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LauncherRepository(application)
    private val mutableApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps = mutableApps.asStateFlow()
    private val mutableLoading = MutableStateFlow(true)
    val loading = mutableLoading.asStateFlow()
    private val mutableAppError = MutableStateFlow(false)
    val appError = mutableAppError.asStateFlow()
    private val mutableContext = MutableStateFlow(ContextState())
    val context = mutableContext.asStateFlow()
    val notification = LauncherNotificationListener.latest
    val homeRequests = MutableStateFlow(0L)
    private var appsJob: Job? = null
    private var contextJob: Job? = null
    private var observingCalendar = false
    private val launcherApps = application.getSystemService(LauncherApps::class.java)

    val clock = flow {
        while (currentCoroutineContextActive()) {
            emit(System.currentTimeMillis())
            delay(1000 - System.currentTimeMillis() % 1000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), System.currentTimeMillis())

    val battery = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                intent ?: return
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                trySend(BatteryState(
                    batteryPercent(intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)),
                    status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
                    status == BatteryManager.BATTERY_STATUS_FULL,
                ))
            }
        }
        ContextCompat.registerReceiver(application, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        awaitClose { runCatching { application.unregisterReceiver(receiver) } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), BatteryState())

    private val packages = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = reloadApps()
        override fun onPackageAdded(packageName: String, user: UserHandle) = reloadApps()
        override fun onPackageChanged(packageName: String, user: UserHandle) = reloadApps()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reloadApps()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reloadApps()
    }
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = refreshContext()
    }
    private val changes = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = refreshContext()
    }

    init {
        runCatching { launcherApps?.registerCallback(packages) }
        ContextCompat.registerReceiver(application, changes, IntentFilter().apply {
            addAction("android.app.action.NEXT_ALARM_CLOCK_CHANGED")
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
        reloadApps()
        refreshContext()
    }

    fun reloadApps() {
        appsJob?.cancel()
        appsJob = viewModelScope.launch {
            mutableLoading.value = true
            try {
                val loaded = repository.loadApps()
                mutableApps.value = loaded
                mutableAppError.value = loaded.isEmpty()
                mutableLoading.value = false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableAppError.value = true
                mutableLoading.value = false
            }
        }
    }

    fun refreshContext() {
        val application = getApplication<Application>()
        if (!observingCalendar && ContextCompat.checkSelfPermission(application, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
            observingCalendar = runCatching {
                application.contentResolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
                true
            }.getOrDefault(false)
        }
        contextJob?.cancel()
        contextJob = viewModelScope.launch { mutableContext.value = repository.loadContext() }
    }

    fun returnHome() { homeRequests.value += 1 }

    override fun onCleared() {
        runCatching { launcherApps?.unregisterCallback(packages) }
        runCatching { getApplication<Application>().contentResolver.unregisterContentObserver(observer) }
        runCatching { getApplication<Application>().unregisterReceiver(changes) }
        super.onCleared()
    }
}

private suspend fun currentCoroutineContextActive(): Boolean = kotlinx.coroutines.currentCoroutineContext().isActive
