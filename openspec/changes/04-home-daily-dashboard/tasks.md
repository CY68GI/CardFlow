# Tasks

## 1. 每日状态与计算

- [x] 1.1 在仓储/计算器中补齐 `HomeDashboardState`：连续天数、当前词书总词数/已掌握数、今日已学/是否已背、预计天数、是否完成、是否有活动轮；用 JUnit/数据库夹具覆盖按词书每日独立、全局连续天数去重、目标修改规则和剩余词小于目标
- [x] 1.2 验证设置页修改每日目标会调用 `reconcileDailyCompletion`：已完成日期不取消、未完成时调低立即可完成、调高继续按新目标；用固定日期夹具交叉核对首页与数据库结果

## 2. 首页看板与导航

- [x] 2.1 重做首页 XML：左上连续天数，中部当前词书/已掌握进度/预计完成天数/今日“已背/未背”，下方“开始学习”按钮；移除旧词书单选、旧三档进度文本和旧待加强入口，只保留预留的复习位置不生成死按钮
- [x] 2.2 实现首页刷新：`onResume`、底栏返回、设置修改和日期变化后异步读取新 `HomeDashboardState`，带请求代号防止旧词书数据覆盖；验证切换 CET4/CET6 后全部字段更新
- [x] 2.3 实现“开始学习”行为：存在活动轮时恢复、无活动轮且有未学习词时创建新轮、当天已背后仍可额外开始、词书完成且无活动轮时禁用并显示无更多可学习词提示；验证 5/100 词目标及已完成词书

## 3. 验收与提交

- [x] 3.1 在 Pixel 8 模拟器完成首页看板走查：达到/未达到目标、额外学习、目标修改、切换词书、连续天数显示、预计完成天数与词书完成状态；运行 `gradlew.bat testDebugUnitTest` 与 `gradlew.bat assembleDebug`
- [x] 3.2 检查 `git diff --check`、`git status --short`，提交并推送 `origin main`、运行 `python tools/sync_gitee.py`，核对 GitHub/Gitee 哈希

## Workflow follow-up

- 验证并双远端同步后归档本 change，再开始 `05-learned-review-and-cleanup`。