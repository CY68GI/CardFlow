# Design

## Context

03 已保存每个词的 `learned_at`、`wrong_count`、`last_wrong_at`，04 已让首页知道当前词书今天是否已背。旧 `WeakWordsActivity`、`SummaryActivity`、`WeakWordAdapter`、三档模型和 v2 表仍留在项目中但不再服务新流程。本计划新增只读已背复习页并清理旧实现。

## Goals / Non-Goals

**Goals:**

- 当前词书所有已掌握词按错误次数排序展示，并在首页当天完成后提供入口。
- 完全退休“待加强”能力，避免两套冲突 UI/规格继续存在。
- 彻底删除不再使用的旧三档代码与数据库表。

**Non-Goals:**

- 不把复习页做成答题/测验模式，不修改错误次数。
- 不增加搜索、筛选、分页或收藏。

## Decisions

### 1. 复习页使用只读 ListView

- 新增 `ReviewActivity`、`activity_review.xml`、`activity_review_word_item.xml` 与 `LearnedWordAdapter`。
- 页面顶部显示当前词书名和已背总数，主体用 `ListView` 复用行布局，空列表显示“暂无已背单词”，底部提供返回按钮；不使用 RecyclerView 或新依赖。
- 条目展示英文单词、中文释义、“答错 N 次”，有音标/词性时再展示对应字段；无字段则 `GONE`。
- 页面只查询不写数据库，`onResume` 可重新加载，返回系统默认。

### 2. 复习查询和排序完全由 SQL 决定

- `getLearnedReviewWords(bookId)` 连接 `words` 与 `word_learning`，条件 `learned_at IS NOT NULL`，只返回当前词书。
- 排序：
  1. `wrong_count DESC`
  2. `last_wrong_at IS NULL` 排在有错误时间之后，再 `last_wrong_at DESC`
  3. `words.source_order ASC`
- 每条模型包含 `Word`、`wrongCount`、`lastWrongAt`；错误次数来自 `word_learning.wrong_count`，在两种答错动作中均加 1。

### 3. 首页复习入口只依赖今日已背状态

- 首页布局在“开始学习”右侧增加“复习”按钮，默认 `GONE`。
- 当 `HomeDashboardState.todayCompleted == true` 时显示 `复习`；点击以 `bookId/bookName` 打开 `ReviewActivity`。
- 今日未完成时隐藏；切换词书时随 `HomeDashboardState` 刷新，避免显示上一词的入口。

### 4. 清理旧实现并升级到 v4

- 删除旧的 `WeakWordsActivity`、`WeakWordAdapter`、`WeakWord`、`SummaryActivity`、`StudyRound`、`StudyQueuePolicy`、`Rating`、`BookProgress` 及仅服务旧三档流程的布局、字符串、Manifest 条目和测试。
- 将 `CardFlowDatabaseHelper` 升为版本 4，在 `onUpgrade(3,4)` 中删除旧表 `word_progress`、`study_session_words`、`study_sessions`；保留 `word_books`、`words`、`word_learning`、`learning_rounds`、`learning_round_items`、`daily_book_stats`。
- 清理通过项目内搜索引用完成，确保构建中没有悬空布局 ID 或 Manifest Activity；删除旧测试前用新模型测试补齐相同风险覆盖（队列、错题、计数、排序）。

## Risks / Trade-offs

- [清理旧代码导致遗漏引用] → 删除前先搜索类/布局/字符串引用，删除后运行 `testDebugUnitTest` 与 `assembleDebug`。
- [复习排序同分不稳定] → 增加 `source_order` 第三排序键，保证确定性。
- [错误次数为 0 的已掌握词] → 按 `wrong_count`、空 `last_wrong_at` 最后、`source_order` 稳定排序，仍出现在列表中。
- [数据库升级误删新表] → v4 `onUpgrade` 只 `DROP TABLE IF EXISTS` 明确旧表名，绝不重建或清空新模型表。
- [旧规格仍生效] → 05 的 delta 移除 `weak-word-review` 全部 requirements，并在归档时凭 `retire_capabilities: true` 删除主规格；04/05 规格已覆盖替代行为。

## Migration Plan

1. 先实现复习查询与 `ReviewActivity`，在首页接入按钮并验证排序；不删除旧类。
2. 确认新流程完全绕开旧入口后，逐文件删除旧类/布局/字符串并升级数据库到 v4。
3. 运行全量搜索、JUnit 和构建；旧 `weak-word-review` 在归档时退休，`learned-word-review` 主规格生成。