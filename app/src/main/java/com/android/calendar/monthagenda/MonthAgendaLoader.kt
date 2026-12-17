/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.monthagenda

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.android.calendar.Event
import com.android.calendar.Utils
import com.android.calendar.lunar.LunarHelper
import com.android.calendar.subscription.SubscriptionRegistry
import java.util.ArrayList
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/**
 * Reads events and lunar labels on a background thread through the existing
 * Event.loadEvents path (Instances query, visible calendars, declined filter).
 * Results are delivered on the main thread, and superseded requests are dropped.
 *
 * One loader serves one fragment view. [shutdown] is called when that view is destroyed;
 * a shut-down loader accepts no new work, and a new view creates a new loader.
 */
class MonthAgendaLoader(context: Context) {

    /** Per-day markers for one month grid, keyed by Julian day. */
    class MonthData(
        val firstJulian: Int,
        val dayColors: Map<Int, List<Int>>,
        val dayCounts: Map<Int, Int>,
        /** Only the days the lunar rule shows; a day that is absent has no label. */
        val lunarLabels: Map<Int, MonthLunarLabels.Label>
    )

    private val appContext = context.applicationContext
    private val executor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "MonthAgendaLoader").apply { isDaemon = true }
    }
    private val mainHandler = Handler(Looper.getMainLooper())
    private val monthGate = RequestGate()
    private val dayGate = RequestGate()

    /** Loads markers for [days] consecutive cells starting at [firstJulian]. */
    fun loadMonth(firstJulian: Int, days: Int, callback: (MonthData) -> Unit) {
        val token = monthGate.begin()
        runOnWorker {
            val events = ArrayList<Event>()
            Event.loadEvents(appContext, events, firstJulian, days, token, monthGate.counter)
            val data = if (monthGate.isCurrent(token)) buildMonthData(firstJulian, days, events) else null
            mainHandler.post {
                if (data != null && monthGate.isCurrent(token)) callback(data)
            }
        }
    }

    /**
     * Loads the schedule of [julianDay]: enabled subscription cards first, then events that
     * overlap the day, with all-day events before timed ones. Subscription data is read here,
     * on the background thread, because some providers query storage.
     */
    fun loadDay(julianDay: Int, callback: (List<AgendaItem>) -> Unit) {
        val token = dayGate.begin()
        runOnWorker {
            val events = ArrayList<Event>()
            Event.loadEvents(appContext, events, julianDay, 1, token, dayGate.counter)
            events.sortWith(Comparator { a, b ->
                when {
                    a.allDay != b.allDay -> if (a.allDay) -1 else 1
                    else -> a.startMillis.compareTo(b.startMillis)
                }
            })
            val items = ArrayList<AgendaItem>(events.size + 4)
            items.addAll(loadCards(julianDay))
            for (event in events) items.add(AgendaItem.Entry(event))
            val result: List<AgendaItem>? = if (dayGate.isCurrent(token)) items else null
            mainHandler.post {
                if (result != null && dayGate.isCurrent(token)) callback(result)
            }
        }
    }

    private fun loadCards(julianDay: Int): List<AgendaItem.Card> {
        val cards = ArrayList<AgendaItem.Card>()
        for ((provider, info) in SubscriptionRegistry.getEnabledDayItems(appContext, julianDay)) {
            val text = info.primaryText ?: continue
            val source = appContext.getString(provider.displayNameRes)
            cards.add(AgendaItem.Card(text, source, info.badgeColor, provider.iconRes, info.secondaryText))
        }
        return cards
    }

    /**
     * Stops the worker and drops callbacks that were posted but not yet delivered. Results that
     * arrive later are also rejected by the fragment, which checks its view generation.
     */
    fun shutdown() {
        mainHandler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
    }

    /** Runs [task] unless the loader has been shut down. */
    private fun runOnWorker(task: () -> Unit) {
        if (executor.isShutdown) return
        try {
            executor.execute(task)
        } catch (e: RejectedExecutionException) {
            // Shut down between the check and the submit: the view is gone, so nothing is due.
        }
    }

    private fun buildMonthData(firstJulian: Int, days: Int, events: List<Event>): MonthData {
        val spans = events.map { DayMarkers.Span(it.startDay, it.endDay, it.color) }
        val markers = DayMarkers.build(firstJulian, days, spans)
        // Per-day lunar rule of the project (CONTEXTUAL window or ALWAYS), read once per load.
        val labels = MonthLunarLabels.build(
            firstJulian,
            days,
            Utils.getLunarMode(appContext),
            Utils.getEnabledLunarFestivals(appContext),
            Utils.getShowLunarJieqi(appContext),
            Utils.getLunarDetailAlways(appContext),
            LunarHelper.todayJulianDay()
        )
        return MonthData(firstJulian, markers.colors, markers.counts, labels)
    }
}
