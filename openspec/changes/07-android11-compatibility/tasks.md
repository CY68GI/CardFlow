# Tasks

## 1. 构建配置与文档

- [x] 1.1 在 `app/build.gradle.kts` 将 `minSdk` 从 34 调整为 30，并将 `versionCode` 调整为 2、`versionName` 调整为 `1.0.1`；核对 `compileSdk` / `targetSdk` 仍为 37 且差异仅包含预期配置
- [x] 1.2 更新 `README.md` 的系统要求、安装说明和版本信息为 Android 11（API 30）及以上、`1.0.1`，并用全文检索确认主文档不再声称当前版本最低为 Android 14

## 2. 兼容性与回归验证

- [x] 2.1 运行 `gradlew.bat testDebugUnitTest`，确认全部 JUnit 测试通过且无失败
- [x] 2.2 运行 `gradlew.bat lintDebug`，确认构建成功，并检查报告不存在与 API 30 相关的 `NewApi` 阻塞问题
- [x] 2.3 运行 `gradlew.bat assembleDebug assembleRelease`，确认两种构建均成功且 Release 产物为优化后的 `app-release-unsigned.apk`
- [x] 2.4 使用 `aapt` 检查 Release 构建产物，确认包名 `com.example.cardflow`、`versionCode = 2`、`versionName = 1.0.1`、`sdkVersion = 30`、`targetSdkVersion = 37` 且无 `native-code` 限制
- [x] 2.5 将签名后的 `v1.0.1` 发布 APK 安装到现有 Pixel 8 / API 37 模拟器并启动，确认安装成功、应用进程存活、主 Activity 位于前台且日志无 `FATAL EXCEPTION`

## 3. 发布包准备

- [x] 3.1 用课程演示沿用方式为优化 Release APK 签名，生成 `build/release/CardFlow-v1.0.1.apk`，确认 `apksigner verify` 成功并记录文件大小与 SHA-256
- [x] 3.2 编写 `v1.0.1` Release 说明，包含 Android 11 最低要求、版本与包名、主要功能不变、源码提交、APK 大小与 SHA-256、MIT 许可证以及调试证书签名说明；核对说明与最终 APK 信息一致

## 4. 版本控制与 Release 发布

- [x] 4.1 审查并提交实现、规格与文档改动，推送 `main` 到 GitHub，再运行 `python tools/sync_gitee.py`；核对本地 / GitHub SHA-256 与 Gitee SHA-1 均指向对应最终提交
- [x] 4.2 在最终发布提交创建本地注释标签 `v1.0.1` 并推送至 GitHub，确认远端解引用后的提交与本地 `main` HEAD 一致
- [x] 4.3 在 GitHub 创建 `v1.0.1` 正式 Release 并上传 `CardFlow-v1.0.1.apk` 与说明，确认其非草稿、非预发布且为 Latest；重新下载附件核对 SHA-256
- [x] 4.4 在 Gitee 创建 `v1.0.1` 正式 Release、确认标签指向镜像 `main` 并上传同一 APK 与说明；重新下载附件核对 SHA-256 与 GitHub 一致

## Workflow follow-up

- 将 `v1.0.1` 的 Android 11 真机安装与完整背词闭环测试交给用户执行，不将尚未返回的真机结果标记为通过。
- 用户确认真机结果且审查通过后，再归档 `07-android11-compatibility` 并同步 `app-shell` 主规格。
