# Tasks

## 1. 扩充传统色色板

- [x] 1.1 按 `design.md` 色板表在 `app/src/main/res/values/colors.xml` 新增全部 32 个 `cf_*` 颜色资源（景泰蓝 `#2775B6`、海王绿 `#248067`、琥珀黄 `#FEBA07`、月白 `#EEF7F2`、雪白 `#FFFEF9`、石竹紫 `#63071C` 等），保留 `ic_launcher_background`、`ic_launcher_card_back`、`ic_launcher_card_front` 原值，删除未使用的 `black` 和 `white`；用 XML 解析核对资源名/色值与设计表一致、共保留 35 个 `<color>`，并运行 `.\gradlew.bat :app:processDebugResources` 确认资源编译通过。

## 2. 固定浅色主题、主题测试与文档

- [x] 2.1 将 `app/src/main/res/values/themes.xml` 中 `Base.Theme.CardFlow` 的父主题改为 `Theme.Material3.Light.NoActionBar`，按设计将 Primary、Secondary、Tertiary、Error、Background/Surface/SurfaceContainer、Outline 与 Inverse 角色完整映射到对应 `cf_*` 资源（若当前 Material 版本不支持某个可选 SurfaceContainer 属性，按 AAPT/Lint 报错仅保留该版本支持的映射，不删除核心角色、不升级依赖）；运行 `.\gradlew.bat :app:processDebugResources` 并核对差异包含全部已支持的颜色角色、无未知属性。
- [x] 2.2 删除 `app/src/main/res/values-night/themes.xml`（若 `values-night` 目录为空则一并删除），避免夜间同名主题覆盖浅色主题；用 `Test-Path` 确认夜间主题文件不存在，并运行 `.\gradlew.bat :app:processDebugResources` 确认资源集编译正常。
- [x] 2.3 新增 `app/src/androidTest/java/com/example/cardflow/TraditionalColorThemeInstrumentedTest.java`，在 `Theme.CardFlow` 下验证 `colorPrimary=#2775B6`、`colorSecondary=#248067`、`colorTertiary=#FEBA07`、`colorError=#63071C`、`android:colorBackground=#EEF7F2`，验证关键前景/背景组合对比度不低于 4.5:1，并在默认与 `UI_MODE_NIGHT_YES` 配置下断言浅色主题标记 `isLightTheme` 为真；运行 `.\gradlew.bat :app:assembleDebugAndroidTest`，再在 Pixel 8/API 37 模拟器运行该测试类并确认 1 项通过。
- [x] 2.4 更新 `README.md` 的技术环境说明：补充固定浅色 Material 3 与传统色“景泰蓝青”主题及不跟随系统深色的说明，并把本地自动化规模校正为 JUnit 12 个测试类／51 项、Pixel 8 仪器测试 12 个测试类／35 项；用 `rg` 核对 README 不再保留 `DayNight`、`6 个测试类`、`3 个测试类`、`11 个测试` 等旧描述且计数与实际测试一致。
- [x] 2.5 更新 `docs/答辩稿.md`：把成员 1 的“Material 3 DayNight 外壳”改为固定浅色“景泰蓝青”传统色外壳，把全文旧仪器测试规模（11 个测试类／34 项、34 项）统一改为 12 个测试类／35 项并在覆盖说明中补充主题颜色与夜间配置检查，保持 JUnit 12 个测试类／51 项不变；用 `rg` 核对无残留的 `DayNight`、`11 个测试类`、`34 项仪器测试` 等旧说法。

## 3. 全页面集成验证

- [x] 3.1 在 Pixel 8/API 37 模拟器与本地执行完整回归：`.\gradlew.bat testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`；核对 JUnit 12 个测试类／51 项、仪器测试 12 个测试类／35 项全部通过、Lint 0 errors，Debug APK 正常生成。
- [x] 3.2 将模拟器设为系统浅色，依次打开首次引导、首页、搜索、统计、练习入口、设置、掌握式学习、已背复习、错词强化和拼写练习，检查背景为月白/雪白、主操作和统计柱为景泰蓝、底栏选中指示为竹篁绿等辅助色、输入与错误提示清晰可辨，页面不再出现默认 Material 紫色；记录逐页检查结果并恢复模拟器原有设置。
- [x] 3.3 将模拟器切换为系统深色模式，重启应用后检查首页、设置、统计、掌握式学习或复习页面，确认仍保持固定浅色景泰蓝青主题且不出现深色或默认紫色；验证完成后恢复模拟器为系统浅色。
- [x] 3.4 完成范围审查：运行 `git diff --check` 与 `git diff --name-status`，确认实现差异仅包含 `colors.xml`、`themes.xml`、删除 `values-night/themes.xml`、新增主题测试、`README.md`、`docs/答辩稿.md` 及本变更的 OpenSpec 文件；确认未修改业务 Java、数据库、布局、动画、图标资源与 `ic_launcher_*` 色值、Gradle 配置或版本号。

## Workflow follow-up

- 经审查确认后将实现改动提交到当前分支，并按项目既有流程同步到 GitHub 与 Gitee。
- 完成实施与验证后再归档 `16-traditional-color-theme`；本变更不升版本号、不重新发布 Release。
