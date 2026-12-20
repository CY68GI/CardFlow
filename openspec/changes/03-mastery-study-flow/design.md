# Design

## Context

02 提供 `learning_rounds`/`learning_round_items` 和事务仓储；01 提供每日目标偏好。现有 `StudyActivity` 仍实现旧的固定 10 词和三档评价，`SummaryActivity` 显示旧计数。本计划把学习 Activity 和完成页切换到掌握式循环。

## Goals / Non-Goals

**Goals:**

- 用一个明确的页面状态机表达“正面、认识确认、不认识释义、保存中”。
- 每次用户确认后立即原子更新队列并恢复到下一张未确认卡片。
- 一轮结束展示初始所有不同单词和词义。

**Non-Goals:**

- 不在本计划完成首页连续天数/预计天数（04）或复习页（05）。
- 不加入发音、手势、3D 翻动画或自定义动画。

## Decisions

### 1. StudyActivity 使用单个状态变量

- 页面状态：`FRONT`、`KNOWN_REVIEW`、`UNKNOWN_REVIEW`、`SAVING`。
- `FRONT`：显示英文单词和可选音标，仅显示“认识”“不认识”；隐藏释义与后续按钮。
- 点击“认识”→ `KNOWN_REVIEW`：显示当前词义，显示“确认知道”“记错了”。
- 点击“不认识”→ `UNKNOWN_REVIEW`：显示当前词义，只显示“下一个单词”。
- 任何会提交评价的按钮点击后进入 `SAVING`，禁用按钮；后台仓储成功返回新 `RoundSnapshot` 后，若仍有待答词回到 `FRONT` 显示队首，否则启动完成页。
- 只点击“认识/不认识”本身不写答错次数；真正提交发生在“确认知道/记错了/下一个单词”。这样用户在看到释义前尚未提交错误事件，系统只记录最终有效动作。
- 不使用自定义动画；可见性切换和 Material 按钮默认反馈即可。

### 2. 队列与保存语义统一由掌握式仓储负责

- `recordMistake(roundId, wordId)` 同时使全局 `wrong_count+1`、更新 `last_wrong_at`、本轮 `round_wrong_count+1`，并把该项 `pending_order` 改为队尾；它不区分“不认识”与“记错了”。
- `confirmKnown(roundId, wordId, today, dailyGoal)` 标记该项已确认、首次掌握时写 `learned_at/learned_date`、更新当天计数、必要时完成轮和每日记录。
- 仓储以“当前待答队首 + wordId”做幂等校验；重复回调不会把下一词误记为失败或确认。
- `StudyActivity` 每次操作携带当前 `roundId`、`wordId` 和本地日期；所有按钮提交在单线程执行器中串行执行。

### 3. 活动轮恢复与完成页

- 启动 `StudyActivity` 时只带 `bookId`；后台先 `getOrCreateActiveRound(bookId, dailyGoal)`，若已有活动轮则恢复，不重新选词。
- 本轮筛选/恢复统一按 `pending_order` 取第一项；完成页按 `initial_position` 查询全部初始不同单词，保证展示顺序与初始轮一致。
- 新增 `RoundCompleteActivity`（替代旧 `SummaryActivity` 调用）：用一个可滚动列表展示本轮所有不同单词及中文释义，底部只有一个“返回首页”按钮；系统返回与按钮都回到主界面首页并清除上方学习 Activity。
- 旋转或进程重建时只从数据库恢复，不保存答案展开状态：若尚未提交“确认知道/记错了/下一个”，重新显示当前词正面；已提交的动作不会丢失。

### 4. 首页在过渡阶段只做最小接入

- 在 04 重做首页前，`MainActivity` 的“开始学习”改为读取 `AppPreferences.dailyGoal` 并调用新仓储启动/恢复活动轮；旧待加强按钮隐藏，进度文本改为新模型的已掌握/总数（或计划 04 再完善布局）。
- 旧 `SummaryActivity`、`WeakWordsActivity` 及旧模型暂不删除，但不再由新流程进入，05 统一清理。

## Risks / Trade-offs

- [快速双击导致同一词重复答错或跳词] → UI 进入 `SAVING` 后禁用按钮；仓储校验当前队首与未确认状态，重复请求返回冲突而不改变数据。
- [用户看到答案后直接杀进程] → 该动作尚未提交，重新进入仍显示正面，这是“有效操作才持久化”的一致结果。
- [一轮 100 词时完成页过长] → 使用可复用 `ListView`（或等效滚动列表），不一次性 inflate 所有行。
- [答案状态未持久化] → 只持久化确认/答错事实；恢复后重新要求判断，符合学习目标。
- [旧页面残留引用] → 新流程只启动 `RoundCompleteActivity`；05 用搜索确认并删除未使用旧代码。

## Migration Plan

1. 依赖 02 的 `RoundSnapshot`/仓储，不直接写 SQL。
2. 先实现并测试状态机与按钮事件，再接入保存与恢复。
3. 保留旧 Activity 编译通过但不再导航到它们；05 再删除。