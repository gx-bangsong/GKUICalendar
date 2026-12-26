package com.android.calendar.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.View
import androidx.core.graphics.ColorUtils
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
import com.android.calendar.month.MonthDayCellView
import com.android.calendar.monthagenda.AgendaItem
import com.android.calendar.monthagenda.MonthAgendaAdapter
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.google.android.material.navigation.NavigationView
import org.junit.After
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

    @After
    fun restorePortraitDeviceRotation() {
        instrumentation.uiAutomation.executeShellCommand(
            "settings put system user_rotation 1"
        ).close()
    }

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
            val visibleChips = (0 until monthChips.childCount)
                .mapNotNull { monthChips.getChildAt(it) as? com.google.android.material.chip.Chip }
            assertEquals(7, visibleChips.size)
            val center = java.util.Calendar.getInstance().let {
                it.get(java.util.Calendar.YEAR) * 12 + it.get(java.util.Calendar.MONTH)
            }
            val visibleMonthIndices = com.android.calendar.monthagenda.MonthChipMath.visibleMonthIndices(center)
            val visibleYears = visibleMonthIndices
                .map { com.android.calendar.monthagenda.MonthChipMath.yearMonth(it).first }
                .distinct()
            assertTrue(
                "month chips should not repeat a year",
                visibleChips.all { chip -> visibleYears.none { chip.text.contains(it.toString()) } }
            )
            val yearLabelViews = (0 until monthChips.childCount)
                .map { monthChips.getChildAt(it) }
                .filter { it is android.widget.TextView && it !is com.google.android.material.chip.Chip }
                .map { it as android.widget.TextView }
            val yearLabels = yearLabelViews.map { it.text.toString() }
            val expectedYearLabels = com.android.calendar.monthagenda.MonthChipMath
                .yearMarkers(visibleMonthIndices)
                .map { it.second.toString() }
            assertEquals(expectedYearLabels, yearLabels)
            yearLabelViews.firstOrNull()?.let { yearLabel ->
                assertEquals("year separator should align to the month chips",
                    visibleChips.first().height, yearLabel.height)
                assertTrue("year separator text should be as legible as the month labels",
                    yearLabel.textSize >= visibleChips.first().textSize)
            }
        }
        captureScreenshot("month-agenda.png")
        activity.finish()
    }

    @Test
    fun december2026LunarLabelsAreRenderedForEveryTargetDay() {
        // The tablet workflow's portrait rotation gives the agenda only a third of its height.
        // Use landscape for this screenshot regression so the six-row grid has room to show labels.
        instrumentation.uiAutomation.executeShellCommand(
            "settings put system user_rotation 0"
        ).close()
        android.os.SystemClock.sleep(500)

        val activity = launchMonthAgenda(
            lunarMode = "always",
            homeTimezone = "Asia/Shanghai",
            startAtMillis = java.util.GregorianCalendar(
                java.util.TimeZone.getTimeZone("UTC")
            ).apply {
                clear()
                set(2026, java.util.Calendar.DECEMBER, 14, 12, 0, 0)
            }.timeInMillis
        )
        assertEquals(
            "the screenshot regression fixture must run in landscape",
            android.content.res.Configuration.ORIENTATION_LANDSCAPE,
            activity.resources.configuration.orientation
        )
        assertEquals(
            "instrumentation must apply the requested ALWAYS lunar setting",
            com.android.calendar.lunar.LunarMode.ALWAYS,
            com.android.calendar.Utils.getLunarMode(targetContext)
        )
        assertTrue(
            "the deterministic fixture needs at least one enabled lunar festival",
            com.android.calendar.Utils.getEnabledLunarFestivals(targetContext).isNotEmpty()
        )
        if (!waitFor("agenda_grid")) {
            activity.finish()
            instrumentation.runOnMainSync {
                com.android.calendar.Utils.setTimeZone(
                    targetContext,
                    android.provider.CalendarContract.CalendarCache.TIMEZONE_TYPE_AUTO
                )
            }
            throw AssertionError("December 2026 month grid did not render")
        }

        val targetDays = (11..16).associateWith { day ->
            val julianDay = com.android.calendar.monthagenda.MonthGridMath.julianDay(2026, 12, day)
            com.android.calendar.lunar.LunarHelper.getLunarDayText(julianDay)
        }
        assertTrue(
            "LunarHelper must compute a non-empty lunar date for each target day",
            targetDays.values.all { it.isNotBlank() }
        )
        val deadline = android.os.SystemClock.uptimeMillis() + 20_000
        var rendered = false
        while (android.os.SystemClock.uptimeMillis() < deadline && !rendered) {
            instrumentation.runOnMainSync {
                val grid = activity.findViewById<RecyclerView>(R.id.agenda_grid)
                val labelsByDay = visibleLunarLabelsByDay(grid)
                rendered = targetDays.all { (day, expected) -> labelsByDay[day]?.first == expected &&
                    labelsByDay[day]?.second == View.VISIBLE }
            }
            if (!rendered) android.os.SystemClock.sleep(100)
        }

        try {
            instrumentation.runOnMainSync {
                val grid = activity.findViewById<RecyclerView>(R.id.agenda_grid)
                assertTrue("month grid should contain rendered day cells", grid.childCount > 0)
                val expectedMonth = java.text.SimpleDateFormat(
                    android.text.format.DateFormat.getBestDateTimePattern(
                        java.util.Locale.getDefault(), "yMMMM"
                    ), java.util.Locale.getDefault()
                ).apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai") }
                    .format(java.util.GregorianCalendar(
                        java.util.TimeZone.getTimeZone("Asia/Shanghai")
                    ).apply {
                        clear()
                        set(2026, java.util.Calendar.DECEMBER, 1)
                    }.time)
                assertEquals("the device screenshot must show December 2026",
                    expectedMonth, activity.findViewById<View>(R.id.agenda_grid_clip).contentDescription.toString())
                val labelsByDay = visibleLunarLabelsByDay(grid)
                val body = activity.findViewById<View>(R.id.agenda_body)
                val gridColumn = activity.findViewById<View>(R.id.agenda_grid_column)
                val geometry = "screen=${activity.resources.configuration.screenWidthDp}x" +
                    "${activity.resources.configuration.screenHeightDp}dp, body=${body.width}x${body.height}, " +
                    "gridColumn=${gridColumn.width}x${gridColumn.height}, cells=${grid.childCount}"
                for ((day, expected) in targetDays) {
                    assertTrue(
                        "2026-12-$day solar cell must be attached; visible cell labels: $labelsByDay",
                        day in labelsByDay
                    )
                    assertTrue(
                        "2026-12-$day lunar label should not be blank; $geometry; visible cell labels: $labelsByDay",
                        labelsByDay[day]?.first.orEmpty().isNotBlank()
                    )
                    assertEquals("lunar text view must be visible for 2026-12-$day", View.VISIBLE, labelsByDay[day]?.second)
                    assertEquals("wrong rendered lunar label for 2026-12-$day", expected, labelsByDay[day]?.first)
                }
            }
        } finally {
            // This must run while the activity still displays the target month, including on failure.
            try {
                val screenshot = captureScreenshot("lunar-labels-2026-12-11-to-16.png")
                writeScreenshotDeviceInfo(screenshot, activity)
            } finally {
                activity.finish()
                instrumentation.runOnMainSync {
                    com.android.calendar.Utils.setTimeZone(
                        targetContext,
                        android.provider.CalendarContract.CalendarCache.TIMEZONE_TYPE_AUTO
                    )
                }
            }
        }
    }

    @Test
    fun selectedDateColumnDoesNotAnnounceTheWeekdayTwice() {
        val activity = launchMonthAgenda()
        val selectedWeekday = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK)
        val expected = android.text.format.DateUtils.getDayOfWeekString(
            selectedWeekday, android.text.format.DateUtils.LENGTH_SHORT
        )
        instrumentation.runOnMainSync {
            val weekday = activity.findViewById<android.widget.TextView>(R.id.agenda_day_title)
            val dateNumber = activity.findViewById<android.widget.TextView>(R.id.agenda_date_number)
            assertEquals(expected, weekday.text.toString())
            assertTrue("date accessibility label should not repeat the weekday",
                !dateNumber.contentDescription.toString().contains(weekday.text))
        }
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
    fun darkThemeMonthAgendaUsesDarkSurfacesAndReadableText() {
        val activity = launchMonthAgenda(theme = "dark")
        assertTrue("dark month grid did not render", waitFor("agenda_grid"))
        instrumentation.waitForIdleSync()
        assertMonthAgendaTheme(activity, expectBlack = false)
        assertEventInfoPaneSurfaceReadable(activity)
        captureScreenshot("month-agenda-dark.png")
        activity.finish()
    }

    @Test
    fun amoledThemeMonthAgendaUsesBlackSurfacesAndReadableText() {
        val activity = launchMonthAgenda(theme = "dark", pureBlack = true)
        assertTrue("AMOLED month grid did not render", waitFor("agenda_grid"))
        instrumentation.waitForIdleSync()
        assertMonthAgendaTheme(activity, expectBlack = true)
        assertEventInfoPaneSurfaceReadable(activity)
        captureScreenshot("month-agenda-amoled.png")
        activity.finish()
    }

    @Test
    fun changingFromLightToDarkRecreatesWithUpdatedThemeColors() {
        val activity = launchMonthAgenda(theme = "light")
        val lightSurface = activity.findViewById<View>(R.id.agenda_root)
        assertTrue(
            "light theme should keep a light month surface",
            ColorUtils.calculateLuminance((lightSurface.background as ColorDrawable).color) > 0.8
        )

        val monitor = android.app.Instrumentation.ActivityMonitor(
            AllInOneActivity::class.java.name, null, false
        )
        instrumentation.addMonitor(monitor)
        targetContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
            .putString(KEY_THEME, "dark")
            .putBoolean(KEY_PURE_BLACK, false)
            .commit()
        instrumentation.runOnMainSync { activity.recreate() }
        val deadline = android.os.SystemClock.uptimeMillis() + 20_000
        var updatedActivity: AllInOneActivity? = null
        while (android.os.SystemClock.uptimeMillis() < deadline && updatedActivity == null) {
            val candidate = monitor.lastActivity as? AllInOneActivity
            if (candidate != null) {
                var hasRenderedDarkAgenda = false
                instrumentation.runOnMainSync {
                    val root = candidate.findViewById<View>(R.id.agenda_root)
                    val grid = candidate.findViewById<RecyclerView>(R.id.agenda_grid)
                    val background = (root?.background as? ColorDrawable)?.color
                    hasRenderedDarkAgenda = background != null &&
                        ColorUtils.calculateLuminance(background) < 0.08 &&
                        grid?.adapter != null && grid.childCount > 0
                }
                if (hasRenderedDarkAgenda) updatedActivity = candidate
            }
            if (updatedActivity == null) android.os.SystemClock.sleep(100)
        }
        instrumentation.removeMonitor(monitor)
        val recreated = updatedActivity
            ?: error("calendar did not recreate and render the dark theme after its preference changed")
        assertMonthAgendaTheme(recreated, expectBlack = false)
        captureScreenshot("month-agenda-light-to-dark.png")
        recreated.finish()
    }

    @Test
    fun monthEventCardUsesCalendarColorAndKeepsEventDetails() {
        val event = Event.newInstance().apply {
            title = "Sample meeting"
            location = "Room 24"
            color = Color.rgb(35, 85, 105)
            allDay = false
            startMillis = 1_730_000_000_000L
            endMillis = startMillis + 60 * 60 * 1000L
        }
        val activity = launchMonthAgenda(theme = "dark")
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
        val title = holder.itemView.findViewById<android.widget.TextView>(R.id.agenda_event_title)
        assertTrue(
            "event title should remain readable on its event-color card",
            ColorUtils.calculateContrast(title.currentTextColor, event.color) >= 4.5
        )
        activity.finish()
    }

    @Test
    fun almanacSubscriptionCardShowsItsSolarAndFullLunarDate() {
        val activity = launchMonthAgenda(theme = "dark")
        val adapter = MonthAgendaAdapter(activity, "UTC") {}
        val parent = RecyclerView(activity).apply {
            layoutManager = LinearLayoutManager(activity)
        }
        val julianDay = com.android.calendar.lunar.LunarHelper.ymdToJulianDay(2026, 2, 17)
        val almanacInfo = com.android.calendar.lunar.AlmanacInfo.forJulianDay(julianDay)
        val cellInfo = com.android.calendar.lunar.AlmanacProvider.getDayItems(targetContext, julianDay).single()
        val expectedDate = targetContext.getString(
            R.string.almanac_date_fmt, 2026, 2, 17, almanacInfo.fullLunarDate
        )
        assertEquals(expectedDate, cellInfo.secondaryText)
        lateinit var holder: RecyclerView.ViewHolder
        instrumentation.runOnMainSync {
            adapter.submit(listOf(AgendaItem.Card(
                text = cellInfo.primaryText.orEmpty(),
                source = targetContext.getString(com.android.calendar.lunar.AlmanacProvider.displayNameRes),
                color = cellInfo.badgeColor,
                iconRes = com.android.calendar.lunar.AlmanacProvider.iconRes,
                subtitle = cellInfo.secondaryText
            )))
            holder = adapter.onCreateViewHolder(parent, adapter.getItemViewType(0))
            adapter.onBindViewHolder(holder, 0)
        }
        val date = holder.itemView.findViewById<android.widget.TextView>(R.id.agenda_card_date)
        assertEquals(View.VISIBLE, date.visibility)
        assertEquals(expectedDate, date.text.toString())
        assertTrue("the two calendar dates should be separated onto separate lines",
            date.text.contains("\n"))
        assertEquals(2, date.maxLines)
        val card = holder.itemView as MaterialCardView
        val neutralSurface = MaterialColors.getColor(
            card, com.google.android.material.R.attr.colorSurfaceVariant, Color.MAGENTA
        )
        assertEquals("subscription cards should use a neutral surface", neutralSurface,
            card.cardBackgroundColor.defaultColor)
        assertReadable(date, neutralSurface, "almanac date")
        val icon = holder.itemView.findViewById<android.widget.ImageView>(R.id.agenda_card_icon)
        val iconColor = icon.imageTintList!!.defaultColor
        assertTrue("almanac icon should contrast with its neutral card",
            ColorUtils.calculateContrast(iconColor, neutralSurface) >= 3.0)
        activity.finish()
    }

    private fun assertEventInfoPaneSurfaceReadable(activity: AllInOneActivity) {
        val themeView = activity.findViewById<View>(R.id.agenda_root)
        val surface = MaterialColors.getColor(
            themeView, com.google.android.material.R.attr.colorSurface, Color.MAGENTA
        )
        val onSurface = MaterialColors.getColor(
            themeView, com.google.android.material.R.attr.colorOnSurface, Color.MAGENTA
        )
        val contrast = ColorUtils.calculateContrast(onSurface, surface)
        assertTrue("event detail theme surface contrast was only $contrast:1", contrast >= 4.5)
    }

    private fun assertMonthAgendaTheme(activity: AllInOneActivity, expectBlack: Boolean) {
        val root = activity.findViewById<View>(R.id.agenda_root)
        val background = (root.background as ColorDrawable).color
        val themedBackground = MaterialColors.getColor(
            root, R.attr.month_agenda_schedule_background_color, Color.MAGENTA
        )
        assertEquals("selected-day schedule must use its separate theme surface",
            themedBackground, background)
        if (expectBlack) {
            assertEquals("AMOLED schedule surface should be pure black", Color.BLACK, background)
        } else {
            assertTrue(
                "dark month surface must not resolve to the light palette",
                ColorUtils.calculateLuminance(background) < 0.08
            )
        }

        val toolbar = activity.findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        val toolbarBackground = (toolbar.background as ColorDrawable).color
        val themedToolbarBackground = MaterialColors.getColor(
            toolbar, com.google.android.material.R.attr.colorSurfaceContainer, Color.MAGENTA
        )
        assertEquals("toolbar must use the surface container", themedToolbarBackground, toolbarBackground)
        val monthGridColumn = activity.findViewById<View>(R.id.agenda_grid_column)
        val monthGridBackground = (monthGridColumn.background as ColorDrawable).color
        assertEquals("month grid and month-chip strip should continue the toolbar color",
            toolbarBackground, monthGridBackground)
        if (expectBlack) {
            assertEquals("AMOLED toolbar surface should remain pure black", Color.BLACK, toolbarBackground)
        } else {
            assertTrue("selected-day schedule should retain a distinct surface from the toolbar",
                background != toolbarBackground)
        }
        val toolbarTitle = (0 until toolbar.childCount)
            .map { toolbar.getChildAt(it) }
            .filterIsInstance<android.widget.TextView>()
            .firstOrNull { it.text.toString().isNotBlank() }
        assertNotNull("toolbar title should be visible in dark mode", toolbarTitle)
        toolbarTitle?.let { assertReadable(it, toolbarBackground, "toolbar title") }

        assertReadable(activity.findViewById(R.id.agenda_day_title), background, "selected weekday")
        assertReadable(activity.findViewById(R.id.agenda_date_number), background, "selected date")
        val grid = activity.findViewById<RecyclerView>(R.id.agenda_grid)
        val selectionFill = MaterialColors.getColor(
            root, R.attr.month_agenda_selection_color, Color.MAGENTA
        )
        val selectionText = MaterialColors.getColor(
            root, R.attr.month_agenda_selection_text_color, Color.MAGENTA
        )
        var selectedDayText: android.widget.TextView? = null
        for (index in 0 until grid.childCount) {
            val cell = grid.getChildAt(index) as? MonthDayCellView ?: continue
            val dayColumn = cell.getChildAt(0) as? android.widget.LinearLayout ?: continue
            val dayText = dayColumn.getChildAt(0) as? android.widget.TextView ?: continue
            if (dayText.currentTextColor == selectionText) {
                selectedDayText = dayText
            } else if (dayText.alpha >= 0.99f) {
                assertReadable(dayText, toolbarBackground, "month day ${dayText.text}")
            }
        }
        assertNotNull("selected date should be visible in the month grid", selectedDayText)
        val selectedContrast = ColorUtils.calculateContrast(selectionText, selectionFill)
        assertTrue("selected date contrast was only $selectedContrast:1", selectedContrast >= 4.5)

        val weekdays = activity.findViewById<android.widget.LinearLayout>(R.id.agenda_weekdays)
        for (index in 0 until weekdays.childCount) {
            assertReadable(weekdays.getChildAt(index) as android.widget.TextView, toolbarBackground, "weekday $index")
        }

        val chips = activity.findViewById<com.google.android.material.chip.ChipGroup>(
            R.id.agenda_month_chip_group
        )
        for (index in 0 until chips.childCount) {
            val yearLabel = chips.getChildAt(index) as? android.widget.TextView ?: continue
            if (yearLabel is com.google.android.material.chip.Chip) continue
            assertReadable(yearLabel, toolbarBackground, "year separator ${yearLabel.text}")
        }
        val monthNavigationChips = (0 until chips.childCount)
            .mapNotNull { chips.getChildAt(it) as? com.google.android.material.chip.Chip }
        assertTrue("month navigation chips should be visible", monthNavigationChips.isNotEmpty())
        for ((index, chip) in monthNavigationChips.withIndex()) {
            val chipColors = chip.chipBackgroundColor
            val chipBackground = chipColors?.getColorForState(chip.drawableState, chipColors.defaultColor)
                ?: background
            assertReadable(chip, chipBackground, "month chip $index")
        }
    }

    private fun assertReadable(view: android.widget.TextView, background: Int, label: String) {
        val contrast = ColorUtils.calculateContrast(view.currentTextColor, background)
        assertTrue("$label text contrast was only $contrast:1", contrast >= 4.5)
    }

    private fun launchMonthAgenda(
        showMonthChips: Boolean = true,
        showRelativeDate: Boolean = true,
        theme: String = "system",
        pureBlack: Boolean = false,
        lunarMode: String? = null,
        homeTimezone: String? = null,
        startAtMillis: Long? = null
    ): AllInOneActivity {
        val preferences = targetContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val editor = preferences.edit()
            .putString(KEY_THEME, theme)
            .putBoolean(KEY_PURE_BLACK, pureBlack)
            .putInt(KEY_START_VIEW, VIEW_MONTH)
            .putString(KEY_MONTH_LAYOUT, "agenda")
            .putBoolean(KEY_SHOW_MONTH_CHIPS, showMonthChips)
            .putBoolean(KEY_SHOW_RELATIVE_DATE, showRelativeDate)
            .putBoolean(KEY_SKIP_DOZE_CHECK, true)
        lunarMode?.let { editor.putString(KEY_LUNAR_MODE, it) }
        editor.commit()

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
        homeTimezone?.let { timeZone ->
            instrumentation.runOnMainSync {
                com.android.calendar.Utils.setTimeZone(targetContext, timeZone)
            }
        }

        val launchIntent = targetContext.packageManager
            .getLaunchIntentForPackage(packageName)
            ?: error("No launcher activity found for $packageName")
        startAtMillis?.let {
            launchIntent.data = android.net.Uri.parse("content://calendar/time/$it")
        }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return instrumentation.startActivitySync(launchIntent) as AllInOneActivity
    }

    private fun visibleLunarLabelsByDay(grid: RecyclerView): Map<Int, Pair<String, Int>> =
        (0 until grid.childCount).mapNotNull { index ->
            val cell = grid.getChildAt(index) as? MonthDayCellView ?: return@mapNotNull null
            val column = cell.getChildAt(0) as? android.widget.LinearLayout ?: return@mapNotNull null
            val dayLabel = column.getChildAt(0) as? android.widget.TextView ?: return@mapNotNull null
            val lunarLabel = column.getChildAt(1) as? android.widget.TextView ?: return@mapNotNull null
            val day = dayLabel.text.toString().toIntOrNull() ?: return@mapNotNull null
            day to (lunarLabel.text.toString() to lunarLabel.visibility)
        }.toMap()

    private fun waitFor(viewId: String): Boolean =
        device.wait(Until.hasObject(By.res(targetContext.packageName, viewId)), 20_000)

    private fun captureScreenshot(fileName: String): File {
        instrumentation.waitForIdleSync()
        val directory = File(targetContext.getExternalFilesDir(null), "ui-screenshots")
        assertTrue("could not create screenshot directory", directory.mkdirs() || directory.isDirectory)
        val screenshot = File(directory, fileName)
        assertTrue("could not capture $fileName", device.takeScreenshot(screenshot))
        return screenshot
    }

    private fun writeScreenshotDeviceInfo(screenshot: File, activity: AllInOneActivity) {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(screenshot.absolutePath, bounds)
        val metrics = activity.resources.displayMetrics
        val config = activity.resources.configuration
        val bodySize = IntArray(2)
        instrumentation.runOnMainSync {
            val body = activity.findViewById<View>(R.id.agenda_body)
            bodySize[0] = body.width
            bodySize[1] = body.height
        }
        val info = listOf(
            "Screenshot: ${screenshot.name}",
            "PNG raster: ${bounds.outWidth} x ${bounds.outHeight} pixels",
            "Activity display metrics: ${metrics.widthPixels} x ${metrics.heightPixels} pixels",
            "Density: ${metrics.densityDpi} dpi (scale ${metrics.density})",
            "PNG logical extent: ${bounds.outWidth * 160f / metrics.densityDpi} x ${bounds.outHeight * 160f / metrics.densityDpi} dp",
            "Logical screen: ${config.screenWidthDp} x ${config.screenHeightDp} dp",
            "Orientation: ${if (config.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) "landscape" else "portrait/other"}",
            "Agenda body: ${bodySize[0]} x ${bodySize[1]} pixels",
            "Workflow baseline: wm size 1280x800; wm density 160; user_rotation 1; measured orientation is reported above",
            "Scale calculation: dp = px * 160 / ${metrics.densityDpi}"
        ).joinToString("\n") + "\n"
        val report = File(screenshot.parentFile, "${screenshot.nameWithoutExtension}-device-info.txt")
        report.writeText(info)
        println("[UI screenshot device info]\n$info")
    }

    private companion object {
        const val PREFERENCES = "com.android.calendar_preferences"
        const val KEY_THEME = "pref_theme"
        const val KEY_PURE_BLACK = "pref_pure_black_night_mode"
        const val KEY_START_VIEW = "preferred_startView"
        const val VIEW_MONTH = 4
        const val KEY_MONTH_LAYOUT = "preferences_month_layout"
        const val KEY_SHOW_MONTH_CHIPS = "month_agenda_show_month_chips"
        const val KEY_SHOW_RELATIVE_DATE = "month_agenda_show_relative_date"
        const val KEY_SKIP_DOZE_CHECK = "pref_do_not_check_battery_optimization"
        const val KEY_LUNAR_MODE = "pref_lunar_mode"
    }
}
