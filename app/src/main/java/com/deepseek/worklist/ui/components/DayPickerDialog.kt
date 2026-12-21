package com.deepseek.worklist.ui.components

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private const val MILLIS_PER_DAY = 86_400_000L

/**
 * Material 3 日期选择器。
 *
 * DatePicker 只认 UTC 毫秒，而我们要的是"日历上的那一天"，
 * 所以两个方向都用 UTC 换算，避免 +08:00 时区把日期算差一天。
 *
 * [lastSelectable] 之后的日子选不了：这个清单记的是"开始时的那一天"，
 * 还没发生的事没得记，也让月份永远翻不到未来。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayPickerDialog(
    initial: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
    lastSelectable: LocalDate = LocalDate.now(),
) {
    val maxMillis = remember(lastSelectable) { lastSelectable.toEpochDay() * MILLIS_PER_DAY }
    val selectable = remember(maxMillis, lastSelectable) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= maxMillis

            override fun isSelectableYear(year: Int): Boolean = year <= lastSelectable.year
        }
    }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.toEpochDay() * MILLIS_PER_DAY,
        selectableDates = selectable,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        onConfirm(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    } else {
                        onDismiss()
                    }
                },
            ) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    ) {
        DatePicker(state = state)
    }
}
