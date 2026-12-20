# Tasks

## 1. 纯规则与模型

- [ ] 1.1 新增 `DailyLearningCalculator`，实现 `computeStreak`、`estimatedDays`、`newRoundSize`、每日完成判断；补充 JUnit 覆盖今天/昨天连续、漏一天重置、同日多词书去重、剩余小于目标、已完成显示，运行 `gradlew.bat testDebugUnitTest`
- [ ] 1.2 新增掌握式队列纯逻辑与模型，覆盖最多 N 个不同未学习词、不足 N、确认后移除、答错后移到队尾、100 词规模与去重；增加 JUnit 并验证 `pending_order` 规则

## 2. 数据库 v3 与事务仓储

- [ ] 2.1 将 `CardFlowDatabaseHelper` 升为 v3：新增 `word_learning`、`learning_rounds`、`learning_round_items`、`daily_book_stats` 及外键/部分唯一索引；`onUpgrade(2,3)` 保留 `word_books/words`、清空旧学习进度/会话，使用 v2 模拟器数据库副本验证词书仍为 4540/2271 且新表存在
- [ ] 2.2 实现 `getOrCreateActiveRound(bookId, dailyGoal)` 与 `getRoundSnapshot(roundId)`：先返回已有活动轮，无活动轮时按原始顺序最多取 N 个未学习词，空词书不建轮；用数据库夹具验证重复调用不产生第二个活动轮、切换词书互不覆盖
- [ ] 2.3 实现单事务 `recordMistake(roundId, wordId)`：校验活动轮与队首，累计 `wrong_count+1`、更新 `last_wrong_at`、把当前项 `pending_order` 移到队尾；用导出 SQLite 验证队列顺序、错误次数和重复提交校验
- [ ] 2.4 实现单事务 `confirmKnown(roundId, wordId, today, dailyGoal)` 与 `reconcileDailyCompletion`：首次掌握写 `learned_at/learned_date`、增加当日不同词计数、达到目标或完成词书时写 `daily_book_stats.completed`、最后一项完成轮；用夹具验证目标调低/调高、已完成不回退及同轮完成标志
- [ ] 2.5 实现查询：当前词书已掌握/总数/未学习、今日词书状态、全局完成日期集合、首页聚合数据、已掌握复习词（按 wrong_count、last_wrong_at、source_order）；用数据库夹具核对跨词书每日独立、全局连续日期去重和复习排序

## 3. 收口验证

- [ ] 3.1 运行 `gradlew.bat testDebugUnitTest`、`gradlew.bat assembleDebug` 并确认旧 Activity 在过渡期仍可编译运行；检查 `git diff --check`、`git status --short`，提交并推送 `origin main`、运行 `python tools/sync_gitee.py`，核对双远端哈希

## Workflow follow-up

- 验证并双远端同步后归档本 change，再开始 `03-mastery-study-flow`。