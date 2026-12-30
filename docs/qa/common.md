# 全员公共答疑：跨模块功能实现

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）

## 全员公共概述

- **涉及功能：** 六张业务表的数据流、主学习断点恢复、统一答错计数、错词强化与拼写练习的写入边界、只读搜索／统计、页面重建和主题外壳解耦。
- **公共规则作用：** 说明多个成员共享的数据库、仓库和页面框架如何配合，避免把同一个 `wrong_count`、同一个活动轮或同一套统计口径讲成多份互相矛盾的数据。
- **涉及文件与数据表：** `CardFlowDatabaseHelper.java`、`LearningRepository.java`、`PracticeRepository.java`、`WordSearchRepository.java`、`LearningStatisticsRepository.java`、`MainActivity.java`、`StudyActivity.java`、`WrongReviewActivity.java`、`SpellingPracticeActivity.java`；表为 `word_books`、`words`、`word_learning`、`learning_rounds`、`learning_round_items`、`daily_book_stats`。
- **共享边界：** 成员1负责外壳和主题，成员2负责建库和首次导入，成员3负责活动轮与确认事务，成员4负责首页与目标重算，成员5负责只读复习和搜索，成员6负责统计汇总，成员7/8负责练习错误写回；共享文件按方法归属，不按文件独占。

## 功能实现答疑

### Q1. 从启动应用到完成一轮学习，界面层和仓库层的方法怎样串起来？

**功能目标：** 把一次完整背词流程从启动准备、选词、答题、确认到完成页串成可追踪的调用链。

**实现步骤：**
1. `MainActivity.onCreate()` 调 `loadWordBooks()` 读取词书并分流到引导或首页；引导完成后 `showMainPage(PAGE_HOME)`。
2. 首页点击学习由 `MainActivity.startStudyRound()` 启动 `StudyActivity`；`StudyActivity.loadRound()` 调 `LearningRepository.getOrCreateActiveRound()` 获取活动轮并 `getRoundSnapshot()` 渲染。
3. 页面提交走 `StudyActivity.submitMistake()`／`submitConfirmKnown()` → `LearningRepository.recordMistake()`／`confirmKnown()`；最后一项确认后 `launchRoundComplete()` 打开 `RoundCompleteActivity`。

**关键方法：**
- `MainActivity.loadWordBooks()`、`showMainPage()`、`startStudyRound()`：入口与页面跳转。
- `StudyActivity.loadRound()`、`renderFront()`、`submitMistake()`、`submitConfirmKnown()`：学习页状态。
- `LearningRepository.getOrCreateActiveRound()`、`recordMistake()`、`confirmKnown()`：核心事务。

**边界与异常：** 页面重建时同一活动轮会被复用；未提交的点击不写库；完成前不能创建新轮；错词和拼写是独立 Activity，不在这条主轮调用链里。

**验证证据：** 模拟器从首次引导完整走完 5 词；`LearningRepositoryInstrumentedTest` 覆盖活动轮、答错、确认和完成。

### Q2. 六张业务表之间怎样配合？建表和查询分别用了哪些方法？

**功能目标：** 用六张表分别保存词书内容、学习事实、活动轮、轮内项目和每日统计。

**实现步骤：**
1. `CardFlowDatabaseHelper.onCreate()` 调 `createWordbookSchema()` 创建 `word_books` 和 `words`，调 `createLearningSchema()` 创建其余四张表及索引。
2. `LearningRepository` 以 `words + word_learning + learning_rounds + learning_round_items` 完成主学习；`daily_book_stats` 保存按书、按日期的已学与完成。
3. `PracticeRepository` 读取 `words + word_learning` 选错词和拼写候选并更新 `word_learning`；`LearningStatisticsRepository` 只读汇总上述表；`WordSearchRepository` 只读 `words + word_learning`。

**关键方法：**
- `CardFlowDatabaseHelper.onCreate()`、`createWordbookSchema()`、`createLearningSchema()`。
- `LearningRepository.recordMistake()`／`confirmKnown()`：跨表写入主路径。
- `PracticeRepository.getWrongReviewCandidates()`／`getSpellingCandidates()`：练习候选查询。

**边界与异常：** `learning_round_items.round_wrong_count` 是轮内统计，不等于词级累计 `wrong_count`；外键和唯一索引由 `createLearningSchema()` 建立；词书表只由首次导入写入。

**验证证据：** `LearningRepositoryInstrumentedTest.freshDatabaseUsesVersionFourSchemaWithoutLegacyTables` 验证六张表和版本 4；`PracticeRepositoryInstrumentedTest`、`LearningStatisticsRepositoryInstrumentedTest` 验证各模块读写。

### Q3. 统一答错次数怎样在多个模块间维护？用了哪些方法？

**功能目标：** 所有“答错”只维护 `word_learning.wrong_count` 和 `last_wrong_at` 一套事实，避免统计和排序不一致。

**实现步骤：**
1. 主学习 `LearningRepository.recordMistake()` 用 `INSERT ... ON CONFLICT(word_id) DO UPDATE` 把 `wrong_count` 加 1、写入 `last_wrong_at`，同时更新轮内 `round_wrong_count/pending_order`。
2. 错词强化和拼写练习都调用 `PracticeRepository.recordWrongReviewMistake()`，其 SQL 为 `UPDATE word_learning SET wrong_count=wrong_count+1, last_wrong_at=? WHERE word_id=? AND learned_at IS NOT NULL`，影响行数必须为 1。
3. 确认知道、记住了、拼写正确分别走 `confirmKnown()`／`queue.confirmKnown()`／`showCorrectFeedback()`，不减少或清零历史错误。

**关键方法：**
- `LearningRepository.recordMistake()`：主学习错误写入。
- `PracticeRepository.recordWrongReviewMistake()`：错词和拼写共享写入。
- `WrongCountRules.afterMistake()`／`afterConfirmedKnown()`：纯规则表达。

**边界与异常：** 主学习错误即使词还没掌握也会存在 `word_learning`；错词和拼写只能更新 `learned_at IS NOT NULL` 的词；已掌握词后补错误不会改变掌握日期。

**验证证据：** `WrongCountRulesTest`、`LearningRepositoryInstrumentedTest.recordMistakeRequeuesHeadAndRejectsStaleSubmission`、`PracticeRepositoryInstrumentedTest.recordMistakeUpdatesOnlyExistingMasteredWordWithFixedClock` 和错词／拼写仪器测试。

### Q4. 哪些操作立即写数据库，哪些只保存在内存？用了哪些方法？

**功能目标：** 区分需要持久化的学习事实和可以重建的页面状态。

**实现步骤：**
1. 主学习的 `recordMistake()`／`confirmKnown()` 用 SQLite 事务立即写 `word_learning`、`learning_rounds`、`learning_round_items`、`daily_book_stats`。
2. 错词和拼写的“又忘了”／错误答案通过 `recordWrongReviewMistake()` 只写 `word_learning` 错误字段；设置页通过 `AppPreferences.setSelectedBookCode()`／`setDailyGoal()` 写 SharedPreferences。
3. “认识／不认识”的未确认选择、错词“记住了”、拼写正确、练习队列／输入／反馈只在 Activity 内存，不写库。

**关键方法：**
- `LearningRepository.recordMistake()`／`confirmKnown()`：主学习事务保存。
- `PracticeRepository.recordWrongReviewMistake()`：练习错误持久化。
- `MasteryQueue.confirmKnown()`、`SpellingPracticeActivity` 的 `queue.confirmKnown()`：内存移出。

**边界与异常：** 保存失败时页面保持原状态（`handleSaveFailure()`），不能把内存变化当已提交；页面重建后内存队列会重新构造，数据库事务中的结果仍保留。

**验证证据：** `LearningRepositoryInstrumentedTest` 验证活动轮与每日统计事务；`WrongReviewActivityInstrumentedTest`／`SpellingPracticeActivityInstrumentedTest` 验证保存失败和重建；设置持久化由 `AppPreferencesTest` 验证。

### Q5. 主学习轮怎样实现断点恢复？用了哪些表、查询和方法？

**功能目标：** 退出、强停或 Activity 重建后恢复同一轮、同一当前词和同一待答队列。

**实现步骤：**
1. 创建轮时 `LearningRepository.getOrCreateActiveRound()` 在 `learning_rounds` 和 `learning_round_items` 写入初始词和 `pending_order`。
2. 恢复时 `StudyActivity.loadRound()` 再次调用 `getOrCreateActiveRound()`，已有 `ACTIVE` 轮直接返回，再由 `getRoundSnapshot()`／`loadRoundSnapshot()` 读取轮项。
3. `requireActiveHead()` 查询 `confirmed=0 ORDER BY pending_order ASC LIMIT 1`，把最小 `pending_order` 的词作为当前词渲染正面。

**关键方法：**
- `LearningRepository.getOrCreateActiveRound()`：复用活动轮。
- `LearningRepository.getRoundSnapshot()`／`loadRoundSnapshot()`。
- `LearningRepository.requireActiveHead()`：队首查询；`StudyActivity.loadRound()` 恢复入口。

**边界与异常：** 只有已提交事务的答错／确认会恢复；保存中断或退出的未提交选择不会写库；活动轮通过 `idx_one_active_round_per_book` 限制每书最多一个。

**验证证据：** 模拟器在学习中途强停再重开恢复同一张词卡；`LearningRepositoryInstrumentedTest` 验证活动轮复用和快照；`StudyActivity` 状态测试路径覆盖保存中恢复。

### Q6. 错词强化和拼写练习为什么不能恢复队列？代码怎样实现？

**功能目标：** 首版只持久化练习产生的错误事实，不把补充训练的临时队列写入数据库。

**实现步骤：**
1. `WrongReviewActivity.loadRound()` 和 `SpellingPracticeActivity.loadRound()` 每轮都调用 `PracticeRepository.getWrongReviewCandidates()`／`getSpellingCandidates()` 重新查候选。
2. 两个页面在 `applyCandidates()` 中调用 `MasteryQueue.fromInitialSelection()`，只在 Activity 内存保存 `queue`、输入和反馈状态。
3. `onDestroy()` 递增 `operationRequestId`、关闭 `databaseExecutor` 并移除回调；错误次数则已由 `recordWrongReviewMistake()` 写入 SQLite，所以重建后错误保留、队列重排。

**关键方法：**
- `WrongReviewActivity.loadRound()`／`applyCandidates()`；`SpellingPracticeActivity.loadRound()`／`applyCandidates()`。
- `MasteryQueue.fromInitialSelection()`：内存队列初始化。
- `PracticeRepository.recordWrongReviewMistake()`：唯一的练习持久化写回。

**边界与异常：** “记住了”和拼写正确不写库，重建后不会保留本轮移出状态；队列重建后按最新 `wrong_count/last_wrong_at` 重新排序；不修改主学习活动轮。

**验证证据：** `WrongReviewActivityInstrumentedTest.rebuiltActivityStartsFreshRoundAndKeepsPersistedMistake`、`SpellingPracticeActivityInstrumentedTest.rebuiltSpellingActivityStartsFreshRoundAndKeepsSavedMistake` 和 `PracticeRepositoryInstrumentedTest`。

### Q7. 连续天数、今日已背、累计完成天数和七天趋势怎样分别计算？

**功能目标：** 明确不同统计指标的书本范围和日期范围，避免统计页、首页和数据库口径冲突。

**实现步骤：**
1. 连续天数：`LearningRepository.getCompletedDates()` 汇总所有书 `daily_book_stats.completed=1` 的日期并去重，再交给 `DailyLearningCalculator.computeStreak()`。
2. 今日已背：`getTodayBookState(bookId,today,dailyGoal)` 读取当前书当天 `learned_count/completed`，由 `DailyLearningCalculator.isDayCompleted()` 判定；累计完成天数：`LearningStatisticsRepository.queryCompletedDays(bookId)` 数当前书 `completed=1` 行数。
3. 七天趋势：`queryDailyLearnedCounts(bookId,today-6,today)` 取当前书七天记录，`StatisticsCalculator.recentSevenDays()` 补零生成七个 `DailyLearnedPoint`。

**关键方法：**
- `LearningRepository.getCompletedDates()`／`getTodayBookState()`。
- `DailyLearningCalculator.computeStreak()`／`isDayCompleted()`。
- `LearningStatisticsRepository.queryDailyLearnedCounts()`／`StatisticsCalculator.recentSevenDays()`。

**边界与异常：** 连续天数是全局跨书去重口径；今日状态、累计完成天数、七天趋势和累计答错都按当前词书；没有逐次作答事件，不能从累计错误反推理正确率。

**验证证据：** `DailyLearningCalculatorTest`、`LearningRepositoryInstrumentedTest.queriesAggregateAcrossBooksAndDeduplicateStreakDates`、`LearningStatisticsRepositoryInstrumentedTest` 和统计页仪器测试。

### Q8. 错词强化和拼写练习怎样只改错误字段而不污染主学习？用了哪些方法？

**功能目标：** 让补充练习更新统一错误事实，但不改变掌握状态、活动轮或每日进度。

**实现步骤：**
1. 两模块都调用 `PracticeRepository.recordWrongReviewMistake(wordId)` 更新 `word_learning.wrong_count/last_wrong_at`。
2. 该方法 SQL 的 `WHERE word_id=? AND learned_at IS NOT NULL` 限制只更新已掌握词，影响行数不是 1 就抛 `IllegalStateException`。
3. 页面中“记住了”和拼写正确只调用 `MasteryQueue.confirmKnown()` 从内存队列移除；不调用 `LearningRepository.confirmKnown()`，因此不写 `learning_rounds`、`daily_book_stats` 或新掌握日期。

**关键方法：**
- `PracticeRepository.recordWrongReviewMistake()`：唯一写回方法。
- `WrongReviewActivity.rememberCurrentWord()`、`SpellingPracticeActivity.showCorrectFeedback()`：不改每日进度。
- `LearningRepository` 的 `confirmKnown()`／`recordMistake()`：只由主学习调用。

**边界与异常：** 练习错误会使统计页累计答错增加，这是统一错误事实的预期；但不会修改今日已学、今日已背、累计完成天数、连续天数或掌握日期；未掌握词不能进入练习，也不会被错误 SQL 更新。

**验证证据：** `WrongReviewActivityInstrumentedTest.wrongReviewInteractionsDoubleClickPersistAndComplete` 对非错误表和偏好做不变断言；`SpellingPracticeActivityInstrumentedTest` 验证拼写不改每日统计；`PracticeRepositoryInstrumentedTest.recordMistakeUpdatesOnlyExistingMasteredWordWithFixedClock` 验证更新 SQL。

### Q9. 搜索和统计为什么是只读？代码怎样保证？用了哪些方法？

**功能目标：** 查询页只展示现有事实，不产生副作用。

**实现步骤：**
1. `WordSearchRepository.search()` 只调用 `helper.getReadableDatabase().rawQuery()`，SQL 为 SELECT，不包含 INSERT／UPDATE／DELETE。
2. `LearningStatisticsRepository.getStatistics()` 复用 `LearningRepository` 的只读查询方法，并用 `getReadableDatabase()` 执行 `queryTotalWrongCount()`／`queryCompletedDays()`／`queryDailyLearnedCounts()`。
3. 测试在打开／查询前后对学习表、每日统计表、活动轮表和偏好做字符串快照对比，并验证学习后再次打开能读到新状态。

**关键方法：**
- `WordSearchRepository.search()`／`SQLiteDatabase.rawQuery()`。
- `LearningStatisticsRepository.getStatistics()` 及其私有查询方法。
- `WordSearchActivityInstrumentedTest.searchIsReadOnlyAndShowsUpdatedMasteryAfterRequery`、`LearningStatisticsActivityInstrumentedTest.fourTabNavigationAndFreshUserZeroStatisticsAreReadOnly`。

**边界与异常：** 搜索会更新界面和请求状态，但不写数据库；统计会刷新图表视图，但不写学习表；两者都不会调用 `PracticeRepository.recordWrongReviewMistake()` 或 `AppPreferences` 写入偏好。

**验证证据：** 两个只读快照测试覆盖数据库和偏好前后相等；`LearningStatisticsRepositoryInstrumentedTest` 验证当前书指标和全局连续；Lint 无错误。

### Q10. 页面重建、退出和进程重启时状态恢复怎么实现？用了哪些方法？

**功能目标：** 让持久化状态按业务规则恢复，临时交互状态不误导用户。

**实现步骤：**
1. 主学习：`StudyActivity.loadRound()` 从 `learning_rounds` 和 `learning_round_items` 读取活动轮，按最小 `pending_order` 恢复当前词，`StudyActivity` 重建时复用同一轮。
2. 首页／设置／统计／搜索：`MainActivity` 重建后重新读 `AppPreferences`、词书和数据库快照；`ReviewActivity.onResume()` 重新查询已掌握列表。
3. 错词和拼写：`onDestroy()` 递增 `operationRequestId` 并关闭 `databaseExecutor`；新 Activity 重新 `loadRound()` 建立内存队列，数据库已提交的 `wrong_count/last_wrong_at` 保留，未提交的队列／输入不恢复。

**关键方法：**
- `StudyActivity.loadRound()`、`LearningRepository.getOrCreateActiveRound()`／`getRoundSnapshot()`。
- `WrongReviewActivity.onDestroy()`、`SpellingPracticeActivity.onDestroy()`。
- `MainActivity.onResume()`／`refreshCurrentBookState()`／`refreshStatistics()`。

**边界与异常：** 主学习恢复的是数据库已确认的队列状态；错词／拼写不恢复中途队列，但已保存错误次数保留；Activity 销毁后的晚到异步回调会被请求号拦截。

**验证证据：** `LearningRepositoryInstrumentedTest`、`WrongReviewActivityInstrumentedTest` 重建测试、`SpellingPracticeActivityInstrumentedTest` 重建测试以及模拟器强停重开。

### Q11. 主题资源、底栏外壳和页面逻辑怎样解耦？用了哪些资源和方法？

**功能目标：** 让视觉主题集中管理，页面框架只负责导航，复杂业务状态由独立 Activity 承担。

**实现步骤：**
1. 主题：`values/colors.xml` 定义 `cf_*`，`values/themes.xml` 继承 `Light.NoActionBar` 并映射 32 角色，`values-night/themes.xml` 只把 `Base.Theme.CardFlow` 覆盖为 `Dark.NoActionBar`；Activity Java 不写颜色常量和主题切换。
2. 外壳：`MainActivity.setupBottomNavigation()`、`showMainPage()`、`menuItemForPage()` 只管理五个底栏页面容器；学习、完成、复习、错词、拼写通过 Intent 启动独立 Activity。
3. 页面：每个 Activity 只调用对应 Repository 和 Adapter；`EdgeToEdge.enable(this)` 和 `applyWindowInsets()` 处理系统栏，主题测试在 `TraditionalColorThemeInstrumentedTest` 中校验颜色与 `isLightTheme`。

**关键方法：**
- `values/themes.xml`／`values-night/themes.xml`／`values/colors.xml` 主题资源。
- `MainActivity.setupBottomNavigation()`／`showMainPage()`／`menuItemForPage()`。
- `EdgeToEdge.enable(this)`、`WindowInsetsCompat.Type.systemBars()`、`TraditionalColorThemeInstrumentedTest`。

**边界与异常：** 浅色保留景泰蓝青，深色使用 Material 默认深色，不新增 `values-night/colors.xml`；外壳不包含业务规则；主题只改资源与测试，不改业务 Java。

**验证证据：** `TraditionalColorThemeInstrumentedTest` 验证浅／深主题和对比度；模拟器检查浅色／深色底栏、按钮、统计柱和系统栏；`MainActivity` 五项入口测试验证导航。

### Q12. 项目自动化测试怎样覆盖跨模块异常？用了哪些测试方法？

**功能目标：** 用纯规则测试和真实 Android 仪器测试覆盖正常流程、事务失败、只读和页面重建。

**实现步骤：**
1. JUnit（`app/src/test`，12 个测试类／51 项）验证纯规则：`DailyLearningCalculatorTest`、`MasteryQueueTest`、`WrongCountRulesTest`、`ReviewSortTest`、`StatisticsCalculatorTest`、`WordSearchQueryTest`、`SpellingAnswerCheckerTest`／`SpellingQueueTest` 等。
2. 仪器测试（`app/src/androidTest`，12 个测试类／35 项）验证真实 SQLite 和页面：`LearningRepositoryInstrumentedTest`、`PracticeRepositoryInstrumentedTest`、`LearningStatisticsRepositoryInstrumentedTest`、`WordSearchRepositoryInstrumentedTest`、各 Activity 测试和 `TraditionalColorThemeInstrumentedTest`。
3. 异常与边界：工具触发器让 UPDATE 抛错验证 `saveFailure...`；`recordMistakeRequeues...` 拒绝旧提交；只读测试对数据库和偏好做快照；`RoundCompleteListInstrumentedTest` 测 100 行完成清单复用；Lint 为 0 errors。

**关键方法：**
- `.\gradlew.bat testDebugUnitTest`／`connectedDebugAndroidTest`／`lintDebug`／`assembleDebug`。
- `LearningRepositoryInstrumentedTest`、`PracticeRepositoryInstrumentedTest`、`SpellingPracticeActivityInstrumentedTest`。
- `WrongReviewActivityInstrumentedTest`、`LearningStatisticsActivityInstrumentedTest`、`TraditionalColorThemeInstrumentedTest`。

**边界与异常：** 自动化不能替代所有 Android 11 真机和厂商启动器测试；当前报告确认的是 JUnit 12 类／51 项、Pixel 8／API 37 仪器测试 12 类／35 项、Lint 0 errors，不把测试通过等同于所有设备无差异。

**验证证据：** 当前项目完整回归 `.\gradlew.bat testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug` 通过；报告统计与上述数量一致。
