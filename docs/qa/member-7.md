# 成员7答疑：错词强化复习

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共答疑：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）

## 负责功能概述

- **负责功能：** 从当前词书已掌握且曾答错的词中选出一轮错词强化、显示正面和释义、处理“又忘了／记住了”、保存错误次数并生成练习完成清单。
- **功能作用：** 对历史答错词进行短时强化，错得越多、最近越错的词优先出现；练错会增加统一错误次数并回到队尾，记住只从本轮移出，不破坏长期错误记录。
- **主要负责文件：** `WrongReviewSelector.java`、`PracticeRepository.java`、`WrongReviewActivity.java`、`MasteryQueue.java`、`WordSummaryAdapter.java`、`MainActivity.java`、`activity_wrong_review.xml`。
- **核心类与方法：** `PracticeRepository.countWrongReviewCandidates()`／`getWrongReviewCandidates()`／`recordWrongReviewMistake()`，`WrongReviewSelector.select()`，`WrongReviewActivity.loadRound()`／`renderFront()`／`revealCurrentWord()`／`submitForgot()`／`rememberCurrentWord()`，`MasteryQueue.fromInitialSelection()`／`recordMistake()`／`confirmKnown()`。
- **共享边界：** `PracticeRepository.recordWrongReviewMistake()` 与成员8拼写练习共用，只更新 `word_learning.wrong_count/last_wrong_at`；本模块不修改主学习轮、掌握日期或每日统计。

## 功能实现答疑

### Q1. 错词强化怎样筛选候选词？`getWrongReviewCandidates()` 用了哪些条件？

**功能目标：** 只让当前词书中“已掌握且历史答错过”的词进入复习。

**实现步骤：**
1. `PracticeRepository.getWrongReviewCandidates(bookId, limit)` 先校验 `bookId`、`limit` 为正。
2. SQL 用 `word_learning wl INNER JOIN words w ON w.id = wl.word_id`，条件为 `w.book_id = ? AND wl.learned_at IS NOT NULL AND wl.wrong_count > 0`。
3. 读取 `word`、可选音标／词性、`wrong_count`、`last_wrong_at`，封装 `WrongReviewCandidate`；方法末尾交给 `WrongReviewSelector.select(candidates, limit)`。

**关键方法：**
- `PracticeRepository.getWrongReviewCandidates()`：候选查询入口。
- `WrongReviewSelector.select()`：纯逻辑过滤、去重和限额。
- `WrongReviewCandidate`：保存词、掌握标记、错误次数和最近错误时间。

**边界与异常：** 未掌握词即使曾出现错误也不进入；当前书隔离；没有候选时返回空列表，页面显示“暂无错词”，不创建轮次。

**验证证据：** `PracticeRepositoryInstrumentedTest.candidatesFilterMasteredWrongWordsAndRespectOrderAndLimit` 验证 SQL 条件、当前书过滤和顺序；`WrongReviewSelectorTest` 验证纯逻辑过滤和去重。

### Q2. 错词候选怎样按错误优先级排序并限制数量？用了哪些方法？

**功能目标：** 让错误次数多、最近错过、词书顺序靠前的词先复习，每轮不超过每日目标。

**实现步骤：**
1. `PracticeRepository.getWrongReviewCandidates()` 的 SQL 按 `wrong_count DESC`、`CASE WHEN last_wrong_at IS NULL THEN 1 ELSE 0 END ASC`、`last_wrong_at DESC`、`source_order ASC`、`id ASC` 排序，并 `LIMIT ?`。
2. `WrongReviewSelector.select(candidates, limit)` 再按 `word_id` 去重、过滤未掌握／零错误词。
3. `WrongReviewSelector` 的比较器按同样规则排序，并截取最多 `limit` 个。

**关键方法：**
- `PracticeRepository.getWrongReviewCandidates()` 的 `ORDER BY` 与 `LIMIT`。
- `WrongReviewSelector.select()`／`compareLastWrongAtDesc()`：稳定比较。
- `MainActivity.refreshPracticeCandidates()`：传入 `AppPreferences.getDailyGoal()` 作为 `limit`。

**边界与异常：** 全空或所有词同分时按 `source_order`／`id` 保证稳定；`last_wrong_at` 为空的同次数词排在非空之后；`limit` 不是无限大，而是当前每日目标。

**验证证据：** `WrongReviewSelectorTest` 覆盖四级排序、空时间置后和 limit；`PracticeRepositoryInstrumentedTest` 验证 SQL 排序与数量上限。

### Q3. 练习页的错词数量和启动按钮怎样计算与显示？用了哪些方法？

**功能目标：** 主界面“练习”页先告诉用户可复习多少错词，再决定按钮是否可用。

**实现步骤：**
1. `MainActivity.refreshPracticeCandidates()` 在进入练习页、切书或目标变化后异步执行。
2. 后台调用 `PracticeRepository.countWrongReviewCandidates(bookId)` 和 `countMasteredWords(bookId)`，回调 `applyPracticeCandidateCounts(wrongCount, masteredCount)`。
3. `wrongCount > 0` 时显示“可复习 N 词”并启用 `practiceWrongStartButton`；为 0 显示“暂无错词”并禁用；点击按钮由 `openWrongReview()` 用 Intent 传入 `bookId` 启动 `WrongReviewActivity`。

**关键方法：**
- `PracticeRepository.countWrongReviewCandidates()`：当前书条件 `COUNT(*)`。
- `MainActivity.refreshPracticeCandidates()`／`applyPracticeCandidateCounts()`。
- `MainActivity.openWrongReview()`：跳转并传当前词书 ID。

**边界与异常：** 数量按当前词书计算，不混入另一本书；数据库失败时显示重试入口；按钮禁用是 UI 保护，仓库仍会再次过滤候选。

**验证证据：** `WrongReviewActivityInstrumentedTest.practiceTabShowsFiveEntriesCurrentBookCountAndEmptyState` 验证入口、数量和空态；`PracticeRepositoryInstrumentedTest` 验证计数条件。

### Q4. 进入错词强化页时怎样构建内存队列？用了哪些方法？

**功能目标：** 每次进入页面按数据库最新数据形成一轮内存候选，不在主学习轮表中排队。

**实现步骤：**
1. `WrongReviewActivity.loadRound()` 读取 `bookId`，用 `AppPreferences.getDailyGoal()` 作为 `limit`，后台调用 `PracticeRepository.getWrongReviewCandidates(bookId, dailyGoal)`。
2. 回调 `applyCandidates(candidates)` 用 `LinkedHashMap` 去重保存 `wordsById`，同时记录 `initialWords`。
3. 调用 `MasteryQueue.fromInitialSelection(initialWords)` 建立 `queue`，再调用 `renderFront()` 显示第一张卡。

**关键方法：**
- `WrongReviewActivity.loadRound()`／`applyCandidates()`：页面加载。
- `PracticeRepository.getWrongReviewCandidates()`：候选来源。
- `MasteryQueue.fromInitialSelection()`：内存队列初始化。

**边界与异常：** `operationRequestId` 丢弃过期加载回调；没有候选走 `showEmpty()`；队列只保存在 Activity 内存，不写 `learning_rounds`。

**验证证据：** `WrongReviewActivityInstrumentedTest.practiceTabShowsFiveEntriesCurrentBookCountAndEmptyState` 验证空态；`WrongReviewSelectorTest`／`WrongReviewQueueTest` 验证候选和队列。

### Q5. 错词卡的“正面”和“查看释义”状态怎样切换？用了哪些方法？

**功能目标：** 先让用户主动回忆，点击查看后才显示释义和“又忘了／记住了”。

**实现步骤：**
1. `WrongReviewActivity.renderFront()` 把 `state=FRONT`，设置单词、可选音标和进度；清空词性和释义并隐藏 `answerActions`，显示 `frontActions` 的“查看释义”。
2. `revealCurrentWord()` 只在 `state==FRONT` 时把 `state=REVEALED`，设置词性、释义并隐藏 `frontActions`，显示 `answerActions` 和两个判断按钮。
3. 真值状态 `frontActions`／`answerActions` 由 `renderFront()` 再次设置，保证切词后回到正面。

**关键方法：**
- `WrongReviewActivity.renderFront()`、`revealCurrentWord()`。
- `UiState.FRONT`／`UiState.REVEALED`：状态保护。
- `setAnswerButtonsEnabled()`：判断按钮启用／禁用。

**边界与异常：** 非 `FRONT` 状态调用查看释义直接返回；正面不会显示释义；保存期间判断按钮禁用。

**验证证据：** `WrongReviewActivityInstrumentedTest.wrongReviewInteractionsDoubleClickPersistAndComplete` 验证正面隐藏、查看后出现 `forgotButton/rememberedButton`；模拟器检查正面与释义画面。

### Q6. “又忘了”怎样保存错误次数并把词移到队尾？用了哪些方法？

**功能目标：** 每次点击“又忘了”原子增加统一错误次数，并把当前词重新排到本轮队尾。

**实现步骤：**
1. `submitForgot()` 先检查 `state==REVEALED` 和 `queue` 非空，读取当前 `wordId`；`requestId = ++operationRequestId`，设置 `state=SAVING`，`setAnswerButtonsEnabled(false)`。
2. `databaseExecutor` 中新建 `PracticeRepository` 调用 `recordWrongReviewMistake(wordId)`。
3. 成功回调再次检查 `isCurrentOperation(requestId)`、`state==SAVING`、当前队列头仍是同一个 `wordId`，才 `queue.recordMistake(wordId)` 并 `renderFront()`；异常调用 `handleSaveFailure()`。

**关键方法：**
- `WrongReviewActivity.submitForgot()`：保存与重排控制器。
- `PracticeRepository.recordWrongReviewMistake()`：错误字段写入。
- `MasteryQueue.recordMistake()`：把当前词移到队尾。

**边界与异常：** 数据库失败不会移动内存队列；按钮禁用和 `state==SAVING` 防止重复点击；保存成功后当前词才从队首变成队尾。

**验证证据：** `WrongReviewActivityInstrumentedTest.wrongReviewInteractionsDoubleClickPersistAndComplete` 验证错误次数和重排；`saveFailureKeepsCurrentWordRetryableAndDoesNotAdvance` 验证失败不前移。

### Q7. `recordWrongReviewMistake()` 的 SQL 怎样保证只更新已掌握词？用了哪些方法？

**功能目标：** 只给 `learned_at IS NOT NULL` 的词增加 `wrong_count` 并更新最近错误时间。

**实现步骤：**
1. `PracticeRepository.recordWrongReviewMistake(wordId)` 校验 `wordId > 0`，取得 `getWritableDatabase()`。
2. 执行 `UPDATE word_learning SET wrong_count = wrong_count + 1, last_wrong_at = ? WHERE word_id = ? AND learned_at IS NOT NULL`。
3. 用 `SQLiteStatement.bindLong()` 绑定 `clock.getAsLong()` 和 `wordId`，`executeUpdateDelete()` 返回行数必须为 1，否则抛 `IllegalStateException`。

**关键方法：**
- `PracticeRepository.recordWrongReviewMistake()`：统一错误更新。
- `SQLiteStatement.executeUpdateDelete()`：影响行数检查。
- `PracticeRepository` 构造器的 `clock`：可测试的时钟来源。

**边界与异常：** 未掌握词不更新；`wordId` 不存在也影响 0 行并抛异常；单条 SQL 原子更新，不调用 `learning_rounds`／`daily_book_stats`，也不会清除错误次数。

**验证证据：** `PracticeRepositoryInstrumentedTest.recordMistakeUpdatesOnlyExistingMasteredWordWithFixedClock` 验证仅更新已掌握词、加一和固定时钟；`WrongReviewActivityInstrumentedTest` 验证页面调用路径。

### Q8. “记住了”怎样只从本轮移出而不改数据库？用了哪些方法？

**功能目标：** 用户确认记住后，本轮不再出现该词，但历史错误次数仍保留。

**实现步骤：**
1. `rememberCurrentWord()` 只在 `state==REVEALED` 且 `queue != null` 时执行。
2. 读取 `queue.getCurrentEntry()`，调用 `queue.confirmKnown(current.getWordId())`；若返回 false 则直接返回。
3. 若 `queue.isFinished()` 调用 `showComplete()`；否则 `renderFront()` 显示下一张卡，不调用 PracticeRepository。

**关键方法：**
- `WrongReviewActivity.rememberCurrentWord()`：内存移出入口。
- `MasteryQueue.confirmKnown()`：当前队首移出。
- `WrongReviewActivity.showComplete()`：全部记住后的完成页。

**边界与异常：** 历史 `wrong_count/last_wrong_at`、掌握日期、每日统计均不变；完成清单只列本轮去重后的词；“记住了”后当前词不可能在本轮再次出现。

**验证证据：** `WrongReviewActivityInstrumentedTest.wrongReviewInteractionsDoubleClickPersistAndComplete` 验证完整完成清单；`WrongReviewQueueTest` 验证确认移出后队列长度递减。

### Q9. “又忘了”保存失败时页面怎样保留当前词并允许重试？用了哪些方法？

**功能目标：** 数据库失败时不把词移走、不丢当前卡片，也不让用户误以为已记住。

**实现步骤：**
1. `submitForgot()` 在后台调用仓库前把状态设为 `SAVING` 并禁用两个判断按钮。
2. 仓库异常回调进入 `handleSaveFailure()`：仅当 `state==SAVING` 时改回 `REVEALED`，调用 `setAnswerButtonsEnabled(true)`，弹出 `wrong_review_save_failed` Toast。
3. 成功后才会调用 `queue.recordMistake()` 和 `renderFront()`；失败时不调用队列修改，因此当前词仍在队首。

**关键方法：**
- `WrongReviewActivity.handleSaveFailure()`：失败恢复。
- `WrongReviewActivity.submitForgot()`：成功前不移动队列。
- `PracticeRepository.recordWrongReviewMistake()`：异常来源。

**边界与异常：** 失败后按钮可再次点击，用户重试同一词；数据库错误不会改变 `wrong_count` 或 `last_wrong_at`；页面不会显示完成清单。

**验证证据：** `WrongReviewActivityInstrumentedTest.saveFailureKeepsCurrentWordRetryableAndDoesNotAdvance` 用 SQLite 触发器强制更新失败，断言当前词仍在且可重试；移除触发器后重试成功。

### Q10. 快速连续点击“又忘了”为什么只计一次？用了哪些保护方法？

**功能目标：** 防止同一页面操作被连续点击提交多次，避免错误次数重复增加或跳过单词。

**实现步骤：**
1. `submitForgot()` 开头校验 `state != REVEALED` 即返回；第一次点击立即执行 `state=SAVING`。
2. 同时 `setAnswerButtonsEnabled(false)` 禁用两个按钮，并递增 `operationRequestId`；第二次点击在状态和按钮层都无法进入。
3. 后台回调通过 `isCurrentOperation(requestId)` 检查请求号、`isFinishing()`、`isDestroyed()`；结果只接受当前请求。

**关键方法：**
- `WrongReviewActivity.submitForgot()`：状态和请求号入口。
- `WrongReviewActivity.setAnswerButtonsEnabled()`、`isCurrentOperation()`。
- `WrongReviewActivity` 的 `UiState.SAVING` 状态。

**边界与异常：** 即使按钮事件被系统重复派发，第二次也会因 `state!=REVEALED` 返回；若 Activity 销毁，`operationRequestId++` 使旧回调失效。

**验证证据：** `WrongReviewActivityInstrumentedTest.wrongReviewInteractionsDoubleClickPersistAndComplete` 连续双击后查数据库，`wrong_count` 只从原值加一；同测试断言点击前后非目标表不变。

### Q11. 页面重建后为什么队列重新选词而错误次数仍保留？用了哪些方法？

**功能目标：** 正确区分练习的临时队列和需要持久化的历史错误事实。

**实现步骤：**
1. `WrongReviewActivity.onDestroy()` 执行 `operationRequestId++`、`databaseExecutor.shutdownNow()`、`mainHandler.removeCallbacksAndMessages(null)`，防止旧请求写新页面。
2. 新 Activity 在 `onCreate()` 调 `loadRound()`，重新用 `PracticeRepository.getWrongReviewCandidates(bookId, dailyGoal)` 读取数据库并以最新错误优先级建立 `MasteryQueue`。
3. `wrong_count/last_wrong_at` 每次“又忘了”都已提交 SQLite，所以新队列排序反映旧错误；未提交的 `remembered` 只存在旧内存队列。

**关键方法：**
- `WrongReviewActivity.onDestroy()`、`loadRound()`、`applyCandidates()`。
- `PracticeRepository.getWrongReviewCandidates()`：重建后重新查数据库。
- `MasteryQueue.fromInitialSelection()`：新的内存队列。

**边界与异常：** 中途队列不恢复、当前查看的卡可能因错误次数更新顺序改变，这是首版设计；错误次数不会丢；`onDestroy()` 后旧线程结果不会更新页面。

**验证证据：** `WrongReviewActivityInstrumentedTest.rebuiltActivityStartsFreshRoundAndKeepsPersistedMistake` 验证重建新队列但已保存错误保留；`PracticeRepositoryInstrumentedTest.recordMistakeUpdatesOnlyExistingMasteredWordWithFixedClock` 验证持久化。

### Q12. 错词强化完成清单和测试怎样验证？用了哪些方法？

**功能目标：** 全部词记住后显示本轮单词及释义，并验证筛选／排序／错误写入／异常恢复。

**实现步骤：**
1. `rememberCurrentWord()` 在 `queue.isFinished()` 时调用 `showComplete()`；使用 `initialWords` 去重列表交给 `WordSummaryAdapter`，展示每个词及释义，底部按钮返回练习页。
2. `WrongReviewSelectorTest`／`WrongReviewQueueTest` 测候选排序和队列；`PracticeRepositoryInstrumentedTest` 测真实 SQL 候选、固定时钟错误更新。
3. `WrongReviewActivityInstrumentedTest` 测入口数量、双点击、保存失败、重建和完成页。

**关键方法：**
- `WrongReviewActivity.showComplete()`：完成清单显示。
- `WordSummaryAdapter`：完成列表绑定。
- `WrongReviewSelectorTest`／`WrongReviewQueueTest`／`WrongReviewActivityInstrumentedTest`。

**边界与异常：** 完成清单每词只出现一次；完成不写数据库、不清零历史错误；练习完成不影响主学习或每日进度。

**验证证据：** 当前项目 JUnit 12 个测试类／51 项、Pixel 8／API 37 仪器测试 12 个测试类／35 项全部通过；模拟器完成清单和失败重试路径均覆盖。
