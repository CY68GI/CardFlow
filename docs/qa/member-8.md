# 成员8答疑：拼写练习

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共题：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）
> 回答格式：一句话回答 → 代码实现 → 边界与异常 → 验证证据

## 负责范围

拼写练习候选与题面、答案规范化与严格判定、正确／错误反馈、保存失败重试、拼写队列、完成清单和与统一错误字段的边界。

**主要代码：** `SpellingAnswerChecker`、`SpellingPracticeActivity`、`PracticeRepository.getSpellingCandidates()`、复用的 `PracticeRepository.recordWrongReviewMistake()`、`MasteryQueue`、`WordSummaryAdapter`。

## 问答

### Q1. 你负责什么？

**一句话回答：** 我负责拼写练习从选词、显示题面、判断输入到正确／错误反馈、重排、失败重试和完成清单的完整页面流程。
**代码实现：** 拼写把“看到英文再认”变成“看中文主动写英文”，只练当前词书已掌握词；题面隐藏英文，错误写回统一错误次数，正确只从本轮移出。
**验证证据：** `SpellingAnswerChecker`、`SpellingPracticeActivity` 与 `PracticeRepository.getSpellingCandidates()`。
**边界与异常：** 拼写题只来自已掌握词，不包含未掌握词；错词强化的复习流程归成员7。

### Q2. 你具体写了哪里？

**一句话回答：** 我主要写了 `SpellingAnswerChecker` 的规范化与比较、`SpellingPracticeActivity.submitCheck()` 的分支和状态切换，以及 `handleSaveFailure()`、反馈和完成显示。
**代码实现：** 候选 SQL 和错误更新在共享的 `PracticeRepository` 中，与成员7复用；队列移动复用 `MasteryQueue`。我负责把这些能力组织成拼写练习状态机。
**验证证据：** 第 6 章拼写判定、拼写状态机和练习仓库更新证据卡。
**边界与异常：** 拼写只更新统一错误字段，不改掌握状态、今日已学、今日已背或连续天数；历史错误不会因拼对一次清零。

### Q3. 怎么证明有效？

**一句话回答：** 纯测试证明规范化规则和队列，仪器测试证明空白、正确、错误、重排、失败保留输入、重试和重建行为；现场 `abondon` 会显示正确答案并计错，下一题 `a` 拼对显示“拼写正确”。
**代码实现：** 保存失败时用 SQLite 触发器让 `UPDATE` 抛错，测试确认输入框仍保留原文本、当前题未变、错误次数未增，删除触发器后重试成功。
**验证证据：** `SpellingAnswerCheckerTest`、`SpellingQueueTest`、`SpellingPracticeActivityInstrumentedTest`、D16–D18。
**边界与异常：** 拼写中途队列／输入不恢复，重建后重新选词；错词计数共享 PracticeRepository，但主学习与统计逻辑不在本模块。

### Q4. 拼写题从哪里选，为什么先出现错误次数多的词？

**一句话回答：** 只从当前词书已掌握词中按错误次数降序、最近错误时间降序、原顺序升序取最多当前每日目标数；错误越多说明越需要主动回忆，所以优先。
**代码实现：** `getSpellingCandidates(bookId,limit)` 的 WHERE 要求当前 `book_id` 且 `learned_at IS NOT NULL`，不再要求错误大于 0；从未错过的已掌握词也可进入，按原顺序补足。演示中 `abandon` 错 2 次，所以比错 1 次的 `a` 先出现。
**验证证据：** `PracticeRepository.getSpellingCandidates()` 的 SQL 与 `PracticeRepositoryInstrumentedTest`。
**边界与异常：** 这是复习优先级，不是能力标签；错误次数不会因一次拼对自动清零，排序反映长期历史。

### Q5. 空白、大小写、首尾空格、内部空格分别怎么判？

**一句话回答：** 空白只提示不计错；非空先去首尾空白、用 `Locale.ROOT` 转小写、再做完全相等比较，所以 `AbAnDon` 正确，但 `aban don` 和错字仍错误。
**代码实现：** `normalize(raw)` 对 `null` 当空串，否则 `raw.trim().toLowerCase(Locale.ROOT)`；`isBlank()` 看规范化后是否空，`isCorrect()` 要求预期词非空且 `normalize(raw).equals(normalize(expectedWord))`，不做编辑距离、同义词或忽略内部空格。
**验证证据：** `SpellingAnswerChecker.java`、`SpellingAnswerCheckerTest`、页面空白和错误输入测试。
**边界与异常：** 只忽略首尾空白和英文大小写，不支持多答案、释义作答或提示后部分得分。

### Q6. 拼错一次后具体发生什么？为什么先保存再移动队列？

**一句话回答：** 非空错误先进入 `SAVING` 禁用控件，把统一 `wrong_count` 加一、`last_wrong_at` 更新；保存成功后内存队列才移到队尾并显示正确答案，失败时原题和输入不丢。
**代码实现：** `recordWrongReviewMistake()` 只更新已掌握词，影响行数不是 1 会抛异常。页面在后台成功回调中再次确认请求有效且仍是当前词，然后调用 `queue.recordMistake(wordId)`，进入 `WRONG_FEEDBACK`；异常则 `handleSaveFailure()` 恢复 `SAVE_ERROR`，输入框和检查按钮启用，再点检查可重试。
**验证证据：** `SpellingPracticeActivity.submitCheck()`、`handleSaveFailure()`、`PracticeRepository.recordWrongReviewMistake()`、保存失败仪器测试。
**边界与异常：** 若把队列移动放在数据库保存之前，保存失败时界面会先离开当前词、数据库却没记错；这正是测试要防止的假成功。

### Q7. 拼对后单词什么时候移出，为什么不清零历史错误次数？如果正确分支重置错误会怎样？

**一句话回答：** 点“检查”判定正确时立即从内存队列移出并显示完整答案，点“下一个单词”只是继续；正确不写数据库、不重置历史错误，否则长期薄弱排序会丢失。
**代码实现：** `isCorrect` 分支调用 `queue.confirmKnown(wordId)` 后进入 `CORRECT_FEEDBACK`；`showCorrectFeedback()` 展示标题、完整单词和释义，不调用仓库。历史 `wrong_count/last_wrong_at` 保留，能让后续练习继续优先照顾反复错过的词。
**验证证据：** `SpellingPracticeActivity.submitCheck()`、`showCorrectFeedback()`、`SpellingQueueTest`、`spellingHandlesBlankCorrectWrongRetryAndCompletion`。
**边界与异常：** 一次拼对说明本次输出正确，不代表过去没有薄弱记录；如果未来要做“已掌握错误清零”，需要单独设计历史统计与优先级规则。

### Q8. 拼写保存失败时用户已经输入的内容会不会丢？怎么重试？

**一句话回答：** 不会丢。错误发生在后台保存阶段，`handleSaveFailure()` 只恢复输入和按钮、显示错误提示，没有调用 `renderQuestion()` 清空输入；状态变为 `SAVE_ERROR`，再次点“检查”会重新读取同一个输入和当前词。
**代码实现：** 成功路径才把状态改 `WRONG_FEEDBACK` 并移动队列；失败路径恢复 `questionContainer` 与 `feedbackContainer` 的可见性，保留 `EditText` 文本。测试在数据库更新前创建触发器，失败后断言原题、原文本、按钮可用和错误数不变，移除触发器再点成功。
**验证证据：** `SpellingPracticeActivity.handleSaveFailure()`、`saveFailurePreservesQuestionInputAndQueueUntilRetrySucceeds`。
**边界与异常：** 保存失败时不会提示“拼写错误”或正确答案，因为那次错误还没有被系统接受；用户看到的是“保存失败，请重试。”

### Q9. 拼写练习会改变今日已背、掌握状态或连续天数吗？重建页面又怎样？

**一句话回答：** 都不会。拼写只更新统一错误次数和最近错误时间，不写掌握日期、学习轮或每日统计；重建页面重新选词开始新队列，但已保存错误次数保留。
**代码实现：** 正确分支只改内存队列，错误分支只调用 `recordWrongReviewMistake()` 更新 `word_learning` 的 `wrong_count/last_wrong_at`；`rebuiltSpellingActivityStartsFreshRoundAndKeepsSavedMistake()` 验证重建后输入和队列不恢复、错误计数仍保留，且非错误状态与偏好不变。
**验证证据：** `PracticeRepository.recordWrongReviewMistake()`、`SpellingPracticeActivity.loadRound()`、重建与保存失败仪器测试。
**边界与异常：** 统计页累计答错会因拼写错误增加，这是统一错误事实的预期结果；但今日已学只统计主学习首次确认知道的不同词。

---

<a id="common-qa"></a>
### Q10. `SpellingAnswerChecker` 的三个方法具体怎么处理 null、空白、大小写和内部空格？

**一句话回答：** `normalize()` 对 null 返回空串，否则 `trim().toLowerCase(Locale.ROOT)`；`isBlank()` 判断规范化后是否为空；`isCorrect()` 要求标准词规范化非空且与输入规范化后完全相等。

**代码实现：**
- `SpellingAnswerChecker.normalize(String raw)`：`raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT)`；使用 `Locale.ROOT` 避免地区差异影响大小写转换。
- `isBlank(raw)` 调用 `normalize(raw).isEmpty()`；`isCorrect(raw, expectedWord)` 先 `String expected = normalize(expectedWord)`，再判断 `!expected.isEmpty() && normalize(raw).equals(expected)`，没有 `contains`、编辑距离或同义词。
- `SpellingPracticeActivity.submitCheck()` 在 `isBlank(rawInput)` 时设置 `state=QUESTION`、显示 `spelling_blank` 错误文本并启用输入／检查按钮后直接 `return`，不访问数据库、队列或 `operationRequestId`。

**边界与异常：** `AbAnDon` 判定正确；` ban don ` 因为内部空格不等；空串、全空白或 null 不计错；标准词为空时 `isCorrect()` 返回 false。

**验证证据：** `SpellingAnswerCheckerTest` 覆盖 null、大小写、首尾空格、内部空格和错字；`SpellingQueueTest` 与 `SpellingPracticeActivityInstrumentedTest.spellingHandlesBlankCorrectWrongRetryAndCompletion` 验证空白不推进、不增加错误。

### Q11. 拼写错误为什么先进入 `SAVING` 保存数据库，保存成功后才移动内存队列？失败怎样恢复？

**一句话回答：** 错误分支先在后台把 `wrong_count` 加一，成功后才把队列移到队尾并显示正确答案；保存失败则回到 `SAVE_ERROR`，保留当前题、原输入和原队列，用户可重试。

**代码实现：**
- `SpellingPracticeActivity.submitCheck()` 在非空且 `SpellingAnswerChecker.isCorrect` 为 false 时，令 `requestId = ++operationRequestId`、`state = SAVING`、禁用 `input/checkButton`、隐藏错误文本，再调用 `PracticeRepository.recordWrongReviewMistake(wordId)`。
- 成功回调先检查 `isCurrentOperation(requestId)`、`state == SAVING`、队列头仍是同一个 `wordId`，然后 `queue.recordMistake(wordId)`，设置 `state = WRONG_FEEDBACK` 并 `showWrongFeedback(word)`，显示“拼写错误，正确答案：…”和释义。
- 异常或队列校验失败调用 `handleSaveFailure()`：`state = SAVE_ERROR`、重新启用 `input/checkButton`、显示 `spelling_save_failed`，`questionContainer` 可见而 `feedbackContainer` 隐藏；输入框内容没有被清空。

**边界与异常：** `onDestroy()` 递增 `operationRequestId` 并关闭 executor，旧回调不会更新新页面；`PracticeRepository.recordWrongReviewMistake()` 只更新 `learned_at IS NOT NULL` 的词，影响行数不为 1 就抛异常，未掌握词不会被拼写错误累加。

**验证证据：** `SpellingPracticeActivityInstrumentedTest.saveFailurePreservesQuestionInputAndQueueUntilRetrySucceeds` 用 SQLite 触发器强制失败，验证原题／输入保留和重试成功；`spellingHandlesBlankCorrectWrongRetryAndCompletion` 验证错误反馈与重排。

### Q12. 拼写正确分支为什么不写数据库？它怎样保证不改掌握状态、今日进度和连续天数，页面重建又怎样？

**一句话回答：** 正确时 `isCorrect()` 为真后只调用 `queue.confirmKnown(wordId)` 从内存队列移出并显示反馈，不调用 Repository；因此不会改 `word_learning.learned_at`、`daily_book_stats` 或 `learning_rounds`，历史 `wrong_count/last_wrong_at` 也保持不变；重建时 `loadRound()` 按当前数据库重新从已掌握词选词。

**代码实现：**
- `submitCheck()` 正确分支执行 `if (!queue.confirmKnown(wordId)) return;`，随后 `hideKeyboard()`、`state=CORRECT_FEEDBACK`、`showCorrectFeedback(word)`，显示“拼写正确”、完整单词、释义和“下一个单词”。
- 错误分支只通过 `PracticeRepository.recordWrongReviewMistake()` 更新 `word_learning.wrong_count/last_wrong_at`；`PracticeRepository.getSpellingCandidates()` 只从 `learned_at IS NOT NULL` 选词，不写 `daily_book_stats` 或 `learning_rounds`。
- `SpellingPracticeActivity.loadRound()` 把 `getSpellingCandidates(bookId,dailyGoal)` 的结果通过 `applyCandidates()` 建立 `MasteryQueue`；`onDestroy()` 递增请求号并关闭 executor，新 Activity 不恢复旧队列／输入，但数据库中的错误字段保留。

**边界与异常：** 拼写练习不计入“今日已学／今日已背／累计完成天数／连续天数”，只有错误会使统计的累计答错增加；一次正确不会清零历史错误，也不会把未掌握词变成已掌握。

**验证证据：** `SpellingPracticeActivityInstrumentedTest` 的 `spellingHandlesBlankCorrectWrongRetryAndCompletion`、`rebuiltSpellingActivityStartsFreshRoundAndKeepsSavedMistake` 验证流程与重建边界；`PracticeRepositoryInstrumentedTest` 的拼写候选测试验证只从已掌握词按错误优先级选词。

