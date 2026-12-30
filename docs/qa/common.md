# 全员公共题与跨模块压力题

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）
> 回答格式：一句话回答 → 代码实现 → 边界与异常 → 验证证据

本文件面向八名成员共同使用：保留原答辩稿的 8 道公共题与 3 道压力追问，并新增 1 道跨模块代码题。

## 问答

### Q1. CardFlow／词川是什么软件，主要解决什么问题？

**一句话回答：** CardFlow 是一款 Java + XML 开发的本地单词闪卡背诵器，用“答错重现直到确认掌握”的闭环帮助学生每天背词并看见真实进度。
**代码实现：** 用户先选 CET4／CET6 和每日数量，正面主动回忆，答错排队重来，确认知道后进入掌握清单；首页提供连续天数和进度，之后还能只读复习、查词、看统计、做错词强化和拼写。
**验证证据：** 五个底栏入口、主学习流程和本地 SQLite v4。
**边界与异常：** 当前不是在线词典，不含账号、云同步、发音或自定义词书导入。

### Q2. 为什么采用 Java + XML 和原生 SQLite？

**一句话回答：** Java + XML 符合课程对基础 Android 开发的训练，原生 SQLite 足以支撑本地词书、轮次和每日统计，并让我们直接理解 Activity、事务和参数化 SQL。
**代码实现：** 页面使用 `AppCompatActivity`、Material 组件和 XML；核心规则放纯 Java 类，数据访问集中 Repository，数据库由 `SQLiteOpenHelper` 管理。没有额外持久化框架或图表库。
**验证证据：** `StudyActivity`、`MasteryQueue`、`LearningRepository`、`CardFlowDatabaseHelper`。
**边界与异常：** 原生 SQL 需要我们显式处理迁移、事务和并发保护，但结构透明、离线依赖少。

### Q3. 数据库六张业务表做什么？为什么答错次数要统一？

**一句话回答：** 两张存词书内容，三张存学习和活动轮，一张存每日统计；主学习、错词强化、拼写错误和统计都使用同一个 `wrong_count/last_wrong_at`，所以“错得更多”只有一个事实来源。
**代码实现：** `word_books`、`words`；`word_learning`（掌握日期、累计错误、最近错误）；`learning_rounds`、`learning_round_items`（活动轮和队列）；`daily_book_stats`（按词书和日期记已学数、完成状态）。轮内的 `round_wrong_count` 只记录本轮次数，不替代词级累计值。
**验证证据：** `CardFlowDatabaseHelper.createLearningSchema()`、`WrongCountRules`、`PracticeRepository.recordWrongReviewMistake()`。
**边界与异常：** 正确确认、“记住了”或拼写正确不会减少或清零历史错误次数。

### Q4. 哪些操作立即写数据库，哪些只在内存里？

**一句话回答：** 主学习的有效答错和确认知道立即事务保存；错词“又忘了”和拼写错误立即保存；“记住了”、拼写正确、练习中的队列／输入／反馈以及主学习未提交的“认识／不认识”选择都不写学习数据库。
**代码实现：** 主学习答错更新错误与轮内位置，确认更新掌握和每日统计，所以退出可恢复；错词和拼写每次错误更新 `wrong_count/last_wrong_at`，但练习队列表没有持久化，重建会重新选词。
**验证证据：** `LearningRepository.recordMistake/confirmKnown`、`PracticeRepository.recordWrongReviewMistake`、`WrongReviewActivity`、`SpellingPracticeActivity`。
**边界与异常：** 设置页修改词书和每日数量会立即写 `SharedPreferences`，这不属于学习轮队列。

### Q5. 为什么主学习轮能断点恢复，错词强化和拼写不能恢复中途队列？

**一句话回答：** 主学习轮是核心，使用 `learning_rounds` 与 `learning_round_items` 持久化整个队列；错词和拼写是补充训练，首版队列只在内存，但已经发生的错误次数仍立即保存。
**代码实现：** 活动轮表有 `WHERE status='ACTIVE'` 的部分唯一索引，每本词书同时最多一个活动轮；重新进入读取同一轮和最小 `pending_order`。练习重进按数据库最新错误优先级重新选，不需要额外轮表。
**验证证据：** `LearningRepository.getOrCreateActiveRound()`、`idx_one_active_round_per_book`、重建页面仪器测试。
**边界与异常：** 强停或系统重建时主学习恢复到已保存的当前词正面；未提交的评价不保存，不会丢失已经计入的错误或掌握。

### Q6. 连续学习天数为什么按所有词书计算？同一天完成两本会算两天吗？

**一句话回答：** 不会算两天。`getCompletedDates()` 取所有词书 `completed=1` 的不同日期，`computeStreak()` 从今天或昨天连续倒推，同一天两本书也只算一天。
**代码实现：** 任一当前学习词书某天达到目标，或提前学完整本，就产生一个完成日期；今天没完成但昨天完成时保留已有连续，断掉一个完整自然日再完成则重新从 1 开始。
**验证证据：** `LearningRepository.getCompletedDates()`、`DailyLearningCalculator.computeStreak()`、`queriesAggregateAcrossBooksAndDeduplicateStreakDates`。
**边界与异常：** 连续天数是全局口径；累计完成天数、今日状态和七天趋势按当前词书。

### Q7. 项目怎样测试，当前验证数量是多少？

**一句话回答：** 纯规则用 JUnit，数据库和页面用 Pixel 8／Android 37 仪器测试，再用 Android Lint 查静态问题；当前是 JUnit 12 个测试类／51 项、仪器测试 12 个测试类／35 项、Lint 0 errors。
**代码实现：** JUnit 测队列、连续天数、统计柱高、搜索转义、错词排序、拼写判定等；仪器测试在真实 SQLite 上测事务、页面状态、快速双击、触发器强制失败、只读快照、重建和 100 词清单复用，并验证浅色品牌主题的颜色角色、对比度与系统深色切换。
**验证证据：** `app/src/test`、`app/src/androidTest` 和最终测试结果。
**边界与异常：** 测试通过不代表所有厂商设备与启动器组合都穷尽，Android 11 真机仍可按组内安排补做外观与安装确认。

### Q8. 当前最大不足是什么，下一步优先做什么？

**一句话回答：** 当前是单机离线应用，没有发音、自定义词书导入、备份恢复和逐次作答事件；下一步优先补发音与自定义词书，再做备份恢复、间隔复习和更细的统计。
**代码实现：** 统计无法算正确率，是因为只有累计错误而没有每次作答事件；错词强化和拼写练习中途队列不恢复，是首版为了保持模型简单。未来可以增加作答事件表，记录题型、结果、耗时，再扩展正确率和学习时长分析。
**验证证据：** 现有数据库字段、统计页指标和功能边界。
**边界与异常：** 不把云同步、发音或自定义导入说成已完成；云同步还需要服务器与冲突合并，适合更后期。

---

<a id="evidence"></a>
### Q9. 你说负责这个模块，具体是哪几个类或方法？

**一句话回答：** 先报自己的模块卡，再说 2～4 个主要类或方法，最后说明共享文件按方法归属；不能只说“这个页面都是我写的”，也不要背整份文件。

**代码实现：**
- 成员1：`AndroidManifest.xml`、`MainActivity.setupBottomNavigation()/showMainPage()/menuItemForPage()`、主题与图标资源、`TraditionalColorThemeInstrumentedTest`。
- 成员2：`CardFlowDatabaseHelper.onCreate()/seedWordBooks()`、`DailyGoalOptions`、`AppPreferences`、`MainActivity.loadWordBooks()/confirmOnboarding()`。
- 成员3：`MasteryQueue`、`WrongCountRules`、`StudyActivity`、`LearningRepository.getOrCreateActiveRound()/recordMistake()/confirmKnown()`。
- 成员4：`DailyLearningCalculator`、`LearningRepository.getHomeDashboardState()/reconcileDailyCompletion()`、`MainActivity.applyDashboard()/reconcileDailyGoal()`。
- 成员5：`ReviewSort`、`ReviewActivity`、`WordSearchQuery.escapeLike()/sortDistinct()`、`WordSearchRepository.search()`。
- 成员6：`StatisticsCalculator`、`LearningStatisticsRepository.getStatistics()`、`MainActivity.refreshStatistics()/renderStatisticsChart()`。
- 成员7：`WrongReviewSelector`、`PracticeRepository.getWrongReviewCandidates()/recordWrongReviewMistake()`、`WrongReviewActivity`。
- 成员8：`SpellingAnswerChecker`、`SpellingPracticeActivity`、`PracticeRepository.getSpellingCandidates()`。

**边界与异常：** `MainActivity`、`LearningRepository`、`PracticeRepository` 是共享文件，只声称自己负责的方法，不把整个文件说成个人独占；每个成员的具体代码范围见 `docs/qa/member-N.md`。

**验证证据：** 每人使用自己的 `docs/qa/member-N.md` 与 `docs/答辩稿.md` 中对应的模块卡；答辩稿第 4 章的 4.x.2 列出文件方法，成员5的模块卡是第 4.5 节，成员8是第 4.8 节。

### Q10. 如果把关键的一行删掉，用户会看到什么错误？

**一句话回答：** 每个模块都有能直接影响用户结果的保护或规则；删掉对应代码会在相应场景出现可观察故障，不能只说“没试过”。

**代码实现：**

| 成员 | 可回答的关键改动 | 删除后可能出现的问题 |
|---|---|---|
| 成员1 | 把单色引用改回彩色前景 | 主题着色把多色实心块压成一片，流线对比消失 |
| 成员2 | 去掉 `seedWordBooks()` 的事务 | 导入中途失败会留下半套词书／词条 |
| 成员3 | 删除 `pending.add(requeued)` | 答错词本轮消失，只剩错误次数增加 |
| 成员4 | 无条件重写已完成状态、不做保护 | 调高目标可能破坏历史完成事实；现有 guard 与 `WHERE completed=0` 防住 |
| 成员5 | 删除 `escapeLike()` | 输入 `%` 被当通配符，可能返回大量无关词 |
| 成员6 | 删除 `Math.max(1, maximum)` | 七天全零时柱高缩放出现除以零 |
| 成员7 | 先把队列移到队尾，再保存“又忘了” | 保存失败时界面离题但数据库没加错，形成假成功 |
| 成员8 | 拼对后把一条 UPDATE 重置错误次数 | 长期薄弱排序丢失，错得多的历史被一次正确清空 |

**边界与异常：** 这是按模块举例的故障推理，不是所有代码行的穷尽清单；回答时要说明“删掉这一行会改变哪一个用户可见结果”。

**验证证据：** 成员1有资源编译/主题测试，成员2有 `seedWordBooks()` 事务代码，成员3有 `MasteryQueueTest` 与旧提交测试，成员4有 `DailyLearningCalculatorTest`，成员5有 `WordSearchQueryTest`，成员6有 `StatisticsCalculatorTest`，成员7/8有保存失败触发器测试。

### Q11. 怎么证明异常情况下也正确？

**一句话回答：** 用可重复的测试不变量证明，不靠“我点过没崩”：双击只保存一次、保存失败保留原题、只读查询前后快照一致、100 词清单可滚动且复用。

**代码实现：**
- 双击：`WrongReviewActivityInstrumentedTest.wrongReviewInteractionsDoubleClickPersistAndComplete` 连续两次点击“又忘了”后查数据库，断言同一个词的 `wrong_count` 只增加一次。
- 保存失败：`WrongReviewActivityInstrumentedTest.saveFailureKeepsCurrentWordRetryableAndDoesNotAdvance` 和 `SpellingPracticeActivityInstrumentedTest.saveFailurePreservesQuestionInputAndQueueUntilRetrySucceeds` 用 SQLite 触发器让更新失败，断言页面保留原题和输入，移除触发器后重试成功。
- 只读快照：`WordSearchActivityInstrumentedTest.searchIsReadOnlyAndShowsUpdatedMasteryAfterRequery` 与 `LearningStatisticsActivityInstrumentedTest.fourTabNavigationAndFreshUserZeroStatisticsAreReadOnly` 对数据库和偏好做前后字符串快照比较。
- 性能/复用：`RoundCompleteListInstrumentedTest` 验证 100 条完成清单加载、滚动到底和子 View 数量小于数据量。

**边界与异常：** 自动化不能替代所有厂商设备与真机测试；测试证明的是代码层的异常路径和不变量，不声称覆盖所有系统故障。

**验证证据：** 上述仪器测试均在 Pixel 8／API 37 的 12 个测试类／35 项中运行；`app/src/test` 的 12 个测试类／51 项覆盖纯规则，最终 `lintDebug` 为 0 errors。

### Q12. 六张业务表之间如何配合？为什么整个项目只保留一个 `wrong_count` 和 `last_wrong_at`？

**一句话回答：** `word_books/words` 是词库；`word_learning` 以词为主键保存掌握和唯一错误事实；`learning_rounds/learning_round_items` 保存主学习活动轮和队列；`daily_book_stats` 按书记录每日完成；所有模块读写同一个 `wrong_count/last_wrong_at`，不再维护第二套错误计数。

**代码实现：**
- `CardFlowDatabaseHelper.createLearningSchema()` 定义 `word_learning` 的 `learned_at/learned_date/wrong_count/last_wrong_at`、活动轮两表及 `daily_book_stats`；`onConfigure()` 开启外键约束。
- `LearningRepository.recordMistake()` 更新 `word_learning.wrong_count + 1`、`last_wrong_at`，同时更新 `learning_round_items.round_wrong_count/pending_order`；`confirmKnown()` 在同一事务里更新轮项 `confirmed` 与轮 `pending_count/status`，并在首次掌握时写 `learned_at/learned_date` 和每日已学，但不改 `wrong_count/last_wrong_at`；`PracticeRepository.recordWrongReviewMistake()` 被成员7和成员8复用，只更新已掌握词的同一个 `wrong_count/last_wrong_at`。
- 每日完成由 `daily_book_stats` 记录，`getCompletedDates()` 汇总所有书完成日期计算连续天数；主学习轮完成由 `learning_rounds.status/pending_count` 管理，练习队列不写入数据库。

**边界与异常：** `learning_round_items.round_wrong_count` 只是本轮统计，不替代词级累计错误；错词和拼写错误不会改 `daily_book_stats` 或掌握日期；主学习未提交的选择和练习队列只在内存，重建前的未提交队列不恢复。

**验证证据：** `LearningRepositoryInstrumentedTest`、`PracticeRepositoryInstrumentedTest` 覆盖活动轮、每日统计和统一错误更新；`LearningStatisticsRepositoryInstrumentedTest`／`LearningStatisticsActivityInstrumentedTest` 验证只读；`WrongCountRulesTest` 验证错误加一与确认保持不变。

