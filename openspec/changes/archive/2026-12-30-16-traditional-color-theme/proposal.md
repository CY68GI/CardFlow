# Proposal

## Why

CardFlow 已有蓝青色的“川流词卡”图标，但应用界面仍使用 Material 默认紫色系与默认夜间色；`colors.xml` 只有图标色和未使用的黑白两色，页面没有统一风格。当前阶段只要求稳定的浅色界面，因此适合用中国传统色建立固定浅色的“景泰蓝青”主题，让背景、卡片、按钮、底栏、输入控件和统计图形成一致色调。

## What Changes

- 参考 `zhongguose.com` 的真实传统色色值，在 `values/colors.xml` 中新增一套带 `cf_` 前缀的语义颜色：景泰蓝为主色，海天蓝/竹篁绿为浅色容器，海王绿为辅助色，琥珀黄/酪黄为少量暖色点缀，月白/雪白/远天蓝等为背景和表面，保留原有 `ic_launcher_*` 图标色。
- 把 `Theme.CardFlow` 固定为 `Theme.Material3.Light.NoActionBar` 浅色主题，在 `values/themes.xml` 映射 Material 3 颜色角色；移除仅负责默认深色主题的 `values-night/themes.xml`，系统开启深色模式时仍保持浅色。
- 让按钮、单选框、Spinner、输入框、底栏选中态、统计柱状图、卡片表面和正文颜色自动使用同一套品牌色；不逐页硬编码颜色，不修改控件形状、字体、布局或动画。
- 删除未使用的通用 `black`、`white` 颜色，保留全部图标资源与现有页面逻辑。
- 更新 `app-shell` 规格中关于 DayNight 的要求，并同步 README 和答辩稿里的主题描述及仪器测试数量。
- 新增主题仪器测试，验证主题关键颜色角色正确且系统夜间配置下 `isLightTheme` 仍为真；预计仪器测试变为 12 个测试类／35 项。

## Capabilities

### New Capabilities

无。

### Modified Capabilities

- `app-shell`: 将“Material 3 DayNight 默认视觉”调整为“固定 Material 3 浅色的景泰蓝青中国传统色主题”，保留系统栏处理、默认转场和默认控件反馈，并明确系统深色模式不切换深色。

## Impact

- 主要修改 `app/src/main/res/values/colors.xml`、`app/src/main/res/values/themes.xml`，删除 `app/src/main/res/values-night/themes.xml`；新增一个主题仪器测试。
- 同步修改 `README.md`、`docs/答辩稿.md` 的主题描述和仪器测试总数；不改 API、数据库、词库、学习状态机或 Gradle 依赖。
- 颜色来源仅作为离线设计与色值依据，应用运行时不访问 `zhongguose.com`，也不新增网络权限。
- 不处理布局层级、状态恢复、数据补全或字号字形调整；不提升版本号或重新发布现有版本。
