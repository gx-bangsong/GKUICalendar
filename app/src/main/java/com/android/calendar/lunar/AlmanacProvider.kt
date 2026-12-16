/*
 * Copyright (C) 2026 The Etar Calendar Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.android.calendar.lunar

import android.content.Context
import androidx.fragment.app.Fragment
import com.android.calendar.subscription.CellInfo
import com.android.calendar.subscription.SubscriptionProvider
import com.android.calendar.subscription.ui.AlmanacSettingsFragment
import ws.xsoh.etar.R

/** Daily, offline 万年历宜忌 content surfaced as a schedule subscription. */
object AlmanacProvider : SubscriptionProvider {
    override val id: String = "almanac"
    override val displayNameRes: Int = R.string.sub_almanac_name
    override val summaryRes: Int = R.string.sub_almanac_summary
    override val iconRes: Int = R.drawable.ic_sub_almanac
    override val priority: Int = 15

    private const val PREFS = "subscription_hub"
    private const val KEY_ENABLED = "sub_almanac_enabled"
    private const val KEY_SHOW_YI = "almanac_show_yi"
    private const val KEY_SHOW_JI = "almanac_show_ji"

    override fun isEnabled(ctx: Context): Boolean =
        prefs(ctx).getBoolean(KEY_ENABLED, false)

    /** The current month-agenda grid has no subscription-text slot; show the full card in its list. */
    override fun getCellInfo(ctx: Context, julianDay: Int): CellInfo? = null

    override fun getDayItems(ctx: Context, julianDay: Int): List<CellInfo> {
        val preferences = prefs(ctx)
        val showYi = preferences.getBoolean(KEY_SHOW_YI, true)
        val showJi = preferences.getBoolean(KEY_SHOW_JI, true)
        if (!showYi && !showJi) return emptyList()

        val info = AlmanacInfo.forJulianDay(julianDay, maxEntries = MAX_ENTRIES_PER_SIDE)
        val text = AlmanacCardText.format(
            showYi = showYi,
            showJi = showJi,
            yiLine = ctx.getString(
                R.string.almanac_yi_fmt,
                info.yiText(ctx.getString(R.string.almanac_none))
            ),
            jiLine = ctx.getString(
                R.string.almanac_ji_fmt,
                info.jiText(ctx.getString(R.string.almanac_none))
            )
        )
        val solarDate = LunarHelper.julianDayToYmd(julianDay)
        val dateLine = ctx.getString(
            R.string.almanac_date_fmt,
            solarDate[0], solarDate[1], solarDate[2], info.fullLunarDate
        )
        return listOf(CellInfo(providerId = id, primaryText = text, secondaryText = dateLine))
    }

    override fun getSettingsFragmentClass(): Class<out Fragment> =
        AlmanacSettingsFragment::class.java

    override fun onEnabled(ctx: Context) {
        val preferences = prefs(ctx)
        val editor = preferences.edit()
        if (!preferences.contains(KEY_SHOW_YI)) editor.putBoolean(KEY_SHOW_YI, true)
        if (!preferences.contains(KEY_SHOW_JI)) editor.putBoolean(KEY_SHOW_JI, true)
        editor.apply()
    }

    override fun getCurrentSummary(ctx: Context): String? {
        val preferences = prefs(ctx)
        val enabledItems = buildList {
            if (preferences.getBoolean(KEY_SHOW_YI, true)) add(ctx.getString(R.string.almanac_yi_label))
            if (preferences.getBoolean(KEY_SHOW_JI, true)) add(ctx.getString(R.string.almanac_ji_label))
        }
        return if (enabledItems.isEmpty()) {
            ctx.getString(R.string.sub_almanac_summary_disabled)
        } else {
            ctx.getString(R.string.sub_almanac_summary_enabled, enabledItems.joinToString(" · "))
        }
    }

    internal fun isYiEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_SHOW_YI, true)
    internal fun isJiEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_SHOW_JI, true)

    internal fun setYiEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_SHOW_YI, enabled).apply()
    }

    internal fun setJiEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_SHOW_JI, enabled).apply()
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private const val MAX_ENTRIES_PER_SIDE = 3
}
