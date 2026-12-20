# Tasks

## 1. 学习页界面与状态机

- [ ] 1.1 新增/调整学习页 XML 与字符串：正面显示英文单词、非空音标及“认识/不认识”；答案区可显示词义与“确认知道/记错了”或“下一个单词”；只使用现有 Material/XML 控件并验证 `assembleDebug`
- [ ] 1.2 实现 `StudyActivity` 状态机：启动时按 `bookId` 加载活动轮，`FRONT → KNOWN_REVIEW / UNKNOWN_REVIEW → SAVING → FRONT` 切换；只点击“认识/不认识”不写错误次数，验证初始不显示词义、缺音标不显示空字段
- [ ] 1.3 接入仓储动作：确认知道调用 `confirmKnown`，记错了/不认识后的下一个单词调用 `recordMistake`；成功后刷新队首或启动完成页，失败保留当前状态并提示；保存期间禁用按钮，用数据库核对两种失败路径都使 `wrong_count+1`
- [ ] 1.4 验证答错词重新排到队尾、再次出现时回到单词/音标/“认识/不认识”正面；确认知道后不再出现；快速重复点击不会重复计数或跳过下一张

## 2. 完成页与恢复

- [ ] 2.1 新增 `RoundCompleteActivity` 与可滚动完成清单，按初始顺序显示本轮全部不同单词及词义，底部只有“返回首页”；按钮和系统返回均回到主界面首页，不恢复已完成轮
- [ ] 2.2 验证退出/强停/旋转后从数据库恢复同一队首单词与队列，已提交错误次数和确认状态不丢；尚未提交答案选择时恢复为单词正面
- [ ] 2.3 过渡接入首页“开始学习”：读取 `AppPreferences.dailyGoal` 调用新 `getOrCreateActiveRound`，旧待加强入口不再可进入；验证有活动轮恢复原轮、无未学习词时显示无词提示

## 3. 收口与提交

- [ ] 3.1 运行 `gradlew.bat testDebugUnitTest`、`gradlew.bat assembleDebug` 和 Pixel 8 学习循环走查（含 5 词轮次、`记错了`/`不认识`重排、强停恢复、完成清单）；确认无旧结果页跳转
- [ ] 3.2 检查 `git diff --check`、`git status --short`，提交改动并推送 `origin main`、运行 `python tools/sync_gitee.py`，核对 GitHub/Gitee 哈希

## Workflow follow-up

- 验证并双远端同步后归档本 change，再开始 `04-home-daily-dashboard`。