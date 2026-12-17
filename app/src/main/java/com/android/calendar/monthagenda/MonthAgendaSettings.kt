package com.android.calendar.monthagenda

import android.content.Context
import com.android.calendar.settings.GeneralPreferences

/** Preferences that control optional 月历＋日程 navigation cues. */
object MonthAgendaSettings {
    const val KEY_SHOW_MONTH_CHIPS = "month_agenda_show_month_chips"
    const val KEY_SHOW_RELATIVE_DATE = "month_agenda_show_relative_date"

    @JvmStatic
    fun showMonthChips(context: Context): Boolean =
        GeneralPreferences.getSharedPreferences(context).getBoolean(KEY_SHOW_MONTH_CHIPS, true)

    @JvmStatic
    fun showRelativeDate(context: Context): Boolean =
        GeneralPreferences.getSharedPreferences(context).getBoolean(KEY_SHOW_RELATIVE_DATE, true)
}
