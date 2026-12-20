# Design

## Context

当前 `MainActivity` 同时承载首页词书选择、旧三档进度和开始学习；词书选择分散在首页，没有设置页或首次引导。现有依赖已包含 Material 3，`cardflow_prefs` 已保存 `selected_book_code`。本计划只重构主壳层和偏好配置，不改学习算法。行为要求见 `proposal.md` 与 `specs/`。

## Goals / Non-Goals

**Goals:**

- 用最少的 Activity/依赖实现“首次引导 → 首页/设置底栏”主流程。
- 集中保存引导完成状态、当前词书和每日数量，供 02–05 后续复用。
- 保留旧学习流程在过渡阶段可运行。

**Non-Goals:**

- 不在本计划引入新数据库表、计算连续天数或修改三档学习逻辑。
- 不引入 Fragment、Navigation Component 或第三方库。

## Decisions

### 1. 在 MainActivity 内用容器切换而不引入 Fragment

- 主布局增加三个顶层区域：词库准备/失败状态、`onboarding_container`、`main_container`；`main_container` 内再放 `home_container`、`settings_container` 与 `BottomNavigationView`。
- 通过 `View.VISIBLE/GONE` 切换引导、首页和设置，不新增 Fragment；原因是本项目只有两个主页面，容器切换比 Fragment 生命周期更直观，也不增加依赖。
- 底栏只包含“首页”“设置”两项；首页为默认选中项。用户在设置页按系统返回键时先切回首页，再按一次才退出。

### 2. 用 AppPreferences 集中管理新偏好

- 新增小型 `AppPreferences` 包装类，统一使用 `cardflow_prefs`：
  - `onboarding_completed`（boolean，默认 false）
  - `selected_book_code`（String，默认 `cet4`）
  - `daily_goal`（int，默认 10）
- 每日数量常量固定为 `{5, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100}`；读取到非法值时回退 10，词书 code 非法时回退 `cet4`。
- 引导确认和设置修改都通过该类写入；后续计划只读取该类，不直接散落操作 SharedPreferences。

### 3. 首次引导复用同一份已准备好的词书数据

- `MainActivity` 启动后仍先用后台执行器打开数据库、导入/读取词书；失败时保持现有失败提示，不进入引导。
- 词书准备成功后读取 `onboarding_completed`：为 false 时只显示 `onboarding_container` 并隐藏底栏；为 true 时显示 `main_container` 和首页。
- 引导页显示两个可单词书选项和每日数量列表（用简单单选控件或 `Spinner`，不限制具体 Material 控件），默认 CET4/10；点击“确认”后保存两个值并把引导标记为 true，再切换主界面。
- 首页旧的 `RadioGroup` 词书选择迁移到设置页；首页不再修改当前词书。

### 4. 设置页负责修改并读取现有进度

- `settings_container` 显示词书选择、每日数量选择和当前词书进度文本。
- 切换词书时立即保存 `selected_book_code`，并用现有 `CardFlowDatabaseHelper` 读取该词书的旧进度摘要；若读取延迟，使用请求代号确保旧词书结果不会覆盖新选择。
- 本计划的设置进度暂时复用现有 v2 进度口径；04 会把此处替换成新模型的“已掌握/总数”和当日状态。

### 5. 保留旧 Home 与学习入口作为过渡

- 首页容器暂时保留现有“开始学习/继续学习”入口与旧进度展示，但去掉旧词书 `RadioGroup` 和设置重复职责。
- 01 完成后应用能首次引导、切底栏、改词书和每日数量；旧学习流程仍能运行到 03 替换为止。

## Risks / Trade-offs

- [旧首页测试依赖 RadioGroup] → 同步更新/删除旧 UI 断言；01 只保证构建与手工验收。
- [首次引导时词库导入很慢] → 先显示准备中，数据就绪后才显示引导；失败不标记完成。
- [同一 Activity 逻辑继续膨胀] → 使用 `AppPreferences` 和分区域绑定方法；04 会进一步拆出首页看板计算/刷新方法。
- [已有测试数据没有 onboarding 标记] → 首次升级后显示一次引导，这是预期的新用户体验。
- [引导未确认被系统回收] → 只有点击确认才写入 `onboarding_completed`，下次仍进入引导。

## Migration Plan

1. 在当前 `main` HEAD 打本地基线标签 `v1.0-mvp-baseline`，保留重构前回退点。
2. 先添加 `AppPreferences` 和布局容器，再把主界面拆成引导/首页/设置三段。
3. 保持旧学习 Activity 不变；后续 02、03 再接入新数据与学习流程。