# 成员8答疑：拼写练习

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共答疑：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）

## 负责功能概述

- **负责功能：** 拼写练习候选生成、题面渲染、英文答案规范化与严格判定、空白／正确／错误状态、错误保存与重试、正确反馈、完成清单。
- **功能作用：** 让用户看中文释义主动拼出英文，用严格拼写检查发现错误并让错词在后续练习中优先出现，同时不修改主学习掌握与每日统计。
- **主要负责文件：** `SpellingAnswerChecker.java`、`SpellingPracticeActivity.java`、`PracticeRepository.java`、`MasteryQueue.java`、`WordSummaryAdapter.java`、`activity_spelling_practice.xml`、`MainActivity.java`。
- **核心类与方法：** `SpellingAnswerChecker.normalize()`／`isBlank()`／`isCorrect()`，`PracticeRepository.getSpellingCandidates()`／复用 `recordWrongReviewMistake()`，`SpellingPracticeActivity.loadRound()`／`renderQuestion()`／`submitCheck()`／`showCorrectFeedback()`／`showWrongFeedback()`／`advanceAfterFeedback()`／`handleSaveFailure()`，`MasteryQueue.recordMistake()`／`confirmKnown()`。
- **共享边界：** 错误写回复用成员7的 `PracticeRepository.recordWrongReviewMistake()` 和统一 `wrong_count/last_wrong_at`；本模块不修改 `learning_rounds`、`learned_at/learned_date` 或 `daily_book_stats`。

## 功能实现答疑

### Q1. 拼写练习的候选词怎样选出并排序？用了哪些方法？

**功能目标：** 只从当前词书已掌握词中选最多每日目标数，优先练历史错误更多的词。

**实现步骤：**
1. `SpellingPracticeActivity.loadRound()` 读取 `bookId` 和 `AppPreferences.getDailyGoal()`，后台调用 `PracticeRepository.getSpellingCandidates(bookId, dailyGoal)`。
2. SQL 用 `word_learning INNER JOIN words`，条件为 `w.book_id=? AND wl.learned_at IS NOT NULL`。
3. 按 `wrong_count DESC`、`last_wrong_at DESC`（空值后置）、`source_order ASC`、`id ASC` 排序并 `LIMIT ?`，结果封装为不可变 `WrongReviewCandidate` 列表。

**关键方法：**
- `PracticeRepository.getSpellingCandidates()`：已掌握候选和优先级查询。
- `SQLiteDatabase.rawQuery()`：绑定当前书 ID 和 limit。
- `SpellingPracticeActivity.loadRound()`：调用候选查询并处理空／错误状态。

**边界与异常：** 未掌握词不会进入拼写；没有已掌握词时显示“暂无已掌握单词”；候选数不足每日目标时返回实际数量；不混入另一本书。

**验证证据：** `PracticeRepositoryInstrumentedTest` 的拼写候选测试验证已掌握过滤、错误优先级、空书和排序；`SpellingQueueTest` 验证队列上限与重排规则。

### Q2. 进入拼写页后怎样构建本轮队列和题面？用了哪些方法？

**功能目标：** 把候选词转换成内存队列，并在加载完成后显示第一道中文题面。

**实现步骤：**
1. `SpellingPracticeActivity.loadRound()` 发送 `requestId = ++operationRequestId`，显示 loading；成功回调时再检查 `isCurrentOperation(requestId)`。
2. `applyCandidates(candidates)` 用 `LinkedHashMap` 按 `wordId` 去重写入 `wordsById` 与 `initialWords`，再调用 `MasteryQueue.fromInitialSelection(initialWords)`。
3. 最后 `renderQuestion()` 显示当前词性（存在时）、中文释义、输入框和检查按钮。

**关键方法：**
- `SpellingPracticeActivity.loadRound()`／`applyCandidates()`。
- `MasteryQueue.fromInitialSelection()`：内存队列初始化。
- `SpellingPracticeActivity.renderQuestion()`：题面渲染入口。

**边界与异常：** 空候选走 `showEmpty()`；加载异常走 `showError()`；页面重建会重新 `loadRound()`，不恢复旧队列和输入。

**验证证据：** `SpellingPracticeActivityInstrumentedTest.spellingHandlesBlankCorrectWrongRetryAndCompletion` 验证加载、题面和流程；`rebuiltSpellingActivityStartsFreshRoundAndKeepsSavedMistake` 验证重建行为。

### Q3. 拼写题面怎样显示中文、词性、输入框并隐藏英文答案？用了哪些方法？

**功能目标：** 用户只能看到中文提示和输入控件，不能提前看到英文和音标。

**实现步骤：**
1. `renderQuestion()` 从 `queue.getCurrentEntry()` 和 `wordsById` 取当前 `Word`，设置进度文本 `待拼写 当前数/总数`。
2. `partOfSpeechText` 和 `meaningText` 分别绑定词性（无值隐藏）与中文释义；`input.setText("")` 清空输入并启用，错误文本隐藏。
3. 布局 `activity_spelling_practice.xml` 的 `spelling_question_container` 只包含词性、释义、输入框、错误文本和检查按钮，不包含答案／音标控件；反馈页由 `feedbackContainer` 在判定后显示。

**关键方法：**
- `SpellingPracticeActivity.renderQuestion()`：题面绑定。
- `activity_spelling_practice.xml`：题面／反馈容器布局。
- `SpellingPracticeActivity.showCorrectFeedback()`／`showWrongFeedback()`：判定后答案展示。

**边界与异常：** 词性为空时隐藏标签；输入框 `inputType` 为单行无建议文本；题面阶段错误提示清空，空白提交只在 `spelling_error_text` 显示提示，不推进队列。

**验证证据：** 模拟器题面只显示中文释义和输入框，提交后反馈才显示正确答案；`spellingHandlesBlankCorrectWrongRetryAndCompletion` 验证题面与反馈切换。

### Q4. `SpellingAnswerChecker.normalize()` 怎样处理 null、首尾空格和大小写？

**功能目标：** 将所有答案统一成可比较字符串，同时避免地区语言差异。

**实现步骤：**
1. `normalize(raw)` 对 `raw == null` 返回空串。
2. 非 null 调用 `raw.trim()` 去掉首尾空白。
3. 调用 `toLowerCase(Locale.ROOT)` 转为不受地区设置影响的小写字符串并返回。

**关键方法：**
- `SpellingAnswerChecker.normalize()`：规范化入口。
- `String.trim()`／`toLowerCase(Locale.ROOT)`：首尾空白与大小写处理。
- `SpellingPracticeActivity.submitCheck()`：读取 `input.getText().toString()` 后调用规范化相关判断。

**边界与异常：** 只忽略首尾空白和大小写，不删除内部空格，不做同义词、拼写距离或音近替换；null 等价空串。

**验证证据：** `SpellingAnswerCheckerTest` 覆盖 null、空串、`AbAnDon`、首尾空格和混合大小写；界面测试验证这些输入在拼写流程中的结果。

### Q5. 空白输入怎样判定并提示？用了哪些方法？

**功能目标：** 空白拼写不推进队列、不计错、不调用数据库，只提示用户输入。

**实现步骤：**
1. `submitCheck()` 首先要求 `state==QUESTION` 或 `SAVE_ERROR`，否则直接返回。
2. 读取原始输入后调用 `SpellingAnswerChecker.isBlank(rawInput)`；内部是 `normalize(raw).isEmpty()`。
3. 为真时把 `state` 设为 `QUESTION`、`errorText` 设为 `spelling_blank` 并显示，启用输入框和检查按钮，然后 `return`。

**关键方法：**
- `SpellingPracticeActivity.submitCheck()` 的空白分支。
- `SpellingAnswerChecker.isBlank()`：基于 `normalize()` 判断。
- `TextView.setText()`／`setVisibility()`：错误文本显示。

**边界与异常：** 空串、全空格和 null 都视为空白；空白分支不递增 `operationRequestId`，不调用 `queue.recordMistake()` 或 `PracticeRepository`，当前词和错误次数不变。

**验证证据：** `SpellingPracticeActivityInstrumentedTest.spellingHandlesBlankCorrectWrongRetryAndCompletion` 验证空白提交后题面不变、错误次数不变、输入可再次使用；`SpellingAnswerCheckerTest` 验证 `isBlank()`。

### Q6. `isCorrect()` 怎样做严格拼写判定？用了哪些方法？

**功能目标：** 忽略首尾空白和大小写，但严格要求每个字母与标准单词一致。

**实现步骤：**
1. `isCorrect(raw, expectedWord)` 先对 `expectedWord` 调用 `normalize()` 得到 `expected`。
2. 若 `expected.isEmpty()` 返回 false；否则对 `raw` 调用 `normalize()`。
3. 用 `equals()` 比较规范化后的输入与预期词，完全相等才返回 true。

**关键方法：**
- `SpellingAnswerChecker.isCorrect()`：严格相等入口。
- `SpellingAnswerChecker.normalize()`：两侧同样规范化。
- `SpellingPracticeActivity.submitCheck()`：调用 `isCorrect()` 分支。

**边界与异常：** `AbAnDon` 和 ` abandon ` 判对；`aban don`、漏字母、多字母、错字母判错；不接受通配符、近似拼写或只输入中文释义。

**验证证据：** `SpellingAnswerCheckerTest` 覆盖正确大小写、首尾空白、内部空格、错字和空标准词；`SpellingPracticeActivityInstrumentedTest` 验证正确与错误反馈分支。

### Q7. 拼写错误时怎样保存数据库并把词重排到队尾？用了哪些方法？

**功能目标：** 非空错误必须把统一错误次数加一并重排，保存成功后才显示错误反馈。

**实现步骤：**
1. `submitCheck()` 判定非空且 `isCorrect()` 为 false 后，`requestId = ++operationRequestId`，设置 `state=SAVING`，禁用输入框和检查按钮，隐藏旧错误文本。
2. `databaseExecutor` 中新建 `PracticeRepository` 调用 `recordWrongReviewMistake(wordId)`，更新 `word_learning.wrong_count+1`、`last_wrong_at`。
3. 成功回调检查请求号、状态和当前词仍相同后，`queue.recordMistake(wordId)` 移到队尾，`state=WRONG_FEEDBACK`，`showWrongFeedback(word)` 显示正确答案和释义。

**关键方法：**
- `SpellingPracticeActivity.submitCheck()` 错误分支。
- `PracticeRepository.recordWrongReviewMistake()`：统一错误字段更新。
- `MasteryQueue.recordMistake()`：内存队列移到队尾。

**边界与异常：** 只有 `learned_at IS NOT NULL` 的词能被更新；队列移动发生在数据库成功回调之后；错误反馈页的“下一个单词”由 `advanceAfterFeedback()` 处理，不会再次计错。

**验证证据：** `SpellingPracticeActivityInstrumentedTest.spellingHandlesBlankCorrectWrongRetryAndCompletion` 验证错误后重排和正确答案显示；`PracticeRepositoryInstrumentedTest` 验证错误次数加一与固定时钟。

### Q8. 拼写保存失败时怎样保留输入并允许重试？用了哪些方法？

**功能目标：** 数据库异常不会吞掉用户已输入的内容，也不会错误移动队列。

**实现步骤：**
1. 错误分支在调用仓库前已把状态设为 `SAVING` 并禁用输入和按钮；仓库抛出异常后主线程调用 `handleSaveFailure()`。
2. `handleSaveFailure()` 只在 `state==SAVING` 时把状态改为 `SAVE_ERROR`，重新启用 `input` 与 `checkButton`，显示 `spelling_save_failed` 错误文本。
3. 它把 `questionContainer` 设为可见、`feedbackContainer` 设为隐藏，但没有调用 `renderQuestion()` 清空输入，也没有调用 `queue.recordMistake()`；用户再次点检查会重走 `submitCheck()`。

**关键方法：**
- `SpellingPracticeActivity.handleSaveFailure()`：失败恢复。
- `SpellingPracticeActivity.submitCheck()` 的 `SAVE_ERROR` 可重试条件。
- `PracticeRepository.recordWrongReviewMistake()`：异常触发点。

**边界与异常：** 失败时原题、原输入和原队列不变；错误次数保持旧值；不显示“拼写错误”或正确答案，避免把未成功提交当成已判定错误。

**验证证据：** `SpellingPracticeActivityInstrumentedTest.saveFailurePreservesQuestionInputAndQueueUntilRetrySucceeds` 用 SQLite 触发器强制失败，断言输入与题目保留，移除触发器后重试成功。

### Q9. 拼写正确后怎样立即移出并显示反馈？为什么正确分支不写数据库？

**功能目标：** 正确时从当前内存队列移出该词，显示完整单词和释义，但不修改历史错误事实。

**实现步骤：**
1. `submitCheck()` 在 `isCorrect()` 为真时调用 `queue.confirmKnown(wordId)`；返回 false 就直接退出。
2. 调用 `hideKeyboard()`，设置 `state=CORRECT_FEEDBACK`，再 `showCorrectFeedback(word)`：显示“拼写正确”、完整单词和释义，显示“下一个单词”。
3. 正确分支没有调用 `PracticeRepository`，所以不改 `word_learning`、`learning_rounds` 或 `daily_book_stats`；`wrong_count/last_wrong_at` 不清零。

**关键方法：**
- `SpellingPracticeActivity.submitCheck()` 正确分支。
- `SpellingPracticeActivity.showCorrectFeedback()`。
- `MasteryQueue.confirmKnown()`：移出当前内存队列。

**边界与异常：** 拼写正确不会把未掌握词变已掌握；不会减少历史错误次数；不会改今日已学、今日已背或连续天数；点击“下一个单词”只是继续，不是移出时机。

**验证证据：** `SpellingPracticeActivityInstrumentedTest.spellingHandlesBlankCorrectWrongRetryAndCompletion` 验证正确反馈；`SpellingQueueTest` 验证确认后队列减少；每日表不变由仪器测试快照覆盖。

### Q10. 反馈后“下一个单词”怎样决定下一题或完成？用了哪些方法？

**功能目标：** 统一处理正确和错误反馈后的继续动作，队列空时进入完成页。

**实现步骤：**
1. `SpellingPracticeActivity.setupListeners()` 将 `nextButton` 点击绑定到 `advanceAfterFeedback()`。
2. `advanceAfterFeedback()` 只在 `state==CORRECT_FEEDBACK` 或 `WRONG_FEEDBACK` 时继续；若 `queue==null` 调 `showError()`。
3. 若 `queue.isFinished()` 调 `showComplete()`，否则调用 `renderQuestion()` 显示下一题。

**关键方法：**
- `SpellingPracticeActivity.advanceAfterFeedback()`。
- `MasteryQueue.isFinished()`／`getCurrentEntry()`。
- `SpellingPracticeActivity.showComplete()`／`renderQuestion()`。

**边界与异常：** 错误反馈时该词刚被 `recordMistake()` 放回队尾，所以下一题一般不是同一词；正确反馈时该词已从队列移出；`SAVE_ERROR` 和 `QUESTION` 状态不会被此方法推进。

**验证证据：** `SpellingPracticeActivityInstrumentedTest.spellingHandlesBlankCorrectWrongRetryAndCompletion` 完整走完空白、正确、错误、重试和完成；源码中 `advanceAfterFeedback()` 的状态检查可从上述行为核对。

### Q11. 拼写练习完成清单和页面销毁怎样实现？用了哪些方法？

**功能目标：** 所有不同单词至少拼对一次后显示本轮清单；退出或重建时不恢复中途队列，但保留已保存错误。

**实现步骤：**
1. 全部拼对后 `showComplete()` 设置 `state=COMPLETE`，隐藏题面／反馈，显示 `completeContainer`，把 `initialWords` 交给 `WordSummaryAdapter`，每词列出一次及释义。
2. `onDestroy()` 执行 `operationRequestId++`、`databaseExecutor.shutdownNow()`、`mainHandler.removeCallbacksAndMessages(null)`，阻止旧请求更新已销毁页面。
3. 重建时新 Activity 在 `onCreate()` 调 `loadRound()`，重新查询 `getSpellingCandidates(bookId, dailyGoal)` 建立新队列；先前已成功写入的错误次数仍在 SQLite。

**关键方法：**
- `SpellingPracticeActivity.showComplete()`、`WordSummaryAdapter`：完成清单。
- `SpellingPracticeActivity.onDestroy()`／`loadRound()`：生命周期与重新加载。
- `PracticeRepository.getSpellingCandidates()`：重建候选。

**边界与异常：** 完成清单只列本轮初始不同词；中途未拼对的队列和输入不恢复，属于首版内存练习设计；重建不会重置已保存错误。

**验证证据：** `SpellingPracticeActivityInstrumentedTest.rebuiltSpellingActivityStartsFreshRoundAndKeepsSavedMistake` 验证重建后的新队列与错误保留；`spellingHandlesBlankCorrectWrongRetryAndCompletion` 验证完成清单。

### Q12. 拼写练习不影响主学习进度的边界怎么保证？用了哪些测试方法？

**功能目标：** 用纯规则、仓库和页面测试覆盖判定、队列、保存失败、重建和统计边界。

**实现步骤：**
1. `SpellingAnswerCheckerTest` 测规范化、空白与正确判定；`SpellingQueueTest` 测答错移队尾、正确移出和完成。
2. `PracticeRepositoryInstrumentedTest` 测拼写候选只取当前书已掌握词、排序和错误字段更新；`SpellingPracticeActivityInstrumentedTest` 测页面空白、正确、错误、保存失败重试、重建和完成。
3. 仪器测试通过数据库快照校验拼写练习不修改 `learning_rounds`、`daily_book_stats` 或掌握日期，错误计数只通过 `recordWrongReviewMistake()` 增加。

**关键方法：**
- `SpellingAnswerCheckerTest`／`SpellingQueueTest`：JUnit 纯规则。
- `PracticeRepositoryInstrumentedTest`：候选与错误更新 SQL。
- `SpellingPracticeActivityInstrumentedTest`：页面状态与异常恢复。

**边界与异常：** 拼写错误会增加统计页累计答错，但这是统一错误事实的预期结果；测试不覆盖语音发音或同义词，因为产品未实现这些功能。

**验证证据：** 当前项目 JUnit 12 个测试类／51 项、Pixel 8／API 37 仪器测试 12 个测试类／35 项全部通过，包含拼写判定、候选、错误更新、页面异常和重建测试。
