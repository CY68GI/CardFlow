# Design

## Context

`AndroidManifest.xml` 当前为 `MainActivity`、`StudyActivity`、`RoundCompleteActivity`、`ReviewActivity`、`WrongReviewActivity`、`SpellingPracticeActivity` 六个 Activity 注册了界面，但都没有 `android:screenOrientation`。普通手机开启自动旋转时页面会进入未针对横屏设计的布局；`MainActivity` 的 `currentPage` 与搜索输入也没有旋转状态恢复路径。

现有持久化能力与方向无关：主学习依靠 SQLite 活动轮恢复；错词强化和拼写练习按规格在页面重建后重新选词，同时保留已写入的错误次数。`study-progress` 与相关重建测试仍有效，不应因为锁定手机竖屏而删除。真正需要修改的规格只有 `app-shell`，新增固定竖屏的外部行为。

## Goals / Non-Goals

**Goals:**

- 让六个用户界面 Activity 在遵守方向限制的手机上统一保持竖屏，放弃横屏界面适配。
- 用一个小型仪器测试防止以后新增或修改 Activity 时漏掉方向声明。
- 让 README 与答辩稿不再把“旋转手机”当成恢复功能现场演示步骤。
- 保持数据库、状态机和现有重建恢复测试完全不变。

**Non-Goals:**

- 不实现 `MainActivity` 页签、搜索输入或其他视图的旋转状态恢复。
- 不改变布局、主题、图标、词库、数据库、Repository、业务逻辑或 Gradle 依赖。
- 不通过 `android:configChanges="orientation|screenSize"` 跳过重建，也不实现自定义横屏布局。
- 不保证 Android 16 及以上大屏或多窗口环境服从方向限制；只要求系统忽略限制时安全重建。
- 不合并数据补全、主题配色或 Lint 结构清理，不提升版本号或生成新发行版。

## Decisions

### 1. 在 Manifest 为六个 Activity 统一声明竖屏

给现有六个 `<activity>` 各增加：

```xml
android:screenOrientation="portrait"
```

`MainActivity` 保留 `windowSoftInputMode="adjustResize"` 与 launcher intent-filter；其余 Activity 只增加方向属性，不改变 exported、类名或调用关系。六个页面必须一致，避免只在主界面锁竖屏而进入学习或拼写后又转向。

不使用 `android:configChanges`：该配置只让 Activity 在方向变化时不重建，不会阻止页面按横屏宽高重新排版，反而让现有竖屏布局被压进横屏窗口。也不在 Java 中动态 `setRequestedOrientation`，因为 Manifest 声明更早生效、可测试且无额外运行时代码。

### 2. 放弃旋转状态恢复，但保留数据库与重建恢复能力

不新增 `onSaveInstanceState`，不保存 `MainActivity.currentPage`、搜索关键词或搜索结果。普通手机旋转时 Activity 因方向请求保持竖屏，不切换横屏布局。

以下现有行为必须原样保留：

- 主学习每次有效操作仍在 SQLite 中保存，`ActivityScenario.recreate`／强停后读取同一活动轮；
- 错词强化和拼写练习重建后仍重新选词，已提交错误次数保留；
- 未提交评价、练习当前输入与内存队列仍不持久化；
- `StudyActivity`、`WrongReviewActivity`、`SpellingPracticeActivity` 的布局和并行线程逻辑不改。

因此 `study-progress` 主规格保持原文。它要求在页面重建时恢复同一队列，而系统因字体、语言、窗口变化或大屏忽略方向限制时仍可能重建页面，这条保障依然是真实需求。答辩稿中现场演示 D8A 改为“返回首页后再次进入”，不再建议旋转手机触发恢复。

### 3. 用 Manifest 声明测试固定六个入口

新增仪器测试类 `PortraitOrientationInstrumentedTest`，一个测试方法 `allUserFacingActivitiesRequestPortraitOrientation()`：通过 `PackageManager.getActivityInfo()` 读取六个 `ComponentName` 的 `ActivityInfo.screenOrientation`，逐一断言 `ActivityInfo.SCREEN_ORIENTATION_PORTRAIT`。静态检查不依赖模拟器实际旋转，也不需要给需要额外 Intent 参数的页面构造数据。

该测试让仪器测试从 10 个测试类／33 项变为 **11 个测试类／34 项**；JUnit 保持 12 类／51 项。实施完成后必须把 `docs/答辩稿.md` 中所有旧数字同步为 11／34，并确认 README 是否出现测试计数。若未来新增用户界面 Activity，测试清单和规格应同步扩展。

### 4. 只新增 `app-shell` 规格增量

`app-shell` 增加“手机界面固定竖屏”要求：六个 Activity 请求竖屏；手机方向变化不切横屏；Android 16 大屏或多窗口忽略限制时仍安全重建并保持既有数据恢复规则。

不改 `study-progress` 规格：其现有“强停或旋转后继续”场景描述的是任何导致 Activity 重建时的恢复能力，测试通过程序重建验证，不依赖锁定后手机必须能转屏。其余模块规格不变。

### 5. 文档改动只清理物理旋转演示和同步计数

`README.md`：

- 技术环境增加“屏幕方向：手机端页面固定竖屏”。
- “旋转屏幕后恢复”改成“返回重进、页面重建或强停后恢复”。
- 不宣称大屏永远无法旋转。

`docs/答辩稿.md`：

- 主讲稿 3.4 的“返回首页、旋转屏幕或强停”改为“返回首页、页面重建或强停”。
- D8A 改为返回首页重进或由系统触发页面重建，不再让演示员旋转手机。
- 成员3卡、公共题5、演示员 D8A 速查表中的同类物理旋转说法同步修改。
- 图标说明里的“后卡旋转 5°”是图形几何，不是页面方向，必须保留。
- 所有仪器测试“10 个测试类／33 项”改为“11 个测试类／34 项”；JUnit 数字不变。

## Risks / Trade-offs

- **Android 16 大屏忽略竖屏限制** → 不承诺大屏永不转屏；保留现有重建恢复与错误处理，并在规格与文档中写明边界。
- **新增长屏方向 Lint 提示** → 这是有意取舍；实施后检查 Lint 是否新增 orientation／large-screen 警告，记录但不静默误报为 0 warnings，必须保持 0 errors。若仓库已有 7 warnings，应区分原有项和新增项。
- **遗漏某一个 Activity** → 六个 Activity 一次性全部声明，并由新仪器测试逐项读取 Manifest 声明。
- **错误删除重建恢复代码或测试** → 明确非目标；运行原有 `connectedDebugAndroidTest` 并确认重建测试仍通过。
- **只更新代码忘记答辩材料** → 任务包含全文检索 `旋转屏幕`、`33 项`、`10 个测试类`，只保留图标几何和无关说法。
- **测试计数变化引起文档不一致** → 新测试通过后统一更新答辩稿所有旧计数；最终再跑测试核对实际数字。

## Migration Plan

1. 编辑 `AndroidManifest.xml`：六个 Activity 增加 `android:screenOrientation="portrait"`，保持其它属性与 Intent 不变。
2. 新增 `PortraitOrientationInstrumentedTest`，验证六个 Activity 的 Manifest 请求方向都是 portrait。
3. 运行 JUnit、仪器测试、Lint、Debug 构建；在 Pixel 8／API 37 模拟器开启自动旋转后实际旋转，检查主界面、学习、统计、错词、拼写等页面均保持竖屏；验证主学习重建恢复、错词／拼写重建规则不变。
4. 更新 `README.md` 和 `docs/答辩稿.md` 的竖屏说明、D8A、成员问答及新测试计数。
5. 再跑完整测试、Lint 与文档检索；确认没有数据库迁移、版本号或布局变更。回滚只需撤销 Manifest 六个属性、测试和文档更新。

## Open Questions

无。锁竖屏范围、六个 Activity、保留重建恢复、文档更新和不进行数据／主题／Lint 结构清理均已明确。
