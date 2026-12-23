# Design

## Context

`MainActivity` 当前用一个 `FrameLayout` 承载 `home_container` 与 `settings_container`，由 `showMainPage(...)` 在两个页面之间切换，并通过 `BottomNavigationView` 的 `nav_home` / `nav_settings` 菜单切换。词条位于 `words` 表，已掌握和答错信息位于 `word_learning` 表；两本词书共约 6811 条记录，全部在本地 SQLite。现有页面无搜索入口，底栏规格也限定只能有两项。

## Goals / Non-Goals

**Goals:**

- 在主界面外壳内提供可反复切换的“搜索”页，底栏保持可见。
- 对当前词书提供确定、离线、只读的英文/中文搜索，并在结果中体现最新掌握与答错状态。
- 把底栏规格改为可扩展到最多 5 个学习工具入口，为后续统计和练习计划复用。

**Non-Goals:**

- 不支持跨两本词书同时搜索、搜索历史、拼音/词根/模糊纠错或释义编辑。
- 不在结果页修改学习状态，不提供发音或收藏。
- 不新增数据库表、索引或数据库版本升级。

## Decisions

### 1. 搜索页嵌入主界面，而不是再包一层入口 Activity

在 `MainActivity` 的 `screen_container` 内新增 `search_container`，与首页、设置同级。`BottomNavigationView` 增加 `nav_search`，菜单顺序为“首页、搜索、设置”；`showMainPage` 扩展为首页/搜索/设置三态并同步选中项。这样切换底栏不会堆叠 Activity，搜索页天然保留底栏，也不需要单独的入口按钮。

### 2. 显式提交搜索，异步查询并防止过期结果覆盖

页面提供 `EditText`、搜索按钮和 `ListView`，用户点击搜索或键盘搜索键时提交，不对每次按键都查询。查询在后台单线程执行，结果回到主线程；每次请求带递增请求编号，页面销毁、切换词书或新请求开始时旧结果不得覆盖当前页面。相比实时搜索，这减少无效数据库访问，也更容易保证旋转和页面切换后的状态一致。

### 3. 查询使用参数化 LIKE，并单独实现匹配排序模型

新建设置独立的 `WordSearchRepository`（或等价只读查询类）查询 `words LEFT JOIN word_learning`。英文查询先按 `Locale.ROOT` 标准化并转小写，使用 `normalized_word LIKE ? ESCAPE '\\'`；中文查询对 `meaning LIKE ? ESCAPE '\\'`；两者以 `OR` 合并并限定 `book_id = ?`。输入中的 `\`、`%`、`_` 先转义，防止用户输入被当作通配符。

排序表达式将 `normalized_word = ?` 的完全匹配置前，其余按 `source_order ASC`；每条 `words` 记录只返回一行。数据量不足七千条，顺序扫描足够快，不引入 FTS、额外索引或第三方搜索库。把查询参数构建和结果模型拆成可测试的小单元，数据库读取本身用仪器测试覆盖。

### 4. 结果使用轻量行模型和自定义 BaseAdapter

结果模型包含：单词 ID、单词、音标、词性、释义、是否已掌握、累计答错次数。`SearchResultAdapter` 复用现有 `LearnedWordAdapter` 的 `BaseAdapter + ViewHolder` 模式；可选字段为空时隐藏对应 `TextView`，答错次数为 0 时不显示。状态由 `learned_at IS NOT NULL` 判定，不根据当前是否处于活动轮推断。

### 5. 搜索只读，状态在每次提交时重新读取

搜索不写数据库，也不调用学习仓库的事务方法。切回搜索页后保留输入和上次结果；用户再次提交同一查询会重新查询，因此从学习页返回后能看到更新的掌握/答错状态。切换当前词书后清空旧词书结果，避免短暂展示错误词书记录。

## Risks / Trade-offs

- **SQLite LIKE 对非 ASCII 大小写不敏感行为有限** → 英文统一使用已存储的 `normalized_word` 与标准化查询；中文按原释义片段匹配，不承诺拼音或简繁转换。
- **短查询可能返回数千条结果** → 使用 `ListView` 行复用、只查询一次并在后台执行；不一次性创建全部行 View。
- **异步结果在切换页面/词书后返回** → 使用请求编号和页面状态校验，只允许最新请求更新 UI。
- **底栏改动会影响既有启动与导航测试** → 修改 `app-shell`、`onboarding-and-settings` 的 delta 规格并补充三入口切换、默认首页和旧功能回归测试。
- **搜索结果的“未学习”可能仍有本轮答错次数** → 状态只按是否已掌握显示，同时独立展示真实 `wrong_count`，不把本轮错误误标为已掌握。

## Migration Plan

1. 先更新主界面容器、菜单、图标和通用底栏规格；保留首页/设置现有行为。
2. 增加只读查询模型、仓储方法、适配器和搜索页状态。
3. 补充纯 JUnit 与 Pixel 8 仪器测试，回归首次引导、首页、设置和搜索只读性。
4. 更新 README 的底栏与搜索说明。本变更不涉及数据库迁移；如需回滚，可移除搜索入口并恢复旧两点底栏要求。
