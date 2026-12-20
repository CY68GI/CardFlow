# Tasks

## 1. 学习轮模型与规则

- [x] 1.1 新增 `Word`、`Rating`、`StudyRound` 与 `StudyQueuePolicy`：一轮最多包含 10 个去重单词，初始未显示答案，答案展示后才接受一次评价，三类计数随评价递增；补充 JUnit 用例覆盖隐藏答案时拒绝评价、重复提交只计一次、三类计数之和等于总数，运行 `gradlew.bat testDebugUnitTest` 通过
- [x] 1.2 在 `StudyQueuePolicy` 中实现从当前词书按 `source_order` 取最多 10 个未学习且不重复的单词；增加空列表和不足 10 条的单测，确认空队列返回空且不会生成重复词卡

## 2. 学习页与结果页

- [x] 2.1 新增 `activity_study.xml`、`activity_summary.xml` 和所需字符串资源，学习页包含进度、英文单词、答案容器与“显示答案/不认识/模糊/认识”控件，结果页包含总数与三类数量；验证布局只使用现有 Material/XML 控件且不含自定义动画
- [x] 2.2 实现 `StudyActivity`：初始仅显示英文单词与“第 X / N”进度，点击显示答案后展示非空释义、音标和词性并显示三个评价按钮；缺少音标/词性时对应视图为 `GONE`，评价点击立即禁用按钮，确认快速连点只前进一张且只计数一次
- [x] 2.3 实现 `SummaryActivity` 接收总数与三类数量并展示，提供返回首页且系统返回不会回到已完成的旧卡片；在模拟器完成一轮后核对结果页数字与逐张选择一致，并确认返回首页再进入时不会恢复刚完成的队列

## 3. 首页入口与整轮验收

- [x] 3.1 在首页加入“开始学习”按钮：词书无可用新词时停留在首页并提示，有词时带当前词书和最多 10 个词卡 ID 进入 `StudyActivity`；用空队列单测与模拟器正常词书分别验证两条分支
- [x] 3.2 在 Pixel 8 / API 37 模拟器连续完成两轮学习流程，覆盖查看答案、三种评价、非空与缺失字段、快速点击、最后一词进入总结和返回首页；运行 `gradlew.bat testDebugUnitTest` 与 `gradlew.bat assembleDebug` 全部通过
- [ ] 3.3 检查 `git diff --check` 与 `git status --short`，提交本计划改动并推送到 `origin main`，运行 `python tools/sync_gitee.py` 同步 Gitee；核对工作区干净、GitHub HEAD 等于本地 SHA-256 且 Gitee 等于脚本输出的 SHA-1 镜像

## Workflow follow-up

- 验证、GitHub 推送和 Gitee 镜像同步完成后，归档 `03-card-study-round`，再开始 `04-progress-and-resume` 的 apply 流程。