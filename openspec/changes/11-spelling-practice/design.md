# Design

## Context

本设计以 `10-wrong-word-review` 已归档为前提：底栏已有“练习”，`PracticeRepository` 已能查询当前词书已掌握候选并向已有已掌握词原子累加统一答错次数，`MasteryQueue` 已提供“移出 / 移到队尾”的纯内存队列语义。当前已掌握词来自 `word_learning.learned_at IS NOT NULL`，词条只有英文、音标、词性和中文释义，没有例句或单独拼写熟练度字段。

## Goals / Non-Goals

**Goals:**

- 在现有练习页增加拼写入口，使用当前词书已掌握词完成“看中文写英文”的短轮练习。
- 答案判定规则简单、可测试；错误立即纳入统一答错次数并重排，正确不重置历史错误。
- 与主学习轮、掌握状态、每日统计严格隔离，不新增依赖和数据库结构。

**Non-Goals:**

- 不做听写、语音识别、逐字母提示、难度分级、拼写熟练度或独立错误表。
- 不改变词条数据，不生成例句，不增加新底栏入口。
- 不保存或恢复练到一半的拼写队列；首版每次进入或重建开始新轮。

## Decisions

### 1. 练习页增加第二张卡片，复用已有“练习”底栏

`MainActivity` 的练习页增加“拼写练习”卡片，显示当前词书已掌握词总数；0 时显示“暂无已掌握单词”并禁用开始。点击开始以 `bookId`、`bookName` 启动全屏 `SpellingPracticeActivity`。返回或 `onResume` 时练习页重新查询两种练习的可用数量，不新增菜单项或 Activity 入口层。

### 2. 使用独立查询读取全部已掌握词，并沿用统一优先级

在 `PracticeRepository` 增加只读 `getSpellingCandidates(bookId, limit)` 和 `countMasteredWords(bookId)`。候选条件为 `wl.learned_at IS NOT NULL`，排序与复习/错词相同：`wrong_count DESC`、`last_wrong_at` 非空优先且降序、`source_order ASC`、`word_id ASC`，再 `LIMIT N`（N 为当前每日数量）。这样新掌握或曾答错的词优先得到拼写强化，且结果确定可测试；未掌握词即使存在于活动主学习轮也不会入选。

首版直接使用 SQL `LIMIT` 取候选，Pure Java `SpellingRoundSelector` 可按需补上去重/防御性校验，重点单元测试放在可实现跨平台验证的答案规范化与队列规则上。

### 3. 答案判定采用严格字符串比较，不做模糊纠错

新增 `SpellingAnswerChecker` 纯 Java 类：

- `normalize(raw)`：去除首尾空白，并用 `Locale.ROOT` 转小写；
- `isBlank(raw)`：判定是否没有非空白输入；
- `isCorrect(raw, expectedWord)`：分别规范化后使用 `equals` 完全比较。

不忽略内部空格、标点或拼写编辑距离，不自动纠正输入，避免把错误拼写误判为正确。输入框单行、禁用自动纠错/建议（如 `textNoSuggestions`）以减少键盘提示答案；点击“检查”或键盘完成键提交。

### 4. 复用 `MasteryQueue` 并细分拼写页面状态

`SpellingPracticeActivity` 的状态为 `LOADING / QUESTION / SAVING / CORRECT_FEEDBACK / WRONG_FEEDBACK / COMPLETE / EMPTY / ERROR / SAVE_ERROR`（具体枚举可合并等价状态）。用候选 `Word` 构造 ID→Word 映射，以原始候选顺序创建 `MasteryQueue`，内存中维护当前待答队列与反馈词。

- 点击“检查”先阻止重复提交；空白输入只在输入框显示“请输入英文单词”，不访问数据库、不改队列。
- 规范化后与当前词相等：立即调用 `queue.confirmKnown(wordId)` 并从本轮移除，显示“拼写正确”、完整单词/释义和“下一个单词”，不写数据库。点击下一词时若队列为空进入完成，否则显示下一题。
- 规范化后不相等：先进入 `SAVING` 禁用输入/按钮，后台调用 `PracticeRepository.recordWrongReviewMistake(wordId)`（统一答错写入方法可重命名为 `recordPracticeMistake`）；成功后调用 `queue.recordMistake(wordId)` 把词移到队尾，显示“拼写错误，正确答案：…”及释义和“下一个单词”，点击后重新显示队首题面；失败则保留原题和用户输入，显示保存失败，允许重试。

答对/答错反馈期间隐藏“检查”并只显示“下一个单词”，因此快速双击不会重复判定或重复加错误次数。

### 5. 完成清单轻量复用现有行布局

当最后一个正确反馈点击“下一个单词”且 `MasteryQueue` 为空时，同一 Activity 切换到完成状态：显示“拼写练习完成”、本轮原始不同单词及释义列表和底部“返回练习”。列表使用新的轻量 `WordSummaryAdapter`（模型为 `Word`），复用 `activity_round_complete_item.xml` 的单词/释义样式，不复用依赖数据库 round id 的 `RoundCompleteActivity`。返回 `finish()` 后由主界面练习页刷新数量。

### 6. 会话不持久化，失败与重复保护在发起副作用前生效

拼写队列、当前输入、反馈和本轮状态全部在 Activity 内存中，不写入 `learning_rounds`、`learning_round_items` 或新表，也不保存到 `SharedPreferences`/`onSaveInstanceState`。Activity 销毁重建或重新进入时重新查询候选并开始新轮；已完成的错误写入仍保留在 `word_learning`。所有写操作只沿用 `recordPracticeMistake` 单条原子 UPDATE，不触碰 `learned_at`、`learned_date` 或每日表。

## Risks / Trade-offs

- **键盘自动纠错/建议可能泄露或替用户改正答案** → 输入框配置无建议、单行，仍由用户明确点击检查；大小写不敏感但内部拼写必须完全一致。
- **错误输入会提升复习/统计中的答错次数** → 这是统一计数设计；只影响拼写错误的已掌握词，正确不扣减历史错误。
- **中途退出或旋转丢失练习进度** → 明确记录为首版限制；每次重新进入重新选词，但不会丢失已保存的错误次数，也不伪造恢复状态。
- **正确后立即修改内存队列但尚未点下一词** → 页面保存反馈快照并处于 `CORRECT_FEEDBACK` 非题面状态；重复点击只响应一次，最后队列为空仅在点击下一词后显示完成。
- **保存失败导致 UI 与数据库不一致** → 仅在后台 UPDATE 成功后修改内存队列，失败保持题面和原输入可重试；更新影响行数必须为 1。
- **选词偏向错词** → 与错词强化互补，拼写检验输出能力而非仅再认；首版保留统一优先级，后续可独立增加随机/难度模式。

## Migration Plan

1. 先完成并归档 `10-wrong-word-review`，确保练习页、`PracticeRepository`、统一错误更新和队列语义存在。
2. 增加纯答案规范化/判定测试，再实现练习页卡片、`SpellingPracticeActivity` 状态机与完成清单。
3. 补充正确/错误/重排/完成/失败保存/重建无副作用测试，运行完整回归并更新 README。
4. 无数据库迁移。回滚可移除拼写卡片、Activity、答案判定类和相关字符串/布局；已由练习写入的答错次数作为历史数据保留。
