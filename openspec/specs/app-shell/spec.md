# app-shell Specification

## Purpose

定义 CardFlow 的启动标识、首页中文名展示以及基础视觉与交互观感，让用户每次启动都能识别同一个应用，并为后续功能页面提供稳定的外壳。

## Requirements

### Requirement: 启动器显示应用名 CardFlow
应用安装后 MUST 在 Android 启动器中以 `CardFlow` 作为显示名称，并且点击图标后进入应用首页。

#### Scenario: 从启动器打开应用
- **WHEN** 用户安装应用并从 Android 启动器点击 `CardFlow` 图标
- **THEN** 应用启动并显示首页，不会先进入其他业务页面

### Requirement: 首页展示中文名“词川”
应用首页 MUST 清晰展示中文名“词川”，作为应用内部的品牌展示文案。

#### Scenario: 首页加载完成
- **WHEN** 应用首页完成首次显示
- **THEN** 页面上可以看到“词川”文字，同时系统任务中的应用名称仍为 `CardFlow`

### Requirement: 使用默认视觉与交互基线
应用 MUST 沿用现有 Material 3 DayNight 主题、系统栏处理和系统默认页面转场与控件反馈，不要求自定义动画。

#### Scenario: 用户在页面间导航
- **WHEN** 用户打开应用、点击默认按钮或进入后续业务页面
- **THEN** 页面使用系统默认转场和控件反馈，不出现额外定制的翻牌或装饰动画