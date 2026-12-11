package com.android.calendar.lunar

import org.junit.Assert.assertEquals
import org.junit.Test

class AlmanacCardTextTest {
    @Test
    fun includesBothLinesWhenBothOptionsAreEnabled() {
        assertEquals(
            "宜：祭祀\n忌：动土",
            AlmanacCardText.format(true, true, "宜：祭祀", "忌：动土")
        )
    }

    @Test
    fun eachLineCanBeDisabledIndependently() {
        assertEquals("宜：祭祀", AlmanacCardText.format(true, false, "宜：祭祀", "忌：动土"))
        assertEquals("忌：动土", AlmanacCardText.format(false, true, "宜：祭祀", "忌：动土"))
        assertEquals("", AlmanacCardText.format(false, false, "宜：祭祀", "忌：动土"))
    }
}
