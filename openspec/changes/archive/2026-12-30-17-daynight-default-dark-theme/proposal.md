# Proposal

## Why

当前版本在系统深色模式下仍固定显示景泰蓝青浅色主题，而 6 个 Activity 默认调用 `EdgeToEdge.enable(this)` 会按系统夜间配置选择浅色系统栏图标，导致浅色页面上的状态栏时间、电量等图标对比不足。系统本身已经提供深浅色配置，应用应跟随切换，同时保留现有浅色主题不变。

## What Changes

- 保持 `values/themes.xml` 与 `values/colors.xml` 中的景泰蓝青浅色主题和 32 个颜色角色原样不变，系统浅色模式下界面保持现状。
- 新增 `values-night/themes.xml`：在同名 `Base.Theme.CardFlow` 中仅继承 `Theme.Material3.Dark.NoActionBar`，不放 `cf_*` 颜色映射，也不新增 `values-night/colors.xml`。系统深色模式自动使用 Material 3 默认深色（基线色板，不接入 Material You 动态取色）。
- 不修改 Activity Java、布局、统计柱取色或控件逻辑；主题真正跟随系统后，现有 `EdgeToEdge.enable(this)` 会自动为深色页面选择浅色系统栏图标、为浅色页面选择深色图标。
- 调整 `TraditionalColorThemeInstrumentedTest`：浅色配置继续断言现有 `cf_*` 颜色、对比度和 `isLightTheme=true`；深色配置断言 `isLightTheme=false`、使用 Material 默认深色而非 `cf_*` 浅色值，并验证核心文字对比度。仍为 1 个仪器测试类、1 项测试，仪器测试总数保持 12 类／35 项，JUnit 保持 12 类／51 项。
- 同步更新 `README.md`、`docs/答辩稿.md` 与 `app-shell` 规格中“固定浅色、不跟随系统”的描述，明确“浅色保留景泰蓝青、深色跟随系统使用 Material 默认深色”。

## Capabilities

### New Capabilities

无。

### Modified Capabilities

- `app-shell`: 将“固定浅色、系统深色仍保持浅色”改为“系统浅色保持景泰蓝青；系统深色自动切换为 Material 3 默认深色”，并把原传统色配色要求限定在系统浅色模式。

## Impact

- 新增 `app/src/main/res/values-night/themes.xml`；不修改 `values/themes.xml`、`values/colors.xml`、Activity Java、布局、数据库、图标资源、Gradle 依赖或版本号。
- 修改主题仪器测试、README、答辩稿；归档时同步 `openspec/specs/app-shell/spec.md`。
- 系统浅色模式视觉不变；系统深色模式采用 Material 3 默认深色（含其默认偏紫强调色），与应用浅色景泰蓝青不是同一套品牌色，这是本方案已接受的取舍。
- 不新增网络权限、运行时下载或 Material You 动态取色能力。
