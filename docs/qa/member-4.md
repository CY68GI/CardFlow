# 成员4答疑：首页看板与设置

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共答疑：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）

## 负责功能概述

- **负责功能：** 首页连续学习天数、当前词书掌握进度、预计剩余天数、今日已学／已背、开始学习与复习入口，以及设置页修改词书和每日目标后的完成状态重算。
- **功能作用：** 把数据库中的掌握与每日统计转换成首页可读状态，并确保用户调整每日目标时既不丢失已完成日期，也能正确处理今天是否达标。
- **主要负责文件：** `DailyLearningCalculator.java`、`LearningRepository.java`、`MainActivity.java`、`HomeDashboardState.java`、`BookLearningSummary.java`、`TodayBookState.java`。
- **核心类与方法：** `DailyLearningCalculator.computeStreak()`／`estimatedDays()`／`newRoundSize()`／`isDayCompleted()`／`shouldReconcileDailyCompletion()`，`LearningRepository.getHomeDashboardState()`／`getBookLearningSummary()`／`getTodayBookState()`／`getCompletedDates()`／`reconcileDailyCompletion()`，`MainActivity.setupSettingsListeners()`／`reconcileDailyGoal()`／`refreshCurrentBookState()`／`applyDashboard()`。
- **共享边界：** 本成员负责首页展示与目标重算规则；首次掌握与今日已学写入由成员3在 `confirmKnown()` 中执行，统计页对同一口径的展示由成员6负责。

## 功能实现答疑

### Q1. 首页看板数据怎样汇总？用了哪些方法？

**功能目标：** 一次刷新得到连续天数、当前词书进度、今日状态和按钮状态。

**实现步骤：**
1. `MainActivity.refreshCurrentBookState()`／`onResume()` 读取当前词书、当天本地日期和 `AppPreferences.getDailyGoal()`。
2. 后台调用 `LearningRepository.getHomeDashboardState(bookId, today, dailyGoal)`。
3. 仓库分别调用 `getBookLearningSummary()`、`getTodayBookState()`、`getCompletedDates()` 与 `DailyLearningCalculator.computeStreak()`，组装 `HomeDashboardState` 返回主线程。

**关键方法：**
- `LearningRepository.getHomeDashboardState()`：首页数据聚合入口。
- `getBookLearningSummary()`／`getTodayBookState()`／`getCompletedDates()`：三个查询来源。
- `MainActivity.applyDashboard()`：把结果绑定到首页控件。

**边界与异常：** 首页不缓存第二份统计数据，每次刷新重新读取 SQLite；读取时使用只读数据库，不改变学习状态。

**验证证据：** 模拟器完成 5 词后首页由 0／4540、908 天、今日未背更新为 5／4540、907 天、今日已背；`LearningRepositoryInstrumentedTest.homeDashboardTracksMasteryTodayStatusAndActiveRound` 覆盖汇总路径。

### Q2. 当前词书掌握进度怎样查询？用了哪些表和方法？

**功能目标：** 显示当前词书已掌握数与总词数，并计算剩余数。

**实现步骤：**
1. `LearningRepository.getBookLearningSummary(bookId)` 使用 `words LEFT JOIN word_learning` 连接当前词书全部词条。
2. SQL 统计总词数以及 `wl.learned_at IS NOT NULL` 的掌握数。
3. 结果封装为 `BookLearningSummary`，其 `getRemainingCount()` 提供剩余数给首页和预计天数计算。

**关键方法：**
- `LearningRepository.getBookLearningSummary()`：当前书掌握统计。
- `BookLearningSummary.getMasteredCount()`／`getTotalCount()`／`getRemainingCount()`。
- `LearningStatisticsRepository.getStatistics()` 也会复用该方法保持口径一致。

**边界与异常：** 查询限定 `words.book_id`，不会混入另一本词书；未学习词没有 `word_learning` 行时左连接仍计入总数、不计入掌握。

**验证证据：** `LearningRepositoryInstrumentedTest` 的首页与统计测试验证当前书计数；模拟器初始 0／4540、完成后 5／4540。

### Q3. 预计剩余天数怎样计算？用了哪些方法？

**功能目标：** 用当前书剩余未掌握词数和每日目标估算还需要多少天。

**实现步骤：**
1. `LearningRepository.getHomeDashboardState()` 从 `BookLearningSummary` 取得 `remaining`，并用当前 `dailyGoal` 调用 `DailyLearningCalculator.estimatedDays()`。
2. `estimatedDays()` 校验 `dailyGoal > 0`，`remaining <= 0` 时返回 0。
3. 否则用 `((long) remaining + dailyGoal - 1L) / dailyGoal` 做向上取整，首页显示“预计还需 N 天”。

**关键方法：**
- `DailyLearningCalculator.estimatedDays()`：向上取整公式与边界处理。
- `BookLearningSummary.getRemainingCount()`：提供剩余数。
- `MainActivity.applyDashboard()`：显示“预计还需 N 天／词书已完成”。

**边界与异常：** 使用 `long` 防止加法溢出；整本完成时返回 0 并显示“词书已完成”；非法每日目标抛 `IllegalArgumentException`。

**验证证据：** `DailyLearningCalculatorTest` 覆盖向上取整、已完成和非法目标；模拟器 4540／5 得 908 天，掌握 5 个后剩余 4535 得 907 天。

### Q4. 新一轮最多取多少个词？`newRoundSize()` 怎样实现边界？

**功能目标：** 在未学词不足每日目标时只取实际剩余数量。

**实现步骤：**
1. `DailyLearningCalculator.newRoundSize(unseenCount, dailyGoal)` 先要求 `dailyGoal > 0`。
2. `unseenCount <= 0` 返回 0。
3. 否则返回 `Math.min(unseenCount, dailyGoal)`；成员3创建轮时用相同规则限制初始词数。

**关键方法：**
- `DailyLearningCalculator.newRoundSize()`：轮次规模上限。
- `MasteryQueue.selectInitialWords()`：实际截取 `dailyGoal` 个去重候选。
- `LearningRepository.getOrCreateActiveRound()`：把 `selectedWords.size()` 写入 `initial_count`。

**边界与异常：** 目标大于剩余未学词时不会因为候选不足报错；若没有未学词，`getOrCreateActiveRound()` 返回 null，首页由成员3／4的处理逻辑显示没有更多可学习词。

**验证证据：** `DailyLearningCalculatorTest` 覆盖未学数小于／大于目标与 0 边界；`MasteryQueueTest` 验证候选不足目标时的截取结果。

### Q5. 连续学习天数怎样计算并跨词书去重？用了哪些方法？

**功能目标：** 首页显示所有词书合并后的连续完成天数，同一天两本书只算一天。

**实现步骤：**
1. `LearningRepository.getCompletedDates()` 查询 `daily_book_stats` 中 `completed=1` 的日期，并用 `DISTINCT` 和 `Set<LocalDate>` 去重。
2. `DailyLearningCalculator.computeStreak(completedDates, today)` 若今天已包含则从今天倒推；否则若昨天包含则从昨天倒推；都不包含返回 0。
3. 用 `while (completedDates.contains(cursor))` 连续计数，遇缺失日期停止。

**关键方法：**
- `LearningRepository.getCompletedDates()`：跨书完成日期去重。
- `DailyLearningCalculator.computeStreak()`：今天／昨天起点和连续循环。
- `MainActivity.applyDashboard()`：显示“连续学习 N 天”。

**边界与异常：** 今天未完成但昨天完成时保留已有连续天数；中间断一天则从缺口截断；跨书同日完成不会重复计数。

**验证证据：** `DailyLearningCalculatorTest` 覆盖今天完成、只有昨天完成、漏一天归零；`LearningRepositoryInstrumentedTest.queriesAggregateAcrossBooksAndDeduplicateStreakDates` 验证跨书去重。

### Q6. 今日是否已背怎样判定？只学了一部分算不算？

**功能目标：** 当天达到目标或整本词书学完时才把今日状态标记为已背。

**实现步骤：**
1. `LearningRepository.getDailyBookStats()`／`getTodayBookState()` 读取当前词书当天的 `learned_count` 和 `completed`。
2. `DailyLearningCalculator.isDayCompleted(learnedCount, dailyGoal, bookFinished)` 返回 `bookFinished || learnedCount >= dailyGoal`。
3. 在 `confirmKnown()` 或目标重算事务中调用 `applyDailyCompletionIfEligible()`，满足条件才把 `daily_book_stats.completed` 写为 1。

**关键方法：**
- `DailyLearningCalculator.isDayCompleted()`：完成条件纯规则。
- `LearningRepository.applyDailyCompletionIfEligible()`：写 `completed=1`、`goal_at_completion`、`completed_at`。
- `LearningRepository.getTodayBookState()`：生成首页今日状态快照。

**边界与异常：** 只学了一部分且未学完整本书，`learned_count < dailyGoal` 时为未背；当天 `learned_count` 达到目标才记已背；学习数量按当天首次确认掌握的不同词累计。

**验证证据：** `DailyLearningCalculatorTest` 覆盖达标／未达标／整本完成；`LearningRepositoryInstrumentedTest` 验证学习 5 词后今日状态从未背变为已背。

### Q7. 每日完成记录怎样写入和防止重复覆盖？用了哪些方法？

**功能目标：** 当当天首次达到完成条件时写入一次完成事实，不重复改写已完成记录。

**实现步骤：**
1. 首次确认新掌握词时，`LearningRepository.incrementDailyLearnedCount()` 在 `daily_book_stats` 中保证当天当前书统计行存在并递增 `learned_count`。
2. `applyDailyCompletionIfEligible()` 先检查 `learnedCount > 0` 且 `isDayCompleted()` 为真。
3. 用 `UPDATE daily_book_stats SET completed=1, goal_at_completion=?, completed_at=? WHERE book_id=? AND study_date=? AND completed=0` 只更新未完成行。

**关键方法：**
- `LearningRepository.incrementDailyLearnedCount()`：每日已学数累加。
- `applyDailyCompletionIfEligible()`：完成标记更新 SQL。
- `DailyLearningCalculator.isDayCompleted()`：更新前条件。

**边界与异常：** `completed=0` 条件意味着已完成日期不会被再次改写或反向清零；没有首次掌握的新词时不会增加已学数。

**验证证据：** `LearningRepositoryInstrumentedTest.confirmKnownPersistsMasteryDailyStatsAndCompletesRound` 验证确认事务更新；`reconcileCompletionHandlesLoweringAndRaisingGoal` 验证已完成不会被取消。

### Q8. 设置页修改词书和每日目标怎样监听并保存？用了哪些方法？

**功能目标：** 用户在设置页改动选项后立即写偏好并刷新当前书、首页和统计。

**实现步骤：**
1. `MainActivity.setupSettingsListeners()` 注册 `settingsBookGroup` 的 `OnCheckedChangeListener` 与 `settingsDailyGoalSpinner` 的 `OnItemSelectedListener`。
2. 词书变更时调用 `findBookByCheckedId()`，通过 `appPreferences.setSelectedBookCode()` 保存，再刷新搜索、统计、练习候选和首页。
3. 目标变更时从 `DailyGoalOptions.values().get(position)` 取值，调用 `appPreferences.setDailyGoal(value)`，再调用 `reconcileDailyGoal(value)`。

**关键方法：**
- `MainActivity.setupSettingsListeners()`：设置页监听器。
- `AppPreferences.setSelectedBookCode()`／`setDailyGoal()`：持久化。
- `MainActivity.reconcileDailyGoal()`：目标变更后的重算入口。

**边界与异常：** `updatingSettingsBookGroup` 防止程序初始化时误触发保存；只有位置合法且值不同才保存，非法位置回退默认。

**验证证据：** 模拟器在设置页切 CET6 或改 5／10 后重启仍生效；`AppPreferencesTest` 验证合法写入与读取回退。

### Q9. 调低或调高每日目标时怎样重算今日完成状态？用了哪些方法？

**功能目标：** 保持历史完成事实不变，同时根据新目标重新判断今天是否达到完成条件。

**实现步骤：**
1. `MainActivity.reconcileDailyGoal(newGoal)` 在设置保存后调用 `LearningRepository.reconcileDailyCompletion(bookId, today, newGoal)`。
2. `reconcileDailyCompletion()` 在事务中读出当天 `daily_book_stats`，调用 `DailyLearningCalculator.shouldReconcileDailyCompletion(alreadyCompleted, learnedCount, newGoal, bookFinished)`。
3. 只有未完成、已学数大于 0 且满足 `isDayCompleted()` 时才 `applyDailyCompletionIfEligible()`；已完成或已学为 0 均不改。

**关键方法：**
- `MainActivity.reconcileDailyGoal()`：调用重算。
- `LearningRepository.reconcileDailyCompletion()`：事务重算。
- `DailyLearningCalculator.shouldReconcileDailyCompletion()`：是否进入更新分支。

**边界与异常：** 调低目标后昨天未完成但今天达到新目标会补记；调高目标不会取消 `completed=1`；`goal_at_completion` 保留完成当时目标。

**验证证据：** `DailyLearningCalculatorTest` 覆盖 `shouldReconcileDailyCompletion`；`LearningRepositoryInstrumentedTest.reconcileCompletionHandlesLoweringAndRaisingGoal` 验证调低、调高两个方向。

### Q10. 首页何时刷新并怎样显示“开始学习／复习”按钮？用了哪些方法？

**功能目标：** 每次回到首页、完成学习或修改设置后显示最新进度，并在今日已背后显示只读复习入口。

**实现步骤：**
1. `MainActivity.onResume()`、`showMainPage(PAGE_HOME)`、学习完成返回和设置变更后调用 `refreshCurrentBookState()`。
2. 后台读取 `getHomeDashboardState()`，主线程 `applyDashboard(book, dashboard)` 绑定文字。
3. `applyDashboard()` 根据 `dashboard.isTodayCompleted()` 设置 `reviewButton` 可见性和可用状态；点击“复习”由 `openReview()` 启动 `ReviewActivity`。

**关键方法：**
- `MainActivity.refreshCurrentBookState()`：刷新调度。
- `MainActivity.applyDashboard()`：展示和按钮状态绑定。
- `MainActivity.openReview()`：只读复习入口跳转。

**边界与异常：** 今日未背时“复习”隐藏；已完成时显示“复习”；词书全部掌握且无活动轮时“开始学习”禁用并提示没有更多可学习词，已有活动轮或未学完时仍可进入。

**验证证据：** 模拟器初始首页只显示“开始学习”，完成 5 词后出现“复习”；`LearningRepositoryInstrumentedTest.homeDashboardTracksMasteryTodayStatusAndActiveRound` 验证今日状态和活动轮。

### Q11. 修改每日目标后活动轮大小不变怎么实现？代码用了哪些方法？

**功能目标：** 不让历史轮次因目标调整突然增删单词，避免已展示队列与数据库不一致。

**实现步骤：**
1. `LearningRepository.getOrCreateActiveRound(bookId, dailyGoal)` 事务开始先调用 `findActiveRound(db, bookId)`。
2. 找到 `ACTIVE` 轮时立即返回已有轮，不重新执行 `selectInitialWords()`，也不更新 `initial_count`。
3. 新目标只影响之后的 `getOrCreateActiveRound()` 新轮、首页预计天数和 `reconcileDailyCompletion()` 的今日达成判断。

**关键方法：**
- `LearningRepository.getOrCreateActiveRound()`：已有轮直接复用。
- `MasteryQueue.selectInitialWords()`／`LearningRepository.getOrCreateActiveRound()`：仅创建新轮时使用当前目标。
- `DailyLearningCalculator.estimatedDays()`：目标变化后的预计天数。

**边界与异常：** 如果没有任何活动轮，下一次开始学习才按新目标创建新轮；已经完成的轮次不受目标修改影响。

**验证证据：** `LearningRepositoryInstrumentedTest.roundCreationReusesActiveRoundAndIsolatesBooks` 验证重新进入复用原轮和原数量；`reconcileCompletionHandlesLoweringAndRaisingGoal` 验证目标重算不重建轮。

### Q12. 首页看板和目标重算的测试怎样验证？用了哪些测试方法？

**功能目标：** 覆盖公式边界、数据库汇总、目标调整和跨书去重。

**实现步骤：**
1. 纯公式测试在 `DailyLearningCalculatorTest` 中验证 `computeStreak()`、`estimatedDays()`、`newRoundSize()`、`isDayCompleted()`、`shouldReconcileDailyCompletion()`。
2. `LearningRepositoryInstrumentedTest` 在真实 SQLite 上验证首页汇总、跨书日期去重、调低／调高目标、活动轮恢复和每日统计。
3. 模拟器按“初始首页 → 完成 5 词 → 改目标／切换词书”的路径核对 UI 文本与实际数据。

**关键方法：**
- `DailyLearningCalculatorTest`：纯规则与边界测试。
- `LearningRepositoryInstrumentedTest.homeDashboardTracksMasteryTodayStatusAndActiveRound`。
- `LearningRepositoryInstrumentedTest.reconcileCompletionHandlesLoweringAndRaisingGoal`／`queriesAggregateAcrossBooksAndDeduplicateStreakDates`。

**边界与异常：** 自动化主要覆盖规则和仓库层，模拟器用来核对文案与控件状态；不把测试数量当作所有真机场景都已覆盖。

**验证证据：** 当前 JUnit 12 个测试类／51 项与仪器测试 12 个测试类／35 项全部通过，其中 `DailyLearningCalculatorTest` 和 `LearningRepositoryInstrumentedTest` 覆盖本模块关键路径。
