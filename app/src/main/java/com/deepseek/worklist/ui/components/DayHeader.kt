package com.deepseek.worklist.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deepseek.worklist.data.dayLabel
import java.time.LocalDate

/**
 * 吸顶的日期分组头：`10月20日 · 周二` + 一条细分隔线。
 *
 * 日期是这条活"开始记录的时间"，不是截止日，所以这里不写"逾期"，也不把今天的日期
 * 说成"今天/昨天"——只把今天的日期染成主色，作为唯一的时间参照。
 */
@Composable
fun DayHeader(
    day: LocalDate,
    today: LocalDate,
    modifier: Modifier = Modifier,
) {
    val isToday = day == today
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
    ) {
        Text(
            text = dayLabel(day),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (isToday) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onBackground
            },
        )
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
