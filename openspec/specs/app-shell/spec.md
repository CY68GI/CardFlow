# app-shell Specification

## Purpose

定义 CardFlow 的启动标识、首页中文名展示以及基础视觉与交互观感，让用户每次启动都能识别同一个应用，并为后续功能页面提供稳定的外壳。

## Requirements

### Requirement: 启动器显示应用名 CardFlow
应用安装后 MUST 在 Android 启动器中以 `CardFlow` 作为显示名称；首次使用且词库准备完成后 MUST 先进入首次引导，完成引导后的启动 MUST 进入带首页/设置底栏的主界面。

#### Scenario: 从启动器打开应用
- **WHEN** 用户新安装应用并从 Android 启动器点击 `CardFlow` 图标
- **THEN** 应用先完成词库准备，再进入首次引导，不会在确认引导前直接进入可操作的首页

#### Scenario: 完成引导后从启动器打开应用
- **WHEN** 用户已完成首次引导并再次从启动器点击 `CardFlow`
- **THEN** 应用直接进入带首页/设置底栏的主界面首页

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

### Requirement: 支持 Android 11 及以上设备
CardFlow MUST 能在标准 Android 11（API 30）及更高版本的 Android 设备上安装并启动，并继续使用既有的词库准备、首次引导与主界面流程。

#### Scenario: 在 Android 11 真机上安装并启动
- **WHEN** 用户在 Android 11（API 30）设备上安装 CardFlow 的发布 APK 并从启动器打开
- **THEN** 系统接受安装且启动器显示 `CardFlow`，应用启动后进入既有的词库准备、首次引导或已完成引导后的首页流程

#### Scenario: 在更高版本 Android 设备上保持兼容
- **WHEN** 用户在 Android 14 及以上设备上安装并启动同一发布 APK
- **THEN** 应用继续通过既有的首次引导、学习、进度保存与复习流程正常工作
