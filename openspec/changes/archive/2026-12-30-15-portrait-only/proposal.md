# Proposal

## Why

CardFlow 当前没有声明任何屏幕方向限制，手机开启自动旋转后可以进入横屏；而主界面的当前页签、搜索输入等状态没有专门保存，旋转重建后体验不一致，现有布局也没有按横屏重新设计。课程答辩只要求在目标手机上稳定演示竖屏流程，因此相比新增旋转状态恢复，直接让六个页面统一保持竖屏更简单、风险更低。

## What Changes

- 在 `AndroidManifest.xml` 中把 `MainActivity`、`StudyActivity`、`RoundCompleteActivity`、`ReviewActivity`、`WrongReviewActivity`、`SpellingPracticeActivity` 六个 Activity 统一声明为 `android:screenOrientation="portrait"`。
- 明确这是**放弃手机横竖屏适配**：普通手机上旋转设备不再切换为横屏；不新增 `MainActivity` 的页签／搜索框旋转恢复，也不实现活动间共享状态。
- 保留全部既有数据与页面重建恢复能力：主学习轮继续靠 SQLite 恢复；错词强化与拼写练习重建后仍按原规则重新开始本轮、保留已保存错误次数。锁定方向不等于删除 `ActivityScenario.recreate`／重建测试。
- 在 `app-shell` 增加“手机界面固定竖屏”的要求和场景；保留 `study-progress` 现有的数据库恢复要求与重建测试，不修改其持久化规则。
- 同步更新 `README.md` 与 `docs/答辩稿.md` 中“旋转屏幕后恢复”“D8A 旋转演示”等说法，改为返回重进、系统页面重建或强停后恢复；新增方向声明仪器测试并更新测试数量。

## Capabilities

### New Capabilities

无。

### Modified Capabilities

- `app-shell`: 增加六个 Activity 统一声明竖屏的手机方向要求，以及系统忽略方向限制时仍保持既有恢复能力的边界。

## Impact

- 代码仅改 `app/src/main/AndroidManifest.xml` 的六个 Activity 方向属性，并新增一个检查六个 Activity 方向声明的仪器测试；不改 Activity 生命周期、Java 状态机、Repository、SQLite、词库、XML 布局、主题、图标或 Gradle 依赖。
- `README.md`、`docs/答辩稿.md` 的相关措辞与仪器测试数量同步更新；功能行为除手机方向外不变。
- Android 16 及以上大屏设备可能按平台规则忽略应用方向限制；应用现有重建恢复与错误处理仍须保持，不承诺大屏也永远不会改变尺寸。
- 本变更不提升版本号、不修改已发布 `v1.2.0` 标签或附件，不处理数据补全、主题配色和 Lint 结构清理。
