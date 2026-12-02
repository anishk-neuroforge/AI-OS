package com.neural.launcher.domain

import org.junit.Assert.*
import org.junit.Test

class LauncherLogicTest {
    @Test fun handlesBatteryVendorEdgeCases() {
        assertNull(batteryPercent(-1, 100))
        assertNull(batteryPercent(3, 0))
        assertEquals(28, batteryPercent(14, 50))
        assertEquals(100, batteryPercent(Int.MAX_VALUE, 1))
        assertEquals(0, batteryPercent(0, 100))
    }

    @Test fun searchesLabelsAndPackagesWithoutCaseOrAccentSensitivity() {
        assertTrue(matchesAppQuery("Café Maps", "org.example.maps", " CAFE  maps "))
        assertTrue(matchesAppQuery("YouTube", "com.google.android.youtube", "GOOGLE"))
        assertTrue(matchesAppQuery("Camera", "org.camera", "   "))
        assertFalse(matchesAppQuery("Camera", "org.camera", "camera music"))
    }

    @Test fun suggestionPrioritiesStayUniqueAndChangeWithTime() {
        val morning = suggestedPackages(8)
        val evening = suggestedPackages(20)
        assertEquals(morning.size, morning.distinct().size)
        assertEquals("com.google.android.apps.maps", morning.first())
        assertEquals("com.whatsapp", evening.first())
    }

    @Test fun greetingTransitionsAtExactBoundaries() {
        assertEquals("Good evening", greetingForHour(4))
        assertEquals("Good morning", greetingForHour(5))
        assertEquals("Good afternoon", greetingForHour(12))
        assertEquals("Good evening", greetingForHour(17))
    }
}
