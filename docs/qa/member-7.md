# 成员7答疑：错词强化复习

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共题：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）
> 回答格式：一句话回答 → 代码实现 → 边界与异常 → 验证证据

## 负责范围

从已掌握词中筛选历史答错词、错误优先级与数量限制、正面回忆／查看释义、又忘了／记住了状态机、统一错误字段写回和练习完成清单。

**主要代码：** `WrongReviewSelector`、`PracticeRepository.countWrongReviewCandidates()/getWrongReviewCandidates()/recordWrongReviewMistake()`、`WrongReviewActivity`、`MasteryQueue`、`WordSummaryAdapter`、`MainActivity.refreshPracticeCandidates()/openWrongReview()`。

## 问答

### Q1. 你负责什么？

**一句话回答：** 我负责错词强化复习的候选、卡片状态和错误写回，让已掌握但仍容易忘的词再次主动回忆并重新排队。
**代码实现：** 只有当前词书已掌握且历史答错过的词会进入；正面先回忆，查看答案后“又忘了”累加统一错误并回队尾，“记住了”只移出本轮。
**验证证据：** `WrongReviewSelector`、`WrongReviewActivity` 和 `PracticeRepository` 的错词方法。
**边界与异常：** 只选择已掌握且历史答错大于 0 的词；只读已背复习归成员5，拼写输出归成员8。

### Q2. 你具体写了哪里？

**一句话回答：** 我主要写了 `WrongReviewSelector.select()` 的筛选排序、`getWrongReviewCandidates()` 的候选 SQL、`WrongReviewActivity` 的展示／判断状态机，以及 `submitForgot()` 的保存顺序。
**代码实现：** 队列移动复用 `MasteryQueue`，数据库只更新错误数和最近错误时间；完成清单复用 `WordSummaryAdapter`。`recordWrongReviewMistake()` 与成员8拼写错误共用。
**验证证据：** 第 6 章错词筛选证据卡、练习仓库更新证据卡和测试证据卡 A／B。
**边界与异常：** 又忘了会写统一错误字段，但不会写主学习轮、掌握日期或每日统计；记住了只改内存队列。

### Q3. 怎么证明有效？

**一句话回答：** 纯规则测排序和队列，仪器测试测候选 SQL、页面完整流程、双击、强制保存失败和重建；现场看到 `abandon` 被“又忘了”后回到队尾，下一个出现 `a`。
**代码实现：** 测试还给 `alpha` 设定原始错误 3，连续点两次“又忘了”后数据库只变 4；失败触发器存在时页面不前进也不假装成功。
**验证证据：** `WrongReviewSelectorTest`、`WrongReviewQueueTest`、`PracticeRepositoryInstrumentedTest`、`WrongReviewActivityInstrumentedTest`、D14–D15。
**边界与异常：** 练习中途队列不持久化；重建后重新选词属于预期边界，已保存错误次数仍保留。

### Q4. 哪些词能进入错词强化，怎样排序和限制数量？

**一句话回答：** 只取当前词书里 `learned_at IS NOT NULL` 且 `wrong_count>0` 的词，按错误次数降序、最近错误时间降序、原顺序升序取最多当前每日目标数个。
**代码实现：** `getWrongReviewCandidates(bookId,limit)` 的 SQL 已做条件、排序和 `LIMIT`；`WrongReviewSelector.select()` 再用 `LinkedHashMap.putIfAbsent` 去重并稳定排序，保持同一结果语义。入口的“可复习数”由 `countWrongReviewCandidates(bookId)` 统计，为 0 时按钮禁用。
**验证证据：** `PracticeRepository.getWrongReviewCandidates()`、`WrongReviewSelector.select()`、`MainActivity.applyPracticeCandidateCounts()`。
**边界与异常：** 未掌握的词即使答错过也不会进错词强化；它们先留在主学习轮或错词总数中继续学习。

### Q5. 为什么正面不直接显示释义，和已背复习有什么区别？

**一句话回答：** 已背复习是查看清单，错词强化是主动回忆练习；先隐藏释义，用户尝试回忆后点“查看释义”，才出现判断按钮，防止只是滑过答案。
**代码实现：** `renderFront()` 清空并隐藏词性、释义，只留单词、可选音标和“查看释义”；`revealCurrentWord()` 进入 `REVEALED`，显示词性（存在时）、释义并切换到回答按钮。
**验证证据：** `WrongReviewActivity.renderFront()`、`revealCurrentWord()` 和页面仪器测试对 `View.VISIBLE／GONE` 的断言。
**边界与异常：** 这里仍复用单词、音标、释义和统一错误数据，不新增独立词表。

### Q6. “又忘了”和“记住了”分别修改什么？

**一句话回答：** “又忘了”把 `wrong_count` 加一、更新 `last_wrong_at` 并把词移到本轮队尾；“记住了”只从内存本轮移出，不改数据库、不清零历史错误。
**代码实现：** “又忘了”先在后台保存成功，再调用 `queue.recordMistake(wordId)`；“记住了”直接 `queue.confirmKnown(wordId)`，队列还有词就显示下一张正面，全部确认就显示本轮完成清单。
**验证证据：** `WrongReviewActivity.submitForgot()`、`rememberCurrentWord()`、`PracticeRepository.recordWrongReviewMistake()`。
**边界与异常：** 拼写正确和“记住了”都不会把历史错误归零，所以错误次数表示长期薄弱历史，不是当前是否答对。

### Q7. 为什么退出后错误次数还在，但练到一半的队列不恢复？

**一句话回答：** 每次“又忘了”都在数据库更新成功后返回，因此错误事实已持久化；队列对象只在 `WrongReviewActivity` 内存，页面销毁重建时重新查候选并新建 `MasteryQueue`。
**代码实现：** `rebuiltActivityStartsFreshRoundAndKeepsPersistedMistake` 重建页面后看到新一轮队列，但刚从 3 变为 4 的错误次数仍在。这样不需要为补充练习增加一套持久化轮表，也不丢已经产生的错误记录。
**验证证据：** `WrongReviewActivity.loadRound()` 每次调用 `getWrongReviewCandidates()`；`rebuiltActivityStartsFreshRoundAndKeepsPersistedMistake`。
**边界与异常：** 主学习轮不同，它有 `learning_rounds` 与 `learning_round_items`，所以完整支持断点恢复；错词强化是补充训练，不承诺恢复中途状态。

### Q8. 错词强化会不会改变掌握进度、今日已学、连续学习或统计？

**一句话回答：** 不会改变掌握状态、今日已学、是否已背、完成天数或连续天数；唯一写入是统一 `wrong_count` 和 `last_wrong_at`，所以统计页“累计答错”会增加。
**代码实现：** `recordWrongReviewMistake()` 的 UPDATE 只写两列且限定 `learned_at IS NOT NULL`，不触碰 `learned_at/learned_date`、`learning_rounds` 或 `daily_book_stats`；测试快照也验证非错误状态和偏好不变。
**验证证据：** `PracticeRepository.recordWrongReviewMistake()`、`wrongReviewInteractionsDoubleClickPersistAndComplete` 的 `nonWrongBefore`／`prefsBefore` 断言。
**边界与异常：** 统计页的累计错误是跨功能统一的，因此主学习、错词强化、拼写错误都会影响它，但只有“确认知道”影响今日已学。

### Q9. 快速连点“又忘了”为什么只加一次？如果保存失败或顺序写反会怎样？

**一句话回答：** 第一次点击进入 `SAVING` 并禁用按钮，重复回调因状态不符直接退出；只有数据库更新成功后才移动内存队列；若先把队列移走再保存，失败时界面会假装成功而数据库没有记录。
**代码实现：** 双击测试中 `forgot.performClick()` 连调两次，原始错误 3 最终只到 4，并停在同一轮的下一张；保存失败测试用 `BEFORE UPDATE` 触发器抛 `RAISE(ABORT)`，`recordWrongReviewMistake()` 检测影响行数不是 1 后抛异常，页面 `handleSaveFailure()` 恢复 `REVEALED`、启用按钮、提示重试，队列仍为当前词。
**验证证据：** `WrongReviewActivity.submitForgot()`、`PracticeRepository.recordWrongReviewMistake()`、`wrongReviewInteractionsDoubleClickPersistAndComplete`、`saveFailureKeepsCurrentWordRetryableAndDoesNotAdvance`。
**边界与异常：** 按钮禁用和状态检查防止当前页面重复提交，SQL 条件防止更新不存在或未掌握词；真正跨进程并发不在本机单用户课程项目范围内。

---

<a id="member-8"></a>
### Q10. 错词候选的 SQL 条件和 `LIMIT` 是怎样实现的？

**一句话回答：** 从 `word_learning INNER JOIN words` 只选当前词书、`learned_at IS NOT NULL` 且 `wrong_count > 0` 的词，按错误次数降序、最近错误时间降序（空值后置）、原始顺序和 ID 升序取 `LIMIT ?`；入口计数用同条件 `COUNT(*)`。

**代码实现：**
- `PracticeRepository.getWrongReviewCandidates(bookId,limit)` 的 `WHERE` 是 `w.book_id=? AND wl.learned_at IS NOT NULL AND wl.wrong_count > 0`；排序为 `wrong_count DESC`、`CASE WHEN last_wrong_at IS NULL THEN 1 ELSE 0 END ASC`、`last_wrong_at DESC`、`source_order ASC`、`id ASC`，最后 `LIMIT ?`。
- `rawQuery` 绑定 `bookId`、`limit` 两个参数；`countWrongReviewCandidates(bookId)` 使用相同业务条件但不排序、不 LIMIT。
- 查询把每行转成 `WrongReviewCandidate`（`learned=true`、`wrongCount`、`lastWrongAt`），再交给 `WrongReviewSelector.select(candidates,limit)` 做纯逻辑去重和稳定排序。

**边界与异常：** 未掌握的 `wrong_count>0` 词不会进入候选；`limit` 由页面传入当前 `daily_goal`，所以每轮最多当前每日目标数；`learned_at IS NULL` 或 `wrong_count=0` 都不计入“可复习”。

**验证证据：** `PracticeRepositoryInstrumentedTest.candidatesFilterMasteredWrongWordsAndRespectOrderAndLimit` 验证 SQL 过滤、优先级和 limit；`WrongReviewSelectorTest` 验证纯逻辑过滤／去重／排序；`WrongReviewActivityInstrumentedTest.practiceTabShowsFiveEntriesCurrentBookCountAndEmptyState` 验证入口数量与空态。

### Q11. `WrongReviewActivity` 的 `FRONT/REVEALED/SAVING` 状态与“又忘了／记住了”分别修改什么？

**一句话回答：** `FRONT` 只显示正面和查看释义；`REVEALED` 显示词性／释义和判断按钮；`又忘了` 进入 `SAVING` 调数据库成功后才把词移队尾，`记住了` 只在内存 `MasteryQueue.confirmKnown()` 移出本轮，不写数据库。

**代码实现：**
- `renderFront()` 设置 `state=FRONT`，清空词性／释义并隐藏 `answerActions`；`revealCurrentWord()` 仅在 `state==FRONT` 时设置 `state=REVEALED` 并显示 `answerActions`。
- `submitForgot()` 仅 `state==REVEALED` 可进入：递增 `operationRequestId`、`state=SAVING`、`setAnswerButtonsEnabled(false)`，后台 `PracticeRepository.recordWrongReviewMistake(wordId)` 成功后才检查队列并 `queue.recordMistake(wordId)`，随后 `renderFront()`；异常调用 `handleSaveFailure()`，恢复 `REVEALED`、启用按钮并 Toast。
- `rememberCurrentWord()` 只调用 `queue.confirmKnown(current.getWordId())`，未完成则 `renderFront()`，全部为空则 `showComplete()`，不调用 Repository 写方法。

**边界与异常：** `state` 与按钮禁用防止重复提交；`recordWrongReviewMistake()` 只对 `learned_at IS NOT NULL` 的词加一并更新 `last_wrong_at`，影响行数不为 1 就抛异常；`记住了` 后历史错误次数保持不变。

**验证证据：** `WrongReviewActivityInstrumentedTest.wrongReviewInteractionsDoubleClickPersistAndComplete` 验证双击只加一次并完成；`saveFailureKeepsCurrentWordRetryableAndDoesNotAdvance` 验证失败不推进可重试；`WrongReviewQueueTest` 验证重排／移出。

### Q12. 为什么错词强化重建会重新选词，但答错次数不会丢？`loadRound()` 与 `onDestroy()` 怎样配合？

**一句话回答：** 候选与队列只保存在 Activity 内存；`onDestroy()` 递增 `operationRequestId` 并关闭数据库线程，新页面 `loadRound()` 重新查数据库按最新错误优先级建队列；已提交的 `wrong_count/last_wrong_at` 在 SQLite 中，所以次数保留而队列不恢复。

**代码实现：**
- `WrongReviewActivity.loadRound()` 用书中 `bookId` 和 `AppPreferences.getDailyGoal()` 调 `PracticeRepository.getWrongReviewCandidates(bookId,dailyGoal)`，回调只接受当前请求号；结果经 `applyCandidates()` 用 `MasteryQueue.fromInitialSelection()` 建立内存队列。
- `onDestroy()` 执行 `operationRequestId++`、`databaseExecutor.shutdownNow()`、`mainHandler.removeCallbacksAndMessages(null)`，退出的页面不会再写 UI。
- `rememberCurrentWord()` 不写库；`submitForgot()` 在成功前已通过 `recordWrongReviewMistake()` 写入 `wrong_count/last_wrong_at`，但不写 `learning_rounds` 或 `daily_book_stats`。

**边界与异常：** Activity 被系统重建时，未提交的当前词与队列会重新从数据库选词；如果保存失败，`handleSaveFailure()` 只恢复当前卡片，下次重建再按数据库状态选词；不能声称错词强化支持中途断点恢复。

**验证证据：** `WrongReviewActivityInstrumentedTest.rebuiltActivityStartsFreshRoundAndKeepsPersistedMistake` 验证重建后新队列、已保存错误保留；`PracticeRepositoryInstrumentedTest.recordMistakeUpdatesOnlyExistingMasteredWordWithFixedClock` 验证固定时钟更新字段。

