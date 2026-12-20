# Tasks

## 1. 数据库升级与事务写入

- [x] 1.1 将数据库升级到 v2，在 `onCreate` 和 `onUpgrade(1,2)` 中新增 `word_progress`、`study_sessions`、`study_session_words`、活动轮部分唯一索引及外键；保留 v1 安装数据后升级，核对原词书数量不变且新表/索引存在
- [x] 1.2 在仓储层实现单事务“提交一张卡片评价”：确认活动轮与当前位置未评价，写入本轮 `rating`，插入或更新 `word_progress`，推进 `current_index`，最后一词时同事务标记 `COMPLETED` 与完成时间；用重复提交和最后一词场景核对计数、位置与完成标志一次性变化
- [x] 1.3 实现 `getOrCreateActiveSession(bookId)` 与活动轮加载，保存有序队列且每本词书最多一个活动轮，没有可选新词时不插入空会话；通过连续点击开始、存在活动轮时重入以及 CET4/CET6 交替操作验证不会产生重复活动轮

## 2. 学习页与首页接入

- [x] 2.1 将 `StudyActivity` 改为从活动轮加载单词与已保存评价，评价按钮在后台事务期间禁用，成功后才前进到下一张，失败则停留在原卡并显示错误；在模拟器快速双击、正常保存和模拟保存失败路径核对不跳卡、不重复计数
- [x] 2.2 首页在每次 `onResume` 和切换词书后异步查询总数、已认识、待加强、未学习及当前活动轮进度，显示三类数量；核对三类之和始终等于当前词书总词数，切换词书不会显示上一本词书的旧结果
- [x] 2.3 根据当前词书是否存在活动轮显示“继续学习”及本轮进度，否则在仍有未学习词时显示“开始学习”，没有可学习词时显示提示并禁用按钮；在模拟器验证完成一轮、开始新轮及无可学习词三个分支

## 3. 续学与生命周期验收

- [x] 3.1 验证中途返回首页再点击“继续学习”会回到下一张未评价卡片、已答卡片不重复；验证 CET4 未完成时切换 CET6 再切回 CET4，原队列与位置仍保留
- [x] 3.2 验证评价并看到下一张后立即强停应用，重开后首页显示“继续学习”并从同一队列下一张恢复；再验证旋转屏幕后以数据库状态恢复，未出现重复或漏卡
- [x] 3.3 运行 `gradlew.bat testDebugUnitTest`、`gradlew.bat assembleDebug` 和 Pixel 8 / API 37 完整续学走查，检查 `git diff --check` 后提交并推送到 `origin main`，运行 `python tools/sync_gitee.py` 同步 Gitee；确认 GitHub HEAD 等于本地 SHA-256 且 Gitee 等于脚本输出的 SHA-1 镜像

## Workflow follow-up

- 验证、GitHub 推送和 Gitee 镜像同步完成后，归档 `04-progress-and-resume`，再开始 `05-weak-word-review` 的 apply 流程。