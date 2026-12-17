package com.android.calendar.agenda;

import android.content.Context;
import android.text.format.DateUtils;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

/** Regression coverage for weekday labels on recycled standalone agenda date columns. */
public class AgendaWeekdayLabelTest {

    @Test
    public void formattingAdjacentRowsNeverCarriesThePreviousWeekdayForward() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        int flags = DateUtils.FORMAT_SHOW_WEEKDAY | DateUtils.FORMAT_ABBREV_WEEKDAY;
        Calendar date = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.ROOT);
        date.clear();
        date.set(2026, Calendar.JUNE, 3, 12, 0, 0);

        String first = AgendaByDayAdapter.formatWeekdayLabel(context,
                date.getTimeInMillis(), "UTC", flags);
        date.add(Calendar.DAY_OF_MONTH, 1);
        long secondDay = date.getTimeInMillis();
        String second = AgendaByDayAdapter.formatWeekdayLabel(context,
                secondDay, "UTC", flags);
        String expectedSecond = DateUtils.formatDateRange(
                context, new java.util.Formatter(new StringBuilder(), Locale.getDefault()),
                secondDay, secondDay, flags, "UTC").toString();

        assertNotEquals("adjacent dates should have distinct weekday labels", first, second);
        assertEquals("row should show only its own weekday label", expectedSecond, second);
    }
}
