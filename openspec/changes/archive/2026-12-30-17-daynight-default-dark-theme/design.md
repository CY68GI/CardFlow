# Design

## Context

`16-traditional-color-theme` 将应用固定为浅色景泰蓝青主题：`values/themes.xml` 的 `Base.Theme.CardFlow` 继承 `Theme.Material3.Light.NoActionBar`，并把 32 个 Material 3 颜色角色映射到 `values/colors.xml` 的 `cf_*` 资源；`values-night/` 已删除。六个 Activity 都调用 `EdgeToEdge.enable(this)`，底层 `SystemBarStyle.auto()` 按资源的 `UI_MODE_NIGHT_YES` 选择系统栏图标明暗，因此系统深色模式下出现了“浅色页面 + 浅色系统栏图标”的对比度问题。

项目依赖锁定 Material 1.14.0，已包含 `Theme.Material3.Dark.NoActionBar`。布局没有自定义背景或文字硬编码色值；底栏矢量图标由 `BottomNavigationView` 着色，统计柱通过 `colorPrimary` 取色，拼写错误文字使用 `?attr/colorError`，因此主题切换可以自动传导到现有页面。

当前 `TraditionalColorThemeInstrumentedTest` 假设默认与夜间配置都解析为浅色 `cf_*` 主题；`README.md`、`docs/答辩稿.md` 和 `app-shell` 主规格仍描述“固定浅色、不跟随系统”。本设计的规格约束见 `specs/app-shell/spec.md`，动机见 `proposal.md`。

## Goals / Non-Goals

**Goals:**

- 系统浅色模式保持现有景泰蓝青主题，视觉与当前版本一致。
- 系统深色模式自动使用 Material 3 默认深色主题，不应用浅色 `cf_*` 配色。
- 借助现有 `EdgeToEdge.enable(this)` 让系统栏图标随真实深浅主题正确显示，不改 Activity Java。
- 用最少资源改动完成切换，并更新主题测试、文档与规格。

**Non-Goals:**

- 不设计景泰蓝青深色传统色板，不新增 `values-night/colors.xml`。
- 不接入 Material You 动态取色，也不增加应用内深浅色开关。
- 不修改 `values/themes.xml`、`values/colors.xml`、布局、业务 Java、数据库、启动器图标、Gradle 依赖或版本号。
- 不修改页面转场、字体、圆角、动画或交互逻辑。

## Decisions

### 1. 用 `values-night/themes.xml` 覆盖同名基础主题

保持 `app/src/main/res/values/themes.xml` 完全不变；新增 `app/src/main/res/values-night/themes.xml`：

```xml
<resources>
    <style name="Base.Theme.CardFlow" parent="Theme.Material3.Dark.NoActionBar" />
</resources>
```

同名的资源限定符 style 会完整替换 `values` 中的 `Base.Theme.CardFlow`，而不是合并。因此：

- 系统浅色只读取 `values/themes.xml`，仍是 `Light.NoActionBar` + 32 个 `cf_*` 映射，浅色模式不变。
- 系统深色读取 `values-night/themes.xml`，`Base.Theme.CardFlow` 变成 `Dark.NoActionBar` 且不带任何 `cf_*` 覆盖，`Theme.CardFlow` 继续继承该基础主题，全部颜色回落到 Material 默认深色。
- 不创建 `values-night/colors.xml`，否则 `cf_*` 会再次覆盖 Material 默认深色。

备选方案对比：

- 直接把 `values/themes.xml` 的父主题改成 `Theme.Material3.DayNight.NoActionBar` 但保留 32 个 `cf_*` 项：深色下仍显示浅色景泰蓝青，不可行。
- 改成 `DayNight` 并删除所有 `cf_*` 项，只在 `values/colors.xml` 留色板引用：浅色模式也会回落到 Material 默认紫色，改变了已验证的浅色主题，不可行。
- 新增 `values-night/colors.xml` 做深色传统色：超出本次“使用 Material 默认深色”的决定，也会增加色板设计和对比度验证成本。

### 2. 用 Android 资源限定符跟随系统，不调用夜间模式 API

不调用 `AppCompatDelegate.setDefaultNightMode()`，也不在 Manifest 里拦截 `uiMode` 配置变化。系统深浅色切换时由 Android 默认重建 Activity 并重新选择资源；现有页面的状态恢复规则保持不变。这样实现路径最短，也不会引入全局静态夜间模式状态。

`Theme.Material3.Dark.NoActionBar` 在当前 Material 1.14.0 中可用；不升级依赖，也不开启 DynamicColors。

### 3. 系统栏沿用现有 `EdgeToEdge.enable(this)`

之前的状态栏对比度问题不是 `EdgeToEdge` 配置错误，而是应用主题没有真正跟随系统：`EdgeToEdge` 按 `UI_MODE_NIGHT_YES` 选择浅色图标，但页面仍为浅色。改为真正的浅色/深色主题后：

- 系统浅色：浅色页面 + 深色系统栏图标（与当前一致）。
- 系统深色：Material 默认深色页面 + 浅色系统栏图标。

因此六个 Activity 的 `EdgeToEdge.enable(this)` 均无需修改，也不需要修改系统栏样式代码。

### 4. Material 1.14.0 默认深色的关键角色

`Theme.Material3.Dark.NoActionBar` 提供的默认深色基线值（当前依赖版本）如下，作为测试和页面核对的依据：

| 角色 | 默认深色值 |
|---|---|
| `colorPrimary` / `colorOnPrimary` | `#D0BCFF` / `#381E72` |
| `colorSecondary` / `colorOnSecondary` | `#CCC2DC` / `#332D41` |
| `colorTertiary` / `colorOnTertiary` | `#EFB8C8` / `#492532` |
| `colorError` / `colorOnError` | `#F2B8B5` / `#601410` |
| `android:colorBackground` / `colorOnBackground` | `#141218` / `#E6E0E9` |
| `colorSurface` / `colorOnSurface` | `#141218` / `#E6E0E9` |
| `colorSurfaceVariant` / `colorOnSurfaceVariant` | `#49454F` / `#CAC4D0` |

默认深色主色偏紫，与浅色景泰蓝青不是同一品牌色；这是用户明确选择的“Material 默认深色”取舍，不在此变更中调和。

### 5. 重写现有主题仪器测试

保留 `TraditionalColorThemeInstrumentedTest` 类名和单个 `@Test` 方法，因此测试规模保持 **12 个仪器测试类／35 项**、JUnit **12 类／51 项**不变。测试不依赖模拟器当前系统模式，而是分别构造明确的配置：

- `UI_MODE_NIGHT_NO`：断言 `isLightTheme=true`，`colorPrimary=#2775B6`、`colorSecondary=#248067`、`colorTertiary=#FEBA07`、`colorError=#63071C`、`android:colorBackground=#EEF7F2`，并验证既有浅色前景/背景组合对比度不低于 4.5:1。
- `UI_MODE_NIGHT_YES`：断言 `isLightTheme=false`，核心角色匹配 Material 1.14.0 默认深色值（上表），确认不再等于浅色 `cf_*` 值，并验证默认深色文字/背景组合对比度不低于 4.5:1。

这样可直接证明夜间配置确实切换到 Material 默认深色，而不是继续使用 `cf_*`。若未来升级 Material 依赖，默认色值变化时该测试会提示同步更新期望值。

### 6. 文档与规格同步

- `README.md` 技术环境中的主题条目改为“系统浅色使用景泰蓝青；系统深色跟随系统使用 Material 默认深色”。
- `docs/答辩稿.md` 中成员 1 的外壳描述、关键文件表、测试覆盖说明和公共问答里的“固定浅色/不跟随系统”措辞全部更新；JUnit 12 类／51 项与仪器测试 12 类／35 项保持不变。
- `app-shell` 主规格在归档时用本变更的规格增量替换旧的两条浅色固定要求。
- 明确不把 Material 默认深色描述成景泰蓝青深色版，也不声称使用 Material You 动态色。

## Risks / Trade-offs

- **深浅色视觉风格不统一**：浅色是景泰蓝青，深色是 Material 默认偏紫深色 → 按用户决定接受，并在 README/答辩稿中明确，测试中不把默认深色误当成 `cf_*`。
- **忘记新建 `values-night/themes.xml` 或误加 `values-night/colors.xml`** → 仪器测试验证深色核心值来自 Material 默认色板而非 `cf_*`，并用范围审查确认只新增 `values-night/themes.xml`。
- **测试依赖 Material 1.14.0 默认色值** → 依赖版本已锁定；设计文档记录精确值，升级依赖时需同步复核。
- **系统深浅色切换触发 Activity 重建** → 不拦截配置变化；回归中验证学习、复习、练习页面现有恢复逻辑不退化。
- **状态栏问题可能再次出现** → 回归时在系统深色模式检查系统栏图标为浅色且位于深色背景上，切回浅色后恢复深色图标。
- **文档残留“固定浅色”** → 任务中逐项 `rg` 检查 README、答辩稿和最终主规格。

## Migration Plan

1. 新增 `app/src/main/res/values-night/themes.xml`，仅覆盖 `Base.Theme.CardFlow` 为 `Theme.Material3.Dark.NoActionBar`。
2. 重写 `TraditionalColorThemeInstrumentedTest` 的浅色与深色配置断言。
3. 更新 `README.md` 与 `docs/答辩稿.md` 的主题说明。
4. 运行资源编译、定向主题测试、完整 JUnit/仪器测试、Lint 和 Debug 构建；在模拟器分别验证系统浅色与深色，并切回浅色确认恢复。
5. 做差异范围检查：`values/themes.xml`、`values/colors.xml`、Activity/业务 Java、布局、图标、Gradle、版本号均未改。
6. 回滚只需删除 `values-night/themes.xml` 并还原测试与文档；无数据迁移。

## Open Questions

无。浅色保持现有传统色、深色使用 Material 默认深色、不接入动态取色、不改 Activity Java 均已明确。
