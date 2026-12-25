# Proposal

## Why

CardFlow 已具备完整的背词闭环和中文品牌名“词川”，但启动器仍显示 Android Studio 默认的绿色网格与安卓机器人图标，无法体现“闪卡 + 词川”的产品身份。需要用一个简单、清晰、可离线打包的定制图标替换默认资源，让用户仅看桌面图标就能识别应用。

## What Changes

- 采用已确认的 A「川流词卡」方案：川蓝背景上叠放一张潮青后卡与一张纸白前卡，前卡内用三条圆头蓝色流线同时表达“川”与 CardFlow 的流动感。
- 将 `ic_launcher_background`、`ic_launcher_foreground` 替换为同一套矢量设计，并新增独立的单色 `ic_launcher_monochrome`，支持 Android 主题图标。
- 按同一套设计刷新 `mipmap-mdpi` 至 `mipmap-xxxhdpi` 的传统 `ic_launcher` 与 `ic_launcher_round` 位图，清除所有可见的默认机器人图标。
- 保持应用显示名称 `CardFlow`、首页中文名“词川”、Material 3 DayNight 主题、系统默认转场与控件反馈不变；图标为静态资源，不增加动画、页面或业务交互。
- 在 `app-shell` 能力中补充定制启动器图标及其可读性、主题单色适配和兼容性要求。

## Capabilities

### New Capabilities

无。

### Modified Capabilities

- `app-shell`: 增加“启动器使用川流词卡定制图标”的视觉身份要求，覆盖普通自适应图标、系统遮罩下的可读性、主题单色图标以及传统图标回退资源。

## Impact

- 主要影响 `app/src/main/res/drawable/ic_launcher_*.xml`、`app/src/main/res/mipmap-anydpi/ic_launcher*.xml`、`app/src/main/res/mipmap-*/ic_launcher*.webp` 与图标颜色资源；单色图层通过两份自适应图标 XML 引用，`AndroidManifest.xml` 的图标入口与名称保持不变。
- 不修改 Java 业务代码、XML 页面布局、SQLite、词库、偏好设置、Gradle 依赖、最低系统版本或包名。
- 应用仍支持 Android 11（API 30）及以上；自适应图标与单色主题图标由系统按版本和启动器能力使用，传统位图仅作为同视觉的兼容资源保留。
- 图标设计与验证不依赖网络、第三方图标库或运行时生成。
