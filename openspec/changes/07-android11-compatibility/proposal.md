# Proposal

## Why

CardFlow `v1.0.0` 的 `minSdk` 为 34（Android 14），而小组真机为 Android 11（API 30）。真机安装当前 APK 时会直接报“解析包时出现问题”，无法完成课程演示；应用本身是纯 Java + XML 且不含原生库，因此兼容性障碍来自最低系统版本而不是 CPU 架构。

## What Changes

- 将应用最低系统版本从 Android 14（API 34）降低到 Android 11（API 30），保留 `compileSdk` / `targetSdk` 37 和现有 Java + XML 实现。
- 将应用版本提升为 `versionCode = 2`、`versionName = "1.0.1"`，与已发布的 `v1.0.0` 区分。
- 更新 README 中的系统要求与安装说明，明确 Android 11 及以上设备。
- 重新执行单元测试、Lint、Debug / Release 构建及现有模拟器冒烟验证，并检查 APK 元数据、签名与文件哈希。
- 发布 `v1.0.1` GitHub Release，并同步主分支及 Gitee Release 镜像。
- Android 11 真机完整功能验收由用户在真机上完成；本项目不将其记为自动化已通过项。

## Capabilities

### New Capabilities

- 无

### Modified Capabilities

- `app-shell`: 增加“应用支持在 Android 11（API 30）及以上标准 Android 设备安装并启动”的平台兼容性要求。

## Impact

- 构建配置：`app/build.gradle.kts` 的 `minSdk`、`versionCode`、`versionName`。
- 文档：`README.md` 的系统要求、构建与版本说明。
- 发布物：新的优化 `release` APK、`v1.0.1` 标签与 GitHub / Gitee Release。
- 规格：`app-shell` 能力新增 Android 11 兼容性要求。
- 不改动学习业务逻辑、数据库版本、词库数据、页面结构或交互流程。
