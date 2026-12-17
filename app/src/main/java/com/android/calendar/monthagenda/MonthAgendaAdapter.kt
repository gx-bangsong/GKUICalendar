/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.monthagenda

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Paint
import android.text.format.DateFormat as AndroidDateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import com.android.calendar.Event
import com.android.calendar.Utils
import com.android.calendar.agenda.AgendaItemStyle
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import ws.xsoh.etar.R

/**
 * Lists the selected day: subscription cards first, then all-day events, then timed
 * events. Times are shown in the home time zone. Event cards use the same event-colour fill,
 * shape and contrast rules as the standalone agenda.
 */
class MonthAgendaAdapter(
    private val context: Context,
    timeZoneId: String,
    private val onEventClick: (Event) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    class EventHolder(view: View) : RecyclerView.ViewHolder(view) {
        val card: MaterialCardView = view.findViewById(R.id.agenda_event_card)
        val content: LinearLayout = view.findViewById(R.id.agenda_event_content)
        val title: TextView = view.findViewById(R.id.agenda_event_title)
        val time: TextView = view.findViewById(R.id.agenda_event_time)
        val location: TextView = view.findViewById(R.id.agenda_event_location)
    }

    class CardHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.agenda_card_icon)
        val subtitle: TextView = view.findViewById(R.id.agenda_card_date)
        val text: TextView = view.findViewById(R.id.agenda_card_text)
        val source: TextView = view.findViewById(R.id.agenda_card_source)
    }

    private val items = ArrayList<AgendaItem>()
    private val timeFormat: SimpleDateFormat = SimpleDateFormat(
        if (AndroidDateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a",
        Locale.getDefault()
    ).apply { timeZone = TimeZone.getTimeZone(timeZoneId) }

    fun submit(newItems: List<AgendaItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int =
        if (items[position] is AgendaItem.Card) TYPE_CARD else TYPE_EVENT

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_CARD) {
            CardHolder(inflater.inflate(R.layout.item_agenda_card, parent, false))
        } else {
            EventHolder(inflater.inflate(R.layout.item_agenda_event, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is AgendaItem.Card -> bindCard(holder as CardHolder, item)
            is AgendaItem.Entry -> bindEvent(holder as EventHolder, item.event)
        }
    }

    private fun bindCard(holder: CardHolder, card: AgendaItem.Card) {
        holder.subtitle.text = card.subtitle.orEmpty()
        holder.subtitle.visibility = if (card.subtitle.isNullOrBlank()) View.GONE else View.VISIBLE
        holder.text.text = card.text
        holder.source.text = card.source
        holder.icon.setImageResource(card.iconRes)
        val surface = MaterialColors.getColor(
            holder.icon, com.google.android.material.R.attr.colorSurfaceVariant, 0xFFFFFFFF.toInt()
        )
        val onSurface = MaterialColors.getColor(
            holder.icon, com.google.android.material.R.attr.colorOnSurface, 0xFF333333.toInt()
        )
        // Keep category colors when they remain legible on the now-neutral card surface.
        val tint = card.color?.takeIf { ColorUtils.calculateContrast(it, surface) >= 3.0 }
            ?: onSurface
        holder.icon.imageTintList = ColorStateList.valueOf(tint)
    }

    private fun bindEvent(holder: EventHolder, event: Event) {
        val title = event.title?.toString()?.takeIf { it.isNotEmpty() }
            ?: context.getString(R.string.no_title_label)
        holder.title.text = title
        holder.time.text = if (event.allDay) {
            context.getString(R.string.agenda_all_day)
        } else {
            timeFormat.format(Date(event.startMillis)) + " – " + timeFormat.format(Date(event.endMillis))
        }
        val location = event.location?.toString()
        holder.location.visibility = if (location.isNullOrEmpty()) View.GONE else View.VISIBLE
        holder.location.text = location

        val style = AgendaItemStyle.resolve(
            event.selfAttendeeStatus == android.provider.CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED,
            event.selfAttendeeStatus == android.provider.CalendarContract.Attendees.ATTENDEE_STATUS_INVITED,
            event.status == android.provider.CalendarContract.Events.STATUS_CANCELED,
            event.allDay
        )
        val fill = when (style.fill) {
            AgendaItemStyle.Fill.FADED -> Utils.getDeclinedColorFromColor(event.color)
            AgendaItemStyle.Fill.OUTLINED -> MaterialColors.getColor(
                context, com.google.android.material.R.attr.colorSurface, 0xFFFFFFFF.toInt()
            )
            AgendaItemStyle.Fill.SOLID -> event.color
        }
        holder.card.setCardBackgroundColor(fill)
        holder.card.strokeWidth = if (style.fill == AgendaItemStyle.Fill.OUTLINED) {
            context.resources.getDimensionPixelSize(R.dimen.agenda_card_outline_width)
        } else {
            0
        }
        holder.card.setStrokeColor(event.color)

        val cardPadding = context.resources.getDimensionPixelSize(
            if (style.compact) R.dimen.agenda_card_padding_all_day else R.dimen.agenda_card_padding
        )
        holder.content.setPadding(cardPadding, cardPadding, cardPadding, cardPadding)
        holder.content.minimumHeight = context.resources.getDimensionPixelSize(
            if (style.compact) R.dimen.agenda_card_min_height_all_day else R.dimen.agenda_card_min_height
        )

        val onSurface = MaterialColors.getColor(
            context, com.google.android.material.R.attr.colorOnSurface, "MonthAgendaAdapter"
        )
        val onPrimary = MaterialColors.getColor(
            context, com.google.android.material.R.attr.colorOnPrimary, "MonthAgendaAdapter"
        )
        val textColor = if (ColorUtils.calculateContrast(onSurface, fill) >=
            ColorUtils.calculateContrast(onPrimary, fill)
        ) onSurface else onPrimary
        holder.title.setTextColor(textColor)
        holder.time.setTextColor(textColor)
        holder.location.setTextColor(textColor)
        holder.title.paintFlags = if (style.strikeThrough) {
            holder.title.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        } else {
            holder.title.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        }
        holder.itemView.setOnClickListener { onEventClick(event) }
    }

    override fun getItemCount(): Int = items.size

    companion object {
        private const val TYPE_EVENT = 0
        private const val TYPE_CARD = 1
    }
}
