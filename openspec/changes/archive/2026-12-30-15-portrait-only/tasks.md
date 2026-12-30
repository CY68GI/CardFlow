# Tasks

## 1. 六个 Activity 统一声明竖屏

- [x] 1.1 在 `app/src/main/AndroidManifest.xml` 为 `MainActivity`、`StudyActivity`、`RoundCompleteActivity`、`ReviewActivity`、`WrongReviewActivity`、`SpellingPracticeActivity` 六个 `<activity>` 添加 `android:screenOrientation="portrait"`；完成后解析 Manifest，确认恰好六个 Activity 全部声明 portrait，`MainActivity` 的 launcher intent-filter／`windowSoftInputMode="adjustResize"` 和其它 Activity 的 `exported` 属性保持不变，未添加 `configChanges`
- [x] 1.2 运行 `.\gradlew.bat :app:processDebugManifest :app:processDebugResources` 验证 Manifest 可被 Android 合并与打包；检查合并后的 Manifest 六个 Activity 均保留 `android:screenOrientation="portrait"`，无新增权限或组件

## 2. 方向声明测试与设备验证

- [x] 2.1 新增 `app/src/androidTest/java/com/example/cardflow/PortraitOrientationInstrumentedTest.java`，测试方法 `allUserFacingActivitiesRequestPortraitOrientation()` 通过 `PackageManager.getActivityInfo()` 逐一断言六个 Activity 的 `ActivityInfo.screenOrientation` 为 `ActivityInfo.SCREEN_ORIENTATION_PORTRAIT`；运行该测试类确认 1 项通过，且仪器测试总数为 11 个测试类／34 项
- [x] 2.2 运行 `.\gradlew.bat testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`，确认 JUnit 仍为 12 个测试类／51 项通过、仪器测试 11 个测试类／34 项通过、Debug 构建成功；检查 Lint 为 0 errors，记录任何新增 orientation／large-screen 警告并确认原有主学习恢复、错词／拼写重建测试仍全部通过
- [x] 2.3 在 Pixel 8／Android API 37 模拟器开启自动旋转并重新安装 Debug APK，实际转动模拟器，依次检查首次引导、首页（含搜索／统计／练习／设置）、学习卡片、错词强化和拼写页面保持竖屏且无横屏布局；验证从首页再次进入学习仍恢复同一活动轮，错词／拼写页面重建仍重新开始一轮且已保存错误次数不丢，验证后恢复模拟器方向设置

## 3. 文档与测试计数同步

- [x] 3.1 更新 `README.md`：在技术环境写明手机端页面固定竖屏，把“旋转屏幕后恢复”改为“返回重进、页面重建或强停后恢复”，并说明 Android 16 大屏可能忽略方向限制但不影响数据恢复；完成后全文检索 README，确认不再把物理旋转作为恢复演示或功能保证
- [x] 3.2 更新 `docs/答辩稿.md`：主讲稿的“旋转屏幕或强停”改为“页面重建或强停”，D8A 改为返回首页重进或系统重建触发；同步成员3卡、公共题5和演示员速查表中的同类说法；把仪器测试 `10 个测试类／33 项` 全部更新为 `11 个测试类／34 项`；完成后检索确认保留的“旋转”只属于图标几何描述，所有页面方向说法已更新且 JUnit 数字仍正确

## 4. 范围与回归审查

- [x] 4.1 完成最终范围审查：运行 `git diff --check`，确认改动只包含 `AndroidManifest.xml`、新增方向仪器测试、`README.md`、`docs/答辩稿.md` 与本计划；核对 Java 业务代码、数据库、词库、XML 布局、主题、图标、Gradle、版本号均未改；重新汇总 JUnit 12／51、仪器 11／34、Lint 0 errors 并确认模拟器竖屏实测结果，记录全部验证结论

## Workflow follow-up

- 经用户确认后提交并归档 `15-portrait-only`；该变更不提升应用版本号、不重新发布 Release。
- 后续数据补全、品牌主题色与轻量 Lint 清理分别建立独立计划，不混入本次提交。
