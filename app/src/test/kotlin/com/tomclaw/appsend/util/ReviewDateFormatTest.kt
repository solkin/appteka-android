package com.tomclaw.appsend.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewDateFormatTest {

    @Test
    fun `formatReviewVersion normalizes leading v prefix`() {
        assertEquals("v1.0", formatReviewVersion("1.0"))
        assertEquals("v2.4.1", formatReviewVersion("v2.4.1"))
        assertEquals("v2.4.1", formatReviewVersion("V2.4.1"))
        assertEquals("vbeta", formatReviewVersion("beta"))
        assertEquals("v1.2", formatReviewVersion("  v1.2  "))
        assertNull(formatReviewVersion(null))
        assertNull(formatReviewVersion("   "))
    }

}
