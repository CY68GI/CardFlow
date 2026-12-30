# 成员6答疑：学习统计中心

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共答疑：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）

## 负责功能概述

- **负责功能：** 学习统计中心的数据汇总、当前词书与全局指标口径、近 7 天趋势查询与补零、完成百分比和柱高计算、统计页动态绘图、刷新失败重试。
- **功能作用：** 把学习事实转换成可读的统计快照和七天柱状图，让用户看到当前书掌握度、累计错误、完成天数、今日状态和全局连续学习天数。
- **主要负责文件：** `StatisticsCalculator.java`、`LearningStatisticsRepository.java`、`LearningStatisticsSnapshot.java`、`DailyLearnedPoint.java`、`MainActivity.java`、`activity_main.xml`。
- **核心类与方法：** `LearningStatisticsRepository.getStatistics()`／`queryTotalWrongCount()`／`queryCompletedDays()`／`queryDailyLearnedCounts()`，`StatisticsCalculator.completionPercent()`／`recentSevenDays()`／`barScaleMaximum()`／`barHeight()`，`MainActivity.refreshStatistics()`／`applyStatistics()`／`renderStatisticsChart()`／`isCurrentStatisticsRequest()`。
- **共享边界：** 本模块只读数据库，不写掌握、活动轮、每日统计或偏好；掌握与每日已学由成员3、4写入，统计页只复用它们的方法和口径。

## 功能实现答疑

### Q1. 统计页快照怎样汇总？`getStatistics()` 用了哪些方法？

**功能目标：** 一次读取当前词书的掌握、今日状态、错误、完成天数和全局连续天数，生成不可变统计快照。

**实现步骤：**
1. `LearningStatisticsRepository.getStatistics(bookId, today, dailyGoal)` 先校验参数。
2. 通过同一个 `CardFlowDatabaseHelper` 创建 `LearningRepository(helper)`，调用 `getBookLearningSummary()`、`getTodayBookState()`、`getCompletedDates()` 和 `DailyLearningCalculator.computeStreak()`。
3. 再用 `SQLiteDatabase.getReadableDatabase()` 查询累计错误、累计完成天数和近七天每日数量，最后组装 `LearningStatisticsSnapshot(summary, todayState, streakDays, totalWrongCount, completedDays, recentDays)`。

**关键方法：**
- `LearningStatisticsRepository.getStatistics()`：统计快照装配。
- `new LearningRepository(helper)`：共享同一个数据库 helper 复用首页口径。
- `LearningRepository.getBookLearningSummary()`／`getTodayBookState()`／`getCompletedDates()`。

**边界与异常：** `bookId <= 0`、`today == null`、`dailyGoal <= 0` 抛 `IllegalArgumentException`；所有查询只看数据库，不写统计表或偏好。

**验证证据：** `LearningStatisticsRepositoryInstrumentedTest` 验证当前书指标、全局连续和空数据快照；统计页打开前后数据库／偏好快照一致。

### Q2. 当前词书掌握度和完成百分比怎样计算？用了哪些方法？

**功能目标：** 显示当前词书的已掌握数、总词数和整数完成百分比。

**实现步骤：**
1. `LearningRepository.getBookLearningSummary(bookId)` 通过 `words LEFT JOIN word_learning` 统计总词数和 `learned_at IS NOT NULL` 的掌握数。
2. `StatisticsCalculator.completionPercent(mastered, total)` 校验 `0 <= mastered <= total`，`total == 0` 返回 0。
3. 否则用 `(int) Math.round(mastered * 100.0 / total)` 返回百分比；`MainActivity.applyStatistics()` 绑定到统计文本。

**关键方法：**
- `LearningRepository.getBookLearningSummary()`：掌握／总数来源。
- `StatisticsCalculator.completionPercent()`：百分比公式和边界校验。
- `MainActivity.applyStatistics()`：显示“已掌握 X／Y”“完成 P%”。

**边界与异常：** 总词数为 0 不会除零；非法计数（负数或掌握数大于总数）抛 `IllegalArgumentException`；未掌握词不进入掌握数。

**验证证据：** `StatisticsCalculatorTest` 覆盖 0、向上向下取整、满分和非法范围；模拟器 CET4 已掌握 5 个后显示 `已掌握 5 / 4540` 与 `完成 0%`。

### Q3. 当前词书累计答错次数怎样查询？用了哪些 SQL 和方法？

**功能目标：** 统计当前词书所有词的历史 `wrong_count` 总和。

**实现步骤：**
1. `LearningStatisticsRepository.queryTotalWrongCount(db, bookId)` 以 `words w LEFT JOIN word_learning wl` 连接当前书全部词条。
2. SQL 用 `COALESCE(SUM(wl.wrong_count), 0)` 聚合，`WHERE w.book_id = ?` 限定当前书。
3. `getStatistics()` 把结果存入快照，`MainActivity.applyStatistics()` 显示 `累计答错 N 次`。

**关键方法：**
- `LearningStatisticsRepository.queryTotalWrongCount()`：当前书错误数聚合。
- `SQLiteDatabase.rawQuery()`：参数绑定当前 `bookId`。
- `LearningStatisticsSnapshot.getTotalWrongCount()`：快照取值。

**边界与异常：** 未学习词没有 `word_learning` 行时按 0 计；`Cursor` 无行会抛 `IllegalStateException`；查询只读，不会改变任何 `wrong_count` 或 `last_wrong_at`。

**验证证据：** `LearningStatisticsRepositoryInstrumentedTest` 验证空书返回 0、存在学习记录时返回当前书总和；模拟器完成 5 词并答错 1 次后统计页显示对应累计错误。

### Q4. 当前词书累计完成天数怎样查询？用了哪些方法？

**功能目标：** 只统计当前词书 `daily_book_stats` 中 `completed=1` 的日期行数。

**实现步骤：**
1. `LearningStatisticsRepository.queryCompletedDays(db, bookId)` 对 `daily_book_stats` 执行 `SELECT COUNT(*)`。
2. `WHERE book_id = ? AND completed = 1` 同时限定当前书和已完成状态。
3. 结果封装到 `LearningStatisticsSnapshot.completedDays`，由 `MainActivity.applyStatistics()` 显示。

**关键方法：**
- `LearningStatisticsRepository.queryCompletedDays()`：当前书完成天数统计。
- `LearningStatisticsSnapshot.getCompletedDays()`：快照取值。
- `MainActivity.applyStatistics()`：页面绑定。

**边界与异常：** 这是“累计完成天数”，不是全局连续天数；未完成或没有记录的日期不计数；同一日期只有一行，日期不会重复。

**验证证据：** `LearningStatisticsRepositoryInstrumentedTest` 验证空书为 0、当日完成 1 次后为 1；与 `getCompletedDates()` 的全局连续天数区分测试。

### Q5. 统计页的今日状态和全局连续天数怎样复用首页口径？

**功能目标：** 保证统计页和首页不会出现两个不同的今日已背或连续天数。

**实现步骤：**
1. `LearningStatisticsRepository.getStatistics()` 创建 `LearningRepository(helper)`，把同一个 SQLite helper 传入，避免另起一套数据库连接。
2. 调用 `getTodayBookState(bookId, today, dailyGoal)` 得到今日已学和是否已背。
3. 调用 `getCompletedDates()` 得到所有词书完成日期集合，再用 `DailyLearningCalculator.computeStreak(dates, today)` 计算全局连续天数。

**关键方法：**
- `LearningStatisticsRepository.getStatistics()`：复用仓库入口。
- `LearningRepository.getTodayBookState()`：当前书今日状态。
- `DailyLearningCalculator.computeStreak()`：全局日期集合连续计算。

**边界与异常：** 今日状态按当前词书和目标；连续天数是全词书去重口径；统计页只读，不能像首页设置那样重算或写入完成状态。

**验证证据：** `LearningStatisticsActivityInstrumentedTest` 验证学习后统计数值刷新、切换词书刷新；`StatisticsCalculatorTest` 验证连续日期规则，`queriesAggregateAcrossBooksAndDeduplicateStreakDates` 验证跨书去重。

### Q6. 近 7 天每日已学数量怎样查询？用了哪些方法？

**功能目标：** 取今天及前六天当前词书的 `learned_count`，为柱状图提供原始数据。

**实现步骤：**
1. `LearningStatisticsRepository.getStatistics()` 计算 `today.minusDays(6)` 到 `today` 的日期范围。
2. `queryDailyLearnedCounts(db, bookId, start, end)` 查询 `daily_book_stats` 中 `study_date BETWEEN ? AND ?` 的行。
3. 用 `LocalDate.parse()` 把日期字符串转成 key，存入 `Map<LocalDate,Integer>`；未出现的日期不在 map 中。

**关键方法：**
- `LearningStatisticsRepository.queryDailyLearnedCounts()`：七天范围查询。
- `CardFlowDatabaseHelper.COLUMN_STUDY_DATE`／`COLUMN_LEARNED_COUNT`：查询字段。
- `LocalDate.parse()`：日期键转换。

**边界与异常：** SQL 只查当前书且日期含首尾；没有记录的日期由 `recentSevenDays()` 补 0；`daily_book_stats` 只记录学习日，不会造出不存在的日期行。

**验证证据：** `LearningStatisticsRepositoryInstrumentedTest` 验证当前书七天窗口和空数据；模拟器完成 5 词后最后一天柱值为 5。

### Q7. `recentSevenDays()` 怎样按时间顺序生成七天并补零？

**功能目标：** 不管数据库缺多少日期，都生成固定 7 个从早到晚的学习点。

**实现步骤：**
1. `StatisticsCalculator.recentSevenDays(LocalDate today, Map<LocalDate,Integer> learnedByDate)` 用 `daysAgo = 6..0` 循环。
2. `date = today.minusDays(daysAgo)`，从 map 取数量；map 为 null 或 key 缺失时数量为 0。
3. 负数计数抛 `IllegalArgumentException`；每个 `DailyLearnedPoint(date, learnedCount)` 加入列表，最后返回 `Collections.unmodifiableList(points)`。

**关键方法：**
- `StatisticsCalculator.recentSevenDays()`：七天补零与顺序。
- `DailyLearnedPoint.getDate()`／`getLearnedCount()`：图表输入。
- `MainActivity.renderStatisticsChart()`：按点顺序绘制。

**边界与异常：** 全零数据仍返回 7 个点；今天没有记录也保留今天位置；map 中的额外日期即使存在也不会进入七天窗口。

**验证证据：** `StatisticsCalculatorTest` 验证七天顺序、末位为今天、缺失补零、全零仍 7 点；模拟器统计页显示七个 `0` 和最后一天 `5`。

### Q8. 柱状图的比例和柱高怎样计算？怎样避免除零和溢出？

**功能目标：** 把七天数量缩放为固定最大高度，同时保证非法输入和全零数据安全。

**实现步骤：**
1. `StatisticsCalculator.barScaleMaximum(points)` 遍历点取最大 `learnedCount`，返回 `Math.max(1, maximum)`；points 为 null 视为无点，点内含 null 抛异常。
2. `barHeight(value, scaleMaximum, maxBarHeight)` 先校验 `value >= 0`、`scaleMaximum >= 1`、`maxBarHeight >= 0`。
3. 用 `long scaled = (long) value * maxBarHeight / scaleMaximum`，返回 `(int) Math.min(maxBarHeight, scaled)`；`MainActivity` 传入 `dpToPx(120)` 作为最大高度。

**关键方法：**
- `StatisticsCalculator.barScaleMaximum()`：比例最大值。
- `StatisticsCalculator.barHeight()`：柱高比例和 `long` 防溢出。
- `MainActivity.dpToPx()`：像素高度换算。

**边界与异常：** 最大值至少为 1，避免全零或全空时除以 0；值为 0 时柱高为 0；非法负数或 `scaleMaximum < 1` 抛 `IllegalArgumentException`。

**验证证据：** `StatisticsCalculatorTest` 覆盖空列表、全零、最大值、等比例和边界校验；模拟器全零显示柱高 0、数据 5 显示对应的最高柱。

### Q9. 统计页七列柱状图怎样动态生成？`renderStatisticsChart()` 用了哪些视图方法？

**功能目标：** 不依赖第三方图表库，用原生 View 生成数字、柱形和日期三部分。

**实现步骤：**
1. `MainActivity.renderStatisticsChart(points)` 先 `statisticsChartContainer.removeAllViews()`；读取 `barColor = resolveThemeColor(android.R.attr.colorPrimary, Color.DKGRAY)`，计算 `maxBarHeight=dpToPx(120)`、柱宽和字体。
2. 对每个 `DailyLearnedPoint` 创建垂直 `LinearLayout` 列，依次添加数量 `TextView`、用 `FrameLayout` 承接的柱 `View`、日期 `TextView`。
3. 柱背景用 `GradientDrawable` 设置 `barColor` 和 `setCornerRadius(squareRadius)`，高度调用 `StatisticsCalculator.barHeight()`；日期用 `DateTimeFormatter.ofPattern("M/d")` 格式化，列通过 `LayoutParams(weight=1f)` 均分宽度。

**关键方法：**
- `MainActivity.renderStatisticsChart()`：动态创建七列视图。
- `MainActivity.resolveThemeColor()`：读取主题 `colorPrimary`。
- `GradientDrawable.setColor()`／`setCornerRadius()`：柱形样式。

**边界与异常：** `points` 为空时循环不执行、容器清空；颜色解析失败回退 `Color.DKGRAY`；视图数量和内容只依赖快照，不访问数据库或 Adapter。

**验证证据：** 模拟器浅色／深色主题下统计柱分别使用 `#2775B6`／`#D0BCFF`；`StatisticsCalculatorTest` 验证高度算法，主题测试验证 `colorPrimary` 解析。

### Q10. 统计页加载、失败和重试怎样管理界面状态？用了哪些方法？

**功能目标：** 进入统计页显示加载，失败可重试，失败时底栏仍可切换。

**实现步骤：**
1. `MainActivity.setupStatisticsListeners()` 把 `statisticsRetryButton` 点击绑定到 `refreshStatistics()`。
2. `refreshStatistics()` 设置统计页标题和 `showStatisticsLoading()`：显示 loading、隐藏重试和 `statisticsContent`。
3. 异步成功后 `applyStatistics(snapshot)`：绑定各指标、调用 `renderStatisticsChart()`，隐藏状态文本并显示内容；异常时 `showStatisticsFailure()` 显示失败文本和重试按钮、隐藏内容，但底栏不受影响。

**关键方法：**
- `MainActivity.setupStatisticsListeners()`：重试按钮绑定。
- `showStatisticsLoading()`／`showStatisticsFailure()`／`applyStatistics()`。
- `LearningStatisticsRepository.getStatistics()`：后台读取入口。

**边界与异常：** 失败时不清空偏好或学习数据，只隐藏统计内容并显示重试；重试重新发请求；失败状态不拦截 `BottomNavigationView`。

**验证证据：** `LearningStatisticsActivityInstrumentedTest.statisticsLoadFailureShowsRetryAndKeepsBottomNavigationUsable` 验证失败重试和底栏可切换；成功加载与刷新由其他统计仪器测试覆盖。

### Q11. 异步刷新怎样防止旧词书或旧目标的数据覆盖当前统计？

**功能目标：** 快速切换词书／目标或离开页面后，只接受最新请求的统计快照。

**实现步骤：**
1. `refreshStatistics()` 读取当前 `selected` 词书，递增 `statisticsRequestId`，记录 `requestId`、`bookCode`、`dailyGoal`、`today`，再提交后台任务。
2. 回调先调用 `isCurrentStatisticsRequest(requestId, bookCode, dailyGoal)`：检查请求号、`currentPage == PAGE_STATISTICS`、偏好中词书／目标未变、Activity 未 finishing／destroyed。
3. 若日期跨天（`today != LocalDate.now()`）则递归 `refreshStatistics()`，不把旧日期快照写入；否则才 `applyStatistics()`；异常回调也用同一检查才显示失败。

**关键方法：**
- `MainActivity.refreshStatistics()`：请求号与参数快照。
- `MainActivity.isCurrentStatisticsRequest()`：请求有效性检查。
- `MainActivity.applyStatistics()`／`showStatisticsFailure()`：仅当前请求更新 UI。

**边界与异常：** 切换词书或目标会让旧回调校验失败；离开统计页也会因 `currentPage` 不匹配丢弃；跨天时重新发起请求而不是显示昨天的七天图。

**验证证据：** `LearningStatisticsActivityInstrumentedTest.statisticsRefreshesAfterStudyAndSwitchesBook` 验证刷新和切书；测试名称与 `isCurrentStatisticsRequest()` 的请求号逻辑对应。

### Q12. 统计页的只读保证怎么实现？用了哪些测试方法？

**功能目标：** 证明统计读写分离，并覆盖空数据、切换、失败和指标口径。

**实现步骤：**
1. `LearningStatisticsRepository.getStatistics()` 只调用 `getReadableDatabase()` 和只读 `LearningRepository` 查询方法，不调用 `insert/update/delete`。
2. 仪器测试在打开统计前后对 `word_learning`、`learning_rounds`、`learning_round_items`、`daily_book_stats` 和偏好做字符串快照。
3. `LearningStatisticsRepositoryInstrumentedTest` 验证空书、当前书指标和全局连续；`StatisticsCalculatorTest` 验证公式；界面测试验证切换、刷新、失败重试。

**关键方法：**
- `LearningStatisticsRepository.getStatistics()`／`LearningRepository.getCompletedDates()`：只读查询链路。
- `LearningStatisticsActivityInstrumentedTest`：只读、刷新、失败重试。
- `StatisticsCalculatorTest`：纯规则与边界。

**边界与异常：** 统计没有单独统计表，也没有写回缓存；不提供正确率、学习时长或跨书排行，因为数据库没有逐次作答事件。

**验证证据：** 当前 JUnit 12 个测试类／51 项、Pixel 8／API 37 仪器测试 12 个测试类／35 项和 Lint 0 errors；统计只读快照测试对比打开前后数据库与偏好。
