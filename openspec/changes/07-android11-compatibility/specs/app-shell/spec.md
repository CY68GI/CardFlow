# Spec Delta

## ADDED Requirements

### Requirement: 支持 Android 11 及以上设备
CardFlow MUST 能在标准 Android 11（API 30）及更高版本的 Android 设备上安装并启动，并继续使用既有的词库准备、首次引导与主界面流程。

#### Scenario: 在 Android 11 真机上安装并启动
- **WHEN** 用户在 Android 11（API 30）设备上安装 CardFlow 的发布 APK 并从启动器打开
- **THEN** 系统接受安装且启动器显示 `CardFlow`，应用启动后进入既有的词库准备、首次引导或已完成引导后的首页流程

#### Scenario: 在更高版本 Android 设备上保持兼容
- **WHEN** 用户在 Android 14 及以上设备上安装并启动同一发布 APK
- **THEN** 应用继续通过既有的首次引导、学习、进度保存与复习流程正常工作
