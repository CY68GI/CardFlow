# 成员1答疑：应用外壳、川流词卡、主题、总体架构与测试

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共题：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）
> 回答格式：一句话回答 → 代码实现 → 边界与异常 → 验证证据

## 负责范围

应用名称与启动器图标、跟随系统的 Material 3 外壳（浅色为景泰蓝青传统色，深色为 Material 默认深色）、五个底栏入口与页面切换框架，以及界面／仓库／SQLite 三层架构和测试质量汇总。

**主要代码：** `AndroidManifest.xml`、`res/drawable/ic_launcher*.xml`、`res/mipmap-*/ic_launcher*`、`values/colors.xml`、`values/themes.xml`、`values-night/themes.xml`、`MainActivity.setupBottomNavigation()/showMainPage()/menuItemForPage()`、`TraditionalColorThemeInstrumentedTest`。

## 问答

### Q1. 你负责什么？

**一句话回答：** 我负责应用外壳、川流词卡图标、三层架构的总体说明和测试质量汇总。
**代码实现：** 用户第一眼看到的是桌面图标和应用五项底栏；内部按界面、仓库、SQLite 三层组织，最后用单元测试、仪器测试和 Lint 验证整体质量。
**验证证据：** Manifest、图标 drawable／mipmap、`MainActivity` 的导航方法以及最终测试报告。
**边界与异常：** 只负责外壳、图标、主题和架构汇总；引导、首页、搜索、统计分别由成员2、4、5、6负责，不把共享文件说成个人独占。

### Q2. 你具体写了哪里？

**一句话回答：** 我主要落在启动器资源、图标颜色和自适应配置，以及 `MainActivity` 的底栏外壳方法。
**代码实现：** 图标部分是背景、彩色前景、独立单色层和十张传统 WebP；外壳部分是 `setupBottomNavigation()` 与 `showMainPage()` 等页面切换方法。共享的 `MainActivity` 不由我独占，引导、首页、搜索和统计方法分别由成员2、4、5、6负责。
**验证证据：** 第 6 章证据卡“川流词卡资源与单色层”。
**边界与异常：** 本次 v1.3.0 主题只改资源与主题测试，不改 Activity Java；图标颜色和启动器资源保持不变。

### Q3. 怎么证明有效？

**一句话回答：** 图标既通过资源编译和 Lint，也在模拟器看过普通彩色与系统单色两种真实显示；整体回归是 51 项 JUnit、35 项仪器测试和 0 个 Lint error。
**代码实现：** 图标额外核对了五档尺寸、RGBA、圆形遮罩、圆角遮罩、普通与圆形位图以及单色着色；功能侧没有改业务代码，完整测试保持通过。
**验证证据：** 图标尺寸检查和模拟器截图记录、最终测试报告。
**边界与异常：** 不同厂商启动器与 Android 11 真机的实际外观仍需真机补测；自动化通过不等于覆盖所有设备组合。

### Q4. 为什么把图标设计成两张卡和三条流线？

**一句话回答：** 两张叠卡对应闪卡与复习队列，三条圆头曲线既像“川”字也像流动的水纹，把 CardFlow 和词川合在一个符号里。
**代码实现：** 后卡潮青、向右上轻斜，前卡纸白、保持端正，层次上“后卡是待复习卡片、前卡是当前卡”；三条线复用川蓝背景色，整体只用三色，小尺寸也能分辨。
**验证证据：** `ic_launcher_foreground.xml` 中后卡旋转组、前卡圆角路径和三条描边路径。
**边界与异常：** 图标不放小字，避免在启动器小尺寸下糊成一块。

### Q5. 不同手机启动器形状不一样，怎么保证不被裁掉？

**一句话回答：** 自适应层用 `108 × 108` 画布，关键图形收缩在中央安全区，背景由系统按圆形、圆角方形或 squircle 等遮罩裁切。
**代码实现：** 前卡约在中心 `(52,55)`，后卡约在 `(57,52)`，两张卡都没有顶到 108 画布边缘；普通版与圆形版传统位图分别提供不同的外部透明轮廓。
**验证证据：** 自适应前景几何和模拟器桌面、应用列表实测。
**边界与异常：** 只保证标准 Android 启动器遮罩；极端的第三方桌面可自定义缩放，不在本次范围。

### Q6. 如果删掉独立的 `monochrome` 引用，把彩色前景直接给主题图标会怎样？

**一句话回答：** 主题着色会把川蓝、潮青、纸白压成同一色调，实心卡片重叠后近似一整块，三条流线也会失去对比。
**代码实现：** 所以单独写了 `ic_launcher_monochrome.xml`，只用透明背景上的白色线稿，系统着色时颜色由主题决定，形状由 alpha 决定；后卡只保留外露轮廓，避免穿进前卡内部。
**验证证据：** 两份 `mipmap-anydpi` 的 `<monochrome>` 都指向 `ic_launcher_monochrome`；Pixel 8 系统“极简”样式实测只显示单一主题色。
**边界与异常：** Android 13 以前的系统会忽略 `monochrome` 元素，仍正常显示三色自适应图标。

### Q7. 整个项目为什么能分成三层？

**一句话回答：** 界面只负责显示和收集操作，仓库负责规则与读写，SQLite 负责持久化，所以页面可以换而规则不变。
**代码实现：** 第一层是 Activity 和 XML；第二层是 `LearningRepository`、`PracticeRepository`、搜索和统计仓库，以及纯 Java 规则类；第三层是 `CardFlowDatabaseHelper` 和六张表。比如答题页面只调用 `confirmKnown()`，不需要自己拼 SQL。
**验证证据：** 项目源文件目录分层以及 `StudyActivity` 调用仓库的方式。
**边界与异常：** `MainActivity` 同时承载多个底栏页面，是按功能方法划分责任，不是按文件一人独占。

### Q8. 项目测试真的覆盖正常流程以外的情况吗？

**一句话回答：** 覆盖了，JUnit 主要测纯规则，仪器测试在真实 Android 环境测数据库、页面状态和异常注入。
**代码实现：** JUnit 有队列、天数、搜索、统计、错词排序、拼写判定等 51 项；仪器测试 35 项覆盖活动轮恢复、快速双击、触发器强制保存失败、只读快照、100 词清单、页面重建、六个 Activity 竖屏声明，以及浅色品牌主题的颜色角色、对比度与系统深色切换检查。Lint 检查资源与代码规范，本次为 0 errors。
**验证证据：** `app/src/test` 12 个测试类、`app/src/androidTest` 12 个测试类及最终报告。
**边界与异常：** 自动化不等于所有真机和厂商启动器都穷尽，组员仍可在 Android 11 真机补做安装外观确认。

### Q9. 为什么最低支持 Android 11？没有原生库是否能支持 ARM？

**一句话回答：** 组内测试目标是 Android 11，源码依赖的 `java.time` 从 API 26 可用，因此最低设为 API 30；应用不含 `.so` 原生库，同一 APK 可用于 ARM 和 x86_64。
**代码实现：** 工程保持 `minSdk 30`、`compileSdk/targetSdk 37`，只使用 Java、XML、AndroidX 和平台 SQLite；自适应图标从旧版本就支持，独立 `monochrome` 只会被支持主题图标的启动器使用。
**验证证据：** `app/build.gradle.kts`、优化安装包的包信息、图标资源结构。
**边界与异常：** 不宣称支持 Android 11 以下系统，也不保证非标准启动器强制改变图标形状时的显示效果。

---

<a id="member-2"></a>
### Q10. v1.3.0 的浅色景泰蓝青和系统深色模式在代码中是怎样切换的？

**一句话回答：** 浅色由 `values/themes.xml` 映射 32 个 `cf_*` 颜色，深色由同名 `values-night/themes.xml` 直接换成 `Theme.Material3.Dark.NoActionBar`，由 Android 资源限定符自动选择。

**代码实现：**
- `values/themes.xml` 的 `Base.Theme.CardFlow` 继承 `Theme.Material3.Light.NoActionBar`，把 `colorPrimary` 等 32 个角色绑定到 `@color/cf_*`；`Theme.CardFlow` 继承 `Base.Theme.CardFlow`。
- `values-night/themes.xml` 只写同名 `Base.Theme.CardFlow`，父主题换成 `Theme.Material3.Dark.NoActionBar`，不写任何 `cf_*` 项。同名夜间样式完整覆盖 `values` 版本，因此深色回落到 Material 默认色板。
- 六个 Activity 的 `EdgeToEdge.enable(this)` 按系统 `uiMode` 选择系统栏图标：浅色用深色图标，深色用浅色图标。

**边界与异常：** 不能新增 `values-night/colors.xml` 再写 `cf_*`，否则深色仍会套用浅色品牌色；若只把 `values` 父主题改为 `DayNight` 但保留 32 个 `cf_*` 项，深色也不会自动变默认 Material，因为静态颜色映射仍然生效。

**验证证据：** `TraditionalColorThemeInstrumentedTest.lightModeKeepsTraditionalPaletteAndNightModeUsesMaterialDefaults` 显式构造 `UI_MODE_NIGHT_NO/YES`，断言浅色 `#2775B6/#EEF7F2`、深色 `#D0BCFF/#141218`、`isLightTheme` 与对比度；模拟器浅色／深色与运行中切回浅色均实测通过。

### Q11. 为什么不能直接把 `values/themes.xml` 的父主题改成 `Theme.Material3.DayNight.NoActionBar`？

**一句话回答：** 当前 `values/themes.xml` 在基础样式中静态映射了 32 个 `cf_*` 颜色，只换父主题会让深色模式继续使用浅色品牌映射；若删掉全部映射，浅色又会回落到 Material 默认紫色。

**代码实现：**
- `Base.Theme.CardFlow` 同时包含 `<item name="colorPrimary">@color/cf_primary</item>` 等 32 项，它们是静态资源引用，不会随 `DayNight` 自动变成另一套值。
- 当前采用资源目录拆分：`values/themes.xml` 保留 `Light.NoActionBar` 与全部映射；`values-night/themes.xml` 用同名样式仅设 `Dark.NoActionBar`，不继承这 32 项。
- `values/colors.xml` 保留 32 个 `cf_*` 和 3 个 `ic_launcher_*`，图标资源颜色不变。

**边界与异常：** 如果未来要做“景泰蓝青深色版”，应在 `values-night/colors.xml` 重新定义 32 个 `cf_*` 暗色值并重新校验对比度；本版本明确使用 Material 默认深色，所以不做这一步。

**验证证据：** 主题测试断言夜间 `colorPrimary=#D0BCFF`、`android:colorBackground=#141218`，不等于浅色 `#2775B6/#EEF7F2`；浅色配置仍解析为 `#2775B6/#EEF7F2`。

### Q12. 系统深色模式和系统栏图标是怎么配合的？仪器测试能证明什么？

**一句话回答：** 资源系统负责选主题，`EdgeToEdge.enable(this)` 负责按 `uiMode` 选系统栏图标，仪器测试通过显式配置验证主题确实按浅／深两套规则解析。

**代码实现：**
- `MainActivity`、`StudyActivity`、`RoundCompleteActivity`、`ReviewActivity`、`WrongReviewActivity`、`SpellingPracticeActivity` 都调用 `EdgeToEdge.enable(this)`；Activity 库默认 `SystemBarStyle.auto()` 根据 `resources.configuration.uiMode` 决定系统栏图标明暗。
- `TraditionalColorThemeInstrumentedTest` 通过 `Context.createConfigurationContext(Configuration)` 明确设置 `UI_MODE_NIGHT_NO` 或 `UI_MODE_NIGHT_YES`，再套 `R.style.Theme_CardFlow`，不依赖模拟器当前系统模式。
- 测试中的 `contrastRatio()` 按相对亮度计算 8 组前景／背景对比度并断言不低于 4.5:1。

**边界与异常：** 测试锁定 Material 1.14.0 的默认深色基线值（如 `#D0BCFF`）；升级 Material 依赖后需重新核对期望值。系统深色模式不启用 Material You 动态取色。

**验证证据：** `TraditionalColorThemeInstrumentedTest` 是 12 个仪器测试类／35 项之一；模拟器在系统深色模式验证系统栏图标为浅色且可读，运行中切回浅色恢复景泰蓝青主题。

