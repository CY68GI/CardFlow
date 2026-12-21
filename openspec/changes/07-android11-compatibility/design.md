# Design

## Context

`v1.0.0` 以 `compileSdk = 37`、`targetSdk = 37`、`minSdk = 34` 构建。应用只有 Java/XML 与 AndroidX 依赖，发布 APK 不含 `lib/` 原生库，已在 Pixel 8 / API 37 模拟器上完成端到端验证；当前阻塞是 Android 11（API 30）真机低于 `minSdk`。

源码中的 `java.time` 自 API 26 可用，系统栏使用 AndroidX `WindowInsetsCompat`，数据库与偏好使用平台基础 API；清单中的 API 31 备份属性在旧系统会被忽略。静态检查暂未发现必须依赖 Android 14 的业务 API，但实际兼容性仍以降低 `minSdk` 后的构建、Lint 和真机验证为准。

## Goals / Non-Goals

**Goals:**

- 让同一发布 APK 可安装到 Android 11（API 30）真机，同时不破坏 Android 14 / API 37 上的既有行为。
- 保留现有业务逻辑、数据库版本、词库和界面，不引入原生代码或新依赖。
- 产出可明确区分的 `v1.0.1` 发布包、标签与 Release 说明。

**Non-Goals:**

- 不承诺支持 Android 10 及以下设备；它们低于本次最低支持版本。
- 不由自动化代替用户的 Android 11 真机完整功能验收。
- 不配置应用商店正式发布证书；课程演示继续使用当前签名方式并保持透明说明。

## Decisions

### 1. `minSdk` 降至 30，`compileSdk` / `targetSdk` 保持 37

Android 11 对应 API 30，设置为 30 可直接覆盖目标真机，并避免宣称支持未经测试的更早系统。`compileSdk` / `targetSdk` 37 继续满足既有 SDK 要求；Android 允许应用目标版本高于设备版本，真正阻止安装的是 `minSdk`。

备选方案是直接降至 API 26；它能覆盖更多旧机，但验证面更大，不符合“先让当前 Android 11 真机可用”的最小范围。若未来需要覆盖 Android 8–10，再单独评估和验证。

### 2. 版本提升为 `1.0.1`（`versionCode = 2`）

已发布的 `v1.0.0` 标签与附件保持不可变。升级版本号可让用户明确区分两个 APK，并允许设备将旧包覆盖升级到新包。

### 3. 先验证兼容性构建，再发布

- 运行 `testDebugUnitTest`、`lintDebug`、`assembleDebug`、`assembleRelease`；若 Lint 报告 API 30 不可用调用，应增加兼容分支或使用 AndroidX 兼容 API，不直接压制告警。
- 用 `aapt` / `apksigner` 检查发布 APK 的包名、`versionCode = 2`、`versionName = 1.0.1`、`sdkVersion = 30`、`targetSdkVersion = 37`、无原生 ABI 限制和签名有效。
- 在现有 Pixel 8 / API 37 模拟器安装并启动发布 APK，确认无回归；Android 11 真机由用户侧验证。

### 4. 发布沿用 GitHub 主仓 + Gitee 镜像流程

提交并推送 `main` 后运行 `python tools/sync_gitee.py`。为 `v1.0.1` 创建注释标签并推送 GitHub；Release 附件使用优化后的 `release` APK，并附文件大小、SHA-256、版本、最低系统与签名说明。Gitee 侧创建同标签 Release 并上传同一 APK，最后重新下载双方附件核对哈希。

## Risks / Trade-offs

- **旧系统运行时差异** → 虽然静态检查未发现 API 34 专属依赖，Android 11 的边缘到边系统栏、返回手势和备份规则仍需真机确认；保留业务代码不变并使用兼容 API，发现问题时按具体 API 修复。
- **`targetSdk` 高于设备系统** → Android 11 会按平台自身行为运行；若真机出现特定兼容问题，先定位具体行为，不盲目降低 `targetSdk`。
- **用户真机结果尚未知** → 发布说明明确标注 Android 11 真机由用户测试，只有自动化检查结果才记为已通过。
- **调试证书签名** → 可直接安装用于课程演示，但不适合应用商店；Release 说明继续披露该限制。

## Migration Plan

1. 更新构建配置、README 与相关版本信息。
2. 完成构建、静态检查和 API 37 回归后，提交代码并同步主分支。
3. 生成并校验 `CardFlow-v1.0.1.apk`，发布 `v1.0.1` 到 GitHub 与 Gitee。
4. 用户用 Android 11 真机安装该附件并验证首次引导、背词闭环、退出恢复、首页进度与复习。
5. 如真机发现兼容问题，保留 `v1.0.1` 历史记录，修复后以新补丁版本重新发布，不移动已发布标签。
