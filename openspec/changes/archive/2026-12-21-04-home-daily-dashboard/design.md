# Design

## Context

03 已把学习结果写入 `word_learning`、每日统计与活动轮；01 已存在首页容器、设置页和 `AppPreferences.dailyGoal`。当前首页仍显示旧三档计数和旧入口。本计划将首页替换为每日看板，并在查询层处理目标变化、连续天数和预计天数。

## Goals / Non-Goals

**Goals:**

- 每天按词书独立判断是否完成，连续天数按全局完成日计算。
- 首页一次恢复即可展示连续天数、词书掌握进度、预计天数、今日状态和开始学习按钮。
- 目标修改后已完成日期不回退，未完成日期按新目标更新。

**Non-Goals:**

- 不在本计划加入复习入口与复习列表（05）。
- 不修改学习轮按钮/重排规则。

## Decisions

### 1. 完成记录由仓储维护，首页只读聚合结果

- `daily_book_stats(book_id, study_date, learned_count, completed, goal_at_completion, completed_at)` 每个词书每天一行。
- `confirmKnown` 首次掌握一个词时，在同一事务里增加 `learned_count`；若 `learned_count >= current_daily_goal` 或该书未学习词变为 0，则设置 `completed=1`、`completed_at` 和 `goal_at_completion`。
- 设置中改变某词书的每日数量时调用 `reconcileDailyCompletion(bookId, today, newGoal)`：
  - `completed=1` 永不回退；
  - `completed=0` 且 `learned_count > 0` 且 `learned_count >= newGoal` 时立即完成；
  - 调高目标只更新当前目标，不改变已完成记录。
- 若当天 `learned_count=0`，词书此前已完成也不会自动把新的一天记为完成，避免连续天数凭空增加。

### 2. 连续天数与预计天数放在纯 Java 计算器

- 数据库只返回 `Set<LocalDate>` 形式的已完成日期；`DailyLearningCalculator.computeStreak` 按本地今天计算：
  - 今天完成：从今天往前连续计数；
  - 今天未完成但昨天完成：从昨天往前计数；
  - 否则 0。
- 不同词书同日完成在 `Set` 中只保留一个日期，因此全局连续天数一天只加 1。
- 预计天数：`remaining = total - mastered`；`remaining == 0` 返回“已完成”，否则 `(remaining + goal - 1) / goal`。
- 所有日期字符串用 `LocalDate` ISO 格式；单元测试注入固定 `today`。

### 3. HomeDashboardState 聚合成一个首页模型

- 仓储返回 `HomeDashboardState`：`bookCode/name`、`totalWords`、`masteredWords`、`dailyGoal`、`todayLearned`、`todayCompleted`、`remainingDays`、`bookFinished`、`hasActiveRound`、`activeRemaining`。
- 首页在 `onResume`、切换词书/目标返回后异步刷新；使用请求代号避免旧词书结果覆盖新选择。
- 首页展示：
  - 左上：`连续 N 天`；
  - 中部：当前词书、`已掌握 X / Y`、`预计还需 N 天` 或 `词书已完成`；
  - `今日已背` / `今日未背`（当前词书）；
  - `开始学习` 按钮。存在活动轮时点击仍由 `getOrCreateActiveRound` 返回原轮。
- 今日已背后按钮仍启用；只有 `bookFinished && !hasActiveRound` 时禁用并显示无更多可学习词。
- 旧三档进度文本、待加强按钮和旧词书单选从首页移除；05 删除对应旧类。

## Risks / Trade-offs

- [跨午夜后首页仍显示昨天状态] → 每次 `onResume` 重新取本地日期并刷新；不在后台长期缓存日期。
- [同一天多词书完成影响连续天数] → 查询去重日期集合，一天最多计 1。
- [当天剩余词少于目标] → `confirmKnown` 检测词书无未学习词并同时标记书完成与日完成；首页显示词书已完成。
- [调高目标导致已完成日期回退] → 完成标记只从 0 改 1，不反向更新；目标快照保留。
- [页面回调乱序] → 后台查询携带 bookCode/日期/请求代号，仅当前选择与请求匹配时更新 UI。

## Migration Plan

1. 先增加/验证 `DailyLearningCalculator` 与 `HomeDashboardState` 查询，补充日期单元测试。
2. 再替换 `MainActivity` 首页容器布局和刷新逻辑，保留设置页与底栏。
3. 05 接入复习按钮时复用同一 `HomeDashboardState.todayCompleted` 和当前词书选择。