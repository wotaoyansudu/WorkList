package com.deepseek.worklist.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deepseek.worklist.MainViewModel
import com.deepseek.worklist.data.Task
import com.deepseek.worklist.data.buildMonthSections
import com.deepseek.worklist.data.currentStageOf
import com.deepseek.worklist.data.dayLabel
import com.deepseek.worklist.data.flowRootId
import com.deepseek.worklist.data.monthDay
import com.deepseek.worklist.data.monthTitle
import com.deepseek.worklist.data.spaceName
import com.deepseek.worklist.data.spacePlaceholder
import com.deepseek.worklist.data.stageLabel
import com.deepseek.worklist.data.weekdayCn
import com.deepseek.worklist.ui.components.AddTaskBar
import com.deepseek.worklist.ui.components.DayPickerDialog
import com.deepseek.worklist.ui.components.FlowDialog
import com.deepseek.worklist.ui.components.MonthBar
import com.deepseek.worklist.ui.components.NextStepDialog
import com.deepseek.worklist.ui.components.SpaceSwitcher
import com.deepseek.worklist.ui.components.TaskEditDialog
import com.deepseek.worklist.ui.components.TaskRow
import com.deepseek.worklist.ui.theme.AuroraGlowBackdrop
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var draft by rememberSaveable { mutableStateOf("") }
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var editingTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    var nextStepForId by rememberSaveable { mutableStateOf<Long?>(null) }
    var flowOf by rememberSaveable { mutableStateOf<Long?>(null) }

    // 同一时刻只展开一条：展开区有三行动作，同时铺开会让列表变得像菜单。
    var expandedId by rememberSaveable { mutableStateOf<Long?>(null) }

    val today = state.today
    // 页面数量是动态的：没有任务的月份根本不存在，本月之后再无月份。
    val months = state.months
    val monthsRef = rememberUpdatedState(months)
    val todayRef = rememberUpdatedState(today)
    val visibleMonth = state.visibleMonth
    val pager = rememberPagerState(
        initialPage = months.indexOf(visibleMonth).coerceAtLeast(0),
        pageCount = { monthsRef.value.size },
    )

    // 月列表中途变了（删掉某月最后一条活、或往更早的月份加了一条）：把页面挪回该停的地方。
    LaunchedEffect(months, visibleMonth) {
        val target = months.indexOf(visibleMonth)
        if (target >= 0 && target != pager.currentPage) pager.scrollToPage(target)
    }

    // 翻到哪个月，就把"当前月份"和底部输入条的目标日期都挪过去（本月则落在今天）。
    // 用 settledPage 而不是 currentPage：手指划到一半松手又回弹时不该改日期。
    // 不把 months 放入 key，避免切空间或选空历史月份时重放 settledPage 误覆盖 selectedDay。
    val selectedDay = rememberUpdatedState(state.selectedDay)
    LaunchedEffect(pager) {
        var lastSettledMonth: YearMonth? = monthsRef.value.getOrNull(pager.settledPage)
        snapshotFlow { pager.settledPage }.collect { page ->
            val month = monthsRef.value.getOrNull(page) ?: return@collect
            if (month == lastSettledMonth) return@collect
            lastSettledMonth = month
            viewModel.selectMonth(month)
            if (YearMonth.from(selectedDay.value) != month) {
                val now = todayRef.value
                viewModel.selectDay(if (month == YearMonth.from(now)) now else month.atDay(1))
            }
        }
    }

    // 换界面（工作 ⇄ 生活）时把展开状态收起来：那条活已经不在这个界面了。
    LaunchedEffect(state.space) { expandedId = null }

    fun goToAdjacentMonth(delta: Int) {
        val idx = months.indexOf(visibleMonth)
        val target = months.getOrNull(idx + delta) ?: return
        viewModel.selectMonth(target)
        if (YearMonth.from(state.selectedDay) != target) {
            viewModel.selectDay(if (target == YearMonth.from(today)) today else target.atDay(1))
        }
    }

    fun submitDraft() {
        if (draft.isBlank()) return
        val text = draft
        val day = state.selectedDay
        draft = ""
        scope.launch {
            viewModel.addTask(text, day)
            // 等落库之后再请求这个月：否则那个月可能还没进列表，页面会被退回别处。
            viewModel.selectMonth(YearMonth.from(day))
        }
    }

    fun deleteTask(task: Task) {
        if (expandedId == task.id) expandedId = null
        scope.launch {
            val deleted = viewModel.delete(task)
            val result = snackbar.showSnackbar(
                message = "已删除「" + task.title + "」",
                actionLabel = "撤销",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.restore(deleted)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // 顶部柔和双色弥散氛围光晕（工作=鼠尾草青，生活=暖雾杏桃金）
        AuroraGlowBackdrop(
            space = state.space,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Header(
                title = spaceName(state.space) + "清单",
                today = today,
                space = state.space,
                isDefaultSpace = state.isDefaultSpace,
                hideDone = state.hideDone,
                monthTitle = monthTitle(visibleMonth),
                prevEnabled = months.indexOf(visibleMonth) > 0,
                nextEnabled = months.indexOf(visibleMonth) < months.lastIndex,
                onSelectSpace = { viewModel.setSpace(it) },
                onToggleDefaultSpace = { viewModel.toggleDefaultSpace() },
                onToggleHideDone = { viewModel.toggleHideDone() },
                onPrevMonth = { goToAdjacentMonth(-1) },
                onNextMonth = { goToAdjacentMonth(+1) },
            )

            HorizontalPager(
                state = pager,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                key = { index -> months.getOrNull(index) ?: index },
            ) { page ->
                val month = months.getOrNull(page) ?: return@HorizontalPager
                MonthPage(
                    month = month,
                    tasks = state.tasks,
                    multiStageFlows = state.multiStageFlows,
                    today = today,
                    hideDone = state.hideDone,
                    expandedId = expandedId,
                    onToggleExpand = { task ->
                        expandedId = if (expandedId == task.id) null else task.id
                    },
                    onComplete = { viewModel.toggle(it) },
                    onNext = { nextStepForId = it.id },
                    onFlow = { task -> flowOf = task.flowRootId() },
                    onEdit = { editingTaskId = it.id },
                    onDelete = { deleteTask(it) },
                )
            }
        }

        AddTaskBar(
            dayLabel = chipLabel(state.selectedDay, today),
            draft = draft,
            onDraftChange = { draft = it },
            onPickDay = { pickerOpen = true },
            onSubmit = { submitDraft() },
            placeholder = spacePlaceholder(state.space),
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 84.dp),
            snackbar = { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    actionColor = MaterialTheme.colorScheme.inversePrimary,
                )
            },
        )
    }

    if (pickerOpen) {
        DayPickerDialog(
            initial = state.selectedDay,
            lastSelectable = today,
            onDismiss = { pickerOpen = false },
            onConfirm = { day ->
                pickerOpen = false
                viewModel.selectDay(day)
                val targetMonth = YearMonth.from(day)
                if (targetMonth in months) {
                    viewModel.selectMonth(targetMonth)
                }
            },
        )
    }

    // 永远拿库里最新的那条去编辑：改了标题之后弹窗里的原标题不能又冒回来。
    val editing = editingTaskId?.let { id -> state.tasks.firstOrNull { it.id == id } }
    if (editing != null) {
        TaskEditDialog(
            task = editing,
            onSaveTitle = { title -> viewModel.saveTitle(editing, title) },
            onDeleteTask = { deleteTask(editing) },
            onDismiss = { editingTaskId = null },
        )
    }

    val nextStepCurrent = nextStepForId?.let { id -> state.tasks.firstOrNull { it.id == id } }
    if (nextStepCurrent != null) {
        NextStepDialog(
            current = nextStepCurrent,
            onCreate = { text ->
                val task = nextStepCurrent
                expandedId = null
                scope.launch {
                    viewModel.nextStep(task, text)
                    // 新阶段记在今天，翻到今天才看得见它。
                    val now = LocalDate.now()
                    viewModel.selectMonth(YearMonth.from(now))
                    viewModel.selectDay(now)
                }
            },
            onDismiss = { nextStepForId = null },
        )
    }

    flowOf?.let { flowId ->
        val stages = state.stagesOf(flowId)
        if (stages.isNotEmpty()) {
            FlowDialog(
                stages = stages,
                currentId = stages.currentStageOf(flowId)?.id,
                onDismiss = { flowOf = null },
            )
        } else {
            LaunchedEffect(flowId) { flowOf = null }
        }
    }
}

/**
 * 一个月的内容：每个日期独立大圆角浮层卡片；「更早还没做完」勾选完成后立即回到原月份。
 */
@Composable
private fun MonthPage(
    month: YearMonth,
    tasks: List<Task>,
    multiStageFlows: Set<Long>,
    today: LocalDate,
    hideDone: Boolean,
    expandedId: Long?,
    onToggleExpand: (Task) -> Unit,
    onComplete: (Task) -> Unit,
    onNext: (Task) -> Unit,
    onFlow: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
) {
    // 跨月「更早还没做完」只留未完成项：勾选完成后立即离开此处，回到原月份
    val sections = remember(tasks, month, hideDone) {
        buildMonthSections(tasks, month, emptySet(), hideDone)
    }

    LazyColumn(
        state = rememberLazyListState(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (sections.backlog.isNotEmpty()) {
            item(key = "backlog-card") {
                DayGroupCard(
                    title = "更早还没做完",
                    accentColor = MaterialTheme.colorScheme.secondary,
                    tasks = sections.backlog,
                    multiStageFlows = multiStageFlows,
                    showDate = true,
                    expandedId = expandedId,
                    onToggleExpand = onToggleExpand,
                    onComplete = onComplete,
                    onNext = onNext,
                    onFlow = onFlow,
                    onEdit = onEdit,
                    onDelete = onDelete,
                )
            }
        }

        if (sections.isEmpty) {
            item(key = "empty") { EmptyMonth(hiddenDone = sections.hiddenDoneCount) }
        }

        items(items = sections.days, key = { "day-" + it.day }) { group ->
            val isToday = group.day == today
            DayGroupCard(
                title = if (isToday) "今天 · " + dayLabel(group.day) else dayLabel(group.day),
                accentColor = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                tasks = group.tasks,
                multiStageFlows = multiStageFlows,
                showDate = false,
                expandedId = expandedId,
                onToggleExpand = onToggleExpand,
                onComplete = onComplete,
                onNext = onNext,
                onFlow = onFlow,
                onEdit = onEdit,
                onDelete = onDelete,
            )
        }

        if (sections.hiddenDoneCount > 0) {
            item(key = "hidden-done") { HiddenDoneHint(count = sections.hiddenDoneCount) }
        }
    }
}

@Composable
private fun DayGroupCard(
    title: String,
    accentColor: Color,
    tasks: List<Task>,
    multiStageFlows: Set<Long>,
    showDate: Boolean,
    expandedId: Long?,
    onToggleExpand: (Task) -> Unit,
    onComplete: (Task) -> Unit,
    onNext: (Task) -> Unit,
    onFlow: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 6.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(13.dp)
                        .background(accentColor, RoundedCornerShape(3.dp)),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = tasks.size.toString() + " 条",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
            Spacer(Modifier.height(4.dp))
            tasks.forEachIndexed { idx, task ->
                TaskRow(
                    task = task,
                    stage = stageLabel(task, multiStageFlows),
                    showDate = showDate,
                    expanded = expandedId == task.id,
                    onToggleExpand = { onToggleExpand(task) },
                    onComplete = { onComplete(task) },
                    onNext = { onNext(task) },
                    onFlow = { onFlow(task) },
                    onEdit = { onEdit(task) },
                    onDelete = { onDelete(task) },
                )
                if (idx < tasks.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(
    title: String,
    today: LocalDate,
    space: Int,
    isDefaultSpace: Boolean,
    hideDone: Boolean,
    monthTitle: String,
    prevEnabled: Boolean,
    nextEnabled: Boolean,
    onSelectSpace: (Int) -> Unit,
    onToggleDefaultSpace: () -> Unit,
    onToggleHideDone: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = monthDay(today) + " · " + weekdayCn(today),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            // 状态开关按钮：显示「隐藏已完成」（高亮态）时即表示当前正在隐藏已完成任务
            Surface(
                onClick = onToggleHideDone,
                shape = RoundedCornerShape(999.dp),
                color = if (hideDone) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f)
                },
                border = if (hideDone) {
                    null
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                },
            ) {
                Text(
                    text = if (hideDone) "隐藏已完成" else "显示已完成",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hideDone) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SpaceSwitcher(
                space = space,
                isDefault = isDefaultSpace,
                onSelect = onSelectSpace,
                onToggleDefault = onToggleDefaultSpace,
            )
            MonthBar(
                title = monthTitle,
                onPrev = onPrevMonth,
                onNext = onNextMonth,
                prevEnabled = prevEnabled,
                nextEnabled = nextEnabled,
            )
        }
    }
}

@Composable
private fun EmptyMonth(hiddenDone: Int) {
    Text(
        text = if (hiddenDone > 0) "这个月没剩下还没做完的活。" else "这个月还没有记录。",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
    )
}

/** 收起之后，得让人知道"不是活丢了"，而是被折起来了。 */
@Composable
private fun HiddenDoneHint(count: Int) {
    Text(
        text = "已收起 " + count + " 条已完成",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    )
}

/** 底部输入条左侧那枚小标签该显示什么。 */
private fun chipLabel(day: LocalDate, today: LocalDate): String = when (day) {
    today.minusDays(1) -> "昨天"
    today -> "今天"
    else -> monthDay(day)
}
