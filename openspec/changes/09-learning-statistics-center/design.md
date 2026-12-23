# Design

## Context

本设计以 `08-word-search` 已提供“首页、搜索、设置”三项可扩展底栏和通用底栏规格为前提。现有 `LearningRepository` 已能查询 `BookLearningSummary`、`TodayBookState`、当前词书完成日期和首页连续天数；`daily_book_stats` 保存每本词书每个本地日期的 `learned_count` 与 `completed`，`words` 与 `word_learning` 可汇总历史答错次数。现有数据库没有任何“作答次数/正确次数”事件表。

## Goals / Non-Goals

**Goals:**

- 在同一主界面外壳内提供统计页，展示当前词书累计指标、今日状态、全局连续天数和近 7 天已学趋势。
- 复用既有日期、连续天数和完成规则，保证统计口径与首页一致。
- 统计全程只读、离线、无新增依赖，读取失败可恢复。

**Non-Goals:**

- 不计算正确率、平均答题时长、每日学习时长或跨设备汇总。
- 不做跨词书合并排行、历史月份日历、导出图表或自定义日期区间。
- 不新增作答事件表，不修改数据库版本。

## Decisions

### 1. 统计页作为主界面第四个容器

在 `MainActivity` 中增加 `statistics_container`（`ScrollView`）和 `PAGE_STATISTICS`，底栏菜单顺序固定为“首页、搜索、统计、设置”。页面只替换 `screen_container` 内容，底栏始终可见。每次选中统计页、`onResume` 且统计页正在显示、设置改变当前词书或每日目标时触发刷新；首页和搜索现有刷新逻辑保持独立。

### 2. 新增专用只读统计模型，不让 UI 直接拼 SQL

新增 `LearningStatisticsSnapshot`（或等价不可变模型）保存：

- `BookLearningSummary`、`TodayBookState`、全局 `streakDays`；
- 当前词书所有词条的累计 `wrongCount`（使用 `long`，SQL `COALESCE(SUM(wrong_count), 0)`）；
- 当前词书 `completed = 1` 的日期数量 `completedDays`；
- 从今天往前 6 天到今天的 7 个 `DailyLearnedPoint(date, learnedCount)`。

查询集中在新的只读统计仓库方法中，在后台读取。已掌握数和总词数继续复用 `getBookLearningSummary`，今日已学/状态复用 `getTodayBookState`，连续天数继续调用 `DailyLearningCalculator.computeStreak(getCompletedDates(), today)`，避免与首页产生第二套口径。累计答错与近七天范围查询使用参数化 SQL；切换词书或重新显示页面时重新读取，不使用进程级缓存。

### 3. 完成百分比与七天序列由纯 Java 逻辑计算

百分比定义为 `total == 0 ? 0 : round(mastered * 100.0 / total)`，限制在 0–100；词书总有有效词条，仍显式处理 0 防止除零。七天日期由传入的 `today` 计算 `today.minusDays(6)` 到 `today`，数据库只查这一日期范围并映射到 7 个固定位置，缺失日期补 0。把日期窗口、百分比和柱高比例提取为纯 Java 计算类，便于 JUnit 固定日期测试，不依赖设备时钟。

`daily_book_stats.learned_count` 记录当天首次掌握的不同单词数；今日已背后额外学习若增加该计数，图表直接显示真实记录。连续天数和今日是否已背仍严格复用 `DailyLearningCalculator` 与 `reconcileDailyCompletion` 的既有规则，不按新目标重算历史。

### 4. 七天柱状图用普通 Android View 动态生成，不引入图表库

统计页用 `ScrollView + LinearLayout + MaterialCardView` 展示概览。柱状图区域由代码生成 7 个等宽列，每列包含数值 `TextView`、按比例设置高度的柱形 `View` 和日期标签 `TextView`。柱高基数为 `max(1, 七天最大值)`，数值为 0 时柱高为 0 但仍显示数字 `0`，不会除零。日期标签使用 `M/d` 或 `MM-dd` 短格式，配合可见数字而非仅靠颜色表达数据；沿用 Material 主题色，不写自定义动画。

### 5. 只读加载与失败状态

统计查询只调用 `getReadableDatabase()` 和 `SELECT`，不开启写事务。页面维护加载中、成功、失败三态；读取异常时隐藏或清空旧指标并显示“统计读取失败”及重试按钮，底栏仍可切换。若响应返回时当前词书已改变或页面已销毁，用请求编号丢弃过期结果。

## Risks / Trade-offs

- **统计与首页口径不一致** → 复用相同 repository 方法和 `DailyLearningCalculator`，并增加统计/首页对同一数据库状态返回相同连续天数、今日状态和掌握数的测试。
- **历史目标修改影响统计解释** → 完成天数只统计 `completed = 1` 的持久记录，今日状态继续走现有完成规则；不在统计页重新按当前目标推算历史。
- **七天查询与本地午夜跨日** → 以传入的 `LocalDate today` 为唯一基准生成范围；页面重新显示时使用当天日期刷新。
- **短时间重复切换底栏产生旧回调** → 后台请求带序号，结果回到主线程前检查请求序号与当前页面。
- **累计答错次数包含未掌握活动词** → 指标文案明确为当前词书“累计答错”，不暗示只统计已掌握词；与后续练习更新统一字段一致。

## Migration Plan

1. 确认 `08-word-search` 已实现并归档，基于三项底栏增加“统计”。
2. 增加统计模型、只读查询与纯计算测试，再实现统计页布局、柱状图和刷新状态。
3. 补充仪器测试，运行完整单测、Lint、构建与 Pixel 8 回归并更新 README。
4. 本变更无数据库迁移；回滚时移除统计菜单、页面容器与对应代码，即可恢复三项底栏。
