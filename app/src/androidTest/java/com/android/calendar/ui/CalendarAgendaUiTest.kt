package com.android.calendar.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import java.io.File
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.calendar.AllInOneActivity
import com.android.calendar.Event
import com.android.calendar.monthagenda.AgendaItem
import com.android.calendar.monthagenda.MonthAgendaAdapter
import com.google.android.material.card.MaterialCardView
import com.google.android.material.navigation.NavigationView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ws.xsoh.etar.R

/** Smoke tests for calendar modes and event cards on an Android view hierarchy. */
@RunWith(AndroidJUnit4::class)
class CalendarAgendaUiTest {

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val targetContext get() = instrumentation.targetContext
    private val device get() = UiDevice.getInstance(instrumentation)

    @Test
    fun monthWithAgendaShowsCalendarGridAndSelectedDayList() {
        val activity = launchMonthAgenda()
        assertTrue("month grid did not render", waitFor("agenda_grid"))
        assertTrue("selected-day list did not render", waitFor("agenda_list"))
        instrumentation.runOnMainSync {
            assertNotNull(activity.findViewById(R.id.agenda_grid))
            assertNotNull(activity.findViewById(R.id.agenda_list))
            assertNotNull(activity.findViewById(R.id.agenda_month_chip_scroll))
            assertNotNull(activity.findViewById(R.id.agenda_date_column))
            val weekday = activity.findViewById<android.widget.TextView>(R.id.agenda_day_title)
            val dateNumber = activity.findViewById<android.widget.TextView>(R.id.agenda_date_number)
            assertTrue("weekday should appear above the date number", weekday.y < dateNumber.y)
            assertTrue("weekday label should not contain a second line", !weekday.text.contains("\n"))
            val monthChips = activity.findViewById<com.google.android.material.chip.ChipGroup>(
                R.id.agenda_month_chip_group
            )
            assertEquals(7, monthChips.childCount)
            val selectedMonthChip = monthChips.getChildAt(3) as com.google.android.material.chip.Chip
            assertTrue("month chip should identify its year",
                selectedMonthChip.text.contains(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString()))
        }
        captureScreenshot("month-agenda.png")
        activity.finish()
    }

    @Test
    fun largeWindowShowsModeSwitcherAndWeekEventDetailPane() {
        if (targetContext.resources.configuration.screenWidthDp < 600) return
        val activity = launchMonthAgenda()
        assertTrue("large-screen mode switcher was not shown", waitFor("large_screen_view_switcher"))
        instrumentation.runOnMainSync {
            assertEquals(View.VISIBLE, activity.findViewById<View>(
                R.id.large_screen_view_switcher
            ).visibility)
            activity.findViewById<com.google.android.material.button.MaterialButton>(
                R.id.large_view_week
            ).performClick()
        }
        assertTrue("week detail placeholder did not render", waitFor("large_screen_event_placeholder_text"))
        captureScreenshot("week-event-details.png")
        instrumentation.runOnMainSync {
            assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.secondary_pane).visibility)
            assertEquals(R.id.large_view_week,
                activity.findViewById<com.google.android.material.button.MaterialButtonToggleGroup>(
                    R.id.large_screen_view_switcher
                ).checkedButtonId)
        }
        activity.finish()
    }

    @Test
    fun monthChipsCanBeDisabledWithoutHidingSelectedDayAgenda() {
        val activity = launchMonthAgenda(showMonthChips = false, showRelativeDate = true)
        assertTrue("selected-day list did not render", waitFor("agenda_list"))
        instrumentation.runOnMainSync {
            assertEquals(View.GONE, activity.findViewById<View>(R.id.agenda_month_chip_scroll).visibility)
            assertNotNull(activity.findViewById(R.id.agenda_date_column))
            assertNotNull(activity.findViewById(R.id.agenda_list))
        }
        activity.finish()
    }

    @Test
    fun standaloneAgendaCanBeOpenedFromTheNavigationDrawer() {
        val activity = launchMonthAgenda()
        assertTrue("calendar did not start", waitFor("agenda_grid"))

        instrumentation.runOnMainSync {
            val navigation = activity.findViewById<NavigationView>(R.id.navigation_view)
            assertTrue(
                "agenda navigation item was not handled",
                navigation.menu.performIdentifierAction(R.id.agenda_menu_item, 0)
            )
        }
        instrumentation.waitForIdleSync()
        assertTrue("standalone agenda list did not render", waitFor("agenda_events_list"))
        instrumentation.runOnMainSync {
            assertNotNull(activity.findViewById(R.id.agenda_events_list))
        }
        captureScreenshot("standalone-agenda.png")
        activity.finish()
    }

    @Test
    fun monthEventCardUsesCalendarColorAndKeepsEventDetails() {
        val event = Event.newInstance().apply {
            title = "Sample meeting"
            location = "Room 24"
            color = Color.rgb(35, 145, 130)
            allDay = false
            startMillis = 1_730_000_000_000L
            endMillis = startMillis + 60 * 60 * 1000L
        }
        val activity = launchMonthAgenda()
        val adapter = MonthAgendaAdapter(activity, "UTC") {}
        val parent = RecyclerView(activity).apply {
            layoutManager = LinearLayoutManager(activity)
        }
        lateinit var holder: RecyclerView.ViewHolder
        instrumentation.runOnMainSync {
            adapter.submit(listOf(AgendaItem.Entry(event)))
            holder = adapter.onCreateViewHolder(parent, adapter.getItemViewType(0))
            adapter.onBindViewHolder(holder, 0)
        }

        val card = holder.itemView as MaterialCardView
        assertEquals(event.color, card.cardBackgroundColor.defaultColor)
        assertEquals("Sample meeting", holder.itemView.findViewById<android.widget.TextView>(
            R.id.agenda_event_title
        ).text.toString())
        assertEquals("Room 24", holder.itemView.findViewById<android.widget.TextView>(
            R.id.agenda_event_location
        ).text.toString())
        assertTrue(card.radius > 0f)
        activity.finish()
    }

    private fun launchMonthAgenda(
        showMonthChips: Boolean = true,
        showRelativeDate: Boolean = true
    ): AllInOneActivity {
        targetContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
            .putInt(KEY_START_VIEW, VIEW_MONTH)
            .putString(KEY_MONTH_LAYOUT, "agenda")
            .putBoolean(KEY_SHOW_MONTH_CHIPS, showMonthChips)
            .putBoolean(KEY_SHOW_RELATIVE_DATE, showRelativeDate)
            .putBoolean(KEY_SKIP_DOZE_CHECK, true)
            .commit()

        val packageName = targetContext.packageName
        for (permission in arrayOf(
            "android.permission.READ_CALENDAR",
            "android.permission.WRITE_CALENDAR",
            "android.permission.POST_NOTIFICATIONS"
        )) {
            instrumentation.uiAutomation.executeShellCommand(
                "pm grant $packageName $permission"
            ).close()
        }
        instrumentation.uiAutomation.executeShellCommand(
            "appops set $packageName SCHEDULE_EXACT_ALARM allow"
        ).close()

        val launchIntent = targetContext.packageManager
            .getLaunchIntentForPackage(packageName)
            ?: error("No launcher activity found for $packageName")
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return instrumentation.startActivitySync(launchIntent) as AllInOneActivity
    }

    private fun waitFor(viewId: String): Boolean =
        device.wait(Until.hasObject(By.res(targetContext.packageName, viewId)), 20_000)

    private fun captureScreenshot(fileName: String) {
        instrumentation.waitForIdleSync()
        val directory = File(targetContext.getExternalFilesDir(null), "ui-screenshots")
        assertTrue("could not create screenshot directory", directory.mkdirs() || directory.isDirectory)
        assertTrue("could not capture $fileName", device.takeScreenshot(File(directory, fileName)))
    }

    private companion object {
        const val PREFERENCES = "com.android.calendar_preferences"
        const val KEY_START_VIEW = "preferred_startView"
        const val VIEW_MONTH = 4
        const val KEY_MONTH_LAYOUT = "preferences_month_layout"
        const val KEY_SHOW_MONTH_CHIPS = "month_agenda_show_month_chips"
        const val KEY_SHOW_RELATIVE_DATE = "month_agenda_show_relative_date"
        const val KEY_SKIP_DOZE_CHECK = "pref_do_not_check_battery_optimization"
    }
}
