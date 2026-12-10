package com.android.calendar

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LargeScreenLayoutRulesTest {
    @Test
    fun switchesAtTheResponsiveWindowWidthBreakpoint() {
        assertFalse(LargeScreenLayoutRules.isLargeWindow(599))
        assertTrue(LargeScreenLayoutRules.isLargeWindow(600))
        assertTrue(LargeScreenLayoutRules.isLargeWindow(840))
    }
}
