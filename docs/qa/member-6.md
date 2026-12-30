# 成员6答疑：学习统计中心

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共题：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）
> 回答格式：一句话回答 → 代码实现 → 边界与异常 → 验证证据

## 负责范围

统计页指标汇总、当前词书与全局口径、近 7 天柱状图、百分比与柱高计算、统计只读刷新和失败重试。

**主要代码：** `StatisticsCalculator`、`LearningStatisticsRepository`、`LearningStatisticsSnapshot`、`DailyLearnedPoint`、`MainActivity.refreshStatistics()/applyStatistics()/renderStatisticsChart()/isCurrentStatisticsRequest()`。

## 问答

### Q1. 你负责什么？

**一句话回答：** 我负责学习统计中心的数据汇总、七天柱状图和只读刷新，让用户看到当前词书进度以及全局连续学习情况。
**代码实现：** 统计不是重新计算另一套业务事实，而是复用首页和数据库已有记录，用统一口径展示；同时明确说明没有数据支撑的指标不显示。
**验证证据：** `StatisticsCalculator`、`LearningStatisticsRepository` 和 `MainActivity` 统计方法。
**边界与异常：** 统计只读，不写自己的数据表，也不重复维护首页算法；掌握、错误和每日数据由其他模块写入。

### Q2. 你具体写了哪里？

**一句话回答：** 我主要写了 `StatisticsCalculator` 的百分比、七天窗口和柱高算法，`LearningStatisticsRepository.getStatistics()` 的聚合查询，以及 `MainActivity.renderStatisticsChart()` 的七列 View。
**代码实现：** 仓库汇总掌握、错误、完成天数、今日状态和全局连续；纯 Java 计算器处理窗口与缩放；页面用请求号和回调更新统计卡和柱状图。
**验证证据：** 第 6 章统计计算器和统计仓库证据卡。
**边界与异常：** 正确率、学习时长和跨书排行未实现，因为数据库没有逐次作答事件，不能从累计错误反推。

### Q3. 怎么证明有效？

**一句话回答：** 纯 JUnit 验证七天与缩放边界，仪器测试验证真实数据库指标、只读快照、学习后刷新、换书刷新和失败重试；现场显示 5 个已掌握、累计答错 2、今日柱为 5。
**代码实现：** 只读测试在打开统计前后对学习表与偏好取完整字符串，必须完全一致；刷新测试先完成学习再进入统计，状态由 0 变为实际值。
**验证证据：** `StatisticsCalculatorTest`、`LearningStatisticsRepositoryInstrumentedTest`、`LearningStatisticsActivityInstrumentedTest`、D13。
**边界与异常：** 测试覆盖指标口径和失败重试，不把统计页测试说成性能基准或跨设备测试报告。

### Q4. 统计页哪些指标只看当前词书，哪些看全部词书？

**一句话回答：** 掌握数／总数、完成百分比、累计答错、累计完成天数、今日已学／已背和七天趋势都按当前词书；连续学习天数按所有词书去重后的完成日期计算。
**代码实现：** 统计卡顶部明确显示“当前词书：CET4／CET6”；`queryTotalWrongCount`、`queryCompletedDays`、`queryDailyLearnedCounts` 都以 `bookId` 过滤，而 `getCompletedDates()` 不带词书条件，交由集合去重后算连续。
**验证证据：** `LearningStatisticsRepository.getStatistics()` 与各查询 SQL。
**边界与异常：** 切换词书后大多数指标会重算，但全局连续天数可能保持不变，因为它看所有词书的完成事实。

### Q5. 为什么统计页不显示正确率？是不是漏做了？

**一句话回答：** 不是漏做，而是现有数据只有累计答错次数、掌握事实和每日已学数量，没有记录每一次作答的总次数和答对事件，算不出可信分母。
**代码实现：** 例如一个词反复答错三次后确认，`wrong_count=3` 只代表历史错误；数据库不知道它中间答对过几次、是否在拼写中答对过。强行用掌握数减错误或用 100% 减错误率都会造指标。
**验证证据：** `word_learning` 字段只有 `wrong_count`、`last_wrong_at` 和掌握日期；统计快照没有正确率字段。
**边界与异常：** 未来若记录每次 `attempt` 的题型、结果和时间，才适合扩展正确率、正确次数、学习时长等统计。

### Q6. 七天柱状图怎样生成，为什么不会出现除以零？如果删掉哪一行会出问题？

**一句话回答：** `recentSevenDays()` 固定从今天往前六天逐日补值；`barScaleMaximum()` 返回 `Math.max(1,最大值)`，所以全零时缩放分母至少为 1；删掉这个至少为 1 的保护就可能除零。
**代码实现：** `barHeight()` 用 `long scaled = value * maxBarHeight / scaleMaximum`，并限制不超过最大高度；`renderStatisticsChart()` 为每个点创建一列，直接显示数值和日期。全零测试期望七个 `0`，不会空白也不崩溃。
**验证证据：** `StatisticsCalculator.recentSevenDays()`、`barScaleMaximum()`、`barHeight()`、`MainActivity.renderStatisticsChart()`、`StatisticsCalculatorTest`。
**边界与异常：** 柱高是相对七天最大值的视觉比例，不是百分比刻度；图表没有第三方库、坐标轴或横滑历史。

### Q7. 怎样证明统计页真的是只读？它读取失败时会不会卡住底栏？

**一句话回答：** 仪器测试对打开统计前后的四张学习表与三项偏好做字符串快照，必须完全相等；失败时只显示重试，底部导航仍可切到其它页面。
**代码实现：** 快照涵盖 `word_learning`、`learning_rounds`、`learning_round_items`、`daily_book_stats`；页面首次进入、切到搜索再回首页后比较仍一致。失败回调 `showStatisticsFailure()` 显示重试按钮和错误文案，不锁底部导航。
**验证证据：** `LearningStatisticsActivityInstrumentedTest.fourTabNavigationAndFreshUserZeroStatisticsAreReadOnly`、`statisticsLoadFailureShowsRetryAndKeepsBottomNavigationUsable`。
**边界与异常：** 只读证明来自代码只调用查询和实际快照，不是只凭界面上没有“保存”按钮。

### Q8. 统计页和首页会不会出现两个不同的今日状态或连续天数？

**一句话回答：** 不会，因为统计仓库直接复用 `LearningRepository.getTodayBookState()` 和 `DailyLearningCalculator.computeStreak(getCompletedDates(), today)`，没有另写一套规则。
**代码实现：** 掌握数和总词数也来自同一个 `getBookLearningSummary()`；新增的查询只有当前书错误总和、完成天数和七天已学数。接口设计上让同一事实只有一个计算入口。
**验证证据：** `LearningStatisticsRepository.getStatistics()` 前几行直接调用 `LearningRepository` 的公开方法。
**边界与异常：** 统计页和首页刷新时机不同，但读取的都是同一数据库快照；返回前台或重新进入都会重读。

### Q9. “累计完成天数”和“连续学习天数”有什么区别，为什么可能不同？

**一句话回答：** 累计完成天数是当前词书历史上所有已完成自然日的总数；连续学习天数是截至今天或昨天、跨词书去重后没有中断的连续天数。
**代码实现：** 例如本周完成 CET6 三天但中间漏了一天，累计完成天数仍包含这三天；连续天数到断点就停止。若两本词书同一天都完成，累计完成天数各自各算一条，而连续只算一个日期。
**验证证据：** `queryCompletedDays()` 的 current book `COUNT(*)` 与 `getCompletedDates()+computeStreak()` 的全局去重。
**边界与异常：** 两者都不计算“正确率”或学习时长；不要混用名称。

---

<a id="member-7"></a>
### Q10. 当前词书的“累计答错”和“累计完成天数”分别怎么查？

**一句话回答：** `queryTotalWrongCount(bookId)` 对当前书词条左连接 `word_learning` 求 `SUM(COALESCE(wrong_count,0))`；`queryCompletedDays(bookId)` 统计当前书 `daily_book_stats.completed=1` 的行数，两者都由 `getStatistics()` 放进只读快照。

**代码实现：**
- `LearningStatisticsRepository.queryTotalWrongCount()` 以 `words LEFT JOIN word_learning` 聚合当前 `book_id`，用 `COALESCE(wl.wrong_count, 0)` 让未学习词贡献 0。
- `queryCompletedDays()` 用 `COUNT(*)` 统计 `daily_book_stats` 中 `book_id=? AND completed=1` 的行数；`queryDailyLearnedCounts()` 只查今天和前六天。
- `getStatistics(bookId,today,dailyGoal)` 复用 `LearningRepository.getBookLearningSummary()`、`getTodayBookState()`、`getCompletedDates()`，生成 `LearningStatisticsSnapshot(summary,todayState,totalWrongCount,completedDays,recentDays,streakDays)`，读取使用 `getReadableDatabase()`。

**边界与异常：** “累计答错”是当前书全部历史错误次数之和，不是答错词数；“累计完成天数”按当前词书，连续天数是跨书全局，两者不能混用。

**验证证据：** `LearningStatisticsRepositoryInstrumentedTest` 覆盖空书、当前书指标与全局连续；`LearningStatisticsActivityInstrumentedTest.fourTabNavigationAndFreshUserZeroStatisticsAreReadOnly` 对数据库和偏好做前后快照证明只读。

### Q11. 近 7 天趋势的补零、比例和柱高在 `StatisticsCalculator` 里怎样保证不出错？

**一句话回答：** `recentSevenDays()` 固定生成今天及前 6 天共 7 个点，缺失日期补 0；`barScaleMaximum()` 至少返回 1；`barHeight()` 用 `long` 算比例，全零时柱高为 0。

**代码实现：**
- `StatisticsCalculator.recentSevenDays(LocalDate today, Map<LocalDate,Integer> countsByDate)` 循环 `offset = 6..0`，取 `today.minusDays(offset)` 的值，缺失用 0，返回 7 个 `DailyLearnedPoint`。
- `completionPercent(mastered,total)` 对 `total == 0` 返回 0，否则 `Math.round(mastered * 100.0 / total)`；`barScaleMaximum(points)` 返回 `Math.max(1, 七天最大值)`。
- `barHeight(value, scaleMaximum, maxBarHeight)` 校验正数后使用 `(int) ((long) value * maxBarHeight / scaleMaximum)`；`MainActivity.renderStatisticsChart()` 通过 `resolveThemeColor(android.R.attr.colorPrimary, Color.DKGRAY)` 取当前主题主色，动态添加 7 列数字、柱和日期。

**边界与异常：** 全零仍显示 7 个数字和日期、柱高 0；最大值为 0 不会除零；非法范围由 calculator 抛 `IllegalArgumentException`。

**验证证据：** `StatisticsCalculatorTest` 覆盖七天顺序、补零、全集最大值、柱高比例、整除与全零；`LearningStatisticsActivityInstrumentedTest` 验证界面刷新与指标显示。

### Q12. 统计刷新是异步的，页面怎样避免把旧词书或旧数据覆盖到当前页面？

**一句话回答：** 每次 `refreshStatistics()` 递增 `statisticsRequestId` 并记录请求时的 `bookCode`、`dailyGoal`；回调必须通过 `isCurrentStatisticsRequest()` 的全部条件才能写 UI，否则丢弃结果；跨天时重新发起刷新。

**代码实现：**
- `MainActivity.refreshStatistics()` 取当前 `selected` 词书，令 `requestId = ++statisticsRequestId`，记录 `bookCode/bookId/dailyGoal/today`，显示 loading 后在 `databaseExecutor` 调用 `LearningStatisticsRepository.getStatistics(bookId,today,dailyGoal)`。
- 主线程回调先检查 `isCurrentStatisticsRequest(requestId,bookCode,dailyGoal)`：请求号一致、`currentPage == PAGE_STATISTICS`、偏好中词书／目标未变、Activity 未 finishing／destroyed；如果 `today != LocalDate.now()` 则重新 `refreshStatistics()` 而不显示旧快照。
- `applyStatistics(snapshot)` 只在检查通过后绑定文本和图表；异常回调也只在当前请求时调用 `showStatisticsFailure()`，显示重试按钮但底栏仍可切换。

**边界与异常：** 快速切词书／目标、离开统计页或退出时，旧请求结果被丢弃；失败时 `statisticsContent` 隐藏、`statisticsRetryButton` 可见，`showStatisticsFailure()` 不阻塞底栏。

**验证证据：** `LearningStatisticsActivityInstrumentedTest` 的 `statisticsRefreshesAfterStudyAndSwitchesBook`、`statisticsLoadFailureShowsRetryAndKeepsBottomNavigationUsable`、`fourTabNavigationAndFreshUserZeroStatisticsAreReadOnly` 覆盖刷新、失败重试和只读。

