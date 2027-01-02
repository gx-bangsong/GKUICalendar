package com.android.calendar.ui

import android.content.Context
import android.content.Intent
import androidx.appcompat.widget.Toolbar
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.android.calendar.AllInOneActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ws.xsoh.etar.R
import java.io.File
import java.util.Calendar

/** Regression coverage for long selected-day distances in the month-agenda toolbar. */
@RunWith(AndroidJUnit4::class)
class CalendarToolbarRelativeDateTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val device get() = UiDevice.getInstance(instrumentation)

    @Test
    fun threeDigitDistanceRemainsOnItsOwnToolbarLine() {
        val startAt = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 100)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
            .putString("pref_theme", "system")
            .putBoolean("pref_pure_black_night_mode", false)
            .putInt("preferred_startView", VIEW_MONTH)
            .putString("preferences_month_layout", "agenda")
            .putBoolean("month_agenda_show_month_chips", true)
            .putBoolean("month_agenda_show_relative_date", true)
            .putBoolean("pref_do_not_check_battery_optimization", true)
            .commit()

        val packageName = context.packageName
        for (permission in arrayOf(
            "android.permission.READ_CALENDAR",
            "android.permission.WRITE_CALENDAR",
            "android.permission.POST_NOTIFICATIONS"
        )) {
            instrumentation.uiAutomation.executeShellCommand("pm grant $packageName $permission").close()
        }
        instrumentation.uiAutomation.executeShellCommand(
            "appops set $packageName SCHEDULE_EXACT_ALARM allow"
        ).close()

        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: error("No launcher activity found for $packageName")
        intent.data = android.net.Uri.parse("content://calendar/time/$startAt")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val activity = instrumentation.startActivitySync(intent) as AllInOneActivity
        try {
            assertTrue("calendar toolbar did not render", device.wait(
                Until.hasObject(By.res(packageName, "toolbar")), 20_000
            ))
            val expectedDistance = context.resources.getQuantityString(
                R.plurals.month_agenda_days_after, 100, 100
            )
            var actualTitle = ""
            var actualSubtitle = ""
            val deadline = android.os.SystemClock.uptimeMillis() + 20_000
            while (android.os.SystemClock.uptimeMillis() < deadline && actualSubtitle != expectedDistance) {
                instrumentation.runOnMainSync {
                    val toolbar = activity.findViewById<Toolbar>(R.id.toolbar)
                    actualTitle = toolbar.title?.toString().orEmpty()
                    actualSubtitle = toolbar.subtitle?.toString().orEmpty()
                }
                if (actualSubtitle != expectedDistance) android.os.SystemClock.sleep(100)
            }
            assertEquals("the month should stay readable as the main toolbar title", expectedDistance,
                actualSubtitle)
            assertFalse("the relative day count should not be appended to and truncate the month title",
                actualTitle.contains(expectedDistance))

            instrumentation.waitForIdleSync()
            val directory = File(context.getExternalFilesDir(null), "ui-screenshots")
            assertTrue("could not create screenshot directory", directory.mkdirs() || directory.isDirectory)
            assertTrue("could not capture the 100-day toolbar screenshot",
                device.takeScreenshot(File(directory, "month-agenda-100-day-toolbar.png")))
        } finally {
            activity.finish()
        }
    }

    private companion object {
        const val PREFERENCES = "com.android.calendar_preferences"
        const val VIEW_MONTH = 4
    }
}
