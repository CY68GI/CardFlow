# Tasks

## 1. 八份个人答疑重写

- [x] 1.1 重写 `docs/qa/member-1.md`：开头改为 `## 负责功能概述`，逐项写明负责功能、功能作用、主要负责文件、核心类与方法、共享边界；保持 12～15 题，题目标题改成具体功能实现问题（覆盖启动器图标资源、五入口底栏、浅色景泰蓝青、深色 Material 默认主题、`EdgeToEdge` 系统栏适配和主题测试），删除泛泛的“你负责什么／具体写了哪里”等题；每题使用功能目标、实现步骤、关键方法、边界与异常、验证证据五段结构并至少列 2 个真实方法／资源；用 `rg -c '^### Q[0-9]+\.'` 核对题量、五类标签计数一致，并用 `rg` 检查所引类名、方法与资源存在。
- [x] 1.2 重写 `docs/qa/member-2.md`：加入五项 `## 负责功能概述`；保持 12～15 题，全部改为具体功能实现题（词库建表与 `seedWordBooks()` 事务、两本词书完整性、首次引导分流、固定每日目标、`confirmOnboarding()` 保存偏好、`AppPreferences` 回退等）；每题采用五段结构并至少列 2 个真实方法／资源；用 `rg` 核对题量、标签计数与代码引用。
- [x] 1.3 重写 `docs/qa/member-3.md`：加入五项 `## 负责功能概述`；保持 12～15 题，围绕活动轮创建与唯一索引、`MasteryQueue` 队列、`recordMistake()` 队尾重排、`confirmKnown()` 事务保存、断点恢复和完成清单写清入口与关键方法；删除通用题，每题采用五段结构；核对题量、五类标签计数及代码引用。
- [x] 1.4 重写 `docs/qa/member-4.md`：加入五项 `## 负责功能概述`；保持 12～15 题，覆盖首页汇总查询、`estimatedDays()`、`computeStreak()`、`isDayCompleted()`、`reconcileDailyCompletion()`、设置监听器和首页刷新；每题采用五段结构并列出实际方法；核对题量、标签计数及代码引用。
- [x] 1.5 重写 `docs/qa/member-5.md`：加入五项 `## 负责功能概述`；保持 12～15 题，覆盖已背复习 SQL 与 `ReviewSort`、只读快照、`WordSearchQuery` 规范化／转义、`WordSearchRepository.search()` 参数绑定和 `sortDistinct()`；每题采用五段结构；核对题量、标签计数及代码引用。
- [x] 1.6 重写 `docs/qa/member-6.md`：加入五项 `## 负责功能概述`；保持 12～15 题，覆盖统计汇总复用首页仓库、`queryTotalWrongCount()`／`queryCompletedDays()`、`recentSevenDays()`、`completionPercent()`、`barHeight()`、`renderStatisticsChart()` 和请求防过期；每题采用五段结构；核对题量、标签计数及代码引用。
- [x] 1.7 重写 `docs/qa/member-7.md`：加入五项 `## 负责功能概述`；保持 12～15 题，覆盖 `getWrongReviewCandidates()` 筛选排序、`WrongReviewActivity` 状态切换、`submitForgot()` 先保存后重排、`rememberCurrentWord()` 内存移出、保存失败与重建边界；每题采用五段结构；核对题量、标签计数及代码引用。
- [x] 1.8 重写 `docs/qa/member-8.md`：加入五项 `## 负责功能概述`；保持 12～15 题，覆盖 `getSpellingCandidates()`、`SpellingAnswerChecker`、`submitCheck()` 分支、`handleSaveFailure()`、正确反馈、完成清单与重建边界；每题采用五段结构；核对题量、标签计数及代码引用。

## 2. 公共答疑重写

- [x] 2.1 重写 `docs/qa/common.md`：开头新增 `## 全员公共概述`（涉及功能、公共规则作用、涉及文件与数据表、共享边界）；保持 12～15 题，所有题目改为跨模块功能实现问题，如六表协同、单一 `wrong_count/last_wrong_at`、主学习可恢复与练习内存队列、事务／只读查询、主题资源与页面外壳解耦；每题采用五段结构并列出实际方法；用 `rg` 核对题量、标签计数及代码引用。

## 3. 最终一致性校验

- [x] 3.1 完成全量文档审查：确认 `member-1.md`～`member-8.md` 均有 `## 负责功能概述` 且 `common.md` 有 `## 全员公共概述`；9 个文件题量均为 12～15、每题五类标签数量一致，Q 标题均围绕具体功能实现，不再出现“你负责什么／你具体写了哪里／怎么证明有效”等通用题；抽查并用 `rg` 验证所有引用的类、方法、资源、颜色与测试在 `app/src/main`／`app/src/androidTest` 中存在；核对所有 Markdown 相对链接、`git diff --check`，确认仅修改 `docs/qa/*.md` 与本变更 OpenSpec 文件，`docs/答辩稿.md`、应用代码、资源、Gradle 与版本号无变化；运行 `openspec validate "19-qa-implementation-methods" --strict` 通过。

## Workflow follow-up

- 经审查确认后提交并同步到 GitHub 与 Gitee。
- 归档 `19-qa-implementation-methods`（纯文档变更，`skip_specs: true`，无需同步主规格）。
- 本变更不升版本号、不重新发布 Release。
