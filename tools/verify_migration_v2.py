"""校验 Room 的 MIGRATION_1_2（v1 → v2，加 goal 列）。

用法（在项目根目录）：python tools/verify_migration_v2.py
按 1.2.0 的建表语句造一个内存库，再照 MIGRATION_1_2 里的 SQL 逐条执行，最后打印表结构。
"""

import sqlite3

q = lambda s: s.replace("@", "`")

c = sqlite3.connect(":memory:").cursor()

# v1 建表（1.2.0 的 Room 生成代码：task 还没有 goal）
c.execute(q("CREATE TABLE IF NOT EXISTS @task@ (@id@ INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, @title@ TEXT NOT NULL, @dayEpoch@ INTEGER NOT NULL, @done@ INTEGER NOT NULL, @createdAt@ INTEGER NOT NULL, @sortIndex@ INTEGER NOT NULL)"))
c.execute("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
c.execute("INSERT INTO task (title, dayEpoch, done, createdAt, sortIndex) VALUES ('旧任务A', 20000, 1, 111, 1)")
c.execute("INSERT INTO task (title, dayEpoch, done, createdAt, sortIndex) VALUES ('旧任务B', 20001, 0, 222, 2)")

# 待验证的 MIGRATION_1_2
c.execute(q("ALTER TABLE task ADD COLUMN goal TEXT NOT NULL DEFAULT ''"))
c.execute(q("CREATE TABLE IF NOT EXISTS @step@ (@id@ INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, @taskId@ INTEGER NOT NULL, @text@ TEXT NOT NULL, @done@ INTEGER NOT NULL, @orderIndex@ INTEGER NOT NULL, @createdAt@ INTEGER NOT NULL)"))
c.execute(q("CREATE INDEX IF NOT EXISTS @index_step_taskId@ ON @step@ (@taskId@)"))

print("== old rows kept ==")
for row in c.execute("SELECT id, title, dayEpoch, done, sortIndex, goal FROM task ORDER BY id"): print(row)
print()
print("== task columns ==")
for row in c.execute("PRAGMA table_info(task)"): print(row)
print()
print("== step columns ==")
for row in c.execute("PRAGMA table_info(step)"): print(row)
print()
print("== step indexes ==", list(c.execute("PRAGMA index_list(step)")))
print("== step fks ==", list(c.execute("PRAGMA foreign_key_list(step)")))
print()
print("== schema sql ==")
for name, sql in c.execute("SELECT name, sql FROM sqlite_master WHERE type IN ('table','index') AND name NOT LIKE 'sqlite_%'"): print(name, "->", sql)

c.execute("INSERT INTO step (taskId, text, done, orderIndex, createdAt) VALUES (1, '第一步', 1, 1, 10)")
c.execute("INSERT INTO step (taskId, text, done, orderIndex, createdAt) VALUES (1, '第二步', 0, 2, 11)")
print()
print("== steps ==", list(c.execute("SELECT id, taskId, text, done, orderIndex FROM step WHERE taskId = 1 ORDER BY orderIndex")))
c.execute("UPDATE step SET done = 1 WHERE taskId = 1")
print("== left undone ==", list(c.execute("SELECT COUNT(*) FROM step WHERE taskId = 1 AND done = 0")))