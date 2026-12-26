package com.zelton.core.rust

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class ZeltonNativeBridgeTest {

    @Test
    fun jvmEnvironmentFallsBackGracefullyWithoutCrashing() {
        assertFalse(ZeltonNativeBridge.isLoaded)
        assertEquals("JVM Fallback (Pure Kotlin)", ZeltonNativeBridge.engineLabel)
    }

    @Test
    fun wrappersReturnNullWhenNativeLibraryNotLoaded() {
        val pixels = intArrayOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF0000FF.toInt(), 0xFFFFFFFF.toInt())

        assertNull(ZeltonNativeBridge.quantizeAndDitherFrame(pixels, 2, 2, 16, true))
        assertNull(ZeltonNativeBridge.applyPixelFilter(pixels, 2, 2, 0, 0f))
        assertNull(ZeltonNativeBridge.extractDominantColors(pixels, 3))
        assertNull(ZeltonNativeBridge.computeDigests("zelton".toByteArray(), "SHA-256"))
        assertNull(ZeltonNativeBridge.lineDiff("a\nb", "a\nc"))
        assertNull(ZeltonNativeBridge.columnStats("a,b\n1,2", ','))
    }

    @Test
    fun invalidInputsReturnNullSafely() {
        assertNull(ZeltonNativeBridge.quantizeAndDitherFrame(IntArray(0), 0, 0, 256, true))
        assertNull(ZeltonNativeBridge.quantizeAndDitherFrame(IntArray(2), 4, 4, 256, false))
        assertNull(ZeltonNativeBridge.applyPixelFilter(IntArray(4), -1, 2, 0, 0f))
        assertNull(ZeltonNativeBridge.extractDominantColors(IntArray(0), 5))
        assertNull(ZeltonNativeBridge.extractDominantColors(intArrayOf(0xFF112233.toInt()), 0))
        assertNull(ZeltonNativeBridge.computeDigests(ByteArray(0), "   "))
        assertNull(ZeltonNativeBridge.columnStats("   ", ','))
    }
}
