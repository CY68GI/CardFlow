# Design

## Context

`02-wordbooks-and-data` 完成后，首页已可从 SQLite 读取 CET4/CET6 词条。当前模板只依赖 AppCompat、Material、ConstraintLayout 与 Activity，没有 RecyclerView；本计划需要在不增加架构层的前提下完成一轮可连续演示的闪卡学习。行为契约见 `specs/card-study-round/spec.md`，本轮只保留内存状态，不处理进程重启恢复。

## Goals / Non-Goals

**Goals:**

- 通过普通 Activity 和 XML 完成“单词正面 -> 显示答案 -> 三档评价 -> 下一张 -> 结果统计”。
- 用集中、可测试的简单模型保证一轮最多 10 个不重复单词且评价不会重复计数。
- 为 `04-progress-and-resume` 留出替换数据来源的位置，不把数据库细节写进布局逻辑。

**Non-Goals:**

- 不实现评价落盘、继续学习、待加强列表或优先队列。
- 不做 3D 翻牌、缩放、共享元素转场、音效或文字朗读。
- 不引入 RecyclerView、ViewModel、Room 或事件总线；也不在本计划解决旋转屏幕后的中途恢复。

## Decisions

### 1. 使用三个普通 Activity 表达直线流程

- `MainActivity` 保持首页入口；增加“开始学习”按钮，点击前从当前词书读取最多 10 个尚未评价的新词，按 `source_order` 排序；没有词时停留在首页并显示提示。
- `StudyActivity` 只负责显示当前卡片、答案和接收评价；通过 Intent 接收当前词书标识及本轮词卡 ID（`long[]` 或等价基础类型），从数据库读取词条内容。
- `SummaryActivity` 通过 Intent 接收本轮总数和三类评价数量，只负责展示结果与返回首页。使用 `FLAG_ACTIVITY_CLEAR_TOP` 返回 `MainActivity`，避免结果页回退后再次进入已完成卡片。
- 选择独立 Activity 而不是 Fragment 单 Activity，是因为页面跳转、返回栈和初学者理解成本更低；页面数量只有四个，不需要导航组件。

### 2. 内存中的 `StudyRound` 统一管理卡片进度

- 增加小型模型 `Word`、评价枚举 `Rating`（`UNKNOWN`、`UNCLEAR`、`KNOWN`）以及 `StudyRound`。`StudyRound` 保存有序词卡列表、`currentIndex`、三类计数和 `answerRevealed` 状态。
- `recordRating(Rating)` 只在答案已展示且当前没有保存锁时接受一次评价，增加对应计数并令 `currentIndex` 前进一；返回本轮是否完成。它不直接操作任何 Android 控件。
- 本轮选择逻辑集中在简单的 `StudyQueuePolicy` 中，输入词条及来源顺序，输出去重后的前 10 条。`05-weak-word-review` 只需替换该策略并增加待加强查询，不改 `StudyActivity` 的显示/评价流程。
- 此阶段 `StudyRound` 仅存在内存中，Activity 重建会丢失当前进度；这是为了让 03 的验收集中在连续一轮，持久化由 04 完成。

### 3. 学习页用可见性切换模拟翻面

- `activity_study.xml` 采用简单纵向布局：顶部进度文本、中间单词大字、答案容器（音标、词性、释义）、底部操作区。
- 初始时答案容器和评价按钮为 `GONE`，只显示“显示答案”。点击后设置 `answerRevealed=true`，显示答案与非空字段，并用三个 `MaterialButton` 替换或启用评价区域；不运行属性动画或 3D 旋转。
- 答案区域隐藏“显示答案”按钮，避免重复触发；评价按钮使用统一点击监听器调用 `StudyRound.recordRating`，随后刷新下一张卡片并重置答案可见性。
- 音标或词性为空时对应 `TextView` 保持 `GONE`，中文释义始终可见。

### 4. 防重复点击先靠界面锁，随后同步推进模型

- 评价点击入口先检查 `StudyRound` 的接受状态，并立即禁用三个评价按钮，再调用内存中的 `recordRating` 与刷新下一张；刷新完成后才按新卡片状态重新显示按钮。
- 因为 03 不执行磁盘写入，这一保护在单线程主线程内即可生效。04 会把同一位置替换为“禁用按钮 -> 后台保存 -> 成功再前进”，从而保留该交互约束。
- 结果页只展示 `StudyRound` 已统计的计数，不重新扫描数据库；测试/走查时验证三类数量之和等于 `round.getTotal()`。

## Risks / Trade-offs

- [快速双击导致跳过词卡或重复计数] → 监听器先从模型加锁并禁用按钮，一次点击只调用一次 `recordRating`；`recordRating` 自身也拒绝未展示答案或已提交状态的调用。
- [缺少音标/词性产生空白标签] → 每个可选字段单独判断非空并控制对应 `TextView` 的 `GONE`，任务中加入无音标词条走查。
- [从结果页按返回键回到旧卡片] → 返回首页使用清空上方 Activity 的 Intent，结果页也可拦截返回键执行同一跳转；任务中覆盖系统返回操作。
- [旋转屏幕或中途退出丢失本轮] → 在 03 中明确不保证，04 接入持久化会话后解决；演示说明要求按 HOME/返回而非旋转屏幕。
- [首页直接同步查库造成轻微卡顿] → 只读取最多 10 条词卡，工作量很小；若实现时发现主线程风险，复用 02 的单线程执行器并在查询期间禁用按钮，不引入新框架。

## Migration Plan

1. 在现有首页添加开始按钮和空词书提示。
2. 增加 `StudyActivity`、`SummaryActivity` 与 XML，完成一次连续 10 词演示。
3. 04 开始时保留页面流转和 `StudyRound` 计数含义，仅将会话状态改由数据库创建/恢复；无数据库 schema 变更属于本计划。