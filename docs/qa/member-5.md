# 成员5答疑：已背单词复习与单词搜索

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共答疑：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）

## 负责功能概述

- **负责功能：** 已背单词复习列表查询与排序、当前词书单词搜索、搜索输入规范化／通配符转义、参数化只读查询和结果状态展示。
- **功能作用：** 让用户在当天完成后回看已掌握词，并在当前词书内快速找到英文或中文释义，同时保持学习数据不被修改。
- **主要负责文件：** `ReviewActivity.java`、`ReviewSort.java`、`LearnedWordItem.java`、`LearnedWordAdapter.java`、`LearningRepository.java`、`WordSearchQuery.java`、`WordSearchRepository.java`、`WordSearchResultAdapter.java`。
- **核心类与方法：** `LearningRepository.getLearnedReviewWords()`、`ReviewSort.compare()`、`ReviewActivity.onResume()`／`loadReviewWords()`／`showItems()`，`WordSearchQuery.from()`／`matches()`／`escapeLike()`／`sortDistinct()`，`WordSearchRepository.search()`。
- **共享边界：** 本模块的复习和搜索只读，不更新 `wrong_count`、`last_wrong_at`、`learned_at` 或每日统计；错误字段的写入分别由成员3、7、8负责。

## 功能实现答疑

### Q1. 已背复习列表怎样查询当前词书的已掌握词？用了哪些方法？

**功能目标：** 只列出当前词书 `learned_at IS NOT NULL` 的已掌握词，供用户只读浏览。

**实现步骤：**
1. `ReviewActivity.onResume()` 调用 `loadReviewWords()`，读取 `EXTRA_BOOK_ID` 和当前书名称。
2. 后台调用 `LearningRepository.getLearnedReviewWords(bookId)`。
3. 查询用 `word_learning INNER JOIN words`（或等价连接）限定 `w.book_id = ?` 且 `wl.learned_at IS NOT NULL`，返回 `LearnedWordItem` 列表。

**关键方法：**
- `ReviewActivity.loadReviewWords()`：页面读取入口。
- `LearningRepository.getLearnedReviewWords()`：当前书已掌握词查询。
- `LearnedWordItem`：保存单词、音标、词性、释义、错误次数和最近错误时间。

**边界与异常：** 没有已掌握词时 `ReviewActivity.showItems()` 显示“暂无已背单词”；查询只按当前书过滤，不会混入另一词书；不读取或修改活动轮。

**验证证据：** `ReviewActivity` 在完成 5 词后显示 `CET4 · 已背 5 词`；`ReviewSortTest` 和仪器测试验证列表字段与当前书范围。

### Q2. 已背复习列表的排序规则怎样用 `ReviewSort` 实现？

**功能目标：** 优先展示错误更多、最近答错的已掌握词，并保证排序稳定。

**实现步骤：**
1. `ReviewSort.compare(left, right)` 先比较 `wrongCount` 降序。
2. 次数相同比较 `lastWrongAt` 降序；一方为 null 时 null 排后。
3. 仍相同比较 `sourceOrder` 升序，最后比较 `wordId` 升序；`Objects.requireNonNull` 拒绝 null 元素。

**关键方法：**
- `ReviewSort.compare()`：四级比较器。
- `ReviewSort.INSTANCE`：复用的单例比较器。
- `LearnedWordItem.getWrongCount()`／`getLastWrongAt()`／`getWord()`：比较输入。

**边界与异常：** 没有答错时间的词不会排在有时间的同次数词之前；最终用词书原始顺序和 ID 兜底，不按字母顺序，保证同条件结果可复现。

**验证证据：** `ReviewSortTest` 覆盖错误次数优先、最近时间次优、空时间后置、原顺序和 ID 兜底；模拟器错误次数为 1 的词排在其他已背词前。

### Q3. 复习页怎样加载并显示只读列表？用了哪些方法？

**功能目标：** 进入复习页时显示当前书已掌握词，返回或滚动不改变数据。

**实现步骤：**
1. `ReviewActivity.onResume()` 每次回到前台调用 `loadReviewWords()`，不依赖页面缓存。
2. 回调通过 `showItems()` 设置标题、空态或列表数据，并交给 `LearnedWordAdapter`。
3. Adapter 只读取 `LearnedWordItem` 字段绑定视图，页面没有更新、删除或错误计数按钮。

**关键方法：**
- `ReviewActivity.onResume()`／`loadReviewWords()`／`showItems()`。
- `LearnedWordAdapter`：只读列表项绑定。
- `LearningRepository.getLearnedReviewWords()`：只读数据库查询。

**边界与异常：** 页面旋转／重建后重新查询数据库，不保留旧的列表对象；返回首页不写偏好或学习表。

**验证证据：** `ReviewActivity` 在模拟器中显示 `CET4 · 已背 5 词`、音标／词性与“答错 N 次”；只读快照测试验证复习打开前后数据库无变化。

### Q4. 搜索输入怎样规范化和判断空查询？用了哪些方法？

**功能目标：** 统一处理首尾空格、大小写和空输入，避免无效查询进入数据库。

**实现步骤：**
1. `WordSearchQuery.from(rawInput)` 对 null 视为空串，否则执行 `trim()` 后用 `Locale.ROOT` 转小写。
2. `isBlank()` 判断规范化字符串是否为空；空查询在 `WordSearchRepository.search()` 入口直接返回空列表。
3. `getContainsPattern()` 在规范化文本两侧加 `%` 并调用 `escapeLike()`。

**关键方法：**
- `WordSearchQuery.from()`：输入规范化。
- `WordSearchQuery.isBlank()`：空查询判断。
- `WordSearchQuery.getContainsPattern()`：生成 LIKE 包含模式。

**边界与异常：** 只忽略首尾空白，不忽略内部空格；大小写转换用 `Locale.ROOT` 避免地区差异；null 和全空白不会触发 SQL。

**验证证据：** `WordSearchQueryTest` 覆盖首尾空格、大小写、空字符串和 null；模拟器搜索框留空时提示输入关键词。

### Q5. 搜索的中文／英文包含匹配和 `escapeLike()` 怎样实现？

**功能目标：** 同时匹配英文词头和中文释义，并把 `%`、`_`、反斜杠当普通字符。

**实现步骤：**
1. `WordSearchQuery.matches(word, meaning)` 对英文和中文都做 `safeLower()`，再分别 `contains(normalizedText)`。
2. `escapeLike(value)` 遍历字符，遇到 `\`、`%`、`_` 先追加反斜杠转义，再追加原字符。
3. SQL 中用 `LIKE ? ESCAPE '\'` 读取转义后的包含模式，因此用户输入不会被当成通配符。

**关键方法：**
- `WordSearchQuery.matches()`：纯文本匹配规则。
- `WordSearchQuery.escapeLike()`：LIKE 特殊字符转义。
- `WordSearchQuery.safeLower()`：null 输入安全转小写。

**边界与异常：** 输入 `%` 或 `_` 时只搜索包含这些字符的词条；删除 `escapeLike()` 会让 `%` 变成任意字符串通配符，导致无关结果；不支持拼音或模糊纠错。

**验证证据：** `WordSearchQueryTest` 覆盖中文、英文、大小写、`%`、`_`、反斜杠和特殊字符；`WordSearchRepositoryInstrumentedTest` 用真实 SQLite 验证转义后的查询结果。

### Q6. `WordSearchRepository.search()` 怎样安全查询当前词书？用了哪些 SQL 方法？

**功能目标：** 使用参数绑定完成只读搜索，并严格限定当前词书。

**实现步骤：**
1. `search(bookId, query)` 校验 `bookId > 0`、`query != null`；空查询直接返回 `Collections.emptyList()`。
2. 用 `rawQuery(sql, new String[]{String.valueOf(bookId), pattern, pattern})` 执行 `WHERE w.book_id = ? AND (w.normalized_word LIKE ? ESCAPE '\' OR w.meaning LIKE ? ESCAPE '\')`。
3. 遍历 `Cursor` 组装 `WordSearchItem`，再交给 `query.sortDistinct(results)`。

**关键方法：**
- `WordSearchRepository.search()`：参数化只读查询入口。
- `WordSearchQuery.getContainsPattern()`：生成已转义模式。
- `SQLiteDatabase.rawQuery()`：绑定 `bookId` 和两个模式参数。

**边界与异常：** 用户输入从不拼接进 SQL 字符串；`bookId` 限制只查当前 CET4 或 CET6，绝不混入另一词书；查询使用 `getReadableDatabase()`。

**验证证据：** `WordSearchRepositoryInstrumentedTest` 验证 CET4／CET6 隔离、英中匹配、特殊字符和状态字段；模拟器搜索 `abandon` 只显示当前书的对应结果。

### Q7. 搜索结果怎样带出“已掌握”和“答错 N 次”？用了哪些方法？

**功能目标：** 让搜索只读展示当前学习状态，不修改学习记录。

**实现步骤：**
1. `WordSearchRepository.search()` 的 SQL 使用 `LEFT JOIN word_learning wl ON wl.word_id = w.id`。
2. SELECT 中通过 `CASE WHEN wl.learned_at IS NOT NULL THEN 1 ELSE 0 END` 转成已掌握标志，并用 `COALESCE(wl.wrong_count, 0)` 对未学习词补 0。
3. `Cursor` 读取后封装 `WordSearchItem(wordId, word, phonetic, partOfSpeech, meaning, sourceOrder, learned, wrongCount)`，Adapter 决定显示“已掌握／未学习”和错误次数。

**关键方法：**
- `WordSearchRepository.search()` 的 `LEFT JOIN` 与 `COALESCE`。
- `WordSearchItem`：搜索结果状态模型。
- `WordSearchResultAdapter`：状态文本和可选字段绑定。

**边界与异常：** 没有 `word_learning` 行的未学习词也能返回，状态为未学习、错误次数为 0；查询只读，不会因为展示状态而补建学习记录。

**验证证据：** `WordSearchRepositoryInstrumentedTest` 验证学习前后状态和错误次数；`WordSearchActivityInstrumentedTest.searchIsReadOnlyAndShowsUpdatedMasteryAfterRequery` 验证学习后重新搜索显示“已掌握”。

### Q8. 搜索结果怎样去重并按英文精确匹配优先排序？用了哪些方法？

**功能目标：** 同一词只返回一条，英文完全匹配优先，其余保持词书原始顺序。

**实现步骤：**
1. `WordSearchQuery.sortDistinct(items)` 用 `LinkedHashMap<Long, WordSearchItem>` 和 `putIfAbsent()` 按 `wordId` 去重。
2. 比较器先用 `isExactEnglishMatch()` 判断 `safeLower(word).equals(normalizedText)`，精确匹配排前。
3. 其余按 `sourceOrder` 升序，再按 `wordId` 升序；返回 `Collections.unmodifiableList()`。

**关键方法：**
- `WordSearchQuery.sortDistinct()`：去重和排序。
- `WordSearchQuery.isExactEnglishMatch()`：英文完全匹配判定。
- `WordSearchItem.getWord()`／`getSourceOrder()`／`getWordId()`：比较字段。

**边界与异常：** 中文释义命中不会获得英文精确匹配优先级；重复结果只保留第一次出现的条目；空结果直接返回空列表。

**验证证据：** `WordSearchQueryTest` 覆盖去重、精确优先、`source_order/id` 兜底和不可变结果；模拟器搜索 `abandon` 时完整词条排在包含它的长词前。

### Q9. `WordSearchResultAdapter` 怎样按数据可空性显示字段？

**功能目标：** 让结果行在音标、词性、错误次数缺失时不出现空标签。

**实现步骤：**
1. `WordSearchResultAdapter.getView()` 复用／加载 `activity_search_result_item.xml`。
2. 单词和释义始终设置；`phonetic` 非空才显示对应 `TextView`，`partOfSpeech` 同样按空值隐藏。
3. 学习状态由 `WordSearchItem.isLearned()` 转成“已掌握／未学习”；`wrongCount > 0` 才显示错误次数文本。

**关键方法：**
- `WordSearchResultAdapter.getView()`：行视图绑定。
- `WordSearchItem.isLearned()`／`getWrongCount()`：状态来源。
- `activity_search_result_item.xml`：结果行控件布局。

**边界与异常：** 数据库缺失音标或词性时不显示空标签；错误次数为 0 不显示错误文案；Adapter 不修改模型，也不访问数据库。

**验证证据：** `WordSearchActivityInstrumentedTest` 验证搜索结果展示字段与状态；`WordSearchRepositoryInstrumentedTest` 验证缺失字段对应的数据对象。

### Q10. 复习和搜索为什么是只读？代码怎样保证不写数据库？

**功能目标：** 查询结果不改变错误次数、掌握日期、活动轮或偏好。

**实现步骤：**
1. `ReviewActivity` 只调用 `LearningRepository.getLearnedReviewWords()`，没有写库按钮或 Repository 写入调用。
2. `WordSearchRepository.search()` 只使用 `helper.getReadableDatabase().rawQuery()` 执行 SELECT；`WordSearchActivity` 只调用 `search()` 和结果显示。
3. 测试对应用打开前后的 `word_learning`、`learning_rounds`、`learning_round_items`、`daily_book_stats` 和偏好做快照字符串比较。

**关键方法：**
- `ReviewActivity.loadReviewWords()`、`LearningRepository.getLearnedReviewWords()`：只读查询路径。
- `WordSearchRepository.search()`、`SQLiteDatabase.rawQuery()`：只读搜索路径。
- `WordSearchActivityInstrumentedTest.searchIsReadOnlyAndShowsUpdatedMasteryAfterRequery`：只读快照测试。

**边界与异常：** 搜索会更新界面文本和请求号，但不写学习表；复习 Adapter 只读 `LearnedWordItem`；没有“编辑、删除、重置错误次数”入口。

**验证证据：** 两个功能都有数据库／偏好前后快照的仪器测试，确认打开、输入、查询、返回不产生学习写入；Lint 和资源检查也通过。

### Q11. 学习后再次搜索怎样显示最新状态？用了哪些刷新方法？

**功能目标：** 用户在主学习或错词练习改变状态后，重新搜索同一词可看到最新掌握／错误状态。

**实现步骤：**
1. 搜索按钮监听 `submitSearch()`，每次提交检查 `WordSearchQuery.isBlank()`，再异步调用 `WordSearchRepository.search(bookId, query)`。
2. 异步返回时用 `searchRequestId`、当前词书代码和页面状态判断请求是否仍有效，再调用 `showSearchResults()` 更新 Adapter。
3. 仓库每次执行新 SQL 查询，使用当前 `word_learning` 数据而不是缓存旧结果。

**关键方法：**
- `MainActivity.submitSearch()`／`showSearchResults()`：搜索请求与结果刷新。
- `MainActivity.resetSearchForBookChange()`：换书时清除旧结果。
- `WordSearchRepository.search()`：重新读取最新学习状态。

**边界与异常：** 旧请求返回时如果请求号或词书已变，不覆盖当前结果；切换词书后清空旧查询和结果，避免跨书显示。

**验证证据：** `WordSearchActivityInstrumentedTest.searchIsReadOnlyAndShowsUpdatedMasteryAfterRequery` 先学习／修改掌握状态，再搜索确认显示“已掌握”；`WordSearchRepositoryInstrumentedTest` 验证查询实时读取。

### Q12. 复习排序与搜索逻辑有哪些测试？用了哪些测试方法？

**功能目标：** 用纯 Java 测试比较器和搜索规则，用仪器测试验证真实 SQLite 和页面只读。

**实现步骤：**
1. `ReviewSortTest` 对 `ReviewSort.compare()` 的错误次数、时间、null、原顺序和 ID 排列逐一断言。
2. `WordSearchQueryTest` 覆盖规范化、中文／英文、大小写、`%`、`_`、反斜杠、精确优先和去重。
3. `WordSearchRepositoryInstrumentedTest` 与 `WordSearchActivityInstrumentedTest` 在真实数据库上验证当前书隔离、状态／错误次数、只读快照和重查刷新。

**关键方法：**
- `ReviewSortTest`：复习排序纯规则。
- `WordSearchQueryTest`：搜索输入与排序纯规则。
- `WordSearchRepositoryInstrumentedTest`／`WordSearchActivityInstrumentedTest`：SQLite 与页面路径。

**边界与异常：** 纯规则测试不依赖数据库，仪器测试验证真实 Cursor／SQL；不把搜索测试说成语义搜索或拼写纠错测试。

**验证证据：** 当前项目 JUnit 12 个测试类／51 项、Pixel 8／API 37 仪器测试 12 个测试类／35 项全部通过，包含上述比较器、查询和活动测试。
