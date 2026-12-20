# Tasks

## 1. 基线标签与偏好封装

- [x] 1.1 在当前 `main` 提交创建本地标签 `v1.0-mvp-baseline`，用 `git show --no-patch v1.0-mvp-baseline` 确认指向重构前版本，并确认工作区干净
- [x] 1.2 新增 `DailyGoalOptions` 常量与 `AppPreferences` 封装，支持 `onboarding_completed`、`selected_book_code`、`daily_goal`，验证合法值只有 5、10、20、30、40、50、60、70、80、90、100，缺失/非法值回退 CET4/10，并用 JUnit 覆盖合法值与回退判断

## 2. 主壳层、首次引导与设置

- [x] 2.1 重构 `activity_main.xml` 与 `MainActivity`：增加无底栏的引导区域、带 `BottomNavigationView` 的首页/设置主区域与两个内容容器，保留 Edge-to-edge 内边距；构建并确认底栏只显示“首页”“设置”
- [x] 2.2 实现首次引导：词库准备完成后若 `onboarding_completed=false` 则显示 CET4/CET6、固定每日数量列表（默认 CET4/10），点击确认保存并切到主界面；验证未确认退出重开仍引导、确认后重开不再引导
- [x] 2.3 实现设置区域：允许更换 CET4/CET6 和每日数量，立即保存偏好，并异步显示当前词书现有进度；移除首页旧词书 `RadioGroup`，验证设置切换后首页/设置使用新选择且无旧结果覆盖
- [x] 2.4 验证底栏“首页/设置”切换、设置页系统返回先回首页、重新启动跳过引导、旧过渡学习入口仍可用；运行 `gradlew.bat testDebugUnitTest` 与 `gradlew.bat assembleDebug`
- [x] 2.5 检查 `git diff --check`、`git status --short`，提交计划改动，推送 `origin main` 并运行 `python tools/sync_gitee.py`，核对 GitHub 64 位与 Gitee 40 位镜像哈希

## Workflow follow-up

- 验证并双远端同步后归档本 change，再开始 `02-learning-data-v3`。