# Tasks

## 1. 新增夜间默认深色主题

- [x] 1.1 新增 `app/src/main/res/values-night/themes.xml`，只定义 `<style name="Base.Theme.CardFlow" parent="Theme.Material3.Dark.NoActionBar" />`，不复制任何 `cf_*` item，不新增 `values-night/colors.xml`；核对 `values/themes.xml` 与 `values/colors.xml` 无差异、`values-night` 仅含 `themes.xml`，并运行 `.\gradlew.bat :app:processDebugResources` 确认资源编译通过。

## 2. 主题仪器测试与文档同步

- [x] 2.1 重写 `app/src/androidTest/java/com/example/cardflow/TraditionalColorThemeInstrumentedTest.java`，保留 1 个 `@Test`：显式构造 `UI_MODE_NIGHT_NO` 配置断言 `isLightTheme=true`、景泰蓝主色/辅色/第三色/错误色/月白背景及对比度不低于 4.5:1；显式构造 `UI_MODE_NIGHT_YES` 配置断言 `isLightTheme=false`、`colorPrimary=#D0BCFF`、`colorSecondary=#CCC2DC`、`colorTertiary=#EFB8C8`、`colorError=#F2B8B5`、`android:colorBackground=#141218`（且不等于对应 `cf_*` 浅色值）并验证默认深色对比度不低于 4.5:1；运行 `.\gradlew.bat :app:assembleDebugAndroidTest`，再在 Pixel 8/API 37 模拟器运行该测试类并确认 1 项通过。
- [x] 2.2 更新 `README.md` 技术环境主题条目：说明系统浅色保留景泰蓝青、系统深色跟随系统切换为 Material 3 默认深色（不接入动态取色），并确认 JUnit 12 个测试类／51 项与仪器测试 12 个测试类／35 项不变；用 `rg` 核对 README 不再含 `固定浅色`、`不提供深色主题`、`不跟随系统` 等旧说法且主题描述与实现一致。
- [x] 2.3 更新 `docs/答辩稿.md` 中所有主题描述：成员 1 外壳、关键文件表、仪器测试覆盖说明和公共问答中的“固定浅色／不跟随系统”改为“系统浅色使用景泰蓝青、系统深色跟随系统使用 Material 默认深色”，并把“夜间配置”表述改为“系统深色切换”；保持 JUnit 12 个测试类／51 项和仪器测试 12 个测试类／35 项不变，用 `rg` 核对全文无 `固定浅色`、`不跟随系统深色` 等旧说法。

## 3. 全量回归与模拟器验证

- [x] 3.1 运行完整回归 `.\gradlew.bat testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`；核对 JUnit 12 个测试类／51 项、仪器测试 12 个测试类／35 项全部通过，Lint 0 errors，Debug APK 正常生成。
- [x] 3.2 在 Pixel 8/API 37 模拟器的系统浅色模式下安装调试包并清空数据，完成首次引导（5 词/天）和一轮 5 词学习后逐页检查首次引导、首页、搜索、统计、练习、设置、掌握式学习、本轮完成、已背复习、错词强化和拼写练习：界面仍保持原景泰蓝青浅色主题（如主按钮 `#2775B6`、背景 `#EEF7F2`、底栏选中容器 `#B9DEC9`），系统栏图标为深色，并记录检查结果。
- [x] 3.3 将模拟器切换到系统深色模式后强制重启应用，检查首页、搜索、统计、设置、掌握式学习或复习、练习／拼写等页面：界面应为 Material 默认深色（背景／表面 `#141218`、主色 `#D0BCFF`），不残留景泰蓝浅色背景或 `cf_*` 主色，系统栏图标为浅色且与深色背景对比清晰；在应用运行中切回系统浅色并确认页面恢复原景泰蓝青主题，最后恢复模拟器原浅色模式、方向设置并卸载调试包。
- [x] 3.4 完成范围审查：运行 `git diff --check` 与 `git diff --name-status`，确认实现改动仅为新增 `values-night/themes.xml`、修改主题仪器测试、`README.md`、`docs/答辩稿.md` 与本变更 OpenSpec 文件；确认 `values/themes.xml`、`values/colors.xml` 无差异、无 `values-night/colors.xml`，且未修改 Activity／业务 Java、布局、数据库、图标资源、Gradle 依赖或版本号；核对测试数量仍为 JUnit 12 个测试类／51 项、仪器测试 12 个测试类／35 项。

## Workflow follow-up

- 经审查确认后提交改动并同步到 GitHub 与 Gitee。
- 归档 `17-daynight-default-dark-theme`，将 `app-shell` 的新主题要求同步到主规格。
- 本变更不升版本号、不重新发布 Release。
