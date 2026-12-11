/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.lunar

/** Small, pure formatter for the daily 宜/忌 subscription card. */
object AlmanacCardText {
    @JvmStatic
    fun format(showYi: Boolean, showJi: Boolean, yiLine: String, jiLine: String): String =
        buildList {
            if (showYi) add(yiLine)
            if (showJi) add(jiLine)
        }.joinToString("\n")
}
