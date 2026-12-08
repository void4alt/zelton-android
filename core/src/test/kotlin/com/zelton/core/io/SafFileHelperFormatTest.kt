package com.zelton.core.io

import com.zelton.core.coroutines.DefaultDispatcherProvider
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Test

class SafFileHelperFormatTest {

    @Test
    fun formatBytesHandlesAllMagnitudeRanges() {
        assertEquals("Unknown", SafFileHelper.formatBytes(-1L))
        assertEquals("0 B", SafFileHelper.formatBytes(0L))
        assertEquals("512 B", SafFileHelper.formatBytes(512L))
        assertEquals("1023 B", SafFileHelper.formatBytes(1023L))
        assertEquals("1.0 KB", SafFileHelper.formatBytes(1024L))
        assertEquals("1.5 KB", SafFileHelper.formatBytes(1536L))
        assertEquals("1.00 MB", SafFileHelper.formatBytes(1024L * 1024L))
        assertEquals("1.00 GB", SafFileHelper.formatBytes(1024L * 1024L * 1024L))
    }

    @Test
    fun defaultDispatcherProviderExposesStandardDispatchers() {
        val provider = DefaultDispatcherProvider()
        assertEquals(Dispatchers.Main, provider.main)
        assertEquals(Dispatchers.IO, provider.io)
        assertEquals(Dispatchers.Default, provider.default)
    }
}
