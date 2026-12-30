# Tasks

## 1. 八份个人答疑 Markdown

- [x] 1.1 创建 `docs/qa/member-1.md`：迁移原答辩稿 4.1.6“必答三问”和 4.1.7“六道专属追问”的 9 个主题，并至少新增 3 道题（共 12～15 题），新增题需覆盖当前 v1.3.0 的 `values/themes.xml` 浅色景泰蓝青与 `values-night/themes.xml` Material 默认深色切换、`TraditionalColorThemeInstrumentedTest`、`EdgeToEdge` 系统栏适配；所有回答按“一句话回答＋代码实现＋边界与异常＋验证证据”编写并引用真实类、方法或资源；用 `rg -c '^### Q[0-9]+\.' docs/qa/member-1.md` 核对不少于 12 题，并逐项 `rg` 核对关键类／方法／测试名存在。
- [x] 1.2 创建 `docs/qa/member-2.md`：迁移原答辩稿 4.2.6 与 4.2.7 的 9 个主题，并补充至少 3 道代码题（共 12～15 题），重点核对 `CardFlowDatabaseHelper.seedWordBooks()` 事务、`DailyGoalOptions.VALUES`、`AppPreferences` 非法值回退与 `confirmOnboarding()` 保存条件；按统一四段格式回答，用 `rg -c '^### Q[0-9]+\.'` 核对不少于 12 题并检索确认类、方法、测试名存在。
- [x] 1.3 创建 `docs/qa/member-3.md`：迁移原答辩稿 4.3.6 与 4.3.7 的 9 个主题，并补充至少 3 道代码题（共 12～15 题），重点核对 `MasteryQueue`、`LearningRepository.getOrCreateActiveRound()`／`recordMistake()`／`confirmKnown()`、活动轮唯一约束、`pending_order` 与防旧提交条件；按统一四段格式回答，用 `rg -c '^### Q[0-9]+\.'` 核对不少于 12 题并检索确认代码引用存在。
- [x] 1.4 创建 `docs/qa/member-4.md`：迁移原答辩稿 4.4.6 与 4.4.7 的 9 个主题，并补充至少 3 道代码题（共 12～15 题），重点核对 `DailyLearningCalculator.estimatedDays()`／`computeStreak()`／`isDayCompleted()`、`reconcileDailyCompletion()`、全局去重与目标调整；按统一四段格式回答，用 `rg -c '^### Q[0-9]+\.'` 核对不少于 12 题并检索确认代码引用存在。
- [x] 1.5 创建 `docs/qa/member-5.md`：迁移原答辩稿 4.5.6 与 4.5.7 的 9 个主题，并补充至少 3 道代码题（共 12～15 题），重点核对 `ReviewSort`、`getLearnedReviewWords()`、`WordSearchQuery.escapeLike()`／`sortDistinct()`、`LIKE ... ESCAPE` 参数绑定和只读快照测试；按统一四段格式回答，用 `rg -c '^### Q[0-9]+\.'` 核对不少于 12 题并检索确认代码引用存在。
- [x] 1.6 创建 `docs/qa/member-6.md`：迁移原答辩稿 4.6.6 与 4.6.7 的 9 个主题，并补充至少 3 道代码题（共 12～15 题），重点核对 `LearningStatisticsRepository.getStatistics()` 复用首页仓库、`recentSevenDays()` 补零、`completionPercent()`、`barHeight()` 与请求号防过期；按统一四段格式回答，用 `rg -c '^### Q[0-9]+\.'` 核对不少于 12 题并检索确认代码引用存在。
- [x] 1.7 创建 `docs/qa/member-7.md`：迁移原答辩稿 4.7.6 与 4.7.7 的 9 个主题，并补充至少 3 道代码题（共 12～15 题），重点核对 `WrongReviewSelector`、`PracticeRepository.getWrongReviewCandidates()`／`recordWrongReviewMistake()`、`WrongReviewActivity` 保存成功后才移动队列及双击／失败／重建边界；按统一四段格式回答，用 `rg -c '^### Q[0-9]+\.'` 核对不少于 12 题并检索确认代码引用存在。
- [x] 1.8 创建 `docs/qa/member-8.md`：迁移原答辩稿 4.8.6 与 4.8.7 的 9 个主题，并补充至少 3 道代码题（共 12～15 题），重点核对 `SpellingAnswerChecker` 的 `Locale.ROOT` 规范化与严格相等、`SpellingPracticeActivity` 空白／正确／错误／保存失败状态、复用 `recordWrongReviewMistake()` 且不改每日进度；按统一四段格式回答，用 `rg -c '^### Q[0-9]+\.'` 核对不少于 12 题并检索确认代码引用存在。

## 2. 公共答疑 Markdown

- [x] 2.1 创建 `docs/qa/common.md`：迁移原答辩稿第 5 章 8 道全员公共题和 7.4 的 3 道通用压力追问，并补充至少 1 道跨模块代码题（共 12～15 题）；答案按统一四段格式，覆盖 `CardFlowDatabaseHelper` 六表协同、统一 `wrong_count/last_wrong_at`、数据库写入与内存队列边界、主题与页面外壳解耦等真实实现；用 `rg -c '^### Q[0-9]+\.' docs/qa/common.md` 核对不少于 12 题，并核对版本、测试数量、数据库 v4 等事实与当前 v1.3.0 一致。

## 3. 清理答辩稿

- [x] 3.1 清理 `docs/答辩稿.md`：删除 8 个成员卡的 `4.x.6 必答三问`、`4.x.7 六道专属追问`、第 5 章全员公共题和 `7.4` 通用压力追问；保留事实基线、主讲稿、演示指令、八人 `4.x.1`～`4.x.5` 模块说明、代码与测试证据库、提词卡与现场兜底，并增加 `docs/qa/member-1.md`～`member-8.md` 与 `common.md` 的入口链接；将原第 6、7 章顺延为第 5、6 章并更新目录、锚点、章节编号和全部交叉引用；用 `rg -n '必答|专属追问|公共题|压力追问|提问演练' docs/答辩稿.md` 确认无问答残留，并检查所有相对 Markdown 链接均能解析到目标文件。

## 4. 最终一致性检查

- [x] 4.1 完成全量文档审查：用 `git show HEAD:docs/答辩稿.md` 对照核对原 72 道个人题（8×9）和原 11 道公共／压力题的主题均已迁入 `docs/qa/`，且 `member-1.md`～`member-8.md` 与 `common.md` 每题目标数为 12～15；抽查并用 `rg` 验证答疑中核心类、方法、SQL 字段、测试名在 `app/src/main/java` 或 `app/src/androidTest` 中存在，统一数字为 v1.3.0／versionCode 5、JUnit 12 类 51 项、仪器测试 12 类 35 项、Lint 0 errors；运行 `git diff --check` 与 `git diff --name-status` 确认仅修改 `docs/答辩稿.md`、新增 `docs/qa/*.md` 与本变更 OpenSpec 文件，应用代码／资源／Gradle／版本号无变化；运行 `openspec validate "18-defense-qa-docs" --strict` 确认通过。

## Workflow follow-up

- 经审查确认后提交并同步到 GitHub 与 Gitee。
- 归档 `18-defense-qa-docs`（纯文档变更，`skip_specs: true`，无需同步主规格）。
- 本变更不升版本号、不重新发布 Release。
