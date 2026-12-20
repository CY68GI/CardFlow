# Tasks

## 1. 待加强查询与优先队列

- [x] 1.1 在词库仓储中新增待加强查询：仅匹配当前词书 `word_progress.status IN ('UNKNOWN','UNCLEAR')`，按“不认识”在“模糊”前、同状态按 `source_order` 排序；准备包含两种状态、`KNOWN` 与未学习词的测试数据，核对列表与计数只返回待加强词且顺序正确
- [x] 1.2 将新会话选词收敛为 `StudyQueuePolicy`，实现“先取最多 10 个待加强、再按原始顺序用未学习词补足、排除 `KNOWN`、全程去重”的纯方法并接入 `getOrCreateActiveSession`；补充 JUnit 覆盖待加强超过/不足 10 个、只有待加强、只有新词、两者全空和混合顺序，运行 `gradlew.bat testDebugUnitTest` 通过
- [x] 1.3 验证存在活动轮时仓储直接返回已保存队列而不调用新策略；在模拟器中途标记“不认识”后返回首页再继续，确认原队列顺序和下一张卡片未被重排

## 2. 待加强页面与首页入口

- [x] 2.1 新增 `WeakWordsActivity`、`activity_weak_words.xml` 与待加强行布局/适配器：显示当前词书名、总数量、每个词的英文/状态/释义及非空音标和词性，无数据时显示“暂无待加强单词”；用多状态样本核对排序与字段，用空数据核对空状态且不崩溃
- [x] 2.2 首页在既有待加强数量处增加可点击入口并传入当前词书 ID，数量为 0 时仍可进入空状态页；切换 CET4/CET6 后核对入口数量随词书变化，点击后页面标题与列表属于当前词书

## 3. 状态闭环与验收

- [x] 3.1 在模拟器完成一轮并制造至少 4 个待加强词：检查首页数量与列表；开始下一轮确认待加强先于新词出现且总数最多 10；将其中“不认识”重评为“认识”，确认首页已认识加一、待加强减一且列表移除该词
- [x] 3.2 验证“模糊”改为“不认识”后仍留在待加强且排序前移，新词评为“模糊/不认识”后加入待加强；再覆盖只有待加强词、只有新词和无可用词的队列分支，核对调度行为
- [x] 3.3 运行 `gradlew.bat testDebugUnitTest`、`gradlew.bat assembleDebug` 与 Pixel 8 / API 37 待加强完整走查，检查 `git diff --check` 后提交并推送到 `origin main`，运行 `python tools/sync_gitee.py` 同步 Gitee；确认 GitHub HEAD 等于本地 SHA-256 且 Gitee 等于脚本输出的 SHA-1 镜像

## Workflow follow-up

- 验证、GitHub 推送和 Gitee 镜像同步完成后，归档 `05-weak-word-review`，再开始 `06-demo-readiness` 的 apply 流程。