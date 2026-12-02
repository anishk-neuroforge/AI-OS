param()
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$failures = [System.Collections.Generic.List[string]]::new()

function Check([bool]$condition, [string]$name) {
    if ($condition) { Write-Output "PASS $name" }
    else { $failures.Add($name); Write-Output "FAIL $name" }
}

foreach ($relative in @('gradlew', 'gradlew.bat', 'gradle/wrapper/gradle-wrapper.jar',
    'gradle/wrapper/gradle-wrapper.properties', '.github/workflows/build.yml',
    'settings.gradle.kts', 'build.gradle.kts', 'app/build.gradle.kts')) {
    Check (Test-Path -LiteralPath (Join-Path $projectRoot $relative) -PathType Leaf) $relative
}

$wrapper = Join-Path $projectRoot 'gradle/wrapper/gradle-wrapper.jar'
if (Test-Path -LiteralPath $wrapper) {
    $expectedHash = '2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046'
    Check ((Get-FileHash -LiteralPath $wrapper -Algorithm SHA256).Hash.ToLowerInvariant() -eq $expectedHash) 'Official Gradle wrapper checksum'
}

$xmlFiles = @(Get-ChildItem -LiteralPath (Join-Path $projectRoot 'app/src/main') -Recurse -Filter '*.xml')
foreach ($source in $xmlFiles) {
    try { $null = [xml](Get-Content -LiteralPath $source.FullName -Raw -Encoding UTF8) }
    catch { $failures.Add("XML: $($source.Name)") }
}
Write-Output "Parsed $($xmlFiles.Count) XML files"

[xml]$manifest = Get-Content -LiteralPath (Join-Path $projectRoot 'app/src/main/AndroidManifest.xml') -Raw -Encoding UTF8
$ns = [System.Xml.XmlNamespaceManager]::new($manifest.NameTable)
$ns.AddNamespace('a', 'http://schemas.android.com/apk/res/android')
$activity = $manifest.SelectSingleNode('/manifest/application/activity[@a:name=".MainActivity"]', $ns)
Check ($activity.GetAttribute('launchMode', $ns.LookupNamespace('a')) -eq 'singleTask') 'singleTask home activity'
Check ($activity.GetAttribute('stateNotNeeded', $ns.LookupNamespace('a')) -eq 'true') 'Home state reset policy'
Check ($null -ne $activity.SelectSingleNode('intent-filter/category[@a:name="android.intent.category.HOME"]', $ns)) 'HOME category'
Check ($null -ne $activity.SelectSingleNode('intent-filter/category[@a:name="android.intent.category.DEFAULT"]', $ns)) 'DEFAULT category'
foreach ($permission in @('android.permission.QUERY_ALL_PACKAGES', 'android.permission.READ_CALENDAR',
    'com.android.alarm.permission.SET_ALARM', 'android.permission.VIBRATE')) {
    Check ($null -ne $manifest.SelectSingleNode("/manifest/uses-permission[@a:name='$permission']", $ns)) $permission
}
Check ($null -ne $manifest.SelectSingleNode('/manifest/application/service[@a:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"]', $ns)) 'Protected notification listener'

$build = Get-Content -LiteralPath (Join-Path $projectRoot 'app/build.gradle.kts') -Raw -Encoding UTF8
Check ($build -match 'compileSdk\s*=\s*34') 'compileSdk 34'
Check ($build -match 'targetSdk\s*=\s*34') 'targetSdk 34'
Check ($build -match 'minSdk\s*=\s*26') 'minSdk 26'
Check ($build -match 'compose-bom:2024.06.00') 'Pinned Compose BOM'
$sources = @(Get-ChildItem -LiteralPath (Join-Path $projectRoot 'app/src') -Recurse -File |
    Where-Object { $_.Extension -in '.kt', '.xml' })
$unfinished = @($sources | Select-String -Pattern '//\s*TODO|TODO\(|NotImplementedError')
Check ($unfinished.Count -eq 0) 'No unfinished-code placeholders'
if ($failures.Count -gt 0) { throw "$($failures.Count) source checks failed: $($failures -join ', ')" }
Write-Output 'All source-structure checks passed. Run Gradle and device tests for compilation and runtime verification.'
