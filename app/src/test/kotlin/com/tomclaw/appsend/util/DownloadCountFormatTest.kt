package com.tomclaw.appsend.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class DownloadCountFormatTest {

    @Test
    fun `formatCompactDownloads formats thresholds cleanly`() {
        assertEquals("0", formatCompactDownloads(0, Locale.US))
        assertEquals("999", formatCompactDownloads(999, Locale.US))
        assertEquals("1K", formatCompactDownloads(1_000, Locale.US))
        assertEquals("5K", formatCompactDownloads(5_000, Locale.US))
        assertEquals("5.2K", formatCompactDownloads(5_240, Locale.US))
        assertEquals("15K", formatCompactDownloads(15_000, Locale.US))
        assertEquals("1.2M", formatCompactDownloads(1_200_000, Locale.US))
        assertEquals("2M", formatCompactDownloads(2_000_000, Locale.US))
    }

    @Test
    fun `downloadSharePercent clamps and handles zero totals`() {
        assertEquals(0, downloadSharePercent(0, 0))
        assertEquals(0, downloadSharePercent(0, 500))
        assertEquals(33, downloadSharePercent(5_000, 15_000))
        assertEquals(100, downloadSharePercent(15_000, 15_000))
        assertEquals(100, downloadSharePercent(20_000, 15_000))
    }

}
