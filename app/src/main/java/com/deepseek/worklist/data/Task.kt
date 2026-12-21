package com.deepseek.worklist.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 一条工作清单任务，同时也是它所在流程里的一个「阶段」。
 *
 * [dayEpoch] 存的是 `LocalDate.toEpochDay()`，即"这条活是哪天记下来的"。
 * 用整数天数而不是时间戳，按日分组、跨日比较都只需一次整数运算，
 * 也不会因为时区换算把 23:30 的任务划到第二天。
 *
 * 流程相关的四个字段，用来表达"一步一步往下推"：
 * - [flowId] 同一条流程的所有阶段共享，流程的第一个阶段 `flowId == id`
 * - [prevId] 上一阶段，串起先后顺序
 * - [stage] 第几步，从 1 开始
 * - [active] 是否是流程的当前阶段。被「下一步」取代之后置 false，列表不再显示，
 *   但「全流程」里照样看得到——旧阶段不是被删了，只是退到幕后
 *
 * [space] 区分「工作」与「生活」两个界面：0 = 工作，1 = 生活。
 * 两个界面的数据互不可见，查询一律带上它。
 *
 * [goal] 是 1.3.0 遗留的字段，界面已经不用了，但列还留着——
 * Android 8 的 SQLite 版本不支持 DROP COLUMN，硬删要重建整张表，不值得。
 */
@Entity(tableName = "task")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val dayEpoch: Long,
    val done: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val sortIndex: Int = 0,
    // DEFAULT '' 是给迁移用的：老库里已有的行得有值，不能是 NULL。
    @ColumnInfo(defaultValue = "")
    val goal: String = "",
    @ColumnInfo(defaultValue = "0")
    val space: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val flowId: Long = 0L,
    val prevId: Long? = null,
    @ColumnInfo(defaultValue = "1")
    val stage: Int = 1,
    @ColumnInfo(defaultValue = "1")
    val active: Boolean = true,
) {
    /** 这条活是不是一条流程的起点（也可能整条流程只有它自己）。 */
}
