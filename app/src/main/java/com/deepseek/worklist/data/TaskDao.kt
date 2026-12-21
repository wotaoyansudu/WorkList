package com.deepseek.worklist.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    /** 全表按"日期 → 天内顺序"排好，UI 直接拿到的顺序就是展示顺序。 */
    @Query("SELECT * FROM task ORDER BY dayEpoch ASC, sortIndex ASC, createdAt ASC, id ASC")
    fun observeAll(): Flow<List<Task>>

    @Query("SELECT * FROM task ORDER BY dayEpoch ASC, sortIndex ASC, createdAt ASC, id ASC")
    suspend fun loadAll(): List<Task>

    @Query("SELECT * FROM task WHERE flowId = :flowId ORDER BY stage ASC, createdAt ASC, id ASC")
    suspend fun loadByFlow(flowId: Long): List<Task>

    /** 插入时排在当天末尾。 */
    @Query("SELECT COALESCE(MAX(sortIndex), 0) FROM task WHERE dayEpoch = :dayEpoch")
    suspend fun maxSortIndex(dayEpoch: Long): Int

    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Query("UPDATE task SET title = :title WHERE id = :id")
    suspend fun setTitle(id: Long, title: String)

    @Query("UPDATE task SET done = :done WHERE id = :id")
    suspend fun setDone(id: Long, done: Boolean)

    /** 新任务落库后才有 id，流程号得回填成它自己（一条流程的根 `flowId == id`）。 */
    @Query("UPDATE task SET flowId = :flowId WHERE id = :id")
    suspend fun setFlowId(id: Long, flowId: Long)

    /** 被「下一步」取代后退出列表；「全流程」里仍然查得到。 */
    @Query("UPDATE task SET active = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean)

    @Query("DELETE FROM task WHERE id = :id")
    suspend fun deleteById(id: Long)

    /** 原子新增任务并回填自身 flowId，避免中间快照出现 flowId = 0。 */
    @Transaction
    suspend fun addTaskAtomic(title: String, dayEpoch: Long, space: Int): Long {
        val next = maxSortIndex(dayEpoch) + 1
        val id = insert(
            Task(
                title = title,
                dayEpoch = dayEpoch,
                sortIndex = next,
                space = space,
            ),
        )
        setFlowId(id, id)
        return id
    }

    /** 原子推进「下一步」：同一事务内插入新阶段并让旧阶段退居幕后。 */
    @Transaction
    suspend fun nextStepAtomic(task: Task, title: String, dayEpoch: Long): Long {
        val flowId = task.flowRootId()
        if (task.flowId == 0L) setFlowId(task.id, flowId)
        val stage = loadByFlow(flowId).nextStageNo(flowId, fallback = task.stage)
        val sort = maxSortIndex(dayEpoch) + 1
        val newId = insert(
            Task(
                title = title,
                dayEpoch = dayEpoch,
                sortIndex = sort,
                space = task.space,
                flowId = flowId,
                prevId = task.id,
                stage = stage,
                active = true,
            ),
        )
        setActive(task.id, false)
        return newId
    }

    /**
     * 原子删除阶段：若删后该流程已无 active 阶段，则重新激活上一阶段（找不到 prevId 时兜底激活剩余最新阶段）。
     * 返回被重新激活的阶段 ID，供「撤销删除」时同步还原，避免出现双 active 阶段。
     */
    @Transaction
    suspend fun deleteStageAtomic(task: Task): Long? {
        deleteById(task.id)
        val flowId = task.flowRootId()
        val remaining = loadByFlow(flowId)
        if (remaining.any { it.active }) return null
        val toActivate = task.prevId?.let { prevId ->
            remaining.firstOrNull { it.id == prevId }
        } ?: remaining.lastOrNull()
        if (toActivate != null) {
            setActive(toActivate.id, true)
            return toActivate.id
        }
        return null
    }

    /** 原子撤销删除：写回原任务，并将删除时被顺带重新激活的旧阶段退回幕后。 */
    @Transaction
    suspend fun restoreStageAtomic(task: Task, reactivatedId: Long?) {
        insert(task)
        if (reactivatedId != null) {
            setActive(reactivatedId, false)
        }
    }
}
