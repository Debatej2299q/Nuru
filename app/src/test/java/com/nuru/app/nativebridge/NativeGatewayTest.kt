package com.nuru.app.nativebridge

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeGatewayTest {
    @Test
    fun parsesHealthyReport() {
        val health = parseHealthReport("ok|0.1.0|common,image-engine,bridge")
        assertTrue(health is NativeHealth.Available)
        val available = health as NativeHealth.Available
        assertEquals("0.1.0", available.version)
        assertEquals(listOf("common", "image-engine", "bridge"), available.modules)
    }

    @Test
    fun rejectsMalformedReport() {
        val health = parseHealthReport("not-a-valid-report")
        assertTrue(health is NativeHealth.Unavailable)
    }

    @Test
    fun rejectsMissingVersion() {
        val health = parseHealthReport("ok||common")
        assertTrue(health is NativeHealth.Unavailable)
    }

    @Test
    fun rejectsNativeErrorLine() {
        val health = parseHealthReport("error|internal panic")
        assertTrue(health is NativeHealth.Unavailable)
    }
}
