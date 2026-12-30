# 成员3答疑：掌握式学习与断点恢复

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共答疑：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）

## 负责功能概述

- **负责功能：** 掌握式学习一轮的选词、队列推进、不认识／记错了重排、确认知道、事务保存、断点恢复、防重复提交和本轮完成清单。
- **功能作用：** 把“答错重新出现直到确认知道”的核心背词规则落在 SQLite 中，保证退出、强停或页面重建后能继续同一轮。
- **主要负责文件：** `MasteryQueue.java`、`WrongCountRules.java`、`StudyActivity.java`、`LearningRepository.java`、`RoundCompleteActivity.java`、`RoundCompleteAdapter.java`、`CardFlowDatabaseHelper.java`。
- **核心类与方法：** `MasteryQueue.selectInitialWords()`／`recordMistake()`／`confirmKnown()`，`LearningRepository.getOrCreateActiveRound()`／`recordMistake()`／`confirmKnown()`，`StudyActivity.loadRound()`／`submitMistake()`／`submitConfirmKnown()`。
- **共享边界：** 错词强化和拼写练习只复用统一 `wrong_count/last_wrong_at` 与 `MasteryQueue`，队列恢复由成员7、8各自边界处理；首页汇总和目标重算归成员4。

## 功能实现答疑

### Q1. 一轮学习的初始单词怎样选出并写入活动轮？用了哪些方法？

**功能目标：** 每次开始一轮时只取当前词书未掌握词，最多取创建轮时的每日目标数。

**实现步骤：**
1. `StudyActivity.loadRound()` 读取 `bookId`、`AppPreferences.getDailyGoal()`，调用 `LearningRepository.getOrCreateActiveRound(bookId, dailyGoal)`。
2. 仓库在事务中先查 `ACTIVE` 轮；没有时才查询 `learned_at IS NULL` 的未学词，按 `source_order ASC, id ASC`。
3. `MasteryQueue.selectInitialWords()` 去重并截取最多 N 个，仓库插入 `learning_rounds` 与 `learning_round_items`，每个词写入 `initial_position`、`pending_order=位置`、`confirmed=0`。

**关键方法：**
- `LearningRepository.getOrCreateActiveRound()`：活动轮创建／复用。
- `MasteryQueue.selectInitialWords()`：排序、去重、限额。
- `MasteryQueue.fromInitialSelection()`／`LearningRepository.loadRoundSnapshot()`：把数据库轮次转成页面快照。

**边界与异常：** 没有未学词时返回 `null`，页面显示没有更多可学习单词；`dailyGoal` 必须为正；同一词书已有活动轮时直接复用，不重新抽题。

**验证证据：** `MasteryQueueTest` 验证排序、去重和限额；`LearningRepositoryInstrumentedTest.roundCreationReusesActiveRoundAndIsolatesBooks` 验证复用与跨书隔离。

### Q2. 数据库层怎样保证同一词书最多只有一个活动轮？用了哪些方法？

**功能目标：** 防止重复进入学习页时创建两个并行轮次。

**实现步骤：**
1. `CardFlowDatabaseHelper.createLearningSchema()` 在 `learning_rounds` 上创建部分唯一索引：`idx_one_active_round_per_book ON learning_rounds(book_id) WHERE status='ACTIVE'`。
2. `LearningRepository.getOrCreateActiveRound()` 在事务内先调用 `findActiveRound(db, bookId)`，找到就返回。
3. 只有没找到时才插入新轮；若并发或异常导致重复活动轮，唯一索引会让插入失败并回滚。

**关键方法：**
- `CardFlowDatabaseHelper.createLearningSchema()`：创建 `idx_one_active_round_per_book`。
- `LearningRepository.getOrCreateActiveRound()`：先查后建的事务逻辑。
- `LearningRepository.findActiveRound()`：按 `book_id` 和 `ACTIVE` 查询。

**边界与异常：** 旧轮只有在最后一项确认后由 `confirmKnown()` 改成 `COMPLETED`，新轮才可能创建；不同词书 `book_id` 不同，互不阻塞。

**验证证据：** `LearningRepositoryInstrumentedTest.roundCreationReusesActiveRoundAndIsolatesBooks` 验证同一轮复用、不同书隔离；建表 SQL 由 `createLearningSchema()` 执行。

### Q3. `MasteryQueue` 的内存队列怎样维护当前词、队尾和完成状态？用了哪些方法？

**功能目标：** 在纯 Java 层表达“当前队首—待答队列—已确认词”的顺序。

**实现步骤：**
1. `MasteryQueue.fromInitialSelection()` 把每个词包装为 `LearningQueueEntry`，初始 `pendingOrder=位置`，存入 `entriesById` 和 `pending` 列表。
2. `getCurrentEntry()` 取 `pending.get(0)`；`recordMistake(wordId)` 只在 `wordId` 等于队首时移除队首、生成 `pendingOrder=nextPendingOrder` 的新条目并追加到队尾。
3. `confirmKnown(wordId)` 移除队首并把条目改成 `confirmed=true`；`isFinished()` 判断 `pending.isEmpty()`。

**关键方法：**
- `MasteryQueue.getCurrentEntry()`、`getPendingCount()`、`getAllEntries()`。
- `MasteryQueue.recordMistake()`、`confirmKnown()`、`isCurrent()`。
- `WrongCountRules.afterMistake()`／`afterConfirmedKnown()`：轮内错误次数变化规则。

**边界与异常：** 非队首词的 `recordMistake()`／`confirmKnown()` 返回 false；重复词 ID 在构造时抛 `IllegalArgumentException`；初始候选为空时返回空队列。

**验证证据：** `MasteryQueueTest` 覆盖初始顺序、重复词、答错移队尾、确认移出和完成后无 pending；`WrongCountRulesTest` 覆盖错误次数规则。

### Q4. 学习页“认识／不认识”按钮怎样切换 `StudyActivity` 的状态？用了哪些方法？

**功能目标：** 正面只展示单词和音标，点击后再按选择展示对应操作按钮。

**实现步骤：**
1. `StudyActivity` 用 `enum UiState` 区分 `LOADING`、`FRONT`、`KNOWN_REVIEW`、`UNKNOWN_REVIEW`、`SAVING`。
2. `setupListeners()` 把“认识”绑定 `showKnownReview()`，把“不认识”绑定 `showUnknownReview()`；“记错了”和“下一个单词”都绑定 `submitMistake()`。
3. `renderFront()`／`showReviewControls()` 根据状态控制 `frontActions`、`knownActions`、`unknownActions` 的可见性，并调用 `setAllButtonsEnabled()`。

**关键方法：**
- `StudyActivity.showKnownReview()`、`showUnknownReview()`、`renderFront()`、`showReviewControls()`。
- `StudyActivity.setupListeners()`：按钮监听绑定。
- `StudyActivity.setAllButtonsEnabled()`：操作按钮统一启用／禁用。

**边界与异常：** 正面不显示释义和词性，只有点击“认识”或“不认识”后才显示 `study_answer_container` 中的词性和释义；保存期间所有按钮禁用。

**验证证据：** 模拟器点“不认识”只出现“下一个单词”，点“认识”出现“确认知道／记错了”；`StudyActivity` 的 `UiState` 与按钮监听路径可在源码核对。

### Q5. “不认识”和“认识后记错了”怎样走同一套重排方法？

**功能目标：** 让两种答错路径都计入统一错误次数，并把词重新放到队尾。

**实现步骤：**
1. “不认识”只调用 `showUnknownReview()` 显示答案，不写库；底部唯一“下一个单词”监听调用 `submitMistake()`。
2. “认识 → 记错了”同样调用 `submitMistake()`，两者使用相同 `LearningRepository.recordMistake(roundId, wordId)`。
3. 保存成功后 `applyUpdatedSnapshot()` 重新渲染下一张正面卡，当前词在快照中的队首顺序已变为队尾。

**关键方法：**
- `StudyActivity.submitMistake()`：两种答错路径共同入口。
- `LearningRepository.recordMistake()`：错误计数和队尾重排事务。
- `StudyActivity.applyUpdatedSnapshot()`：更新页面状态。

**边界与异常：** 点击“不认识”本身不记错，只有再点“下一个单词”才提交；两个路径不分开计数，都写同一个 `word_learning.wrong_count`。

**验证证据：** 模拟器演示 `a` 不认识、`abandon` 记错后两者都在后续重新出现；`LearningRepositoryInstrumentedTest.recordMistakeRequeuesHeadAndRejectsStaleSubmission` 验证提交后移队尾。

### Q6. `LearningRepository.recordMistake()` 具体怎样写 SQL 并重排队？用了哪些方法？

**功能目标：** 在一个事务中同时更新累计错误次数、最近错误时间和轮内待答顺序。

**实现步骤：**
1. `recordMistake(roundId, wordId)` 开启 `beginTransaction()`，先 `requireActiveHead(db, roundId, wordId)` 确认轮为 `ACTIVE` 且词是当前队首。
2. 查询 `COALESCE(MAX(pending_order), -1) + 1` 作为新队尾位置；用 `INSERT ... ON CONFLICT(word_id) DO UPDATE` 将 `word_learning.wrong_count` 加 1、写入 `last_wrong_at`。
3. 更新 `learning_round_items` 的 `pending_order`、`round_wrong_count+1`、`last_attempt_at`，条件包含 `confirmed=0 AND pending_order=当前队首`；影响行数必须为 1，最后 `setTransactionSuccessful()`。

**关键方法：**
- `LearningRepository.recordMistake()`：整个事务入口。
- `requireActiveHead()`：校验当前队首和轮状态。
- `LearningRepository.queryLong()`：查询最大 `pending_order`；SQL 更新 `learning_round_items`。

**边界与异常：** 过期点击或非队首提交会在这里抛 `IllegalStateException` 并回滚；轮不是 `ACTIVE` 也拒绝；更新成功后才加载新 `RoundSnapshot`。

**验证证据：** `LearningRepositoryInstrumentedTest.recordMistakeRequeuesHeadAndRejectsStaleSubmission`、`WrongCountRulesTest` 和 `MasteryQueueTest` 覆盖重排与错误计数。

### Q7. `confirmKnown()` 怎样用一个事务更新掌握、每日已学和轮状态？

**功能目标：** 点击“确认知道”后，词从本轮移出并只在首次掌握时计入今日已学。

**实现步骤：**
1. `confirmKnown(roundId, wordId, today, dailyGoal)` 开启事务，先 `requireActiveHead()` 校验；把轮项 `confirmed` 置 1，条件匹配 `round_id`、`word_id`、`confirmed=0`、`pending_order=队首`。
2. 调用 `markWordLearnedIfNeeded()` 写 `learned_at/learned_date`；若返回 `firstMastered=true` 则 `incrementDailyLearnedCount()` 增加当天已学数量。
3. `learning_rounds.pending_count` 减一；若变成 0 则写 `status=COMPLETED`、`completed_at`；随后 `applyDailyCompletionIfEligible()` 判定今日是否已背，最后提交事务。

**关键方法：**
- `LearningRepository.confirmKnown()`：确认主事务。
- `markWordLearnedIfNeeded()`、`incrementDailyLearnedCount()`：首次掌握和每日计数。
- `applyDailyCompletionIfEligible()`：每日完成写入。

**边界与异常：** 已掌握词再次确认不会再增加今日已学；非当前队首、已确认或非活动轮会失败回滚；最后一项确认后轮状态与页面跳转同步。

**验证证据：** `LearningRepositoryInstrumentedTest.confirmKnownPersistsMasteryDailyStatsAndCompletesRound` 验证事务结果；`MasteryQueueTest` 验证确认后从 pending 移除。

### Q8. 主学习怎样从 SQLite 恢复当前轮和队首？用了哪些方法？

**功能目标：** 退出、强停或页面重建后，重新进入同一活动轮并显示同一张当前词。

**实现步骤：**
1. `StudyActivity.loadRound()` 调 `LearningRepository.getOrCreateActiveRound(bookId, dailyGoal)`，仓库查询 `learning_rounds` 的 `ACTIVE` 行。
2. 若有活动轮则直接返回其 `id`，再 `getRoundSnapshot(roundId)`／`loadRoundSnapshot()` 读取轮项。
3. 仓库用 `pending_order` 最小且 `confirmed=0` 的队首构造当前快照，`renderFront()` 恢复到正面；未提交的“认识／不认识”本来就没有写库。

**关键方法：**
- `StudyActivity.loadRound()`：页面恢复入口。
- `LearningRepository.getOrCreateActiveRound()`／`getRoundSnapshot()`。
- `LearningRepository.requireActiveHead()`：确定当前队首的条件查询。

**边界与异常：** 离开时若正处于 `SAVING`，该次保存可能成功或失败；只有已提交的事务会在恢复时显示，不能把未提交的点击当已完成。

**验证证据：** 模拟器在活动轮中强停后重开恢复同一进度；`LearningRepositoryInstrumentedTest` 的过期提交测试验证数据库队首语义。

### Q9. 快速双击或过期回调为什么不会重复加错／跳两词？用了哪些方法？

**功能目标：** 让所有写操作幂等于当前队首，旧请求不能改动新状态。

**实现步骤：**
1. 界面提交前 `beginSaving()`：记录 `stateBeforeSaving`、切到 `SAVING`、`setAllButtonsEnabled(false)`，按钮点击被禁用。
2. 仓库的 `requireActiveHead()` 查询当前最小 `pending_order`；更新语句再次带上 `confirmed=0 AND pending_order=head.pendingOrder` 条件。
3. 请求号 `operationRequestId` 在每次操作递增；`isCurrentRequest()` 检查请求号及 Activity 是否 finishing/destroyed，晚到结果被丢弃。

**关键方法：**
- `StudyActivity.beginSaving()`／`isCurrentRequest()`。
- `LearningRepository.requireActiveHead()`：数据库级队首校验。
- `LearningRepository.recordMistake()`／`confirmKnown()` 的条件更新 SQL。

**边界与异常：** 第一次提交成功后，队首的 `pending_order` 或 `confirmed` 已变，第二次旧请求的影响行数不为 1 并抛异常回滚；页面不会把错误当成成功推进。

**验证证据：** `LearningRepositoryInstrumentedTest.recordMistakeRequeuesHeadAndRejectsStaleSubmission` 验证旧提交被拒绝；`MasteryQueueTest` 验证同一词不能重复从队首移除。

### Q10. “本轮完成”清单怎样生成并显示？用了哪些方法？

**功能目标：** 全部不同单词至少确认一次后，按初始顺序列出本轮所有单词和释义。

**实现步骤：**
1. 最后一项 `confirmKnown()` 把轮标记为 `COMPLETED`，`StudyActivity.applyUpdatedSnapshot()` 检测到 `updated.getRound().isCompleted()` 后启动 `RoundCompleteActivity`。
2. `RoundCompleteActivity` 根据 `roundId` 读取本轮快照／词条，按 `MasteryQueue` 初始条目顺序生成完成数据。
3. `RoundCompleteAdapter` 将每个词的单词和释义绑定到 `ListView` 行；每词只展示一次，底部按钮返回首页。

**关键方法：**
- `StudyActivity.launchRoundComplete()`：完成页跳转。
- `RoundCompleteActivity`、`RoundCompleteAdapter`：完成清单加载与显示。
- `MasteryQueue.getAllEntries()`：按初始位置保留每个词一次。

**边界与异常：** 完成页没有继续学习或重新排队操作；“确认知道”才会把词列入完成，前面答错不影响最终每词一次的清单；100 条时依赖 ListView 复用避免过多子 View。

**验证证据：** `RoundCompleteListInstrumentedTest` 验证 100 条清单加载、滚动到底和子 View 数小于数据量；模拟器演示 5 词按 `a/abandon/ability/able/abnormal` 初始顺序显示。

### Q11. 保存失败或页面销毁时 `StudyActivity` 怎样恢复可操作状态？用了哪些方法？

**功能目标：** 异常不会把用户卡在“保存中”，也不会错误推进到下一词。

**实现步骤：**
1. `beginSaving()` 把 `state` 从当前评审状态改为 `SAVING`，把原状态保存到 `stateBeforeSaving`，禁用所有按钮。
2. 后台异常回调调用 `handleSaveFailure()`：恢复 `stateBeforeSaving`，调用 `showReviewControls()` 重新启用按钮，并显示 `study_save_failed` Toast。
3. `onDestroy()` 递增 `operationRequestId`、关闭 `databaseExecutor`、移除主线程回调，使晚到的网络／数据库结果不再操作已销毁页面。

**关键方法：**
- `StudyActivity.beginSaving()`、`handleSaveFailure()`、`showReviewControls()`。
- `StudyActivity.onDestroy()`、`isCurrentRequest()`。
- `LearningRepository` 的事务回滚保证失败不留下半条记录。

**边界与异常：** 保存失败后停留在当前词当前选择（已展示的释义仍可继续），不会假装成功跳到下一词；页面被系统杀掉后从数据库重新加载当前队首。

**验证证据：** `LearningRepositoryInstrumentedTest` 的事务失败与旧提交测试；模拟器强停恢复；`StudyActivity` 的 `stateBeforeSaving` 路径可在源码核对。

### Q12. 掌握式学习的规则和页面测试怎样组织？用了哪些测试方法？

**功能目标：** 用纯规则单测和真实 SQLite／Activity 仪器测试覆盖队列、事务和异常。

**实现步骤：**
1. `MasteryQueueTest` 测初始排序、去重、错误移队尾、确认移除和完成状态；`WrongCountRulesTest` 测加一、确认不变和非法负数。
2. `LearningRepositoryInstrumentedTest` 在真实 SQLite 上测活动轮复用、错误／确认事务、旧提交拒绝、每日统计和跨书隔离。
3. 页面和性能路径由模拟器、`RoundCompleteListInstrumentedTest` 及页面重建操作验证。

**关键方法：**
- `MasteryQueueTest`、`WrongCountRulesTest`：纯 Java 规则。
- `LearningRepositoryInstrumentedTest`：活动轮与事务。
- `RoundCompleteListInstrumentedTest`：完成清单性能。

**边界与异常：** 单元测试不等于页面像素测试；页面状态与模拟器实测仍需结合检查，所有测试数量与版本以当前报告为准（JUnit 12 类／51 项、仪器测试 12 类／35 项）。

**验证证据：** `.\gradlew.bat testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug` 全部通过；当前报告的 JUnit 为 12 个测试类／51 项，仪器测试为 12 个测试类／35 项。
