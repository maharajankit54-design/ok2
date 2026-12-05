package com.vedicpanchang.feature.home

import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeFormatters {
    private val time12 = DateTimeFormatter.ofPattern("hh:mm a", Locale("hi", "IN"))
    private val dateHi = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale("hi", "IN"))

    fun formatTime(zdt: ZonedDateTime): String = zdt.format(time12)
    fun formatRange(s: ZonedDateTime, e: ZonedDateTime): String = "${formatTime(s)} – ${formatTime(e)}"
    fun formatDate(date: LocalDate): String = date.format(dateHi)
}
