/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.timetable

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ws.xsoh.etar.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Local-only weekly view for the active timetable profile and semester. */
class TimetableActivity : AppCompatActivity() {
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var content: LinearLayout
    private lateinit var weekLabel: TextView
    private lateinit var gridHost: LinearLayout
    private var state: ScheduleState? = null
    private var selectedWeek = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = MaterialColors.getColor(
            findViewById<View>(android.R.id.content),
            com.google.android.material.R.attr.colorSurface,
            Color.WHITE
        )
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(surfaceColor())
        }
        val toolbar = Toolbar(this).apply {
            id = R.id.timetable_toolbar
            title = getString(R.string.timetable_title)
            setTitleTextColor(onSurfaceColor())
            setBackgroundColor(surfaceColor())
            navigationIcon = getDrawable(R.drawable.ic_arrow_back)
            setNavigationOnClickListener { finish() }
            elevation = dp(2).toFloat()
        }
        root.addView(toolbar, LinearLayout.LayoutParams(-1, dp(64)))
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        scroll.addView(content, FrameLayout.LayoutParams(-1, -2))
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        buildScaffold()

        loadLocalSchedule()
    }

    override fun onDestroy() {
        activityScope.cancel()
        super.onDestroy()
    }

    private fun buildScaffold() {
        content.removeAllViews()
        content.setPadding(dp(16), dp(12), dp(16), dp(24))
        val profileCard = MaterialCardView(this).apply {
            radius = dp(18).toFloat()
            cardElevation = 0f
            setCardBackgroundColor(containerColor())
            strokeColor = outlineColor()
            strokeWidth = dp(1)
            id = R.id.timetable_profile_card
        }
        val profileLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        profileLayout.addView(text(getString(R.string.timetable_local_profile), 12f, onSurfaceVariantColor(), true))
        val profileName = text(getString(R.string.timetable_default_profile), 18f, onSurfaceColor(), true)
        profileName.id = R.id.timetable_profile_name
        profileLayout.addView(profileName, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        val termName = text(getString(R.string.timetable_no_term), 13f, onSurfaceVariantColor(), false)
        termName.id = R.id.timetable_term_name
        profileLayout.addView(termName, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3) })
        profileCard.addView(profileLayout)
        content.addView(profileCard, LinearLayout.LayoutParams(-1, -2))

        val weekBar = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(12), 0, dp(8))
        }
        val previous = text("‹", 30f, onSurfaceColor(), false).apply {
            gravity = Gravity.CENTER
            contentDescription = getString(R.string.timetable_previous_week)
            setOnClickListener { changeWeek(-1) }
        }
        val next = text("›", 30f, onSurfaceColor(), false).apply {
            gravity = Gravity.CENTER
            contentDescription = getString(R.string.timetable_next_week)
            setOnClickListener { changeWeek(1) }
        }
        weekBar.addView(previous, LinearLayout.LayoutParams(dp(48), dp(48)))
        weekLabel = text("", 16f, onSurfaceColor(), true).apply {
            id = R.id.timetable_week_label
            gravity = Gravity.CENTER
        }
        weekBar.addView(weekLabel, LinearLayout.LayoutParams(0, dp(48), 1f))
        weekBar.addView(next, LinearLayout.LayoutParams(dp(48), dp(48)))
        content.addView(weekBar)

        val localNote = text(getString(R.string.timetable_local_only_note), 12f, onSurfaceVariantColor(), false)
        content.addView(localNote, LinearLayout.LayoutParams(-1, -2).apply {
            leftMargin = dp(4)
            bottomMargin = dp(10)
        })

        val horizontal = HorizontalScrollView(this).apply {
            isFillViewport = false
            isHorizontalScrollBarEnabled = true
            id = R.id.timetable_grid_scroll
        }
        gridHost = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; id = R.id.timetable_grid }
        horizontal.addView(gridHost, FrameLayout.LayoutParams(-2, -2))
        content.addView(horizontal, LinearLayout.LayoutParams(-1, -2))
    }

    private fun loadLocalSchedule() {
        activityScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val dao = TimetableDatabase.get(this@TimetableActivity).timetableDao()
                val profile = TimetableProfileStore(this@TimetableActivity, dao).ensureSelectedProfile()
                val today = LocalDate.now()
                val terms = dao.observeTerms(profile.id).first()
                val term = terms.firstOrNull {
                    !today.isBefore(LocalDate.ofEpochDay(it.startEpochDay)) &&
                        !today.isAfter(LocalDate.ofEpochDay(it.endEpochDay))
                } ?: terms.firstOrNull()
                if (term == null) {
                    ScheduleState(profile.displayName, null, 1, 16, emptyList(), emptyList())
                } else {
                    val termDates = AcademicTermDates(
                        term.name,
                        LocalDate.ofEpochDay(term.startEpochDay),
                        LocalDate.ofEpochDay(term.endEpochDay),
                        LocalDate.ofEpochDay(term.weekOneEpochDay)
                    )
                    val week = termDates.weekNumber(today) ?: 1
                    val sectionTimes = dao.getSections(term.id).map {
                        SectionTime(it.sectionNumber, minuteToTime(it.startMinute), minuteToTime(it.endMinute))
                    }
                    val courses = dao.observeCourses(term.id).first().flatMap { joined ->
                        joined.meetings.map { meeting ->
                            DisplayMeeting(
                                joined.course.name,
                                joined.course.teacher,
                                meeting.room,
                                joined.course.displayColor,
                                meeting.weekday,
                                meeting.firstSection,
                                meeting.lastSection,
                                meeting.weeks()
                            )
                        }
                    }
                    val lastWeek = maxOf(1, termDates.weekNumber(termDates.endDate) ?: 16)
                    ScheduleState(
                        profile.displayName,
                        term.name,
                        week.coerceIn(1, lastWeek),
                        lastWeek,
                        sectionTimes,
                        courses,
                        LocalDate.ofEpochDay(term.weekOneEpochDay)
                    )
                }
            }
            state = loaded
            selectedWeek = loaded.week
            render(loaded)
        }
    }

    private fun changeWeek(delta: Int) {
        val current = state ?: return
        selectedWeek = (selectedWeek + delta).coerceIn(1, current.lastWeek)
        render(current.copy(week = selectedWeek))
    }

    private fun render(schedule: ScheduleState) {
        findViewById<TextView>(R.id.timetable_profile_name).text = schedule.profileName
        findViewById<TextView>(R.id.timetable_term_name).text = schedule.termName
            ?: getString(R.string.timetable_no_term)
        val monday = schedule.weekOne.plusWeeks((selectedWeek - 1).toLong())
        val sunday = monday.plusDays(6)
        val dateFormat = DateTimeFormatter.ofPattern("M/d", Locale.getDefault())
        weekLabel.text = getString(
            R.string.timetable_week_range,
            selectedWeek,
            monday.format(dateFormat),
            sunday.format(dateFormat)
        )
        weekLabel.contentDescription = getString(R.string.timetable_week_number_accessibility, selectedWeek)
        buildGrid(schedule, monday)
    }

    private fun buildGrid(schedule: ScheduleState, monday: LocalDate) {
        gridHost.removeAllViews()
        val maxSection = maxOf(12, schedule.sections.maxOfOrNull { it.section } ?: 0,
            schedule.meetings.maxOfOrNull { it.lastSection } ?: 0)
        val rowHeight = dp(58)
        val timeWidth = dp(48)
        val dayWidth = dp(104)
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        header.addView(View(this), LinearLayout.LayoutParams(timeWidth, dp(48)))
        val dayHeaders = getString(R.string.timetable_weekdays).split(',')
        for (day in 1..7) {
            val date = monday.plusDays((day - 1).toLong())
            val column = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(containerColor())
            }
            column.addView(text(dayHeaders[day - 1], 12f, onSurfaceVariantColor(), false).apply { gravity = Gravity.CENTER })
            column.addView(text(date.dayOfMonth.toString(), 15f, onSurfaceColor(), true).apply { gravity = Gravity.CENTER })
            header.addView(column, LinearLayout.LayoutParams(dayWidth, dp(48)).apply {
                leftMargin = dp(1)
                rightMargin = dp(1)
            })
        }
        gridHost.addView(header)

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val timeColumn = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(timeWidth, rowHeight * maxSection)
        }
        val sectionMap = schedule.sections.associateBy { it.section }
        for (section in 1..maxSection) {
            val label = text(section.toString().padStart(2, '0'), 11f, onSurfaceVariantColor(), false).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                setPadding(0, dp(3), 0, 0)
            }
            timeColumn.addView(label, FrameLayout.LayoutParams(-1, rowHeight).apply { topMargin = (section - 1) * rowHeight })
            val time = sectionMap[section]
            if (time != null) {
                label.text = "${section.toString().padStart(2, '0')}\n${time.start}"
            }
        }
        body.addView(timeColumn)

        val weekMeetings = schedule.meetings.filter { selectedWeek in it.weeks }
        for (weekday in 1..7) {
            val column = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(dayWidth, rowHeight * maxSection).apply {
                    leftMargin = dp(1)
                    rightMargin = dp(1)
                }
                background = GradientDrawable().apply {
                    setColor(containerColor())
                    cornerRadius = dp(8).toFloat()
                }
                contentDescription = "timetable_day_$weekday"
            }
            for (line in 1 until maxSection) {
                column.addView(View(this).apply { setBackgroundColor(outlineColor()) }, FrameLayout.LayoutParams(-1, dp(1)).apply {
                    topMargin = line * rowHeight
                })
            }
            val dayCourses = weekMeetings.filter { it.weekday == weekday }.sortedWith(
                compareBy<DisplayMeeting> { it.firstSection }.thenBy { it.lastSection }
            )
            val lanes = mutableListOf<MutableList<DisplayMeeting>>()
            val laneFor = mutableMapOf<DisplayMeeting, Int>()
            dayCourses.forEach { meeting ->
                val lane = lanes.indexOfFirst { lane ->
                    lane.none { other -> rangesOverlap(meeting, other) }
                }.let { if (it >= 0) it else lanes.size.also { lanes.add(mutableListOf()) } }
                lanes[lane].add(meeting)
                laneFor[meeting] = lane
            }
            val laneCount = maxOf(1, lanes.size)
            dayCourses.forEach { meeting ->
                val lane = laneFor.getValue(meeting)
                val block = courseBlock(meeting)
                val width = dayWidth / laneCount
                val height = (meeting.lastSection - meeting.firstSection + 1) * rowHeight - dp(4)
                val params = FrameLayout.LayoutParams(width - dp(3), height).apply {
                    leftMargin = lane * width + dp(2)
                    topMargin = (meeting.firstSection - 1) * rowHeight + dp(2)
                }
                column.addView(block, params)
            }
            body.addView(column)
        }
        gridHost.addView(body)
    }

    private fun courseBlock(meeting: DisplayMeeting): View {
        val card = MaterialCardView(this).apply {
            radius = dp(9).toFloat()
            cardElevation = 0f
            setCardBackgroundColor(meeting.color)
            strokeColor = (meeting.color and 0x00FFFFFF) or 0x33000000
            strokeWidth = dp(1)
            contentDescription = "${meeting.name}, ${meeting.room}"
            setOnClickListener {
                android.widget.Toast.makeText(
                    this@TimetableActivity,
                    listOf(meeting.name, meeting.teacher, meeting.room).filter { it.isNotBlank() }.joinToString(" · "),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(5), dp(4), dp(4))
        }
        labels.addView(text(meeting.name, 11f, readableOn(meeting.color), true).apply { maxLines = 3 })
        if (meeting.room.isNotBlank()) {
            labels.addView(text(meeting.room, 10f, readableOn(meeting.color), false).apply { maxLines = 2 })
        }
        card.addView(labels)
        return card
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.CENTER_VERTICAL
        includeFontPadding = true
    }

    private fun rangesOverlap(a: DisplayMeeting, b: DisplayMeeting): Boolean =
        a.firstSection <= b.lastSection && b.firstSection <= a.lastSection

    private fun minuteToTime(value: Int): java.time.LocalTime = java.time.LocalTime.of(value / 60, value % 60)
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()
    private fun surfaceColor(): Int = MaterialColors.getColor(findViewById<View>(android.R.id.content), com.google.android.material.R.attr.colorSurface, Color.WHITE)
    private fun containerColor(): Int = MaterialColors.getColor(findViewById<View>(android.R.id.content), com.google.android.material.R.attr.colorSurfaceContainer, 0xFFF1F3F9.toInt())
    private fun onSurfaceColor(): Int = MaterialColors.getColor(findViewById<View>(android.R.id.content), com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
    private fun onSurfaceVariantColor(): Int = MaterialColors.getColor(findViewById<View>(android.R.id.content), com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY)
    private fun outlineColor(): Int = MaterialColors.getColor(findViewById<View>(android.R.id.content), com.google.android.material.R.attr.colorOutlineVariant, 0xFFDDDDDD.toInt())
    private fun readableOn(background: Int): Int = if (androidx.core.graphics.ColorUtils.calculateLuminance(background) > 0.58) 0xFF263238.toInt() else Color.WHITE

    private data class ScheduleState(
        val profileName: String,
        val termName: String?,
        val week: Int,
        val lastWeek: Int,
        val sections: List<SectionTime>,
        val meetings: List<DisplayMeeting>,
        val weekOne: LocalDate = LocalDate.now().with(DayOfWeek.MONDAY)
    )

    private data class DisplayMeeting(
        val name: String,
        val teacher: String,
        val room: String,
        val color: Int,
        val weekday: Int,
        val firstSection: Int,
        val lastSection: Int,
        val weeks: Set<Int>
    )

}
