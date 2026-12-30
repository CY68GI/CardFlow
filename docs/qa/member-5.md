# 成员5答疑：已背单词复习与单词搜索

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共题：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）
> 回答格式：一句话回答 → 代码实现 → 边界与异常 → 验证证据

## 负责范围

已背单词复习列表、复习排序、当前词书内的英文／中文释义搜索、输入规范化、LIKE 转义、参数化只读查询和结果状态展示。

**主要代码：** `ReviewActivity`、`ReviewSort`、`LearnedWordItem`、`LearnedWordAdapter`、`LearningRepository.getLearnedReviewWords()`、`WordSearchQuery`、`WordSearchRepository`、`WordSearchResultAdapter`。

## 问答

### Q1. 你负责什么？

**一句话回答：** 我负责已背单词的只读复习列表，以及只在当前词书内进行的单词搜索。
**代码实现：** 复习页回答“我已经背过哪些词、哪些错得更多”；搜索回答“当前词书里某个英文或中文释义对应哪个词、现在是否掌握”。两者都只读取数据。
**验证证据：** `ReviewActivity`、`ReviewSort`、`WordSearchQuery`、`WordSearchRepository`。
**边界与异常：** 复习和搜索都是只读，不更新错误次数、掌握状态或每日统计；错误更新分别由成员3、7、8负责。

### Q2. 你具体写了哪里？

**一句话回答：** 我主要写了 `ReviewSort` 的排序比较器、`ReviewActivity` 的只读加载，以及 `WordSearchQuery` 的规范化和转义、`WordSearchRepository` 的搜索 SQL。
**代码实现：** 已背列表由 `getLearnedReviewWords()` 查询后按错误次数、最近时间、原顺序排序；搜索先清洗输入、生成安全 `LIKE` 模式，再按当前 `book_id` 查询并去重排序。
**验证证据：** 第 6 章“单词搜索如何安全地只读查询”和测试证据卡“搜索和统计只读快照”。
**边界与异常：** 搜索只查当前词书，不跨 CET4/CET6；不提供在线词典、模糊纠错或词根匹配。

### Q3. 怎么证明有效？

**一句话回答：** 排序和查询规则有纯 JUnit，真实 SQLite 和页面测试证明中英文、词书隔离、只读以及学习后重新查询能更新状态。
**代码实现：** 演示中搜索 `abandon` 显示“已掌握、答错 1 次”；复习页 5 个词顺序正确，打开和返回前后学习表完全不变。
**验证证据：** `ReviewSortTest`、`WordSearchQueryTest`、搜索仓库和页面仪器测试、D11–D12。
**边界与异常：** 只读验证覆盖数据库和偏好快照；不替代成员6统计只读与成员3学习恢复测试。

### Q4. 已背复习按什么排序，为什么不是按字母顺序？

**一句话回答：** 先按答错次数降序，再按最近答错时间降序（空值排后），再按词书原始顺序和 ID；目的是让更需要回顾的词优先，而不是做字典。
**代码实现：** `ReviewSort.compare()` 首先比较 `wrongCount`，相同的比较 `lastWrongAt`；从未错过的词时间空置后；仍相同才按 `sourceOrder`。演示中 `abandon`、`a` 各错一次，因比零错误词优先排前。
**验证证据：** `ReviewSort.java`、`LearningRepository.getLearnedReviewWords()`、`ReviewSortTest`。
**边界与异常：** 这是累计错误优先级的只读展示，不是能力评级，也不自动清零。

### Q5. 复习列表是不是把所有词书混在一起？打开和返回会改变错误次数吗？

**一句话回答：** 不会混，也不修改。`getLearnedReviewWords(bookId)` 加 `w.book_id=?` 且只选已掌握词；页面只查询和展示，没有写数据库调用。
**代码实现：** 切换 CET4／CET6 后传入不同词书 ID，标题数量也按返回 items 的 `size()` 设置；`ReviewActivity` 只调用 `getReadableDatabase()` 路径查询并交给 Adapter，没有写数据库接口。
**验证证据：** `ReviewActivity.loadReviewWords()`、`getLearnedReviewWords()`、统计与搜索只读快照测试方法。
**边界与异常：** 只有当天已背首页才显示“复习”按钮，但复习列表本身包含当前词书全部历史已掌握词，不只当天学的词。

### Q6. 搜索怎么支持大小写、中文和首尾空格？为什么只查当前词书？

**一句话回答：** `from()` 先 `trim()` 再转小写，SQL 对英文规范词和中文释义都用参数化 `LIKE`；WHERE 同时限定 `w.book_id=?`，所以不会读到另一本词书。
**代码实现：** 例如输入 `  AbAnDon  ` 归一化成 `abandon`；中文输入“放弃”会命中释义包含该片段的当前书词条。空输入直接提示“请输入关键词”，不发查询。
**验证证据：** `WordSearchQuery.from()`、`getContainsPattern()`、`WordSearchRepository.search()` 和 `searchMatchesEnglishAndChineseOnlyInsideSelectedBook`。
**边界与异常：** 是子串包含匹配，不是拼音、拼写纠错或跨语言翻译；中文大小写概念不适用，中文片段按原字符匹配。

### Q7. 如果输入 `%` 或 `_` 会发生什么？如果删掉 `escapeLike()` 会怎样？

**一句话回答：** `escapeLike()` 会在 `\`、`%`、`_` 前加反斜杠，SQL 用 `LIKE ? ESCAPE '\'`，它们按普通字符匹配；删掉后输入 `%` 会变成“匹配任意内容”，结果暴增。
**代码实现：** 用户输入不直接拼 SQL，而是先构造绑定参数 `pattern`，再通过 `rawQuery(sql,new String[]{bookId,pattern,pattern})` 传入；SQL 注入字符也只是参数值，不改变 SQL 结构。
**验证证据：** `WordSearchQuery.escapeLike()`、`WordSearchRepository.search()`、`WordSearchQueryTest`。
**边界与异常：** 安全依赖“参数化＋转义”两者一起；只做字符串替换拼接并不安全。

### Q8. 搜索结果为什么 `abandon` 排最前，重复结果怎样处理？

**一句话回答：** `sortDistinct()` 先按词 ID 去重；若一个结果是英文完全匹配就排在只匹配中文／子串的词前，其余按词书原顺序和 ID，所以精确的 `abandon` 最前。
**代码实现：** `isExactEnglishMatch()` 用规范化后的单词与完整查询比较；同优先级按 `sourceOrder` 再按 `wordId`，保证结果稳定。Adapter 显示最新掌握状态，累计答错大于 0 才显示次数。
**验证证据：** `WordSearchQuery.sortDistinct()`、`WordSearchRepository.search()`、`searchRanksExactEnglishFirstAndReturnsLearningState`。
**边界与异常：** 只做完全匹配优先，不是相关度评分或模糊搜索。

### Q9. 怎样证明搜索和复习是只读的？为什么学习后再次搜索能看到新状态？

**一句话回答：** 页面只调用仓库的 `getReadableDatabase()`，没有写操作；每次提交重新执行查询并重新读取 `word_learning`，所以状态是数据库最新值。
**代码实现：** 仪器测试先对 `word_learning`、`learning_rounds`、`learning_round_items`、`daily_book_stats` 和偏好做字符串快照，搜索前后完全相等；随后从仓库完成一次 `confirmKnown`，再次提交同一搜索，结果由“未学习”变“已掌握”。
**验证证据：** `WordSearchActivityInstrumentedTest.searchIsReadOnlyAndShowsUpdatedMasteryAfterRequery()`、`WordSearchRepository` 的 `LEFT JOIN word_learning`。
**边界与异常：** 搜索不缓存旧列表；页面保留查询文本，但提交时会重新查库。复习页在 `onResume()` 重新加载，也读取最新已掌握集合。

---

<a id="member-6"></a>
### Q10. `WordSearchRepository.search()` 怎样避免 SQL 注入并保证只查当前词书？

**一句话回答：** 搜索 SQL 使用 `rawQuery(sql, args)`，词书 ID 和两个 LIKE 模式都通过 `?` 占位符绑定，用户输入不拼进 SQL；`WHERE w.book_id = ?` 同时限制当前词书。

**代码实现：**
- `WordSearchRepository.search(bookId, query)` 的 SQL 是 `... WHERE w.book_id = ? AND (w.normalized_word LIKE ? ESCAPE '\' OR w.meaning LIKE ? ESCAPE '\')`；`rawQuery(sql, new String[]{String.valueOf(bookId), pattern, pattern})` 只传绑定参数。
- `pattern = query.getContainsPattern()`；`WordSearchQuery.escapeLike()` 对 `\`、`%`、`_` 前加 `\`，所以用户输入的通配符按普通字符匹配；`query.isBlank()` 直接返回空列表，不执行 SQL。
- 结果再交给 `query.sortDistinct(results)` 做去重和排序。

**边界与异常：** `bookId <= 0` 或 `query == null` 抛 `IllegalArgumentException`；搜索只用 `getReadableDatabase()`，不修改学习表；输入再长也只作为绑定参数，不改变 SQL 结构。

**验证证据：** `WordSearchQueryTest` 覆盖 `escapeLike()`、`%`、`_`、反斜杠、大小写和精确优先；`WordSearchRepositoryInstrumentedTest` 验证 CET4／CET6 隔离、参数化查询结果、掌握状态和错误次数。

### Q11. `ReviewSort` 的比较器如何具体处理错误次数、空时间和稳定兜底？

**一句话回答：** 先比 `wrongCount` 降序，再比 `lastWrongAt` 降序且 null 排最后，最后比 `sourceOrder` 和 `id` 升序，保证相同条件下顺序稳定。

**代码实现：**
- `ReviewSort.compare(left, right)` 先执行 `Integer.compare(right.getWrongCount(), left.getWrongCount())`。
- 错误次数相同时：`leftWrongAt == null && rightWrongAt != null` 返回 1，反向返回 -1；两边都有值时用 `Long.compare(rightWrongAt, leftWrongAt)`。
- 最后比较 `Integer.compare(left.getWord().getSourceOrder(), right.getWord().getSourceOrder())`，再比较 `Long.compare(left.getWord().getId(), right.getWord().getId())`；入口用 `Objects.requireNonNull` 拒绝 null 条目。

**边界与异常：** 没有答错时间的已掌握词排在答错过的同次数词之后；原始顺序和词 ID 是最终稳定键，不能只按字母排序，否则同次数同时间的顺序不确定。

**验证证据：** `ReviewSortTest` 覆盖错误次数优先、最近时间次优、空时间置后、原顺序兜底；`ReviewActivity` 实测展示“答错 N 次”并与排序规则一致。

### Q12. 搜索结果为什么先做 `sortDistinct()`，`LEFT JOIN word_learning` 又承担什么作用？

**一句话回答：** `sortDistinct()` 先按 `wordId` 去重并让英文精确匹配排最前，再按原始顺序和 ID 排序；`LEFT JOIN word_learning` 只读取是否已掌握和累计错误次数，不修改学习表。

**代码实现：**
- `WordSearchQuery.sortDistinct(items)` 用 `LinkedHashMap.putIfAbsent(item.getWordId(), item)` 去重；比较器先判断 `isExactEnglishMatch(item)`（`safeLower(word).equals(normalizedText)`），精确匹配在前，再比 `sourceOrder` 和 `wordId`。
- `WordSearchRepository.search()` 的 SELECT 通过 `LEFT JOIN word_learning wl ON wl.word_id = w.id` 取 `CASE WHEN wl.learned_at IS NOT NULL THEN 1 ELSE 0 END` 和 `COALESCE(wl.wrong_count, 0)`，所以未学习词仍返回“未学习”和错误次数 0。
- `WordSearchResultAdapter` 仅在字段非空时显示音标和词性，错误次数大于 0 才显示。

**边界与异常：** 同一词只返回一条；搜索期间不写数据库，之后学习或错词更新后再搜索会重新读取最新状态；中文子串命中不会获得英文精确匹配的优先级。

**验证证据：** `WordSearchQueryTest` 覆盖去重、英文精确优先和 `source_order/id`；`WordSearchRepositoryInstrumentedTest` 验证状态与错误次数；`WordSearchActivityInstrumentedTest.searchIsReadOnlyAndShowsUpdatedMasteryAfterRequery` 验证只读及学习后重新搜索显示“已掌握”。

