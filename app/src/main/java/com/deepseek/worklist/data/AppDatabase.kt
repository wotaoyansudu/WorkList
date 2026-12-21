package com.deepseek.worklist.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Task::class],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /**
         * v1 → v2：任务多了主目标，另外多了一张"步骤"表。
         *
         * 老数据一个都不能丢：新增列给默认空串，老任务就是"没写目标"；
         * 步骤表用 CREATE TABLE IF NOT EXISTS 建出来，老任务自然没有步骤。
         * 没有走 fallbackToDestructiveMigration——升级不该清空用户记了几个月的东西。
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE task ADD COLUMN goal TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `step` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`taskId` INTEGER NOT NULL, " +
                        "`text` TEXT NOT NULL, " +
                        "`done` INTEGER NOT NULL, " +
                        "`orderIndex` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_step_taskId` ON `step` (`taskId`)")
            }
        }

        /**
         * v2 → v3：从"步骤清单"改成"阶段链 + 工作/生活两个界面"。
         *
         * 1. 加五列：space（哪个界面）、flowId（属于哪条流程）、prevId（上一阶段）、
         *    stage（第几步）、active（是不是当前阶段）。都有 DEFAULT，老行才填得上值。
         * 2. 老任务没有流程，各自成一条：flowId = 自己的 id。
         * 3. 丢掉 1.3.0 的 step 表——那套"步骤清单"整体作废了，留着只会让人误会。
         *    goal 列保留（Android 8 的 SQLite 不支持 DROP COLUMN，重建整表不划算），
         *    界面上已经不再读写它。
         */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE task ADD COLUMN space INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE task ADD COLUMN flowId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE task ADD COLUMN prevId INTEGER")
                db.execSQL("ALTER TABLE task ADD COLUMN stage INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE task ADD COLUMN active INTEGER NOT NULL DEFAULT 1")
                db.execSQL("UPDATE task SET flowId = id WHERE flowId = 0")
                db.execSQL("DROP TABLE IF EXISTS `step`")
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "worklist.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
