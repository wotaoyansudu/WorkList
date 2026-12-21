package com.deepseek.worklist.data

import com.deepseek.worklist.data.Settings.Companion.SPACE_LIFE
import com.deepseek.worklist.data.Settings.Companion.SPACE_WORK

/**
 * 流程（阶段链）相关的纯逻辑。
 *
 * 一条流程 = 一组 Task，共享同一个 [Task.flowId]，按 [Task.stage] 排先后。
 * 同一时刻只有一个阶段是 [Task.active]，其余的都退到幕后：
 * 列表里看不到，但「全流程」里看得见。
 *
 * 写成无副作用的小函数而不是塞进 ViewModel，是因为这些规则（谁可见、第几步、
 * 下一个阶段号）全都是可以单测的纯函数，而 ViewModel 里的 StateFlow 不好测。
 */

/** 界面名。0 是工作，1 是生活，其它值当工作处理（防脏数据）。 */
fun spaceName(space: Int): String = if (space == SPACE_LIFE) "生活" else "工作"

/** 底部输入框的占位文案，跟着界面走。 */
fun spacePlaceholder(space: Int): String = if (space == SPACE_LIFE) "添加一条生活…" else "添加一条工作…"

/** 某个界面的全部任务（含已退到幕后的阶段），按日期与天内顺序排好。 */
fun List<Task>.inSpace(space: Int): List<Task> =
    filter { it.space == space }
        .sortedWith(compareBy({ it.dayEpoch }, { it.sortIndex }, { it.createdAt }, { it.id }))

/** 某个界面该显示在列表里的任务：只留当前阶段。 */
fun List<Task>.visibleInSpace(space: Int): List<Task> =
    filter { it.space == space && it.active }
        .sortedWith(compareBy({ it.dayEpoch }, { it.sortIndex }, { it.createdAt }, { it.id }))

/**
 * 这条任务属于哪条流程。
 *
 * 正常情况下 `flowId` 就是根任务的 id；只在刚 insert、还没回填的新任务上是 0，
 * 这时它自己就是一条流程的起点。
 */
fun Task.flowRootId(): Long = if (flowId != 0L) flowId else id

/** 一条流程的所有阶段，按步号排。被取代的旧阶段也在里面。 */
fun List<Task>.stagesOf(flowId: Long): List<Task> =
    filter { it.flowId == flowId }
        .sortedWith(compareBy({ it.stage }, { it.createdAt }, { it.id }))

/** 一条流程的当前阶段；理论上只有一条，脏数据时取最后一个。 */
fun List<Task>.currentStageOf(flowId: Long): Task? = stagesOf(flowId).lastOrNull { it.active }

/** 「下一步」该用的步号：整条流程里最大步号 + 1（不能用当前阶段 +1，否则回退过就会撞号）。 */
fun List<Task>.nextStageNo(flowId: Long, fallback: Int): Int =
    (stagesOf(flowId).maxOfOrNull { it.stage } ?: fallback) + 1

/** 阶段数大于 1 的流程。只有这些流程才值得在行上标"第 N 步"。 */
fun List<Task>.multiStageFlowIds(): Set<Long> =
    groupBy { it.flowId }.filterValues { it.size > 1 }.keys

/**
 * 行上那个"第 N 步"标签。
 *
 * 单条独立的任务不显示 —— 一条一次就干完的活写成"第 1 步"只会让人以为还有下一步。
 */
fun stageLabel(task: Task, multiStageFlowIds: Set<Long>): String? =
    if (task.flowId in multiStageFlowIds) "第 " + task.stage + " 步" else null
