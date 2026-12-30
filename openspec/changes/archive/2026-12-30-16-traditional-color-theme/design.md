# Design

## Context

CardFlow 当前 `Theme.CardFlow` 继承 `Theme.Material3.DayNight.NoActionBar`，`values/themes.xml` 与 `values-night/themes.xml` 都没有设置颜色角色，因此页面沿用 Material 默认紫色体系并随系统深色模式切换。`values/colors.xml` 只有 `black`、`white` 和三个 `ic_launcher_*` 色；布局没有大面积硬编码颜色，底部导航使用可着色矢量图标，统计柱状图通过 `resolveThemeColor(android.R.attr.colorPrimary, Color.DKGRAY)` 读取主题主色。

这意味着本变更可以通过颜色资源和主题角色统一大部分页面，不需要逐页修改 Java 或布局。颜色灵感与真实名称/色值来自 `https://zhongguose.com/colors.json`（核对于 2026-12-30），应用运行时不访问该网站。

## Goals / Non-Goals

**Goals:**

- 用中国传统色建立固定浅色的“景泰蓝青”主题，并明确各 Material 3 颜色角色。
- 让主要按钮、底栏选中态、输入与选择控件、背景、表面、正文、错误提示和统计柱自动统一风格。
- 在系统深色模式下仍保持这套浅色品牌主题。
- 通过颜色角色化的仪器测试和模拟器页面检查保证主要配色及可读性。

**Non-Goals:**

- 不设计深色配色，不保留默认 DayNight 的深色回退。
- 不修改布局层级、字体、字号、圆角、控件形状、动画或页面交互逻辑。
- 不改启动器图标现有 `ic_launcher_*` 颜色，也不修改 Java 业务逻辑。
- 不新增第三方主题库、运行时下载或网络权限。
- 不修改数据库、学习规则、版本号或发布包。

## Decisions

### 1. 固定浅色主题，不跟随系统深色模式

`Base.Theme.CardFlow` 父主题改为 `Theme.Material3.Light.NoActionBar`，删除 `app/src/main/res/values-night/themes.xml`（若目录为空一并移除）。这样系统开启深色模式时，资源系统找不到夜间主题覆盖，仍使用 `values/themes.xml` 的浅色主题。

不保留 `values-night/themes.xml` 的原因：同名 style 在夜间资源中会完整覆盖 `values` 中的同名 style，而不是自动合并；若只改浅色文件，夜间模式仍会落回默认 Material 深色。也不通过 Java 的 `AppCompatDelegate.setDefaultNightMode()` 动态设置，因为资源限定符方案更早生效、无额外生命周期调用，并可用夜间配置主题测试验证。

固定浅色是规格变化：必须同步修改 `app-shell` 中原“Material 3 DayNight”要求及答辩稿中的 DayNight 描述。

### 2. 使用来自中国传统色网站的完整 `cf_*` 色板

在 `values/colors.xml` 新增以下资源，十六进制由 `zhongguose.com/colors.json` 的真实色值转成大写；保留现有 `ic_launcher_*`，移除未使用的 `black`、`white`。

| 资源名 | 网站色名 | 色值 | Material 3 角色／用途 |
|---|---|---:|---|
| `cf_primary` | 景泰蓝 | `#2775B6` | `colorPrimary`；主按钮、主选中态、统计柱 |
| `cf_on_primary` | 雪白 | `#FFFEF9` | `colorOnPrimary` |
| `cf_primary_container` | 海天蓝 | `#C6E6E8` | `colorPrimaryContainer` |
| `cf_on_primary_container` | 钢青 | `#142334` | `colorOnPrimaryContainer` |
| `cf_secondary` | 海王绿 | `#248067` | `colorSecondary` |
| `cf_on_secondary` | 雪白 | `#FFFEF9` | `colorOnSecondary` |
| `cf_secondary_container` | 竹篁绿 | `#B9DEC9` | `colorSecondaryContainer`；底栏选中指示 |
| `cf_on_secondary_container` | 青灰 | `#2B333E` | `colorOnSecondaryContainer` |
| `cf_tertiary` | 琥珀黄 | `#FEBA07` | `colorTertiary`；少量暖色强调 |
| `cf_on_tertiary` | 青灰 | `#2B333E` | `colorOnTertiary` |
| `cf_tertiary_container` | 酪黄 | `#F6DEAD` | `colorTertiaryContainer` |
| `cf_on_tertiary_container` | 茶褐 | `#5D3D21` | `colorOnTertiaryContainer` |
| `cf_error` | 石竹紫 | `#63071C` | `colorError` |
| `cf_on_error` | 雪白 | `#FFFEF9` | `colorOnError` |
| `cf_error_container` | 淡绯 | `#F2CAC9` | `colorErrorContainer` |
| `cf_on_error_container` | 青灰 | `#2B333E` | `colorOnErrorContainer` |
| `cf_background` | 月白 | `#EEF7F2` | `android:colorBackground` |
| `cf_on_background` | 青灰 | `#2B333E` | `colorOnBackground` |
| `cf_surface` | 雪白 | `#FFFEF9` | `colorSurface` |
| `cf_on_surface` | 青灰 | `#2B333E` | `colorOnSurface` |
| `cf_surface_variant` | 海天蓝 | `#C6E6E8` | `colorSurfaceVariant` |
| `cf_on_surface_variant` | 绿灰 | `#314A43` | `colorOnSurfaceVariant` |
| `cf_surface_container_lowest` | 雪白 | `#FFFEF9` | 最亮卡片／弹层表面 |
| `cf_surface_container_low` | 月白 | `#EEF7F2` | 低层容器 |
| `cf_surface_container` | 远天蓝 | `#D0DFE6` | 普通容器 |
| `cf_surface_container_high` | 井天蓝 | `#C3D7DF` | 高层容器 |
| `cf_surface_container_highest` | 云水蓝 | `#BACCD9` | 最高层容器 |
| `cf_outline` | 淡蓝灰 | `#5E7987` | `colorOutline` |
| `cf_outline_variant` | 鸥蓝 | `#C7D2D4` | `colorOutlineVariant` |
| `cf_inverse_surface` | 青灰 | `#2B333E` | `colorSurfaceInverse` |
| `cf_inverse_on_surface` | 月白 | `#EEF7F2` | `colorOnSurfaceInverse` |
| `cf_inverse_primary` | 海天蓝 | `#C6E6E8` | `colorPrimaryInverse` |

不直接使用无前缀名称，避免与 Android／Material 自带颜色冲突；`cf_` 代表 CardFlow，未来若做深色可在 `values-night/colors.xml` 以同名覆盖，而无需改主题引用。

### 3. `themes.xml` 只做颜色角色映射

在 `values/themes.xml` 的 `Base.Theme.CardFlow` 下设置：

- Primary 组：`colorPrimary`、`colorOnPrimary`、`colorPrimaryContainer`、`colorOnPrimaryContainer`。
- Secondary 与 Tertiary 组：`colorSecondary`、`colorOnSecondary`、`colorSecondaryContainer`、`colorOnSecondaryContainer`、`colorTertiary`、`colorOnTertiary`、`colorTertiaryContainer`、`colorOnTertiaryContainer`。
- Error 组：`colorError`、`colorOnError`、`colorErrorContainer`、`colorOnErrorContainer`。
- 背景与表面：`android:colorBackground`、`colorOnBackground`、`colorSurface`、`colorOnSurface`、`colorSurfaceVariant`、`colorOnSurfaceVariant`、五种 `colorSurfaceContainer*`。
- 轮廓与反色：`colorOutline`、`colorOutlineVariant`、`colorSurfaceInverse`、`colorOnSurfaceInverse`、`colorPrimaryInverse`。

保留 `Theme.Material3.Light.NoActionBar` 默认的字体、形状、状态、控件反馈和系统转场。若当前 Material 版本不支持某个可选容器属性，以 AAPT/Lint 报错为准保留核心角色，不自定义替代属性；核心 primary、secondary、surface、background、error 角色必须完整映射。

### 4. 颜色如何在现有页面生效

- **首页／引导／设置／搜索／统计／练习**：默认文字继承 `colorOnBackground`／`colorOnSurface`；按钮、单选按钮、Spinner 选中项使用 `colorPrimary`；卡片与底栏表面读取 surface 系列。
- **掌握式学习／完成／复习／错词／拼写**：默认 MaterialButton 主按钮使用景泰蓝，危险／保存失败 Toast 与错误文字使用 error 角色；不逐页改 Java。
- **底部导航**：Material 3 默认按主题派生选中容器与图标颜色，使用竹篁绿容器／青灰内容与未选中 surfaceVariant 文本；原黑色矢量图标继续由 `BottomNavigationView` tint。
- **统计柱状图**：`MainActivity` 已通过 `colorPrimary` 取色，无需改代码即可显示景泰蓝柱；回退 `Color.DKGRAY` 仅在属性解析失败时使用。
- **图标**：`ic_launcher_background/card_back/card_front` 保持不变，避免把应用图标改色混入本次 UI 主题变更。

### 5. 对比度与语义约束

关键配对已按 WCAG 相对亮度计算，正文／操作文字组合达到 4.5:1 以上：

- 景泰蓝 `#2775B6` / 雪白 `#FFFEF9`：约 4.83:1。
- 海王绿 `#248067` / 雪白：约 4.77:1。
- 竹篁绿 / 青灰：约 8.72:1；海天蓝 / 钢青：约 12.04:1。
- 月白 / 青灰：约 11.68:1；雪白 / 青灰：约 12.64:1；海天蓝 / 绿灰：约 7.25:1。
- 琥珀黄 / 青灰：约 7.44:1；酪黄 / 茶褐：约 7.41:1。
- 石竹紫 / 雪白：约 13.18:1；淡绯 / 青灰：约 8.55:1。

`淡蓝灰 #5E7987` 只作轮廓等非正文用途，不把低对比轮廓色当作主要小字颜色。错误角色保持深红／浅红，不与景泰蓝混用。

### 6. 主题仪器测试与文档同步

新增 `TraditionalColorThemeInstrumentedTest`，在正常与夜间配置下用 `Theme.CardFlow` 验证：

- `colorPrimary` 解析为 `cf_primary`（`#2775B6`）；`colorSecondary`、`colorTertiary`、`colorError` 与 `android:colorBackground` 分别解析为对应 `cf_*` 资源。
- `android:isLightTheme` 在正常及 `UI_MODE_NIGHT_YES` 配置下都为真，证明系统深色模式不切到深色主题。
- `cf_` 关键文字与背景组合满足既定对比度（可通过颜色值计算断言，不依赖截图）。

新增 1 个仪器测试类／1 项测试，使仪器测试从 11 个测试类／34 项变为 **12 个测试类／35 项**；JUnit 保持 12 类／51 项。完成后同步 `docs/答辩稿.md` 全部仪器测试数字，并把成员1卡的“Material 3 DayNight 外壳”改为“Material 3 Light 景泰蓝青外壳”；README 技术环境补充固定浅色与传统色主题说明。

## Risks / Trade-offs

- **忘记删除夜间主题导致系统深色模式仍回退** → 删除 `values-night/themes.xml`，并让仪器测试在 `UI_MODE_NIGHT_YES` 下断言主题仍为 light。
- **只定义颜色但未映射主题导致界面仍为默认紫色** → 在 `themes.xml` 映射完整核心角色，模拟器逐页核对按钮、底栏、输入和统计柱。
- **颜色名与色值抄错** → 以 `zhongguose.com/colors.json` 中真实 hex 为准，核心颜色有资源测试和对比度计算。
- **某些 Material 属性在当前依赖版本不可用** → 以 AAPT/Lint 结果调整，仅保留该版本支持的角色，不升级依赖、不引入第三方库。
- **硬编码颜色或底部矢量图标不变色** → 先查现有主题取色路径，统计图已用 `colorPrimary`，导航图标由视图 tint；若某控件不跟随主题，只做最小样式映射，不逐页散落十六进制。
- **暖色使用过多破坏冷色主调** → 琥珀黄／酪黄只用于少量增强，不铺满背景或大面积按钮。
- **测试数量变化引发文档不一致** → 新增测试通过后统一更新答辩稿所有旧仪器数字和 README 口径。

## Migration Plan

1. 扩充 `values/colors.xml`，删除未使用黑白色，保留图标色。
2. 把 `values/themes.xml` 改为固定浅色 Material 3 主题并映射 `cf_*` 角色（含 surface container 与反色角色，以当前 Material 属性支持为准）。
3. 删除 `values-night/themes.xml` 及空目录，确保系统深色模式不覆盖。
4. 新增主题仪器测试并运行 AAPT/资源编译，确认属性名与资源引用有效。
5. 运行 JUnit、全部仪器测试、Lint、Debug 构建；在模拟器分别用系统浅色、系统深色模式逐页检查颜色、文字对比、按钮、底栏、输入和统计柱。
6. 更新 README、答辩稿主题文字与测试数字；做范围审查确认未改业务 Java、布局、数据库、图标资源和 Gradle 依赖。回滚只需恢复颜色／主题／night 资源与测试文档。

## Open Questions

无。固定浅色而非 DayNight、色板来自中国传统色、图标色不变、只做主题角色映射而不重构布局均已明确。
