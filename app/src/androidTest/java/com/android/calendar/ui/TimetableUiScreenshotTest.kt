package com.android.calendar.ui

import android.content.Intent
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.android.calendar.timetable.AcademicTermEntity
import com.android.calendar.timetable.CourseMeetingEntity
import com.android.calendar.timetable.SectionTimeEntity
import com.android.calendar.timetable.TimetableActivity
import com.android.calendar.timetable.TimetableCourseEntity
import com.android.calendar.timetable.TimetableDatabase
import com.android.calendar.timetable.TimetableProfileStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ws.xsoh.etar.R
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

/** Captures the local-only timetable screen with a temporary, synthetic schedule fixture. */
@RunWith(AndroidJUnit4::class)
class TimetableUiScreenshotTest {
    @Test
    fun timetableWeekViewShowsTheLocalProfileAndCourseBlocks() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("zh-CN"))
        val dao = TimetableDatabase.get(context).timetableDao()
        val profileStore = TimetableProfileStore(context, dao)
        val previousProfileId = profileStore.selectedProfileId()
        val fixture = seedScreenshotFixture(profileStore, dao)
        var activity: TimetableActivity? = null
        try {
            val intent = Intent(context, TimetableActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            activity = instrumentation.startActivitySync(intent) as TimetableActivity
            val device = UiDevice.getInstance(instrumentation)
            assertTrue("course timetable did not render", device.wait(
                Until.hasObject(By.res(context.packageName, "timetable_grid")), 20_000
            ))
            instrumentation.waitForIdleSync()
            val expectedWeek = activity!!.getString(
                R.string.timetable_week_range,
                10,
                fixture.weekOne.plusWeeks(9).format(DateTimeFormatter.ofPattern("M/d", Locale.CHINA)),
                fixture.weekOne.plusWeeks(9).plusDays(6).format(DateTimeFormatter.ofPattern("M/d", Locale.CHINA))
            )
            instrumentation.runOnMainSync {
                assertEquals("课程表截图测试",
                    activity!!.findViewById<android.widget.TextView>(R.id.timetable_profile_name).text.toString())
                assertEquals(expectedWeek,
                    activity!!.findViewById<android.widget.TextView>(R.id.timetable_week_label).text.toString())
                assertTrue("the sample week should contain rendered course cards",
                    countCourseCards(activity!!.findViewById(R.id.timetable_grid)) >= 8)
            }
            val directory = File(context.getExternalFilesDir(null), "ui-screenshots")
            assertTrue("could not create screenshot directory", directory.mkdirs() || directory.isDirectory)
            assertTrue("could not capture the timetable screenshot",
                device.takeScreenshot(File(directory, "timetable-week-10.png")))
        } finally {
            activity?.finish()
            runBlocking(Dispatchers.IO) {
                profileStore.deleteProfile(fixture.profileId)
                previousProfileId?.let { profileStore.selectProfile(it) }
            }
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
        }
    }

    private fun seedScreenshotFixture(
        profileStore: TimetableProfileStore,
        dao: com.android.calendar.timetable.TimetableDao
    ): Fixture {
        val weekOne = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(9)
        val profile = runBlocking(Dispatchers.IO) {
            profileStore.createProfile("课程表截图测试", 0xFF4E6A59.toInt()).also {
                profileStore.selectProfile(it.id)
            }
        }
        val termId = "screenshot-${UUID.randomUUID()}"
        val weeks = CourseMeetingEntity.encodeWeeks((1..16).toSet())
        val courseRows = listOf(
            "高等数学 A" to 0xFFDCEBFF.toInt(),
            "大学英语" to 0xFFFFE2CF.toInt(),
            "数据结构" to 0xFFE5DDF8.toInt(),
            "工程制图" to 0xFFDDF1E5.toInt(),
            "大学物理" to 0xFFFFF0C7.toInt(),
            "程序设计基础" to 0xFFFFDCE8.toInt(),
            "思想道德与法治" to 0xFFD9EFF2.toInt(),
            "体育" to 0xFFE6E8D2.toInt()
        ).map { (name, color) ->
            TimetableCourseEntity(UUID.randomUUID().toString(), termId, name, displayColor = color)
        }
        val term = AcademicTermEntity(
            id = termId,
            profileId = profile.id,
            name = "2026-2027 学年 第一学期",
            source = "screenshot-test",
            startEpochDay = weekOne.toEpochDay(),
            endEpochDay = weekOne.plusWeeks(16).minusDays(1).toEpochDay(),
            weekOneEpochDay = weekOne.toEpochDay()
        )
        val starts = listOf("08:00", "08:50", "09:50", "10:40", "14:00", "14:50", "15:50", "16:40", "19:00", "19:50", "20:40", "21:30")
        val sections = starts.mapIndexed { index, value ->
            val start = java.time.LocalTime.parse(value)
            SectionTimeEntity(termId, index + 1, start.hour * 60 + start.minute,
                start.plusMinutes(45).hour * 60 + start.plusMinutes(45).minute)
        }
        val courseByName = courseRows.associateBy { it.name }
        data class MeetingFixture(val name: String, val day: Int, val first: Int, val last: Int, val room: String)
        val meetings = listOf(
            MeetingFixture("高等数学 A", 1, 1, 2, "雁山校区 6-201"),
            MeetingFixture("大学英语", 1, 3, 4, "雁山校区 2-305"),
            MeetingFixture("数据结构", 2, 1, 2, "雁山校区 9-402"),
            MeetingFixture("工程制图", 2, 5, 6, "雁山校区 5-108"),
            MeetingFixture("大学物理", 3, 3, 4, "雁山校区 1-107"),
            MeetingFixture("高等数学 A", 3, 1, 2, "雁山校区 6-201"),
            MeetingFixture("程序设计基础", 4, 1, 2, "雁山校区 8-301"),
            MeetingFixture("大学英语", 4, 5, 6, "雁山校区 2-305"),
            MeetingFixture("体育", 5, 3, 4, "东区田径场"),
            MeetingFixture("思想道德与法治", 5, 7, 8, "雁山校区 3-214")
        ).map { item ->
            CourseMeetingEntity(
                UUID.randomUUID().toString(),
                courseByName.getValue(item.name).id,
                item.day,
                item.first,
                item.last,
                weeks,
                item.room
            )
        }
        runBlocking(Dispatchers.IO) {
            dao.replaceTermSchedule(term, sections, courseRows, meetings)
        }
        return Fixture(profile.id, weekOne)
    }

    private fun countCourseCards(view: android.view.View): Int {
        if (view !is android.view.ViewGroup) return 0
        val description = view.contentDescription?.toString().orEmpty()
        var count = if (description.startsWith("高等数学") || description.startsWith("大学英语") ||
            description.startsWith("数据结构") || description.startsWith("工程制图") ||
            description.startsWith("大学物理") || description.startsWith("程序设计") ||
            description.startsWith("体育") || description.startsWith("思想道德")) 1 else 0
        for (index in 0 until view.childCount) count += countCourseCards(view.getChildAt(index))
        return count
    }

    private data class Fixture(val profileId: String, val weekOne: LocalDate)
}
