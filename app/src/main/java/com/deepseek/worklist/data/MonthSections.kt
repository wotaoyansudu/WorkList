package com.deepseek.worklist.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * 某一天下面挂着的任务。
 *
 * 注意：日期在这里是「这条活的开始日期」，不是截止日期。
 * 所以没有任何"逾期"概念，也不会把没做完的活搬到今天。
 */
data class DayGroup(val day: LocalDate, val tasks: List<Task>)

/**
 * 一个月要做的事：
 * - [backlog] 一个月之前还没做完的活（跨月带过来，免得忘了）
 * - [days] 这个月里有任务的日期，只含有任务的日期，空日期不出现
 * - [hiddenDoneCount] 被"隐藏已完成"收起来的条数，用来在列表底部说明一句，
 *   免得列表看着空空如也、以为活丢了
 */
data class MonthSections(
    val month: YearMonth,
    val backlog: List<Task>,
    val days: List<DayGroup>,
    val hiddenDoneCount: Int = 0,
) {
    val isEmpty: Boolean get() = backlog.isEmpty() && days.isEmpty()
}

private val MONTH_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("M月d日")

/** 任务记录的日期。 */
fun Task.day(): LocalDate = LocalDate.ofEpochDay(dayEpoch)

/**
 * 把全量任务切成「某个月」要显示的样子。
 *
 * @param keepInBacklog 刚在本页勾掉的任务 id —— 勾完立刻消失会让人怀疑是不是点错了，
 *   所以只要还停留在这个月，就把它留在上面并划掉；离开或重进这个月后自然不再出现。
 * @param hideDone 收起来已完成的活。跨月分组本来就只放未完成的，不受这个开关影响。
 */
fun buildMonthSections(
    tasks: List<Task>,
    month: YearMonth,
    keepInBacklog: Set<Long> = emptySet(),
    hideDone: Boolean = false,
): MonthSections {
    val monthStart = month.atDay(1)

    val backlog = tasks
        .filter { it.day() < monthStart && (!it.done || it.id in keepInBacklog) }
        .sortedWith(compareBy({ it.dayEpoch }, { it.sortIndex }, { it.createdAt }))

    val inMonth = tasks.filter { YearMonth.from(it.day()) == month }
    val visible = if (hideDone) inMonth.filter { !it.done } else inMonth

    val days = visible
        .groupBy { it.day() }
        .toSortedMap()
        .map { (day, list) ->
            DayGroup(
                day = day,
                tasks = list.sortedWith(compareBy({ it.sortIndex }, { it.createdAt }, { it.id })),
            )
        }

    return MonthSections(
        month = month,
        backlog = backlog,
        days = days,
        hiddenDoneCount = inMonth.count { it.done }.takeIf { hideDone } ?: 0,
    )
}

/**
 * 页面里到底该有哪几个月份。
 *
 * - 只保留**真的有任务**的月份：一个空月份不显示，滑过去也不会有那么一页；
 * - 本月永远在列表里——那是唯一能新增任务的月份，空着也得能进去写；
 * - 本月之后的月份一律不出现，所以往后滑到头就是本月，滑不进未来。
 */
fun visibleMonths(tasks: List<Task>, today: LocalDate): List<YearMonth> {
    val current = YearMonth.from(today)
    val months = tasks
        .map { YearMonth.from(it.day()) }
        .filter { it <= current }
        .toSortedSet()
    months.add(current)
    return months.toList()
}

/**
 * 想让页面停在 [want] 这个月，但它已经没有任务、被剔除掉了的话，退到不晚于它的最近一个月。
 * （往过去退，是因为人删掉某月最后一条活时，视线通常还在那附近。）
 */
fun nearestVisibleMonth(months: List<YearMonth>, want: YearMonth): YearMonth =
    months.filter { it <= want }.lastOrNull() ?: months.first()

fun monthTitle(month: YearMonth): String = "${month.year}年${month.monthValue}月"

fun monthDay(day: LocalDate): String = day.format(MONTH_DAY)

fun weekdayCn(day: LocalDate): String = when (day.dayOfWeek) {
    DayOfWeek.MONDAY -> "周一"
    DayOfWeek.TUESDAY -> "周二"
    DayOfWeek.WEDNESDAY -> "周三"
    DayOfWeek.THURSDAY -> "周四"
    DayOfWeek.FRIDAY -> "周五"
    DayOfWeek.SATURDAY -> "周六"
    DayOfWeek.SUNDAY -> "周日"
}

/** 日期分组头：`10月20日 · 周二` */
fun dayLabel(day: LocalDate): String = "${monthDay(day)} · ${weekdayCn(day)}"

/** 跨月带过来的任务要自带日期，否则不知道是哪天的活：`10月2日 周五` */
fun shortDayLabel(day: LocalDate): String = "${monthDay(day)} ${weekdayCn(day)}"
