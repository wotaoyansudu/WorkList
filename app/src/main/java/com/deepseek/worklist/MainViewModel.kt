package com.deepseek.worklist

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.deepseek.worklist.data.AppDatabase
import com.deepseek.worklist.data.Settings
import com.deepseek.worklist.data.Task
import com.deepseek.worklist.data.TaskDao
import com.deepseek.worklist.data.flowRootId
import com.deepseek.worklist.data.inSpace
import com.deepseek.worklist.data.multiStageFlowIds
import com.deepseek.worklist.data.nearestVisibleMonth
import com.deepseek.worklist.data.nextStageNo
import com.deepseek.worklist.data.stagesOf
import com.deepseek.worklist.data.visibleInSpace
import com.deepseek.worklist.data.visibleMonths
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/**
 * 界面需要的东西：今天、底部输入条指向哪一天、现在停在哪个月、有哪几个月可翻、
 * 当前是「工作」还是「生活」、这个界面该显示哪些任务、哪些流程已经有多步。
 *
 * 按月怎么切、哪些日期该出现，交给 [com.deepseek.worklist.data.buildMonthSections] 算；
 * 谁可见、第几步，交给 [com.deepseek.worklist.data.Flows] 里那批纯函数算。
 * 它们都能单独做单元测试，这也是这边只做拼装的原因。
 */
data class UiState(
    val today: LocalDate = LocalDate.now(),
    val selectedDay: LocalDate = LocalDate.now(),
    val visibleMonth: YearMonth = YearMonth.now(),
    val months: List<YearMonth> = listOf(YearMonth.now()),
    val space: Int = Settings.SPACE_WORK,
    val defaultSpace: Int = Settings.NO_DEFAULT,
    /** 列表要显示的任务：当前界面 + 当前阶段。 */
    val tasks: List<Task> = emptyList(),
    /** 当前界面的全部任务，含被「下一步」取代、退到幕后的旧阶段，供「全流程」用。 */
    val flowTasks: List<Task> = emptyList(),
    val multiStageFlows: Set<Long> = emptySet(),
    val hideDone: Boolean = false,
) {
    fun stagesOf(flowId: Long): List<Task> = flowTasks.stagesOf(flowId)

    /** 当前界面是不是被设成了默认界面（决定右上那枚小圆点是实心还是空心）。 */
    val isDefaultSpace: Boolean get() = defaultSpace == space
}

/** 删除阶段时的快照：记录被顺带重新激活的旧阶段 id，撤销时可原样退回幕后。 */
data class DeletedStage(
    val task: Task,
    val reactivatedId: Long?,
)

class MainViewModel(
    private val dao: TaskDao,
    private val settings: Settings,
) : ViewModel() {

    /** 界面选择与"默认界面"设置放在同一个流里，省一次 combine。 */
    private data class SpaceSelection(val space: Int, val default: Int)

    /** 日期相关状态：今天（跨午夜刷新）与底部输入条选中的日期。 */
    private data class DayState(val today: LocalDate, val selected: LocalDate)

    private val dayState = MutableStateFlow(
        LocalDate.now().let { DayState(today = it, selected = it) },
    )
    private val hideDone = MutableStateFlow(settings.hideDone)

    /** 用户想看哪个月；null 表示"跟着本月走"（第一次打开就是这样）。 */
    private val requestedMonth = MutableStateFlow<YearMonth?>(null)

    private val spaceSelection = MutableStateFlow(
        SpaceSelection(space = settings.startSpace, default = settings.defaultSpace),
    )

    val state: StateFlow<UiState> = combine(
        dao.observeAll(),
        dayState,
        hideDone,
        requestedMonth,
        spaceSelection,
    ) { all, days, hidden, requested, sel ->
        val today = days.today
        val shown = all.visibleInSpace(sel.space)
        val months = visibleMonths(shown, today)
        val month = requested?.let { nearestVisibleMonth(months, it) } ?: months.last()
        val flowTasks = all.inSpace(sel.space)
        UiState(
            today = today,
            selectedDay = days.selected,
            visibleMonth = month,
            months = months,
            space = sel.space,
            defaultSpace = sel.default,
            tasks = shown,
            flowTasks = flowTasks,
            multiStageFlows = flowTasks.multiStageFlowIds(),
            hideDone = hidden,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState(
            space = settings.startSpace,
            defaultSpace = settings.defaultSpace,
            hideDone = settings.hideDone,
        ),
    )

    /** 回到前台时检查是否已跨午夜/跨月；若原本停在旧"今天"，一并推进到新今天。 */
    fun refreshToday(now: LocalDate = LocalDate.now()) {
        val current = dayState.value
        if (current.today == now) return
        val nextSelected = if (current.selected == current.today) now else current.selected
        dayState.value = DayState(today = now, selected = nextSelected)
    }

    /** 收起 / 展开已完成的活，开关记在本机，下次打开还是上次的样子。 */
    fun toggleHideDone() {
        val next = !hideDone.value
        hideDone.value = next
        settings.hideDone = next
    }

    /** 切到工作 / 生活。两个界面的数据互不可见，所以顺便回到本月，免得停在对方没有的月份。 */
    fun setSpace(space: Int) {
        if (space == spaceSelection.value.space) return
        spaceSelection.value = spaceSelection.value.copy(space = space)
        requestedMonth.value = null
    }

    /**
     * 把当前界面设成（或取消）默认界面。
     *
     * 再点一次就取消：取消后下次启动回到工作界面，
     * 所以圆点的实心只表示"当前界面正是默认界面"，不表示"已经设过默认"。
     */
    fun toggleDefaultSpace() {
        val sel = spaceSelection.value
        val next = if (sel.default == sel.space) Settings.NO_DEFAULT else sel.space
        settings.defaultSpace = next
        spaceSelection.value = sel.copy(default = next)
    }

    fun selectDay(day: LocalDate) {
        dayState.value = dayState.value.copy(selected = day)
    }

    /** 翻到某个月。不存在（比如已经没有任何任务）的月份请求会被退到最近的一个月。 */
    fun selectMonth(month: YearMonth) {
        requestedMonth.value = month
    }

    suspend fun addTask(title: String, day: LocalDate) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        dao.addTaskAtomic(
            title = clean,
            dayEpoch = day.toEpochDay(),
            space = spaceSelection.value.space,
        )
    }

    /** 点击「完成」：只切换这一阶段的完成态，不牵动流程的其它阶段。 */
    fun toggle(task: Task) {
        viewModelScope.launch { dao.setDone(task.id, !task.done) }
    }

    /** 改标题。标题不能被清空，空标题直接当没改。 */
    fun saveTitle(task: Task, title: String) {
        val clean = title.trim()
        if (clean.isEmpty() || clean == task.title) return
        viewModelScope.launch { dao.setTitle(task.id, clean) }
    }

    /**
     * 「下一步」：在这条后面接一个新阶段，并把当前这条退到幕后。
     *
     * 新阶段记在今天，所以它一定出现在列表里；旧阶段 `active = false`，
     * 列表不再显示，但「全流程」照旧查得到——旧阶段不是被删掉，只是不当家了。
     * 步号取整条流程的最大值 +1，删过中间阶段也不会撞号。
     */
    suspend fun nextStep(task: Task, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val day = LocalDate.now()
        refreshToday(day)
        dao.nextStepAtomic(task = task, title = clean, dayEpoch = day.toEpochDay())
    }

    /**
     * 删掉一个阶段。
     *
     * 如果删的是流程里仅剩的当前阶段，把上一阶段重新推到台前——
     * 否则这条流程会在列表里彻底消失，看着像整条活没了。
     */
    suspend fun delete(task: Task): DeletedStage {
        val reactivatedId = dao.deleteStageAtomic(task)
        return DeletedStage(task = task, reactivatedId = reactivatedId)
    }

    /** 删除后 Snackbar 撤销：按原 id 写回，并将被顺带激活的旧阶段退回幕后。 */
    fun restore(deleted: DeletedStage) {
        viewModelScope.launch {
            dao.restoreStageAtomic(deleted.task, deleted.reactivatedId)
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val db = AppDatabase.get(context)
                return MainViewModel(
                    dao = db.taskDao(),
                    settings = Settings(context),
                ) as T
            }
        }
    }
}
