/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.timetable

import org.jsoup.Jsoup
import org.jsoup.nodes.Element

/**
 * Parses the timetable table shape documented by the Guilin University of Technology crawler
 * reference: `table.infolist_tab` rows with a nested `table.none` containing week, weekday,
 * section and classroom columns. It deliberately does not perform network requests or log HTML,
 * credentials, session identifiers, or personal data.
 *
 * Semester dates and week-one date are not reliably present in that HTML shape. The caller must
 * collect and confirm those separately before persisting [TimetableImportPreview].
 */
class GuilinTechHtmlTimetableParser {

    fun parse(html: String, source: String = "Guilin University of Technology academic system"): TimetableImportPreview {
        if (html.isBlank()) throw TimetableParseException("The timetable page was empty")

        val document = Jsoup.parse(html)
        val tables = document.select("table.infolist_tab")
        if (tables.isEmpty()) {
            throw TimetableParseException(
                "No supported course table was found. Sign in and open the timetable page, or use a supported export file."
            )
        }

        val courses = mutableListOf<ParsedCourse>()
        val warnings = mutableListOf<String>()
        tables.forEach { table ->
            val rows = directRows(table)
            rows.drop(1).forEachIndexed { rowIndex, row ->
                val cells = row.children().asSequence()
                    .filter { it.tagName() == "td" || it.tagName() == "th" }
                    .toList()
                if (cells.size < 3) return@forEachIndexed

                val name = cells[2].selectFirst("a")?.text()?.trim().orEmpty()
                    .ifBlank { cells[2].text().trim() }
                if (name.isBlank()) return@forEachIndexed
                val teacher = cells.getOrNull(3)?.let(::readTeacher).orEmpty()
                val nested = row.selectFirst("table.none")
                if (nested == null) {
                    warnings += "课程“$name”没有可识别的时间地点信息，已跳过。"
                    return@forEachIndexed
                }

                val meetings = mutableListOf<CourseMeeting>()
                nested.select("tr").forEach { meetingRow ->
                    val fields = meetingRow.select("td")
                    if (fields.size < 4) return@forEach
                    val weekText = fields[0].text().trim()
                    val weekdayText = fields[1].text().trim()
                    val sectionText = fields[2].text().trim()
                    val room = fields[3].text().trim()
                    try {
                        val weeks = parseWeeks(weekText)
                        val weekday = parseWeekday(weekdayText)
                        val (firstSection, lastSection) = parseSections(sectionText)
                        if (weeks.isEmpty()) throw TimetableParseException("unrecognized week pattern: $weekText")
                        meetings += CourseMeeting(
                            weekday = weekday,
                            firstSection = firstSection,
                            lastSection = lastSection,
                            weeks = weeks,
                            room = room
                        )
                    } catch (error: TimetableParseException) {
                        warnings += "课程“$name”的一条上课安排无法解析（行 ${rowIndex + 2}）：${error.message}。"
                    }
                }
                if (meetings.isEmpty()) {
                    warnings += "课程“$name”没有可用的上课安排，已跳过。"
                } else {
                    courses += ParsedCourse(name = name, teacher = teacher, meetings = meetings)
                }
            }
        }

        if (courses.isEmpty()) {
            throw TimetableParseException(
                "The supported table was present, but no course meetings could be parsed. Nothing was imported."
            )
        }
        val termName = findTermName(document.text())
        return TimetableImportPreview(
            source = source,
            termName = termName,
            courses = courses,
            warnings = warnings
        )
    }

    /** Parses forms such as `1-16周(单)`, `第2、4、6周`, `1~18周（双）` and `第1至8周`. */
    fun parseWeeks(raw: String): Set<Int> {
        val text = raw.lowercase()
            .replace('（', '(')
            .replace('）', ')')
            .replace('～', '-')
            .replace('~', '-')
            .replace('—', '-')
            .replace('–', '-')
            .replace("至", "-")
            .replace("第", "")
            .replace("周", "")
            .replace("星期", "")
            .replace(" ", "")
        val hasOddMarker = listOf("单", "奇", "odd").any(text::contains)
        val hasEvenMarker = listOf("双", "偶", "even").any(text::contains)
        if (hasOddMarker && hasEvenMarker) {
            throw TimetableParseException("ambiguous week parity: $raw")
        }
        val parity = when {
            hasOddMarker -> WeekParity.ODD
            hasEvenMarker -> WeekParity.EVEN
            else -> WeekParity.ANY
        }

        val numbers = sortedSetOf<Int>()
        val ranges = Regex("(\\d+)-(\\d+)")
        val withoutRanges = ranges.replace(text) { match ->
            val first = match.groupValues[1].toIntOrNull()
                ?: throw TimetableParseException("week number is too large")
            val last = match.groupValues[2].toIntOrNull()
                ?: throw TimetableParseException("week number is too large")
            if (first < 1 || last < first || last > MAX_WEEK_NUMBER) {
                throw TimetableParseException("invalid week range ${match.value}")
            }
            numbers.addAll(first..last)
            " "
        }
        Regex("\\d+").findAll(withoutRanges).forEach { match ->
            val week = match.value.toIntOrNull()
                ?: throw TimetableParseException("week number is too large")
            if (week !in 1..MAX_WEEK_NUMBER) throw TimetableParseException("invalid week $week")
            numbers += week
        }
        val filtered = when (parity) {
            WeekParity.ANY -> numbers
            WeekParity.ODD -> numbers.filterTo(sortedSetOf()) { it % 2 == 1 }
            WeekParity.EVEN -> numbers.filterTo(sortedSetOf()) { it % 2 == 0 }
        }
        if (filtered.isEmpty()) throw TimetableParseException("unrecognized week pattern: $raw")
        return filtered
    }

    fun parseWeekday(raw: String): Int {
        val text = raw.trim()
        val chinese = Regex("(?:星期|周)([一二三四五六日天])").find(text)?.groupValues?.get(1)
        if (chinese != null) {
            return when (chinese) {
                "一" -> 1
                "二" -> 2
                "三" -> 3
                "四" -> 4
                "五" -> 5
                "六" -> 6
                "日", "天" -> 7
                else -> throw TimetableParseException("unrecognized weekday: $raw")
            }
        }
        val numeric = Regex("\\d+").find(text)?.value?.toIntOrNull()
        if (numeric != null && numeric in 1..7) return numeric
        throw TimetableParseException("unrecognized weekday: $raw")
    }

    fun parseSections(raw: String): Pair<Int, Int> {
        val numbers = Regex("\\d+").findAll(raw).map { match ->
            match.value.toIntOrNull()
                ?: throw TimetableParseException("section number is too large")
        }.toList()
        if (numbers.isEmpty() || numbers.any { it !in 1..20 }) {
            throw TimetableParseException("unrecognized section range: $raw")
        }
        val ordered = numbers.distinct().sorted()
        val first = ordered.first()
        val last = ordered.last()
        if (ordered != (first..last).toList()) {
            throw TimetableParseException("non-contiguous section list: $raw")
        }
        return first to last
    }

    private fun directRows(table: Element): List<Element> = table.children().flatMap { child ->
        when (child.tagName()) {
            "tr" -> listOf(child)
            "thead", "tbody", "tfoot" -> child.children().asSequence()
                .filter { it.tagName() == "tr" }
                .toList()
            else -> emptyList()
        }
    }

    private fun readTeacher(cell: Element): String {
        val linkedNames = cell.select("a").map { it.text().trim() }.filter(String::isNotBlank)
        return (if (linkedNames.isNotEmpty()) linkedNames else listOf(cell.text().trim()))
            .filter(String::isNotBlank)
            .distinct()
            .joinToString(", ")
    }

    private fun findTermName(documentText: String): String? {
        val text = documentText.replace(Regex("\\s+"), " ").trim()
        val match = Regex("((?:20)?\\d{2}\\s*[-—/]?\\s*(?:20)?\\d{2}\\s*学年)?\\s*[春夏秋冬]季?学期")
            .find(text)
        return match?.value?.trim()?.takeIf(String::isNotBlank)
    }

    private enum class WeekParity { ANY, ODD, EVEN }

    private companion object {
        const val MAX_WEEK_NUMBER = 52
    }
}
