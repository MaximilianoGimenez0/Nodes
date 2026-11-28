package com.maxigimenez.nodes.core.common

import android.content.Context
import android.text.format.DateFormat
import com.maxigimenez.nodes.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateFormatters {
    fun formatTime(date: Date?, pattern: String, placeholder: String): String {
        if (date == null) return placeholder
        return runCatching {
            SimpleDateFormat(pattern, Locale.getDefault()).format(date)
        }.getOrDefault(placeholder)
    }

    fun formatLongDate(date: Date?, context: Context): String {
        if (date == null) return context.getString(R.string.common_date_not_available)
        val pattern = context.getString(R.string.common_date_format_long)
        val formatted = SimpleDateFormat(pattern, Locale.getDefault()).format(date)
        return context.getString(R.string.common_created_on, formatted)
    }

    fun formatAlarmDateTime(timestamp: Long, context: Context, invalidLabel: String): String {
        if (timestamp == 0L) return invalidLabel
        val date = Date(timestamp)
        val dateStr = DateFormat.getMediumDateFormat(context).format(date)
        val timeStr = DateFormat.getTimeFormat(context).format(date)
        return "$dateStr, $timeStr"
    }
}
