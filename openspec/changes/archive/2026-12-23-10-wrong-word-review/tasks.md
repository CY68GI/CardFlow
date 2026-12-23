# Tasks

## 1. 错词筛选、队列与持久化

- [x] 1.1 实现纯 Java 错词选择规则：仅保留已掌握且 `wrong_count > 0` 的词，按答错次数降序、最近答错时间降序（空值置后）、原始顺序升序，去重后最多取每日数量 N；新增 JUnit 测试覆盖筛选、并列排序、N 大于/小于候选数及重复候选，全部通过
- [x] 1.2 在独立 `PracticeRepository` 实现只读候选查询、候选计数与原子 `recordWrongReviewMistake(wordId)`；用固定时间和仪器测试验证只更新已掌握词的 `wrong_count + 1` 与 `last_wrong_at`，未掌握/不存在词影响 0 行时不写入且抛出可处理错误
- [x] 1.3 复用 `MasteryQueue` 表达本轮错词队列并补充纯 JUnit 测试：初始顺序保持、查看释义不改变队列、“又忘了”移到队尾并重新出现、“记住了”移出且重复错词直到记住才完成，全程不依赖数据库

## 2. 练习入口与错词强化页面

- [x] 2.1 为底栏增加带图标的“练习”入口，顺序固定为首页、搜索、统计、练习、设置，并在 `MainActivity` 增加练习页容器和 `PAGE_PRACTICE`；仪器测试验证五项可见、往返切换不叠加，练习页“错词强化复习”显示当前词书候选数及 0 时“暂无错词”
- [x] 2.2 新增 `WrongReviewActivity` 与错词卡布局，实现加载、正面、已查看释义、保存中、完成、空和失败状态；仪器测试验证正面只显示进度/单词/可选音标/“查看释义”，点击后才显示可选词性、释义与“记住了/又忘了”
- [x] 2.3 实现互动与持久化：点击“又忘了”先禁用按钮并在后台加统一答错次数/更新最近答错时间，成功后移到队尾并回到正面；点击“记住了”不写库、只从本轮移除；仪器测试验证顺序、累计值、快速双击只加 1 次及全部记住后的完成清单
- [x] 2.4 实现完成页词汇/释义清单与“返回练习”，返回后练习页刷新最新候选数；仪器测试验证本轮每个不同错词只列一次，返回后 Activity 结束且不恢复旧队列
- [x] 2.5 验证不改变主学习与每日数据：仪器测试在练习前后比较 `learned_at / learned_date`、`learning_rounds`、`learning_round_items`、`daily_book_stats`、完成日期和偏好，确认仅目标词的 `wrong_count / last_wrong_at` 可变化；重建 Activity 后确认新轮重新生成且已提交错误次数保留
- [x] 2.6 增加重复提交与失败反馈保护：使用可替换数据源或测试钩子模拟写入失败，验证当前词和按钮保持可重试、不推进队列、不出现半提交；确认保存中再次点击“又忘了”或“记住了”不会重复执行

## 3. 文档与集成验证

- [x] 3.1 更新 `README.md` 的五项底栏与“错词强化复习”说明，明确只针对已掌握错词、最多每日数量、答错统一累计、答对不重置历史错误、会话不跨退出恢复且不影响每日已背；人工核对文案与规格一致
- [x] 3.2 在已实现 `08-word-search`、`09-learning-statistics-center` 的 Pixel 8 / API 37 环境运行 `gradlew.bat testDebugUnitTest lintDebug assembleDebug connectedDebugAndroidTest` 全部通过，并人工走通有错词、无错词、又忘了、记住了、完成返回及现有主学习/只读复习回归

## Workflow follow-up

- 依赖 `08-word-search`、`09-learning-statistics-center` 先实施并归档。
- 审查通过后归档 `10-wrong-word-review`，同步 `wrong-word-review` 新主规格；底栏最终形成首页、搜索、统计、练习、设置五项。
- `11-spelling-practice` 在本变更后复用练习页、`PracticeRepository` 与队列语义。
