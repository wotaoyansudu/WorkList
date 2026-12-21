"""校验 Room 的 MIGRATION_2_3（v2 -> v3：工作/生活 + 流程五列）。

用法（在项目根目录）：python tools/verify_migration_v3.py
按 1.3.0 的建表语句造一个内存库（含 goal 列与 step 表），再照 MIGRATION_2_3 的 SQL 逐条执行，
确认旧数据保留、五个新列默认值正确、step 表已删除。Windows 控制台是 GBK，中文输出可能乱码，
看数值即可。
"""

import sqlite3

q = lambda s: s.replace("@", chr(96))

c = sqlite3.connect(":memory:").cursor()

# ---- v2 建表（1.3.0 的 Room 生成代码：task 有 goal，另有 step 表）----
c.execute(q("CREATE TABLE IF NOT EXISTS @task@ (@id@ INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, @title@ TEXT NOT NULL, @dayEpoch@ INTEGER NOT NULL, @done@ INTEGER NOT NULL, @createdAt@ INTEGER NOT NULL, @sortIndex@ INTEGER NOT NULL, @goal@ TEXT NOT NULL DEFAULT '')"))
c.execute(q("CREATE TABLE IF NOT EXISTS @step@ (@id@ INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, @taskId@ INTEGER NOT NULL, @text@ TEXT NOT NULL, @done@ INTEGER NOT NULL, @orderIndex@ INTEGER NOT NULL, @createdAt@ INTEGER NOT NULL)"))
c.execute(q("CREATE INDEX IF NOT EXISTS @index_step_taskId@ ON @step@ (@taskId@)"))
c.execute("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")

c.execute("INSERT INTO task (title, dayEpoch, done, createdAt, sortIndex, goal) VALUES ('旧任务A', 20000, 1, 111, 1, '把方案交出去')")
c.execute("INSERT INTO task (title, dayEpoch, done, createdAt, sortIndex, goal) VALUES ('旧任务B', 20001, 0, 222, 2, '')")
c.execute("INSERT INTO step (taskId, text, done, orderIndex, createdAt) VALUES (2, '第一步', 1, 1, 10)")
c.execute("INSERT INTO step (taskId, text, done, orderIndex, createdAt) VALUES (2, '第二步', 0, 2, 11)")

# ---- 待验证的 MIGRATION_2_3 ----
c.execute("ALTER TABLE task ADD COLUMN space INTEGER NOT NULL DEFAULT 0")
c.execute("ALTER TABLE task ADD COLUMN flowId INTEGER NOT NULL DEFAULT 0")
c.execute("ALTER TABLE task ADD COLUMN prevId INTEGER")
c.execute("ALTER TABLE task ADD COLUMN stage INTEGER NOT NULL DEFAULT 1")
c.execute("ALTER TABLE task ADD COLUMN active INTEGER NOT NULL DEFAULT 1")
c.execute("UPDATE task SET flowId = id WHERE flowId = 0")
c.execute(q("DROP TABLE IF EXISTS @step@"))

print("== old rows kept, 老任务各自成一条流程 ==")
for row in c.execute("SELECT id, title, dayEpoch, done, sortIndex, goal, space, flowId, prevId, stage, active FROM task ORDER BY id"):
    print(row)
print()
print("== task columns (name/type/notnull/dflt) ==")
for row in c.execute("PRAGMA table_info(task)"):
    print(row)
print()
print("== step table dropped ==", list(c.execute("SELECT name FROM sqlite_master WHERE name='step'")))
print("== indexes ==", list(c.execute("SELECT name FROM sqlite_master WHERE type='index' AND name NOT LIKE 'sqlite_%'")))
print()
print("== schema sql ==")
for name, sql in c.execute("SELECT name, sql FROM sqlite_master WHERE type IN ('table','index') AND name NOT LIKE 'sqlite_%'"):
    print(name, "->", sql)

# 迁移后能正常插一条"下一步"，说明列默认值 / 可空性对得上
c.execute("INSERT INTO task (title, dayEpoch, done, createdAt, sortIndex, space, flowId, prevId, stage, active) VALUES ('下一步', 20002, 0, 333, 1, 0, 2, 2, 2, 1)")
print()
print("== after insert ==", list(c.execute("SELECT id, title, flowId, prevId, stage, active FROM task ORDER BY id")))
c.execute("UPDATE task SET active = 0 WHERE id = 2")
print("== hide old stage ==", list(c.execute("SELECT id, active FROM task ORDER BY id")))
