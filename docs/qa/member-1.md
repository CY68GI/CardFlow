# 成员1答疑：应用外壳、川流词卡、主题、总体架构与测试

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共答疑：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）

## 负责功能概述

- **负责功能：** 应用外壳、五入口底栏、启动器图标、浅色／深色主题、Android 11 兼容配置和工程测试汇总。
- **功能作用：** 让用户能识别并进入 CardFlow，在统一主题和稳定页面框架中使用各模块功能，并保证整个应用能构建、运行和回归验证。
- **主要负责文件：** `AndroidManifest.xml`、`MainActivity.java`、`res/values/colors.xml`、`res/values/themes.xml`、`res/values-night/themes.xml`、`res/drawable/ic_launcher*.xml`、`res/mipmap-*/ic_launcher*`、`TraditionalColorThemeInstrumentedTest.java`。
- **核心类与方法：** `MainActivity.setupBottomNavigation()`、`showMainPage()`、`menuItemForPage()`，六个 Activity 的 `EdgeToEdge.enable(this)`，以及主题资源和 `TraditionalColorThemeInstrumentedTest`。
- **共享边界：** 共享 `MainActivity` 只负责外壳方法；引导归成员2、首页与设置归成员4、搜索归成员5、统计归成员6；图标与主题资源由本成员负责。

## 功能实现答疑

### Q1. 启动器“川流词卡”图标资源怎么实现？用了哪些方法？

**功能目标：** 在 Android 启动器中显示统一的三色叠卡图标，并保留原图标颜色。

**实现步骤：**
1. `AndroidManifest.xml` 通过 `android:icon="@mipmap/ic_launcher"` 和 `android:roundIcon="@mipmap/ic_launcher_round"` 引用图标。
2. `mipmap-anydpi/ic_launcher*.xml` 用 `<adaptive-icon>` 把 `ic_launcher_background` 和 `ic_launcher_foreground` 组合成自适应图标。
3. `ic_launcher_foreground.xml` 用矢量路径绘制潮青后卡、纸白前卡和三条圆头蓝色流线。

**关键方法：**
- `res/drawable/ic_launcher_background.xml`：纯川蓝背景形状。
- `res/drawable/ic_launcher_foreground.xml`：两张叠卡与“川”形流线。
- `res/values/colors.xml`：`ic_launcher_background`、`ic_launcher_card_back`、`ic_launcher_card_front` 三个图标色。

**边界与异常：** 图标是静态资源，不含文字、动画或交互；UI 主题的 `cf_*` 色板变化不会改这三个图标色。

**验证证据：** `:app:processDebugResources`、`lintDebug` 和模拟器桌面／应用列表图标检查。

### Q2. 自适应图标怎样适配不同启动器形状？用了哪些资源？

**功能目标：** 让图标在圆形、圆角方形或 squircle 遮罩下都不裁掉关键图形。

**实现步骤：**
1. 矢量前景使用约 `108 × 108` 画布，两张卡和三条线集中在中央安全区。
2. 后卡绕中心 `(58,50)` 旋转约 `5°`，前卡保持端正，形成前后层次。
3. `mdpi`～`xxxhdpi` 各放置普通与圆形 WebP，覆盖不支持自适应图标的旧启动器。

**关键方法：**
- `res/drawable/ic_launcher_foreground.xml`：前景几何与圆头路径。
- `res/mipmap-anydpi/ic_launcher.xml`、`ic_launcher_round.xml`：自适应图标入口。
- `res/mipmap-*/ic_launcher.webp`、`ic_launcher_round.webp`：五档传统位图。

**边界与异常：** 只保证标准 Android 启动器遮罩；第三方桌面自定义缩放不在保证范围，且不会回退成默认 Android 机器人。

**验证证据：** 在 Pixel 8／API 37 模拟器检查普通与圆形桌面图标，并确认五档 WebP 尺寸为 `48/72/96/144/192 px`。

### Q3. 独立单色主题图标怎么实现？用了哪些 `<monochrome>` 资源？

**功能目标：** 支持 Android 系统主题图标着色，只显示系统选定颜色并保留叠卡轮廓。

**实现步骤：**
1. 新增 `ic_launcher_monochrome.xml`，透明背景上只画白色后卡轮廓、前卡轮廓和三条流线。
2. `mipmap-anydpi/ic_launcher.xml` 与 `ic_launcher_round.xml` 在 `<adaptive-icon>` 中增加 `<monochrome android:drawable="@drawable/ic_launcher_monochrome" />`。
3. 系统主题图标着色时按 alpha 生成单色图形，颜色由系统决定。

**关键方法：**
- `res/drawable/ic_launcher_monochrome.xml`：单色线稿图层。
- `<monochrome>` 资源引用：由自适应图标 XML 提供。

**边界与异常：** Android 13 以下系统会忽略 `<monochrome>`，仍显示彩色三色图标；如果直接复用彩色前景，主题着色会把多色实心块压成一片。

**验证证据：** Pixel 8 系统“极简”图标样式实测只显示单一主题色，切换回默认样式后恢复彩色图标。

### Q4. 五入口底栏与页面切换怎么实现？用了哪些方法？

**功能目标：** 在首页／搜索／统计／练习／设置五个主页面间切换，并保持统一底栏。

**实现步骤：**
1. `MainActivity.setupBottomNavigation()` 设置 `BottomNavigationView` 的监听器。
2. 选中菜单项时调用 `menuItemForPage(int)` 将菜单 ID 映射为页面常量，再由 `showMainPage(int)` 切换容器可见性。
3. 搜索、统计、练习、设置各自在进入时触发对应刷新方法；复杂学习流程则启动独立 Activity。

**关键方法：**
- `MainActivity.setupBottomNavigation()`：底栏事件绑定。
- `MainActivity.showMainPage()`、`menuItemForPage()`：页面切换与 ID 映射。
- `res/menu/bottom_navigation_menu.xml`：五个菜单项和矢量图标。

**边界与异常：** `MainActivity` 是共享文件，只负责外壳；引导方法归成员2，首页与设置方法归成员4，搜索方法归成员5，统计方法归成员6。

**验证证据：** `WrongReviewActivityInstrumentedTest.practiceTabShowsFiveEntriesCurrentBookCountAndEmptyState` 验证五项底栏入口；`LearningStatisticsActivityInstrumentedTest.fourTabNavigation...` 和模拟器逐页检查验证切换。

### Q5. 浅色“景泰蓝青”主题怎么映射？用了哪些颜色资源？

**功能目标：** 系统浅色模式下让按钮、底栏、输入框、卡片、统计柱和错误提示统一使用中国传统色。

**实现步骤：**
1. `values/colors.xml` 定义 32 个 `cf_*` 语义色，并保留三个 `ic_launcher_*` 图标色。
2. `values/themes.xml` 的 `Base.Theme.CardFlow` 继承 `Theme.Material3.Light.NoActionBar`，把 Material 3 的 Primary、Secondary、Tertiary、Error、Background、Surface、Outline 和 Inverse 角色逐项映射到 `@color/cf_*`。
3. `Theme.CardFlow` 继承 `Base.Theme.CardFlow`，Activity 和控件读取主题属性即可自动着色。

**关键方法：**
- `values/themes.xml` 的 `Base.Theme.CardFlow`：32 个 `<item>` 角色映射。
- `values/colors.xml`：`cf_primary=#2775B6`、`cf_background=#EEF7F2` 等语义色。
- `MainActivity.resolveThemeColor()`：统计柱通过 `android.R.attr.colorPrimary` 读取主题主色。

**边界与异常：** 布局没有逐页硬编码主题色；图标色独立保留，不随 `cf_*` 变化。

**验证证据：** `TraditionalColorThemeInstrumentedTest` 断言浅色 `colorPrimary=#2775B6`、`android:colorBackground=#EEF7F2` 和 8 组对比度不低于 4.5:1；模拟器浅色逐页检查通过。

### Q6. 系统深色模式怎样切换到 Material 默认深色？用了哪些资源？

**功能目标：** 系统开启深色模式时自动切换整页深色，而不修改浅色主题。

**实现步骤：**
1. `values/themes.xml` 继续保留浅色主题和 32 个 `cf_*` 映射。
2. `values-night/themes.xml` 定义同名 `Base.Theme.CardFlow`，只把父主题改为 `Theme.Material3.Dark.NoActionBar`，不写 `cf_*` 项。
3. 系统进入 `UI_MODE_NIGHT_YES` 时 Android 选择夜间同名样式，完整覆盖 `values` 版本，颜色回落到 Material 3 默认深色。

**关键方法：**
- `values-night/themes.xml` 的 `Base.Theme.CardFlow`：夜间主题覆盖入口。
- `Theme.CardFlow`：始终继承 `Base.Theme.CardFlow`，由资源系统决定解析到哪套样式。
- `MainActivity` 等 Activity 未改主题代码，资源限定符自动生效。

**边界与异常：** 不创建 `values-night/colors.xml`，否则 `cf_*` 会再次覆盖默认深色；Material 默认深色主色是 `#D0BCFF`，不是景泰蓝青的深色版；不启用 Material You 动态取色。

**验证证据：** `TraditionalColorThemeInstrumentedTest` 断言夜间 `colorPrimary=#D0BCFF`、`android:colorBackground=#141218`、`isLightTheme=false`；模拟器系统深色模式逐页检查及运行中切回浅色均通过。

### Q7. 系统主题为什么用 `values-night` 同名样式覆盖？代码用了哪些资源？

**功能目标：** 在保持浅色景泰蓝青不变的同时，让深色真正回落到 Material 默认深色。

**实现步骤：**
1. `values/themes.xml` 的 `Base.Theme.CardFlow` 继承 `Light.NoActionBar`，并静态映射 32 个 `cf_*` 项。
2. `values-night/themes.xml` 的同名 `Base.Theme.CardFlow` 继承 `Dark.NoActionBar`，不带 32 项；资源系统按夜间限定符完整替换同名样式。
3. 若直接改 `values` 父主题为 `DayNight`，静态 `cf_*` 项在夜间仍会生效；若删掉 32 项，浅色又会失去景泰蓝青。

**关键方法：**
- `values/themes.xml`：浅色父主题与 32 个颜色角色。
- `values-night/themes.xml`：夜间父主题覆盖，无 `<item>`。
- `TraditionalColorThemeInstrumentedTest.createThemedContext()`：用 `Configuration.uiMode` 分别加载两套资源。

**边界与异常：** 未来若做“景泰蓝青深色版”，应在 `values-night/colors.xml` 定义暗色 `cf_*` 并重新校验对比度；本版本明确使用 Material 默认深色。

**验证证据：** `rg` 确认 `values-night/themes.xml` 无 `cf_*`、`values-night/colors.xml` 不存在；仪器测试和模拟器浅／深切换结果符合设计。

### Q8. 系统栏图标怎样随深浅主题适配？用了哪些方法？

**功能目标：** 浅色页面用深色状态栏图标，深色页面用浅色状态栏图标，避免状态栏看不清。

**实现步骤：**
1. `MainActivity`、`StudyActivity`、`RoundCompleteActivity`、`ReviewActivity`、`WrongReviewActivity`、`SpellingPracticeActivity` 在 `onCreate()` 中调用 `EdgeToEdge.enable(this)`。
2. Activity 库的 `SystemBarStyle.auto()` 读取 `view.resources.configuration.uiMode` 决定 `isAppearanceLightStatusBars` 等系统栏外观。
3. 除 `MainActivity` 在 `onCreate()` 中直接注册 `ViewCompat.setOnApplyWindowInsetsListener()` 外，其余五个页面通过 `applyWindowInsets()` 取得 `WindowInsetsCompat.Type.systemBars()` 并为根布局增加系统栏内边距。

**关键方法：**
- 六个 Activity 的 `EdgeToEdge.enable(this)` 调用。
- `applyWindowInsets()`（五个业务 Activity）与 `MainActivity.onCreate()` 的内联 `ViewCompat.setOnApplyWindowInsetsListener()`：处理系统栏 insets。

**边界与异常：** 不需要修改 Activity Java；资源主题真正跟随系统后，系统栏图标逻辑才会与页面背景一致；在旧版固定浅色方案中会出现浅色页面＋浅色图标的对比问题。

**验证证据：** 模拟器系统深色模式检查浅色图标清晰、切回浅色恢复深色图标；`TraditionalColorThemeInstrumentedTest` 验证真实夜间配置不是浅色主题。

### Q9. 主题仪器测试怎么验证两套主题？用了哪些断言方法？

**功能目标：** 自动证明浅色是景泰蓝青、深色是 Material 默认深色，并确保系统栏判断使用的 `isLightTheme` 正确。

**实现步骤：**
1. `TraditionalColorThemeInstrumentedTest.lightModeKeepsTraditionalPaletteAndNightModeUsesMaterialDefaults()` 用 `Configuration` 分别设置 `UI_MODE_NIGHT_NO` 和 `UI_MODE_NIGHT_YES`，再通过 `ContextThemeWrapper` 套上 `R.style.Theme_CardFlow`。
2. `assertLightTheme()` 与 `assertDarkTheme()` 调用 `resolveColor()` 断言主色、辅色、第三色、错误色和背景色。
3. `assertContrasts()` 用 `contrastRatio()` 计算相对亮度对比度，断言 8 组前景／背景不低于 4.5:1；`isLightTheme()` 验证浅色与深色标记。

**关键方法：**
- `lightModeKeepsTraditionalPaletteAndNightModeUsesMaterialDefaults()`：唯一 `@Test` 入口。
- `createThemedContext()`、`resolveColor()`、`assertContrast()`、`contrastRatio()`。

**边界与异常：** 测试显式构造配置，不依赖模拟器当前系统模式；Material 1.14.0 默认深色十六进制值被锁定，升级依赖后需重新核对。

**验证证据：** `:app:assembleDebugAndroidTest` 通过，Pixel 8／API 37 运行该测试类 1 项通过，计入 12 个仪器测试类／35 项。

### Q10. Android 11 兼容与 ARM 支持怎么配置？用了哪些配置项？

**功能目标：** 让同一 APK 在 Android 11 及以上 ARM／x86_64 设备安装运行。

**实现步骤：**
1. `app/build.gradle.kts` 设置 `minSdk=30`、`compileSdk=37`、`targetSdk=37`，Java 源码／目标兼容为 11。
2. 项目只依赖 AndroidX、Material、ConstraintLayout、Activity 和平台 SQLite，不引入 `.so` 原生库。
3. 自适应图标资源对普通 Android 启动器生效，`monochrome` 由支持主题图标的系统读取。

**关键方法：**
- `app/build.gradle.kts` 的 `defaultConfig`、`compileOptions`、`dependencies`。
- 无 `jniLibs`／原生代码依赖；`aapt` badging 无 `native-code` 限制。

**边界与异常：** Android 11 以下不在支持范围；部分第三方启动器只使用传统 WebP 或忽略主题层，但不会影响应用运行。

**验证证据：** 签名 APK `aapt` 显示 `sdkVersion=30`、`targetSdkVersion=37` 且无 `native-code`；Pixel 8／API 37 模拟器运行通过。

### Q11. 三层架构怎么在代码中落地？用了哪些类和方法？

**功能目标：** 让界面、业务规则和数据持久化解耦，共享页面框架可以独立换实现。

**实现步骤：**
1. 界面层：`MainActivity`、`StudyActivity` 等 Activity 与 `res/layout/*.xml`，只负责渲染和收集用户操作。
2. 业务／规则层：`LearningRepository`、`PracticeRepository`、`WordSearchRepository`、`LearningStatisticsRepository`，以及 `MasteryQueue`、`WrongCountRules`、`DailyLearningCalculator`、`SpellingAnswerChecker` 等纯 Java 类。
3. 数据层：`CardFlowDatabaseHelper` 继承 `SQLiteOpenHelper`，负责 v4 建表、迁移、词书导入和数据库访问。

**关键方法：**
- `StudyActivity.submitConfirmKnown()` → `LearningRepository.confirmKnown()`：界面调用仓库事务。
- `WrongReviewActivity.submitForgot()` → `PracticeRepository.recordWrongReviewMistake()`：错误更新走仓库。
- `CardFlowDatabaseHelper.onCreate()/createLearningSchema()`：数据层建库。

**边界与异常：** `MainActivity` 与 Repository 是共享文件，按功能方法划分责任，不按整文件独占；界面层不直接拼 SQL。

**验证证据：** 源文件目录分层；`LearningRepositoryInstrumentedTest`、`PracticeRepositoryInstrumentedTest` 和纯规则 JUnit 测试分别验证各层。

### Q12. 项目自动化测试怎么组织与运行？用了哪些测试方法？

**功能目标：** 用规则单测、真实 SQLite／页面仪器测试和 Lint 保证功能回归。

**实现步骤：**
1. `app/src/test` 放纯 Java 规则测试：队列、天数、统计计算、搜索、错词排序、拼写判定等 12 个测试类／51 项。
2. `app/src/androidTest` 放 12 个测试类／35 项：建库、事务、页面状态、快速双击、失败注入、只读快照、100 词清单和主题测试。
3. Gradle 提供 `testDebugUnitTest`、`connectedDebugAndroidTest`、`lintDebug`、`assembleDebug` 等任务；JUnit 4／AndroidX Test 运行。

**关键方法：**
- `MasteryQueueTest`、`DailyLearningCalculatorTest`、`WordSearchQueryTest`、`SpellingAnswerCheckerTest`：纯规则验证。
- `LearningRepositoryInstrumentedTest`、`WrongReviewActivityInstrumentedTest`、`SpellingPracticeActivityInstrumentedTest`：数据库与页面路径。
- `TraditionalColorThemeInstrumentedTest`：主题颜色与系统深色切换。

**边界与异常：** 自动化不能穷尽所有厂商设备与 Android 11 真机组合；测试数量以当前 v1.3.0 实际报告为准（JUnit 12 类／51 项、仪器测试 12 类／35 项、Lint 0 errors）。

**验证证据：** 完整回归命令 `.\gradlew.bat testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug` 均通过，并产出 Debug APK。
