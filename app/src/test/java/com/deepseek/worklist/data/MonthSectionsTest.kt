package com.deepseek.worklist.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * 按月切片的纯逻辑测试。
 *
 * 这里锁住四条规矩：
 * 1. 只有真的有任务的日期才出现（空日期不占一行）
 * 2. 更早月份没做完的活会带到当前月（做完的不带）
 * 3. 当月任务按日期升序、同日按 sortIndex 排
 * 4. 日期只是记录时间，没有任何"逾期"判断
 */
class MonthSectionsTest {

    private val october = YearMonth.of(2026, 10)

    private fun task(id: Long, day: LocalDate, done: Boolean = false, sort: Int = 0): Task =
        Task(id = id, title = "task-$id", dayEpoch = day.toEpochDay(), done = done, sortIndex = sort)

    @Test
    fun `只有有任务的日期才成组`() {
        val tasks = listOf(
            task(1, LocalDate.of(2026, 10, 3)),
            task(2, LocalDate.of(2026, 10, 20)),
        )

        val sections = buildMonthSections(tasks, october)

        assertEquals(listOf(LocalDate.of(2026, 10, 3), LocalDate.of(2026, 10, 20)), sections.days.map { it.day })
    }

    @Test
    fun `当天没有任务时不会凭空多出一个今天`() {
        val sections = buildMonthSections(emptyList(), october)

        assertTrue(sections.days.isEmpty())
        assertTrue(sections.backlog.isEmpty())
        assertTrue(sections.isEmpty)
    }

    @Test
    fun `更早月份没做完的任务会带过来`() {
        val tasks = listOf(
            task(1, LocalDate.of(2026, 9, 28)),
            task(2, LocalDate.of(2026, 10, 2)),
        )

        val sections = buildMonthSections(tasks, october)

        assertEquals(listOf(1L), sections.backlog.map { it.id })
        assertEquals(listOf(LocalDate.of(2026, 10, 2)), sections.days.map { it.day })
    }

    @Test
    fun `更早月份已做完的任务不带过来`() {
        val tasks = listOf(
            task(1, LocalDate.of(2026, 9, 28), done = true),
            task(2, LocalDate.of(2026, 9, 29)),
        )

        val sections = buildMonthSections(tasks, october)

        assertEquals(listOf(2L), sections.backlog.map { it.id })
    }

    @Test
    fun `跨月任务按日期先后排`() {
        val tasks = listOf(
            task(1, LocalDate.of(2026, 8, 30)),
            task(2, LocalDate.of(2026, 9, 15)),
            task(3, LocalDate.of(2026, 9, 15), sort = 1),
        )

        val sections = buildMonthSections(tasks, october)

        assertEquals(listOf(1L, 2L, 3L), sections.backlog.map { it.id })
    }

    @Test
    fun `当月任务先按日期再按录入顺序`() {
        val day = LocalDate.of(2026, 10, 8)
        val tasks = listOf(
            task(3, day, sort = 2),
            task(1, day, sort = 0),
            task(2, day, sort = 1),
            task(4, LocalDate.of(2026, 10, 5), sort = 5),
        )

        val sections = buildMonthSections(tasks, october)

        assertEquals(listOf(LocalDate.of(2026, 10, 5), day), sections.days.map { it.day })
        assertEquals(listOf(1L, 2L, 3L), sections.days.last().tasks.map { it.id })
        assertEquals(listOf(4L), sections.days.first().tasks.map { it.id })
    }

    @Test
    fun `其他月份的任务不会串到本月`() {
        val tasks = listOf(
            task(1, LocalDate.of(2026, 11, 1)),
            task(2, LocalDate.of(2026, 10, 31)),
        )

        val sections = buildMonthSections(tasks, october)

        assertEquals(listOf(LocalDate.of(2026, 10, 31)), sections.days.map { it.day })
        assertTrue(sections.backlog.isEmpty())
    }

    @Test
    fun `刚在本月勾掉的跨月任务暂时留在带过来的分组里`() {
        val old = task(1, LocalDate.of(2026, 9, 10), done = true)

        val without = buildMonthSections(listOf(old), october)
        val kept = buildMonthSections(listOf(old), october, keepInBacklog = setOf(1L))

        assertTrue(without.backlog.isEmpty())
        assertEquals(listOf(1L), kept.backlog.map { it.id })
    }

    @Test
    fun `日期与月份的显示文案`() {
        assertEquals("2026年10月", monthTitle(october))
        assertEquals("10月20日", monthDay(LocalDate.of(2026, 10, 20)))
        assertEquals("周二", weekdayCn(LocalDate.of(2026, 10, 20)))
        assertEquals("10月20日 · 周二", dayLabel(LocalDate.of(2026, 10, 20)))
        assertEquals("9月2日 周三", shortDayLabel(LocalDate.of(2026, 9, 2)))
    }

    @Test
    fun `收起已完成时只留下没做完的`() {
        val day = LocalDate.of(2026, 10, 9)
        val tasks = listOf(
            task(1, day, done = true),
            task(2, day),
            task(3, LocalDate.of(2026, 10, 12), done = true),
        )

        val shownAll = buildMonthSections(tasks, october)
        val shownTodo = buildMonthSections(tasks, october, hideDone = true)

        assertEquals(2, shownAll.days.size)
        assertEquals(0, shownAll.hiddenDoneCount)

        assertEquals(listOf(day), shownTodo.days.map { it.day })
        assertEquals(listOf(2L), shownTodo.days.single().tasks.map { it.id })
        // 12 号那条唯一的任务被收起后，这一天整个不出现，只靠这个数字说明"还有 2 条被折起来了"
        assertEquals(2, shownTodo.hiddenDoneCount)
    }

    @Test
    fun `收起已完成不会影响跨月未完成分组`() {
        val tasks = listOf(
            task(1, LocalDate.of(2026, 9, 28)),
            task(2, LocalDate.of(2026, 10, 2), done = true),
        )

        val sections = buildMonthSections(tasks, october, hideDone = true)

        assertEquals(listOf(1L), sections.backlog.map { it.id })
        assertTrue(sections.days.isEmpty())
        assertEquals(1, sections.hiddenDoneCount)
    }

    @Test
    fun `日期只在记录时决定，不参与任何逾期判断`() {
        val long = LocalDate.of(2025, 3, 4)
        val sections = buildMonthSections(listOf(task(1, long)), october)

        // 一年半以前没做完的活，照样只是"更早还没做完"里的一条，没有任何额外状态。
        assertEquals(listOf(1L), sections.backlog.map { it.id })
        assertEquals(long, sections.backlog.single().day())
    }

    // ---- 哪些月份该出现 ----

    @Test
    fun `没有任务的月份不出现`() {
        val today = LocalDate.of(2026, 10, 24)
        val tasks = listOf(
            task(1, LocalDate.of(2026, 8, 3)),
            task(2, LocalDate.of(2026, 10, 24)),
        )

        // 9 月没有任何任务，于是它连一页都不占。
        assertEquals(
            listOf(YearMonth.of(2026, 8), YearMonth.of(2026, 10)),
            visibleMonths(tasks, today),
        )
    }

    @Test
    fun `本月永远在列表里，哪怕一条活都没有`() {
        val today = LocalDate.of(2026, 10, 24)

        assertEquals(listOf(october), visibleMonths(emptyList(), today))
    }

    @Test
    fun `本月之后的月份不出现`() {
        val today = LocalDate.of(2026, 10, 24)
        val tasks = listOf(
            task(1, LocalDate.of(2026, 10, 20)),
            task(2, LocalDate.of(2026, 11, 2)),
            task(3, LocalDate.of(2027, 1, 9)),
        )

        // 未来的活不进列表，所以往后滑到头就是本月。
        assertEquals(listOf(october), visibleMonths(tasks, today))
    }

    @Test
    fun `当前月份停在删光任务的那个月时，退到不晚于它的最近一个月`() {
        val months = listOf(YearMonth.of(2026, 6), YearMonth.of(2026, 8), october)

        assertEquals(YearMonth.of(2026, 8), nearestVisibleMonth(months, YearMonth.of(2026, 9)))
        assertEquals(october, nearestVisibleMonth(months, YearMonth.of(2026, 12)))
        assertEquals(YearMonth.of(2026, 6), nearestVisibleMonth(months, YearMonth.of(2026, 1)))
    }
}
