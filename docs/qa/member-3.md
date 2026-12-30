# 成员3答疑：掌握式学习与断点恢复

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共题：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）
> 回答格式：一句话回答 → 代码实现 → 边界与异常 → 验证证据

## 负责范围

掌握式学习状态机、初始选词、答错重排、确认知道、统一答错规则、主学习断点恢复和本轮完成清单。

**主要代码：** `MasteryQueue`、`WrongCountRules`、`StudyActivity`、`LearningRepository.getOrCreateActiveRound()/recordMistake()/confirmKnown()`、`RoundCompleteActivity`、`RoundCompleteAdapter`、`CardFlowDatabaseHelper.createLearningSchema()`。

## 问答

### Q1. 你负责什么？

**一句话回答：** 我负责一轮单词从选取、正面回忆、答错重排、确认掌握到完成清单和断点恢复的整个主学习闭环。
**代码实现：** 核心目标是“答错必须在本轮再次出现，只有确认知道才移出”，同时把每次有效操作持久化，不能只保存在页面内存。
**验证证据：** `MasteryQueue`、`WrongCountRules`、`StudyActivity` 和 `LearningRepository`。
**边界与异常：** 主学习轮持久化在 SQLite；错词强化与拼写练习队列只在内存，分别由成员7、8负责。

### Q2. 你具体写了哪里？

**一句话回答：** 我主要写了 `MasteryQueue` 的队尾重排与确认移除、`StudyActivity` 的答题状态机，以及 `LearningRepository` 中活动轮和确认／答错事务。
**代码实现：** `selectInitialWords()` 选词，`recordMistake()` 把队首移到队尾，`confirmKnown()` 在仓库中保存掌握和每日统计；完成页用 `RoundSnapshot` 按初始位置列出不同单词。
**验证证据：** 第 6 章 `MasteryQueue`、`WrongCountRules`、`confirmKnown` 和数据库唯一索引证据卡。
**边界与异常：** 共享 LearningRepository 中首页汇总和已背复习方法分别归成员4、5；本模块只负责活动轮与确认/答错保存。

### Q3. 怎么证明有效？

**一句话回答：** 纯规则测试证明队列语义，仪器测试证明真实 SQLite 事务、旧提交拒绝、活动轮恢复和完成清单，现场能用 5 个词完整走通。
**代码实现：** 演示时 `a`、`abandon` 答错后不消失，确认后不再出现；完成页仍按初始顺序列出全部 5 个词。返回重进或系统页面重建后显示同一待答词。
**验证证据：** `MasteryQueueTest`、`LearningRepositoryInstrumentedTest` 和 D4–D9。
**边界与异常：** 保存失败由触发器测试验证，但不把自动化测试说成覆盖所有设备故障场景。

### Q4. 一轮的单词怎样选出来，会不会打乱词书顺序？

**一句话回答：** 新轮只取当前词书还没掌握的词，按词书原始顺序和词条 ID 排序，再由 `MasteryQueue` 取前 N 个不同词，不打乱。
**代码实现：** 查询条件是 `word_learning` 不存在或 `learned_at IS NULL`，随后 `selectInitialWords()` 再按 `sourceOrder,id` 排序并用集合去重；N 是开启该轮时的每日目标。已有活动轮会复用，不会重新选词。
**验证证据：** `LearningRepository.getOrCreateActiveRound()` 的候选 SQL、`MasteryQueue.selectInitialWords()` 和 `roundCreationReusesActiveRoundAndIsolatesBooks`。
**边界与异常：** 如果中途在设置里改每日目标，已建好的活动轮规模不变；新目标用于后续判断和下一轮。

### Q5. “不认识”和“认识后记错了”有什么区别？答错次数分开算吗？

**一句话回答：** 区别只是用户先判断自己认识、看过答案后再改口；两条路径最终都加同一个错误次数并把词重新排到队尾。
**代码实现：** 点“不认识”界面只给“下一个单词”；点“认识”先显示答案，再让用户选“确认知道”或“记错了”。“下一个单词”和“记错了”都进入 `submitMistake()`，不存在两套错误计数。
**验证证据：** `StudyActivity.setupListeners()` 把 `mistookButton` 和 `nextWordButton` 都绑定到 `submitMistake()`；`WrongCountRules.afterMistake()` 统一加一。
**边界与异常：** 本轮还有 `round_wrong_count` 记录本轮内错误次数，词级 `wrong_count` 才是跨学习、错词、拼写和统计共用的累计值。

### Q6. 为什么答错后本轮还会出现？如果删掉哪一行它就不会再出现？

**一句话回答：** `recordMistake()` 把当前项从 `pending` 取出后重新加到末尾；如果删掉 `pending.add(requeued)`，它就会从本轮消失，只剩错误次数加一。
**代码实现：** 当前项没被标记 `confirmed=true`，只是把 `pending_order` 更新为最大值加一；`MasteryQueue` 同步把 same entry 放回 `pending` 末尾，所以其他词都确认后它会再次成为队首。
**验证证据：** `MasteryQueue.recordMistake()` 和仓库同一事务中的 `pending_order` 更新。
**边界与异常：** 只改内存不改数据库会在重进后丢失重排；只改数据库不改内存会让当前界面仍停在错误位置。

### Q7. 什么情况才算已掌握？同一天确认两次会重复增加今日已学吗？

**一句话回答：** 只有点击“确认知道”才写入掌握；`markWordLearnedIfNeeded()` 发现该词已有 `learned_at` 就返回 `false`，不会重复增加当天已学。
**代码实现：** 首次掌握写 `learned_at`、`learned_date`，`incrementDailyLearnedCount()` 才把该词书当天计数加一；本轮完成或达到每日目标再写完成状态。答错只增加错误，不会让词变成已掌握。
**验证证据：** `confirmKnown()` 中 `firstMastered` 分支和 `markWordLearnedIfNeeded()`。
**边界与异常：** 拼写正确或错词“记住了”只移出练习本轮，不重新写掌握日期，也不会增加今日已学。

### Q8. 一次“确认知道”为什么能保证不会只保存一半？退出后又是怎么恢复的？

**一句话回答：** 确认操作在一个 SQLite 事务里一起更新轮内项、掌握状态、剩余数量和每日统计，异常就整体回滚；重进时读取仍为 `ACTIVE` 的轮和快照恢复。
**代码实现：** `confirmKnown()` 先校验当前队首，再更新 `confirmed`、减少 `pending_count`、必要时写掌握和每日计数；全部成功才 `setTransactionSuccessful()`。活动轮表还有 `WHERE status='ACTIVE'` 的部分唯一索引，每本词书最多一个活动轮，页面 `loadRound()` 取其中的活动轮并找最小 `pending_order`。
**验证证据：** `LearningRepository.confirmKnown()`、`idx_one_active_round_per_book`、`StudyActivity.loadRound()` 和恢复相关仪器测试。
**边界与异常：** 保存的是已提交操作；“认识／不认识”尚未提交的选择不写库，重建后回到该词正面重新判断。

### Q9. 快速连点为什么不会重复加错或跳两词？异常保存失败怎么办？

**一句话回答：** 页面先进入 `SAVING` 并禁用所有按钮，数据库更新又要求队首未确认且 `pending_order` 等于当前值，影响行数不是 1 就抛异常回滚。
**代码实现：** 第一次点击启动后台线程并递增请求号；重复点击看到状态不是可作答状态直接返回。旧请求完成时 `isCurrentRequest()` 也会拒绝它。保存失败恢复到保存前界面并提示“保存评价失败，请重试”，不会切换到下一词。
**验证证据：** `StudyActivity.beginSaving()`、`LearningRepository.requireActiveHead()`、条件 `UPDATE` 的行数检查和 `recordMistakeRequeuesHeadAndRejectsStaleSubmission`。
**边界与异常：** 如果进程在数据库事务内部被强杀，SQLite 回滚未完成事务；若事务已经提交，重进则看到已提交后的下一个状态。

---

<a id="member-4"></a>
### Q10. 数据库层怎样保证同一词书最多只有一个活动轮？

**一句话回答：** 代码在事务里先查现有 `ACTIVE` 轮，若没有才创建；数据库再用部分唯一索引 `idx_one_active_round_per_book` 在 `learning_rounds(book_id) WHERE status='ACTIVE'` 上兜底，防止并发插入两个活动轮。

**代码实现：**
- `CardFlowDatabaseHelper.createLearningSchema()` 创建 `learning_rounds` 后执行：`CREATE UNIQUE INDEX IF NOT EXISTS idx_one_active_round_per_book ON learning_rounds (book_id) WHERE status = 'ACTIVE'`。
- `LearningRepository.getOrCreateActiveRound(bookId,dailyGoal)` 先 `db.beginTransaction()`，调用 `findActiveRound(db,bookId)`；存在则直接 `setTransactionSuccessful()` 并返回已有轮，不重新抽题。
- 不存在时才查未学词、由 `MasteryQueue.selectInitialWords(candidates,dailyGoal)` 选最多 N 个，插入 `learning_rounds`（`status=ACTIVE`、`initial_count`、`pending_count`）及对应 `learning_round_items`（`initial_position`、`pending_order`、`confirmed=0`）。

**边界与异常：** 同一词书的新轮必须等旧轮 `COMPLETED`；不同书 `book_id` 不同互相隔离；全部插入在一个事务内，任一失败整体回滚。

**验证证据：** `CardFlowDatabaseHelper.createLearningSchema()` 的索引 SQL；`LearningRepositoryInstrumentedTest.roundCreationReusesActiveRoundAndIsolatesBooks` 验证重复进入复用活动轮和跨书隔离；`freshDatabaseUsesVersionFourSchemaWithoutLegacyTables` 验证新库 v4 与业务表。

### Q11. `pending_order` 如何表示“答错重新排队直到全部确认”？

**一句话回答：** 轮内未确认词按 `pending_order` 最小者为队首；答错把当前词写成 `MAX(pending_order)+1` 移到队尾，确认知道只把 `confirmed` 置 1；SQL 的队首条件和更新条件会拒绝旧提交。

**代码实现：**
- `MasteryQueue.fromInitialSelection()` 把初始词的位置 0..N-1 赋给 `initialPosition/pendingOrder`。
- `MasteryQueue.recordMistake(wordId)` 从 `pending` 移除当前队首并赋予 `nextPendingOrder++` 后追加到尾部；`confirmKnown(wordId)` 从 `pending` 移除队首并把该条目 `confirmed` 设为 true。
- `LearningRepository.requireActiveHead()` 查询 `confirmed=0 ORDER BY pending_order ASC LIMIT 1`；`recordMistake()` 用 `COALESCE(MAX(pending_order), -1) + 1` 计算新位置，更新语句限定 `round_id=? AND word_id=? AND confirmed=0 AND pending_order=head.pendingOrder`，影响行数不是 1 就抛 `IllegalStateException`。

**边界与异常：** 已确认词不再进入 pending；当前词不是队首、轮已非 `ACTIVE` 或旧请求的 `pending_order` 已变化时，查询或更新会失败并回滚，避免重复计数。

**验证证据：** `MasteryQueueTest` 验证初始顺序、答错移队尾、确认移除和完成后无 pending；`LearningRepositoryInstrumentedTest.recordMistakeRequeuesHeadAndRejectsStaleSubmission` 验证非队首/旧提交被拒绝；`confirmKnownPersistsMasteryDailyStatsAndCompletesRound` 验证确认事务。

### Q12. `StudyActivity` 怎样处理异步保存期间的按钮和过期回调？

**一句话回答：** 页面用 `UiState` 区分 `FRONT/KNOWN_REVIEW/UNKNOWN_REVIEW/SAVING`；提交前进入 `SAVING` 禁用全部按钮并递增 `operationRequestId`，只有请求号仍有效且 Activity 未结束时才应用结果，失败则恢复保存前状态。

**代码实现：**
- `StudyActivity.setAllButtonsEnabled(false)` 禁用 `knownButton/unknownButton/confirmKnownButton/mistookButton/nextWordButton`；`beginSaving()` 保存 `stateBeforeSaving`、切到 `SAVING` 并禁用按钮。
- `submitConfirmKnown()` 与 `submitMistake()` 都在 `databaseExecutor` 中创建 `LearningRepository` 执行单事务；成功回调 `applyUpdatedSnapshot()`，若轮已完成则启动 `RoundCompleteActivity`。
- `isCurrentRequest(requestId)` 同时检查请求号与 Activity 状态；异常回调 `handleSaveFailure()` 恢复 `stateBeforeSaving`、重新显示当前评审按钮并 Toast `study_save_failed`，不会推进到下一词。

**边界与异常：** `onDestroy()` 递增 `operationRequestId` 并关闭 executor，晚到回调不会写入 UI；按钮禁用与 `requireActiveHead()` 数据库条件形成双重保护。

**验证证据：** `MasteryQueueTest`、`WrongCountRulesTest` 和 `LearningRepositoryInstrumentedTest` 的旧提交/确认事务测试覆盖核心规则；模拟器强停重开验证恢复同一活动轮和当前词。

