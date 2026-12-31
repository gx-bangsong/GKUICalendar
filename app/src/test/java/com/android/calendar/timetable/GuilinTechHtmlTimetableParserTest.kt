/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.timetable

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Assert.assertThrows

class GuilinTechHtmlTimetableParserTest {

    private val parser = GuilinTechHtmlTimetableParser()

    @Test
    fun parsesGuilinTechNestedCourseTableAndKeepsTermForConfirmation() {
        val preview = parser.parse(
            """
            <html><body>
              <h1>2026-2027学年秋季学期 课程安排</h1>
              <table class="infolist_tab">
                <tr><th>序号</th><th>课程类别</th><th>课程名称</th><th>教师</th></tr>
                <tr>
                  <td>1</td><td>必修</td><td><a>数据结构与算法</a></td><td><a>教师甲</a></td>
                  <td><table class="none"><tr><td>第1-16周(单)</td><td>星期一</td><td>第1、2节</td><td>屏风校区A101</td></tr>
                  <tr><td>第2-16周（双）</td><td>周三</td><td>第5、6节</td><td>B203</td></tr></table></td>
                </tr>
              </table>
            </body></html>
            """.trimIndent()
        )

        assertEquals("2026-2027学年秋季学期", preview.termName)
        assertEquals(1, preview.courses.size)
        assertEquals("数据结构与算法", preview.courses.single().name)
        assertEquals("教师甲", preview.courses.single().teacher)
        assertEquals(2, preview.meetingCount)
        assertEquals(
            CourseMeeting(weekday = 1, firstSection = 1, lastSection = 2,
                weeks = (1..16 step 2).toSet(), room = "屏风校区A101"),
            preview.courses.single().meetings[0]
        )
        assertEquals(
            CourseMeeting(weekday = 3, firstSection = 5, lastSection = 6,
                weeks = (2..16 step 2).toSet(), room = "B203"),
            preview.courses.single().meetings[1]
        )
        assertTrue(preview.warnings.isEmpty())
    }

    @Test
    fun parsesWeekdayAndSectionPatternsWithoutLocaleDependentDateMath() {
        assertEquals(1, parser.parseWeekday("星期一"))
        assertEquals(7, parser.parseWeekday("周天"))
        assertEquals(6, parser.parseWeekday("星期六"))
        assertEquals(1 to 2, parser.parseSections("第1、2节"))
        assertEquals(13 to 14, parser.parseSections("第13-14节"))
    }

    @Test
    fun parsesParityListsAndMultipleRanges() {
        assertEquals(setOf(1, 3, 5, 7, 9), parser.parseWeeks("1-10周(单)"))
        assertEquals(setOf(2, 4, 6), parser.parseWeeks("第2、4、6周"))
        assertEquals(setOf(1, 2, 4, 5, 8), parser.parseWeeks("1-2,4-5,8周"))
    }

    @Test
    fun rejectsUnsupportedOrAmbiguousTimetableInsteadOfImportingNothingSilently() {
        assertThrows(TimetableParseException::class.java) { parser.parse("<html>login page</html>") }
        assertThrows(TimetableParseException::class.java) { parser.parseWeeks("第零周") }
        assertThrows(TimetableParseException::class.java) { parser.parseSections("第1、3节") }
        assertThrows(TimetableParseException::class.java) { parser.parseWeekday("休息日") }
    }

    @Test
    fun recordsSkippedMeetingsAsWarningsAndNeverIncludesRawHtmlInDiagnostics() {
        val preview = parser.parse(
            """
            <table class="infolist_tab">
              <tr><th>序号</th><th>分类</th><th>课程</th><th>教师</th></tr>
              <tr><td>1</td><td>必修</td><td>示例课</td><td>教师甲</td>
                <td><table class="none"><tr><td>未知周次</td><td>星期一</td><td>第1、2节</td><td>A101</td></tr>
                <tr><td>第1-2周</td><td>星期二</td><td>第3、4节</td><td>A102</td></tr></table></td>
              </tr>
            </table>
            """.trimIndent()
        )
        assertEquals(1, preview.courses.size)
        assertEquals(1, preview.meetingCount)
        assertEquals(1, preview.warnings.size)
        assertFalse(preview.warnings.single().contains("<table"))
    }
}
