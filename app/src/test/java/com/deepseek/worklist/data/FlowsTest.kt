package com.deepseek.worklist.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FlowsTest {

    private fun task(
        id: Long,
        title: String = "t" + id,
        space: Int = Settings.SPACE_WORK,
        flowId: Long = id,
        prevId: Long? = null,
        stage: Int = 1,
        active: Boolean = true,
        done: Boolean = false,
        dayEpoch: Long = 0L,
    ) = Task(
        id = id,
        title = title,
        dayEpoch = dayEpoch,
        done = done,
        sortIndex = 0,
        space = space,
        flowId = flowId,
        prevId = prevId,
        stage = stage,
        active = active,
    )

    @Test
    fun `被下一步取代的阶段不出现在列表里`() {
        val root = task(id = 1, active = false)
        val next = task(id = 2, flowId = 1, prevId = 1, stage = 2)
        val all = listOf(root, next)

        assertEquals(listOf(2L), all.visibleInSpace(Settings.SPACE_WORK).map { it.id })
        // 但它在"全流程"里还在：不是被删了，只是退到幕后。
        assertEquals(listOf(1L, 2L), all.stagesOf(1L).map { it.id })
    }

    @Test
    fun `工作和生活两条线互不可见`() {
        val work = task(id = 1, space = Settings.SPACE_WORK)
        val life = task(id = 2, space = Settings.SPACE_LIFE)
        val all = listOf(work, life)

        assertEquals(listOf(1L), all.visibleInSpace(Settings.SPACE_WORK).map { it.id })
        assertEquals(listOf(2L), all.visibleInSpace(Settings.SPACE_LIFE).map { it.id })
        assertEquals(listOf(2L), all.inSpace(Settings.SPACE_LIFE).map { it.id })
    }

    @Test
    fun `阶段按步号排序而不是按插入顺序`() {
        val third = task(id = 3, flowId = 1, stage = 3, active = true)
        val first = task(id = 1, flowId = 1, stage = 1, active = false)
        val second = task(id = 2, flowId = 1, stage = 2, active = false)

        val stages = listOf(third, first, second).stagesOf(1L)
        assertEquals(listOf(1L, 2L, 3L), stages.map { it.id })
    }

    @Test
    fun `当前阶段就是 active 的那一条`() {
        val a = task(id = 1, flowId = 1, stage = 1, active = false)
        val b = task(id = 2, flowId = 1, prevId = 1, stage = 2, active = true)
        assertEquals(2L, listOf(a, b).currentStageOf(1L)?.id)
    }

    @Test
    fun `下一步的步号取整条流程的最大值加一`() {
        val a = task(id = 1, flowId = 1, stage = 1, active = false)
        val c = task(id = 3, flowId = 1, prevId = 1, stage = 3, active = true)
        // 中间第 2 步被删掉了，最大步号仍是 3，下一步不会是 4 之前的号。
        assertEquals(4, listOf(a, c).nextStageNo(1L, fallback = 3))
        // 一条新流程（只有自己）时回退到 fallback + 1。
        assertEquals(2, emptyList<Task>().nextStageNo(99L, fallback = 1))
    }

    @Test
    fun `只有多步流程才标第几步`() {
        val single = task(id = 1)
        val a = task(id = 2, flowId = 2, stage = 1, active = false)
        val b = task(id = 3, flowId = 2, prevId = 2, stage = 2)
        val all = listOf(single, a, b)

        val multi = all.multiStageFlowIds()
        assertEquals(setOf(2L), multi)
        assertNull(stageLabel(single, multi))
        assertEquals("第 2 步", stageLabel(b, multi))
    }

    @Test
    fun `界面名与输入框占位文案跟着界面走`() {
        assertEquals("工作", spaceName(Settings.SPACE_WORK))
        assertEquals("生活", spaceName(Settings.SPACE_LIFE))
        assertEquals("添加一条工作…", spacePlaceholder(Settings.SPACE_WORK))
        assertEquals("添加一条生活…", spacePlaceholder(Settings.SPACE_LIFE))
        // 脏数据当作工作，不要因为一个越界数字就崩掉。
        assertEquals("工作", spaceName(7))
    }

    @Test
    fun `流程号缺失时回退成自己`() {
        // 刚 insert、还没回填 flowId 的任务：它就是自己那条流程的起点。
        assertEquals(7L, task(id = 7, flowId = 0L).flowRootId())
        assertEquals(3L, task(id = 7, flowId = 3L).flowRootId())
    }

    @Test
    fun `独立任务自己是流程的起点也是当前阶段`() {
        val solo = task(id = 5)
        assertNull(solo.prevId) // 不是任何阶段的下一步，所以是流程起点
        assertEquals(5L, solo.flowId)
        assertEquals(5L, listOf(solo).currentStageOf(5L)?.id)
    }
}
