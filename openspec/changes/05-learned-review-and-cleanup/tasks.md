# Tasks

## 1. 已背复习列表

- [x] 1.1 新增 `LearnedWordItem` 与 `getLearnedReviewWords(bookId)` 查询：仅返回当前词书 `learned_at IS NOT NULL` 的词，按 `wrong_count DESC`、最近答错时间降序（空值置后）、`source_order ASC` 排序；用含 0/1/2/3 次答错和同分数据的数据库夹具核对顺序
- [x] 1.2 新增 `ReviewActivity`、`activity_review.xml`、`activity_review_word_item.xml` 与 `LearnedWordAdapter`：显示词书名/数量、单词、音标（存在时）、词性（存在时）、释义和“答错 N 次”；空列表显示“暂无已背单词”；验证只读、无崩溃
- [x] 1.3 首页在 `todayCompleted=true` 时于“开始学习”旁显示“复习”，点击打开当前词书复习页；当天未完成时隐藏，切换词书后状态同步；验证页面条目属于当前词书

## 2. 旧功能清理与数据库 v4

- [x] 2.1 删除旧 `WeakWordsActivity`、`WeakWordAdapter`、`WeakWord`、`SummaryActivity`、`StudyRound`、`StudyQueuePolicy`、`Rating`、`BookProgress` 及旧布局/字符串/Manifest 条目；用项目搜索确认无引用后运行 `gradlew.bat assembleDebug`
- [x] 2.2 将数据库升为 v4，在 `onUpgrade(3,4)` 中只删除 `word_progress`、`study_session_words`、`study_sessions` 旧表；用 v3 数据库副本验证新表和词书保留、旧表删除，同时验证 v2→v4 连续升级路径
- [x] 2.3 更新/删除旧三档 JUnit 测试，保留新队列、错题、每日统计和复习排序测试；运行 `gradlew.bat testDebugUnitTest` 与 `gradlew.bat assembleDebug`
- [ ] 2.4 在 Pixel 8 验证复习入口、排序、字段、只读返回以及旧待加强/旧结果页不可达；检查 `git diff --check`、`git status --short`，提交并推送 `origin main`、运行 `python tools/sync_gitee.py`，核对双远端哈希

## Workflow follow-up

- 验证并双远端同步后归档本 change；归档时确认 `weak-word-review` 主规格退休、`learned-word-review` 主规格生成，再开始 `06-redesign-demo-readiness`。