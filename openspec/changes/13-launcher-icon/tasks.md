# Tasks

## 1. 川流词卡矢量与资源引用

- [x] 1.1 在 `app/src/main/res/values/colors.xml` 增加 `ic_launcher_background`（`#2B59C3`）、`ic_launcher_card_back`（`#6DD5D0`）、`ic_launcher_card_front`（`#FAFCFF`）三项图标颜色；完成后用 XML 解析确认文件合法、三项色值准确且既有主题颜色未改动
- [x] 1.2 将 `app/src/main/res/drawable/ic_launcher_background.xml` 重写为覆盖 `108 × 108` 的纯川蓝背景，并将 `ic_launcher_foreground.xml` 重写为透明画布上的斜置潮青后卡、端正纸白前卡和前卡内三条蓝色圆头流线；完成后检查所有关键几何位于中央安全圆附近，运行 `.\gradlew.bat :app:processDebugResources` 确认资源编译通过，并确认旧 `#3DDC84` 网格与机器人路径已移除
- [x] 1.3 新增独立 `app/src/main/res/drawable/ic_launcher_monochrome.xml`，用透明画布上的单色线稿保留后卡轮廓、前卡轮廓和三条“川”形流线，并将 `mipmap-anydpi/ic_launcher.xml` 与 `ic_launcher_round.xml` 的 `<monochrome>` 引用改为该文件；完成后确认两份自适应图标仍指向彩色背景、彩色前景和独立单色层，再次运行资源编译且确认没有任何图层复用彩色前景作为主题图标

## 2. 传统密度位图

- [x] 2.1 从与矢量相同的色板、轮廓和相对位置离线绘制并替换 `mipmap-mdpi`、`mipmap-hdpi`、`mipmap-xhdpi`、`mipmap-xxhdpi`、`mipmap-xxxhdpi` 下的 `ic_launcher.webp` 与 `ic_launcher_round.webp` 共十张资源：普通版为透明外部圆角方形，圆角版为透明外部圆形；完成后用 Pillow 或等价图像工具逐张核对尺寸为 `48/72/96/144/192`、模式为 RGBA、文件非空且轮廓外角透明
- [x] 2.2 生成仅供本地检查的普通版与圆角版缩略预览，重点查看最小 `48 px` 图标和任意一张 `144 px` 以上位图中的前后卡层次、川蓝／潮青／纸白三色以及三条流线是否清晰分离；如出现线条粘连、裁切或色晕则调整几何或改用无损压缩并重新生成，确认交付目录不残留预览图或临时生成脚本

## 3. 构建、真机界面与回归验证

- [x] 3.1 运行 `.\gradlew.bat testDebugUnitTest lintDebug assembleDebug`，确认构建成功、现有 51 项 JUnit 测试仍全部通过、Lint 无错误且不出现新的图标资源告警；如 Lint 报告新的 `IconLauncherShape`、`MonochromeLauncherIcon` 或矢量资源问题则先修复再重跑
- [x] 3.2 在 Pixel 8 / Android API 37 模拟器卸载旧包后安装新 Debug APK，检查桌面与应用列表中的 CardFlow 图标以及圆角入口：应看到川蓝背景、潮青后卡、纸白前卡和三条蓝色流线，无默认机器人或关键几何被裁切；从新图标启动，确认仍按既有流程进入首次引导或首页且页面转场未新增动画
- [x] 3.3 在支持主题图标的 Pixel 8 / API 37 模拟器启用主题图标（必要时切换壁纸取色或重装刷新启动器缓存），检查 CardFlow 图标只显示系统单一主题色、背景透明、后卡与前卡轮廓和三条流线仍可辨认；关闭主题图标后确认恢复三色自适应图标，并在验证后把模拟器设置恢复原状
- [x] 3.4 完成范围与回归审查：运行 `git diff --check`，确认改动只包含预期图标颜色／drawable／mipmap 资源及 `openspec/changes/13-launcher-icon`；确认 `AndroidManifest.xml` 的 `CardFlow` 标签与两个 `@mipmap` 引用、Java/XML 页面、数据库、Gradle 依赖和 `minSdk/targetSdk` 均未被改动；在应用内确认首页“词川”、底部导航、既有测试报告与启动流程无回归并记录实际验证结果

## Workflow follow-up

- 视觉与构建验证通过后提交本次图标变更，并按项目既有流程同步远端；审查通过后再归档 `13-launcher-icon`。
- 本变更不包含版本号升级或发行；确认图标效果后再由独立发布流程决定新版本。
- 如组员手中有 Android 11 真机，可补做普通图标实际观感确认；主题图标仅在启动器支持时检查，不支持时不视为失败。
