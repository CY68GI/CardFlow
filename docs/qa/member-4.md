# 成员4答疑：首页看板与设置

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共题：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）
> 回答格式：一句话回答 → 代码实现 → 边界与异常 → 验证证据

## 负责范围

首页连续天数、当前词书进度、预计剩余天数、今日已学与已背状态，设置中修改词书／每日数量，以及目标调整后的完成重算。

**主要代码：** `DailyLearningCalculator`、`LearningRepository.getHomeDashboardState()/getCompletedDates()/reconcileDailyCompletion()`、`MainActivity.setupSettingsListeners()/reconcileDailyGoal()/refreshCurrentBookState()/applyDashboard()`、`HomeDashboardState`、`BookLearningSummary`、`TodayBookState`。

## 问答

### Q1. 你负责什么？

**一句话回答：** 我负责首页看板和设置，把词书进度、连续学习、预计天数和今日状态算清楚，并处理修改词书或每日目标后的结果。
**代码实现：** 首页是用户每天打开应用最先看到的学习反馈；设置决定当前词书和每天的目标，所以两者要使用同一套数据口径。
**验证证据：** `DailyLearningCalculator`、`LearningRepository` 首页与重算方法、`MainActivity` 首页／设置方法。
**边界与异常：** 首页只读取已保存统计，不负责首次掌握写入；掌握与每日已学计数由成员3确认知道时写入。

### Q2. 你具体写了哪里？

**一句话回答：** 我主要写了 `DailyLearningCalculator` 的天数和完成规则、`LearningRepository` 的首页快照与目标重算，以及 `MainActivity` 的设置监听和 `applyDashboard()`。
**代码实现：** 连续天数由 `computeStreak()` 倒推，预计天数由 `estimatedDays()` 向上取整；设置改目标后由 `reconcileDailyCompletion()` 只补记今天且不撤销历史完成。
**验证证据：** 第 6 章 `DailyLearningCalculator` 证据卡和相关仪器测试名称。
**边界与异常：** 设置改目标不改词书内容与已有活动轮大小；统计页面展示由成员6负责，但复用同一口径。

### Q3. 怎么证明有效？

**一句话回答：** 纯 Java 测试覆盖天数公式和完成条件，仪器测试覆盖跨书去重、首页刷新和目标调高／调低，现场能看到 0→5、908→907、今日未背→今日已背。
**代码实现：** 在 CET4／每日 5 词完成一轮后，首页实时显示 5 个已掌握、约 907 天、连续 1 天和今日已背，并出现只读复习入口。
**验证证据：** `DailyLearningCalculatorTest`、首页与目标调整仪器测试、D3／D10。
**边界与异常：** 连续天数为全局口径，今日／累计／七天趋势为当前词书口径，回答时不能混用。

### Q4. 预计剩余天数怎么算，为什么从 908 变成 907？

**一句话回答：** 用剩余未掌握词数除以每日目标并向上取整；4540÷5=908，掌握 5 个后剩 4535，4535÷5=907。
**代码实现：** `estimatedDays()` 用整数安全公式 `(remaining + dailyGoal - 1L) / dailyGoal`，先判断 `remaining<=0` 返回 0；`BookLearningSummary.getRemainingCount()` 等于总词数减已掌握数。
**验证证据：** `DailyLearningCalculator.estimatedDays()`、`BookLearningSummary` 和 `DailyLearningCalculatorTest`。
**边界与异常：** 这是按当前目标匀速完成的估算，不预测未来是否会漏学；改成新目标后值会跟着变化。

### Q5. 连续学习天数为什么跨两本词书，却不会重复计算同一天？

**一句话回答：** `getCompletedDates()` 从所有词书的每日完成记录取不同日期，`computeStreak()` 用集合倒推连续日期，同一天两本书都完成也只算一个日期。
**代码实现：** 今天已完成就从今天向前查；今天没完成但昨天完成，仍从昨天算已有连续；若今天和昨天都没完成则 0；倒推遇到缺失日期停止。比如周一、周二完成，周三没学，周四今天完成时连续为 1。
**验证证据：** `LearningRepository.getCompletedDates()`、`DailyLearningCalculator.computeStreak()`、`queriesAggregateAcrossBooksAndDeduplicateStreakDates`。
**边界与异常：** 如果去掉 SQL `DISTINCT` 和集合去重，同一天两本书都完成会被重复计数，这是压力追问中要指出的风险。

### Q6. 怎样算“今日已背”？只学了一部分算不算？

**一句话回答：** 当天首次掌握的不同词数达到每日目标就算；或者把整本词书最后的词全部学完，即使不足每日目标也算当天完成。
**代码实现：** `isDayCompleted(learnedCount,dailyGoal,bookFinished)` 返回 `bookFinished || learnedCount >= dailyGoal`，但当天必须至少有一个已学词才触发；`applyDailyCompletionIfEligible()` 把 `completed=1`、完成时目标和完成时间写入 `daily_book_stats`。
**验证证据：** `DailyLearningCalculator.isDayCompleted()`、`LearningRepository.applyDailyCompletionIfEligible()`、`finishingWholeBookCompletesDayBelowGoal`。
**边界与异常：** 同一天两本词书的已学数分别计算；只有连续天数和完成日期集合跨书去重。

### Q7. 把目标调低和调高分别会发生什么？

**一句话回答：** 今天尚未完成时，调低后若已学数达到新目标就立即记为已背；调高后继续按新目标判断今天，不修改任何已经完成的历史日期。
**代码实现：** 选择新值后先写偏好再调用 `reconcileDailyCompletion()`；它读取当天已有 `learned_count`，已完成为真直接不再改，未完成则按新目标重新计算是否达标。若今天早已完成，即使目标调高也保持完成。
**验证证据：** `MainActivity.setupSettingsListeners()`、`LearningRepository.reconcileDailyCompletion()`、`shouldReconcileDailyCompletion()`、`reconcileCompletionHandlesLoweringAndRaisingGoal`。
**边界与异常：** 目标调高不会把过去已经完成的日期改成未完成，这是“历史事实不回退”的设计。

### Q8. 为什么已完成日期不取消？如果删掉哪个保护会出问题？

**一句话回答：** 已完成是当天已经发生的事实；`reconcileDailyCompletion()` 先看 `alreadyCompleted`，真正的更新 SQL 又只匹配 `completed=0`，两层保护避免重新改成未完成。
**代码实现：** `shouldReconcileDailyCompletion()` 在 `alreadyCompleted`、`learnedCount==0` 时返回 false；即使进入写库分支，更新条件仍要求该日期当前未完成，所以调高目标不会把旧的 1 改回 0。
**验证证据：** `DailyLearningCalculator.shouldReconcileDailyCompletion()`、`applyDailyCompletionIfEligible()` 的 `WHERE completed=0`。
**边界与异常：** 如果当天从未完成且今天已学数仍低于新目标，今天保持“今日未背”，但已经掌握的词和今日已学数不会丢。

### Q9. 修改每日目标后，正在进行的活动轮会变大或变小吗？

**一句话回答：** 不会。`getOrCreateActiveRound()` 发现已有 `ACTIVE` 轮就直接返回，原来已经生成的 `initial_count` 和队列不变；新目标从今天完成判断开始生效，并用于下一轮。
**代码实现：** 设置页保存新 `daily_goal` 后只重算每日完成和刷新首页；活动轮仍是原队列。成员3的 `confirmKnown()` 读取当前目标判断今日完成条件，但不会重新生成当前轮。
**验证证据：** `LearningRepository.getOrCreateActiveRound()` 的已有轮分支、`reconcileDailyCompletion()` 不改学习轮、设置监听流程。
**边界与异常：** 如果需要让当前轮立刻增加或减少题量，需要另外设计队列调整；当前选择保护已开始学习的一致体验。

---

<a id="member-5"></a>
### Q10. `computeStreak()` 的“今天没完成但从昨天开始连续”边界是怎么实现的？

**一句话回答：** 先看今天是否在完成集合里；今天没有但昨天有就从昨天开始，否则连续为 0；然后每天往前连续计数，遇到缺口立即停止。

**代码实现：**
- `DailyLearningCalculator.computeStreak(Set<LocalDate> completedDates, LocalDate today)` 先用 `Objects.requireNonNull` 校验参数。
- 起始日选择：`completedDates.contains(today)` 用今天；否则 `completedDates.contains(today.minusDays(1))` 用昨天；都没有直接返回 0。
- 循环 `while (completedDates.contains(cursor)) { streak++; cursor = cursor.minusDays(1); }`；`LearningRepository.getCompletedDates()` 从 `daily_book_stats` 查询全部 `completed=1` 日期并去重，首页展示的是全局连续天数。

**边界与异常：** 今天和昨天都没有完成时返回 0；中间断一个自然日就在该日停止，不跳过缺口；跨词书同一日期先去重，不会算两天。

**验证证据：** `DailyLearningCalculatorTest` 覆盖今天完成、仅昨天完成、漏一天归零等边界；`LearningRepositoryInstrumentedTest.queriesAggregateAcrossBooksAndDeduplicateStreakDates` 验证跨书日期去重和全局连续。

### Q11. `estimatedDays()` 和 `newRoundSize()` 的边界公式是什么？

**一句话回答：** `estimatedDays()` 用 `(remaining + dailyGoal - 1L) / dailyGoal` 向上取整，剩余不大于 0 返回 0；`newRoundSize()` 取 `min(unseenCount, dailyGoal)`，未学不大于 0 返回 0；两者都要求目标为正。

**代码实现：**
- `DailyLearningCalculator.requirePositiveGoal()` 在 `dailyGoal <= 0` 时抛 `IllegalArgumentException`。
- `estimatedDays(int remaining, int dailyGoal)` 使用 `long`：`if (remaining <= 0) return 0; return (int) (((long) remaining + dailyGoal - 1L) / dailyGoal);`。
- `newRoundSize(int unseenCount, int dailyGoal)` 返回 `unseenCount <= 0 ? 0 : Math.min(unseenCount, dailyGoal)`；首页预计天数按当前词书剩余数，新轮规模按当时未学数计算。

**边界与异常：** `long` 计算避免整数溢出；整本完成时返回 0 并显示“词书已完成”；未学数量不足目标时新轮只取实际剩余数量。

**验证证据：** `DailyLearningCalculatorTest` 覆盖向上取整、已完成返回 0、非法目标与 `newRoundSize` 边界；模拟器初始 4540／5 显示 908 天，掌握 5 个后显示 907 天。

### Q12. 调低或调高每日目标时，已完成／未完成日期在 `reconcileDailyCompletion()` 中怎样分支？

**一句话回答：** 已完成日期永远不取消；今天已学 0 也不改；未完成且已学达到新目标或整本完成时补记 `completed=1`，否则保持未完成；活动轮大小不变。

**代码实现：**
- `MainActivity.reconcileDailyGoal()` 先保存新 `daily_goal`，再调用 `LearningRepository.reconcileDailyCompletion(bookId,today,newGoal)`，随后刷新首页与统计。
- `reconcileDailyCompletion()` 在事务中读取当天 `daily_book_stats`，调用 `DailyLearningCalculator.shouldReconcileDailyCompletion(alreadyCompleted, learnedCount, dailyGoal, bookFinished)`；该方法在 `alreadyCompleted || learnedCount == 0` 时返回 false，否则返回 `isDayCompleted(...)`。
- `applyDailyCompletionIfEligible()` 的 `UPDATE daily_book_stats SET completed=1, goal_at_completion=?, completed_at=? WHERE book_id=? AND study_date=? AND completed=0` 只把 0 改 1，绝不反向写 0；`isDayCompleted()` 条件是 `bookFinished || learnedCount >= dailyGoal`。

**边界与异常：** 已存在的 `ACTIVE` 轮不会因目标调整改变 `initial_count`；新目标只影响完成判断、预计天数和后续新轮；`goal_at_completion` 记录完成当时使用的目标。

**验证证据：** `DailyLearningCalculatorTest` 覆盖 `shouldReconcileDailyCompletion` 与 `isDayCompleted`；`LearningRepositoryInstrumentedTest.reconcileCompletionHandlesLoweringAndRaisingGoal` 验证调低可补记、调高不取消已完成。

