# CardFlow / 词川

CardFlow 是一个使用 **Java + XML** 开发的本地单词闪卡背诵器，应用内展示中文名“词川”。项目用于期末小组作业，当前版本为 **`1.3.0`（versionCode `5`）**，支持 Android 11（API 30）及以上设备，已经形成可完整演示的背词闭环：

**选择词书和每日数量 → 掌握式学习 → 答错重排直到确认知道 → 完成清单 → 每日看板与连续天数 → 已背单词复习。**

## 当前功能

- 定制“川流词卡”启动器图标：川蓝背景、潮青后卡、纸白前卡和三条蓝色流线；自适应彩色图标、独立单色主题图标与五档密度传统图标保持一致。
- 内置两本离线词书：
  - CET4：4540 个有效词条
  - CET6：2271 个有效词条
- 首次启动自动准备离线词库，先显示“正在准备词库…”，完成后进入首次引导。
- 首次引导选择 CET4/CET6 和每日学习数量；每日数量是固定列表：5、10、20、30、40、50、60、70、80、90、100，默认 CET4 / 10。
- 完成引导后进入“首页 / 搜索 / 统计 / 练习 / 设置”五个入口的底栏主界面；未点击确认退出应用，再次打开仍进入首次引导。
- 首页看板：
  - 左上显示全局连续学习天数。
  - 中部显示当前词书、已掌握词数/总词数、预计完成天数或“词书已完成”。
  - 显示当前词书今天“今日已背 / 今日未背”和今日已学词数。
  - 下方提供“开始学习”；当天已背后在右侧显示“复习”。
  - 词书全部掌握且没有活动轮时禁用“开始学习”，并提示没有更多可学习的单词。
- 掌握式学习页：
  - 正面显示英文单词、存在时的音标，以及“认识 / 不认识”两个按钮；此时不显示中文释义。
  - 点击“认识”后显示释义，并提供“确认知道 / 记错了”。
  - “确认知道”使该词从本轮移除并记为已掌握；“记错了”使答错次数加一并重新排到队尾。
  - 点击“不认识”后显示释义和唯一的“下一个单词”按钮；点击后答错次数加一并重新排到队尾。
  - 每次答错后该词会在本轮再次出现，再次出现时重新从“单词 + 音标 + 认识/不认识”的正面开始。
  - 只有本轮所有不同单词都至少点击过一次“确认知道”后，本轮才结束。
  - 保存期间禁用按钮，快速重复点击不会重复计数或一次跳过多个单词。
- 答错次数统一累计：`不认识 → 下一个单词` 加 1，`认识 → 记错了` 加 1，`确认知道` 不加。
- 本轮完成后进入“本轮完成”清单，按初始顺序列出本轮全部不同单词及释义，底部只提供“返回首页”。
- 每次有效提交都在 SQLite 事务中立即保存；离开后返回重进、页面重建或强停后重新打开时恢复同一活动轮、同一待答词和待答队列。尚未提交的“认识/不认识”选择不会写库，恢复时重新显示正面。
- 设置页：
  - 可修改当前词书和每日数量，修改立即保存。
  - 显示当前词书的已掌握/总词数进度。
  - 修改每日数量会调用完成状态重算：已完成日期不因调高目标而取消；未完成日期调低目标后若已达到新目标会立即记为已背。
- 单词搜索：
  - 底栏“搜索”入口在主界面内显示搜索页并保留底栏，只搜索当前选中的 CET4 或 CET6，不混入另一词书词条。
  - 支持英文单词大小写不敏感的子串搜索和中文释义子串搜索；输入首尾空白自动忽略，`%`、`_` 等字符按普通字符匹配。
  - 空查询提示输入关键词，无结果显示“未找到相关单词”，查询失败给出可重试提示。
  - 结果展示单词、中文释义、已掌握/未学习状态，并在有数据时显示音标、词性和累计答错次数；英文完全匹配优先，其余按词书原始顺序排列。
  - 搜索全程只读，不修改掌握状态、答错次数、活动学习轮或每日统计；再次提交查询会读取最新数据库状态。
- 学习统计中心：
  - 底栏“统计”入口在主界面内显示当前词书的只读统计页并保留底栏；切换词书或完成学习后重新进入会读取最新数据。
  - 展示当前词书名称、已掌握/总词数、完成百分比、当前词书所有词条的累计答错次数、累计完成天数、今日已学词数、今日已背/未背状态与全局连续学习天数。
  - 展示包含今天在内、从左到右由早到晚的近 7 个本地自然日已学柱状图；无记录的日期显示 0，全零数据仍显示 7 个日期和 7 个 `0`。
  - 统计口径与首页一致：连续天数为全局完成日期，今日状态按当前词书完成规则；打开和刷新统计不修改学习轮、掌握日期、答错次数、每日统计或偏好。
  - 首版不显示正确率、学习时长或跨词书排行，因为现有数据库没有逐次作答事件记录。
- 错词强化复习：
  - 底栏“练习”入口在主界面内显示练习页并保留底栏；“错词强化复习”展示当前词书可复习错词数量，数量为 0 时显示“暂无错词”并禁用开始。
  - 每轮只选择当前词书中已掌握且历史答错次数大于 0 的不同单词，按答错次数降序、最近答错时间降序（空值置后）、词书原始顺序升序取最多当前每日数量个词。
  - 卡片正面显示进度、英文单词、存在时的音标和“查看释义”；点击后才显示词性与释义，并提供“记住了 / 又忘了”。
  - “又忘了”立即把统一答错次数加 1、更新最近答错时间并把词移到本轮队尾；“记住了”只从本轮移出，不增加、减少或重置历史答错次数。
  - 本轮所有不同错词都点击过“记住了”后显示“本轮复习完成”、单词及释义清单和“返回练习”；每个词只列一次。
  - 练习队列仅保存在当前页面内存，退出、强制停止或页面重建后重新开始一轮；已提交的答错次数和最近答错时间保留。
  - 错词强化复习不创建或修改主学习活动轮，不改变已掌握状态/日期、今日已学、每日已背、完成日期或连续天数；现有只读已背复习保持不变。
- 拼写练习模式：
  - 练习页同时提供“拼写练习”卡片并显示当前词书已掌握词总数；数量为 0 时显示“暂无已掌握单词”且禁用开始，不增加新的底栏入口。
  - 每轮只从当前词书已掌握词中选词，按答错次数降序、最近答错时间降序（空值置后）、词书原始顺序升序取最多当前每日数量 N 个不同单词；不足 N 个时全部选入。
  - 题面显示进度、中文释义、存在时的词性和单行无建议英文输入框；提交前不显示英文答案或音标。
  - 空白输入只提示“请输入英文单词”，不改变队列或答错次数；非空答案忽略首尾空白与英文大小写后与标准单词完全比较，不忽略内部空格或错误字母。
  - 拼写正确时显示“拼写正确”、完整单词与释义，点击“下一个单词”后该词从本轮移出；正确不会增加、减少或重置历史答错次数。
  - 拼写错误时显示“拼写错误，正确答案：<完整单词>”和释义，统一答错次数加 1、最近答错时间更新并重新排到队尾；同一词每次拼错都会累计，直到本轮至少拼对一次。
  - 本轮所有不同单词都拼对后显示“拼写练习完成”及全部单词、释义清单，每个词只列一次，底部“返回练习”。
  - 拼写队列、当前输入和反馈只存在于当前页面内存；退出、强停或页面重建后重新选词开始一轮，已提交的错误次数和最近答错时间保留。
  - 拼写练习不创建或修改主学习活动轮，不改变掌握状态/日期、今日已学、每日已背、完成日期、累计完成天数或连续学习天数；复用统一 `wrong_count` 与 `last_wrong_at`。
- 每日与连续学习：
  - 每日已学数量按“词书 + 设备本地日期”独立统计，只计算当天首次确认知道的不同单词。
  - 当天达到目标，或完成词书最后不足目标的剩余词，即记为当天已背。
  - 连续天数按全局去重完成日期计算，同一天两本词书完成只算一天。
  - 今天未完成但昨天完成时保留已有连续天数。
  - 当天已背后仍可点击“开始学习”继续额外学习，今日已学和连续天数不会重复增加完成次数。
- 已背复习：
  - 当前词书当天已背后，首页在“开始学习”右侧显示“复习”。
  - 复习页列出当前词书全部历史已掌握词，只读查看，不修改掌握状态、答错次数或最近答错时间。
  - 条目显示英文单词、中文释义、“答错 N 次”，有数据时显示音标和词性，缺失字段不显示空标签。
  - 排序规则：答错次数降序 → 最近答错时间降序（空值置后）→ 词书原始顺序升序。
  - 当前词书没有已掌握词时显示“暂无已背单词”。
- 全部功能离线运行，不需要登录或网络，不引入第三方 SDK。

## 暂不包含

- 发音、云同步和多设备同步。
- 自定义导入词书、手动编辑单词或手动重置进度按钮。
- 基于遗忘曲线的长期间隔重复；当前使用“本轮失败重排 + 每日目标”的学习闭环。
- 自定义翻牌、装饰动画；界面使用 Material 3 默认反馈和系统默认转场。

## 技术环境

- 语言：Java（源码/目标兼容级别 11）+ XML
- 应用名称：`CardFlow`，应用内中文名：`词川`
- 包名：`com.example.cardflow`
- 应用版本：`1.3.0`（`versionCode 5`）
- 构建：Gradle Wrapper 9.6.0，Android Gradle Plugin 9.4.1
- Gradle Daemon JVM：25（见 `gradle/gradle-daemon-jvm.properties`）
- Android SDK：compileSdk / targetSdk 37，minSdk 30
- 支持系统：Android 11（API 30）及以上标准 Android 设备；应用不含原生库，同一 APK 可用于 ARM 与 x86_64 设备
- 屏幕方向：手机端六个页面固定竖屏；Android 16 及以上大屏设备或多窗口环境可能忽略应用方向限制，但页面重建与数据恢复规则仍保持有效
- 主题：跟随系统深浅色——系统浅色模式使用 Material 3 Light（`Theme.Material3.Light.NoActionBar`）与中国传统色“景泰蓝青”配色（景泰蓝为主色，月白／雪白为背景与表面）；系统深色模式切换为 Material 3 默认深色（`Theme.Material3.Dark.NoActionBar`），不接入 Material You 动态取色
- 目标模拟器：Pixel 8 / Android API 37.0（extension level 22），x86_64 Google Play 镜像
- 数据库：原生 `SQLiteOpenHelper`，数据库名 `cardflow.db`，当前版本 **4**
- 偏好设置：`SharedPreferences`（`cardflow_prefs`），保存 `onboarding_completed`、`selected_book_code`、`daily_goal`
- 测试：JUnit 4 + AndroidX Instrumentation；没有新增 Robolectric 或第三方测试框架

主要依赖保持精简：AppCompat、Material、ConstraintLayout、Activity；本地单元测试使用 JUnit 4；仪器测试使用 AndroidX Test / Espresso。

## 在 Android Studio 运行

1. 使用 Android Studio 打开项目根目录。
2. 确认已安装 Android SDK Platform 37.0（extension level 22）与对应 Build Tools。
3. 启动 Pixel 8 / API 37 模拟器。
4. 等待 Gradle Sync 完成，选择运行配置 `app`，点击 Run。
5. 首次安装或清除应用数据后，会先看到“正在准备词库…”，随后进入首次引导；词库已准备好时再次启动会直接进入首页。

## 命令行构建、测试与安装（Windows PowerShell）

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

连接并启动 Pixel 8 模拟器后，还可以运行仪器测试（完成后 Gradle 可能卸载调试包，手动演示前重新安装即可）：

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

当前本地自动化规模：

- JUnit：12 个测试类、51 个测试。
- Pixel 8 仪器测试：12 个测试类、35 个测试。
- `RoundCompleteListInstrumentedTest` 在 Pixel 8 上构建 100 条完成记录并验证 ListView 加载、滚动到底与行复用；当前机器一次实测加载耗时约 2.2 秒，无 OOM/崩溃。

Debug APK 位于：

```text
app\build\outputs\apk\debug\app-debug.apk
```

以下 PowerShell 命令使用本机 Android SDK 中的 `adb`：

```powershell
$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
& $adb install -r app\build\outputs\apk\debug\app-debug.apk
& $adb shell am start -n com.example.cardflow/.MainActivity
```

清除应用数据（会清空偏好、学习轮、已掌握记录和每日统计，用于重新演示首次流程）：

```powershell
& $adb shell pm clear com.example.cardflow
& $adb shell am start -n com.example.cardflow/.MainActivity
```

强制停止应用（验证活动轮和偏好持久化时可使用）：

```powershell
& $adb shell am force-stop com.example.cardflow
```

### 发布 APK（Android 11 真机）

面向真机演示的签名 Release APK 通过 [GitHub Releases](https://github.com/CY68GI/CardFlow/releases) 与 [Gitee Releases](https://gitee.com/CY68EWZRY/CardFlow/releases) 发布，文件名为 `CardFlow-v1.3.0.apk`。本项目为课程演示使用调试证书签名，可直接安装但不适合上架应用商店；手机需为 Android 11（API 30）及以上。

下载到电脑后可通过 ADB 安装到已连接的 ARM 真机：

```powershell
$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
& $adb install -r .\CardFlow-v1.3.0.apk
```

## 数据库 v4 与迁移

当前数据库版本为 **4**，只保留新学习模型需要的表：

- `word_books`、`words`：内置词书和词条。
- `word_learning`：每个单词的学习事实，`learned_at IS NOT NULL` 表示已掌握；保存 `learned_at`、`learned_date`、`wrong_count`、`last_wrong_at`。
- `learning_rounds`：学习轮及状态、初始数量、剩余待确认数量和完成时间；部分唯一索引保证每本词书最多一个 `ACTIVE` 轮。
- `learning_round_items`：轮内不同单词、初始位置、`pending_order`、确认状态、本轮答错次数与最近作答时间；主键 `(round_id, word_id)`，同轮 `initial_position`/`pending_order` 唯一。
- `daily_book_stats`：按 `(book_id, study_date)` 保存每日已学不同词数、是否已背、完成时目标与完成时间。

关键事务：

- `recordMistake`：校验活动轮队首后，在同一事务中把词级 `wrong_count` 和本轮答错次数加一、更新最近答错时间，并把 `pending_order` 移到当前最大值之后，形成持久化 FIFO 队尾。
- `confirmKnown`：标记该轮项已确认、减少待确认数；若是首次掌握，则写 `learned_at/learned_date` 并增加当日已学不同词数；最后一项确认后完成活动轮，并在达到目标或词书完成时写入当日完成。
- `reconcileDailyCompletion`：设置页修改每日目标时调用；已完成记录永不被调高目标取消，未完成记录按新目标重新判断。

迁移与重置说明：

- **全新安装**：`onCreate` 只创建 v4 新表并导入内置词书，不再创建 `word_progress`、`study_sessions`、`study_session_words`。
- **v3 → v4**：保留 `word_books`、`words` 和新学习表数据，仅删除上述三张旧表。
- **v2 → v4**：先补建四张新学习表，再删除三张旧表；保留两本词书与词条，旧三档进度和旧会话不迁移。
- 当前版本的 `cardflow_prefs` 偏好独立于数据库；数据库升级保留偏好，`pm clear` 或卸载会同时清空偏好与数据库。
- 演示或测试需要重置时使用 `adb shell pm clear com.example.cardflow`，不需要手工修改 SQLite 文件。

## 词库预处理

规范 JSON 已提交在：

```text
app\src\main\assets\wordbooks\cet4.json
app\src\main\assets\wordbooks\cet6.json
```

普通构建与运行不要求原始 TXT 存在。脚本默认读取 `C:\Download\Download_Temps\CET4_edited.txt` 与 `CET6_edited.txt`，并写入上述 assets 目录：

```powershell
python tools\preprocess_wordbooks.py
```

若原始文件在其他目录，可显式指定：

```powershell
python tools\preprocess_wordbooks.py `
  --cet4 "D:\your-data\CET4_edited.txt" `
  --cet6 "D:\your-data\CET6_edited.txt" `
  --output-dir app\src\main\assets\wordbooks
```

脚本只使用 Python 标准库，会跳过标题/分组行和无效行，保留可选音标与词性，按规范化词头去重并输出统计。最终内置数量为 CET4 4540、CET6 2271。

## 项目结构

```text
app/src/main/java/com/example/cardflow/
  MainActivity.java            首次引导、首页看板、搜索/统计/练习/设置底栏与偏好变更
  WordSearchQuery.java         搜索规范化、通配符转义、匹配与排序规则
  WordSearchRepository.java    当前词书只读搜索与学习状态查询
  WordSearchResultAdapter.java 搜索结果行适配器
  WordSearchItem.java          搜索结果不可变模型
  StatisticsCalculator.java    百分比、七天日期窗口与柱高纯计算规则
  LearningStatisticsRepository.java 当前词书只读统计汇总与七天查询
  LearningStatisticsSnapshot.java   统计不可变快照模型
  DailyLearnedPoint.java       单日已学数量模型
  WrongReviewActivity.java     错词强化复习状态机与完成清单
  PracticeRepository.java      错词/拼写候选查询、计数与统一答错次数原子更新
  WrongReviewSelector.java     已掌握错词纯筛选排序规则
  WrongReviewCandidate.java    错词候选不可变模型
  WordSummaryAdapter.java      单词/释义完成清单适配器
  SpellingPracticeActivity.java 拼写练习状态机、输入判定与完成清单
  SpellingAnswerChecker.java   拼写答案规范化与严格比较
  StudyActivity.java           掌握式学习状态机、保存与活动轮恢复
  RoundCompleteActivity.java   本轮完成清单页面
  ReviewActivity.java          当前词书已背单词只读复习页
  RoundCompleteAdapter.java    完成清单行适配器
  LearnedWordAdapter.java      复习列表行适配器
  AppPreferences.java          cardflow_prefs 偏好封装
  DailyGoalOptions.java        固定每日数量 5..100
  CardFlowDatabaseHelper.java  SQLite v4 建表、v2/v3→v4 升级与词书导入
  LearningRepository.java      活动轮、答错重排、确认掌握、每日统计、看板与复习查询
  MasteryQueue.java            掌握式纯队列状态转换
  LearningQueueEntry.java      队列条目不可变模型
  WrongCountRules.java         统一答错计数规则
  DailyLearningCalculator.java 连续天数、预计天数、目标调整完成规则
  ReviewSort.java              复习排序纯比较器
  LearningRound.java / LearningRoundItem.java / RoundSnapshot.java
  BookLearningSummary.java / TodayBookState.java / DailyBookStats.java / HomeDashboardState.java
  LearnedWordItem.java / Word.java / WordBook.java

app/src/main/res/layout/
  activity_main.xml
  activity_study.xml
  activity_round_complete.xml / activity_round_complete_item.xml
  activity_review.xml / activity_review_word_item.xml
  activity_wrong_review.xml
  activity_spelling_practice.xml

app/src/main/assets/wordbooks/  CET4/CET6 JSON
app/src/test/                   JUnit 4 纯规则测试
app/src/androidTest/            Pixel 8 数据库/完成清单仪器测试
tools/preprocess_wordbooks.py   离线词书预处理
tools/sync_gitee.py             SHA-256 主仓到 SHA-1 Gitee 镜像脚本
openspec/                       有效规格、变更设计与归档记录
```

## Git 与远端同步

- 本地主仓和 GitHub 使用 **SHA-256**，主分支 `main`。
- GitHub 是直接推送远端 `origin`：`git@github.com:CY68GI/CardFlow.git`。
- Gitee 仓库使用 **SHA-1**，不配置成直接 push 远端；`tools/sync_gitee.py` 用 `git fast-export`/`git fast-import` 生成临时 SHA-1 裸仓后推送镜像：`git@gitee.com:CY68EWZRY/CardFlow.git`。
- GitHub 本地提交哈希是 64 位十六进制，Gitee 镜像哈希是 40 位十六进制；两者不同是对象格式差异所致。
- 脚本不使用强制推送，推送后核对远端 `refs/heads/main` 与生成的镜像 SHA-1 一致；SSH 密钥和认证信息只在本机，不写入仓库。

常规提交流程：

```powershell
git status --short
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
git add -A
git commit -m "说明本次改动"
git push origin main
python tools\sync_gitee.py
```

最终核对可分别查看本地、GitHub 和 Gitee 的 `main`：

```powershell
git rev-parse HEAD
git ls-remote origin refs/heads/main
git ls-remote git@gitee.com:CY68EWZRY/CardFlow.git refs/heads/main
```
## 三分钟演示脚本

演示前重新安装并清空数据（如果调试包已安装，可省略 install）：

```powershell
$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
& $adb install -r app\build\outputs\apk\debug\app-debug.apk
& $adb shell pm clear com.example.cardflow
& $adb shell am start -n com.example.cardflow/.MainActivity
```

等待模拟器完成首次词库导入。为了在三分钟内完成一轮，以下演示使用 **CET4 / 每日 5 词**。

1. **0:00–0:30 首次引导与主界面**
   - 指出启动时的“正在准备词库…”。
   - 引导页默认 CET4 / 10；打开每日数量列表，说明只能选择 5、10、20、30、40、50、60、70、80、90、100，选择 **5 词/天**。
   - 确认后展示底栏包含“首页”“搜索”“统计”“练习”“设置”；短暂打开设置页说明可更换词书/每日数量并查看当前词书进度，再回首页。若时间允许，点击“搜索”输入 `abandon`，展示当前词书结果、已掌握/未学习状态与只读查询；点击“统计”展示当前词书概览与 7 天全零柱状图；点击“练习”展示当前词书“暂无错词”的空状态，再回首页。

2. **0:30–1:35 掌握式学习闭环**
   - 点击“开始学习”，本轮初始为 5 个不同未学习词。
   - 第一张 `a`：指出正面只有单词和“认识 / 不认识”，没有释义；该词没有音标，也不显示空标签。
   - 点“认识”展示释义和“确认知道 / 记错了”；点“记错了”，说明答错加 1 并移到本轮队尾。
   - 下一张 `abandon`：展示单词下方的音标；点“不认识”，底部只出现“下一个单词”；点击后答错加 1 并移到队尾。
   - 对 `ability`、`able`、`abnormal` 依次“认识 → 确认知道”，它们从待确认队列移除。
   - 队尾的 `a`、`abandon` 再次出现时仍从“单词 + 音标 + 认识/不认识”正面开始；确认它们后本轮结束。
   - 完成页按初始顺序展示 `a, abandon, ability, able, abnormal` 及全部释义，底部只有“返回首页”；点击返回。

3. **1:35–2:15 每日看板与目标修改**
   - 首页显示 `连续学习 1 天`、`已掌握 5 / 4540`、`预计还需 907 天`、`今日已背`、`今日已学 5 词`；当天已背后“开始学习”仍可用，右侧出现“复习”。可点击底栏“统计”核对同一词书的掌握数、今日状态、连续天数与当天柱值。
   - 可打开设置把每日数量从 5 改为 20，再回首页：当天仍为“今日已背”，预计天数按新目标更新为 227 天，说明已完成日期不会被调高目标取消。
   - 可切换到 CET6 后返回首页：CET6 显示自己的“今日未背”，全局连续天数仍保留，且因 CET6 当天未完成不显示“复习”；再切回 CET4。

4. **2:15–2:50 已背复习**
   - 点击“复习”，顶部显示 `CET4 · 已背 5 词`。
   - 展示当前词书全部已掌握词及单词、音标/词性（存在时）、释义和“答错 N 次”；`a` 与 `abandon` 各答错 1 次，按最近答错时间排在前面，其余按原始顺序。
   - 说明列表只读；点击“返回”回到首页，掌握状态与错误次数未被修改。若时间允许，点击底栏“练习”展示当前词书可复习的 2 个已掌握错词以及拼写练习可练习的 5 个已掌握词；进入错词复习可演示“查看释义 → 又忘了/记住了”，进入拼写练习可演示中文释义隐藏英文答案、输入正确/错误后的反馈与重排，并说明两种练习的答错统一累计但不影响今日已背与掌握状态。

5. **2:50–3:00 技术收口**
   - 总结：学习与答错重排使用 SQLite 单事务保存，每本词书一个活动轮；每日目标 5–100；数据库为 v4；搜索与统计只读，错词强化和拼写练习只更新统一答错次数/最近答错时间且不写主学习轮；完整测试与构建命令可重复执行；GitHub 为 SHA-256 主仓，Gitee 通过脚本镜像 SHA-1。
   - 若时间允许，可补充：设置 100 词目标开始学习会创建 100 个不同未学习词；自动测试已验证 100 条完成清单的加载与滚动性能。

## OpenSpec

项目使用 OpenSpec 记录行为规格、设计、任务和归档：

```powershell
openspec list
openspec list --specs
openspec validate --specs --strict
```

有效规格位于 `openspec/specs/`，各阶段计划及归档记录位于 `openspec/changes/archive/`。最终有效能力包括：

- `app-shell`
- `onboarding-and-settings`
- `wordbook-library`
- `card-study-round`
- `study-progress`
- `daily-learning-dashboard`
- `learned-word-review`

旧 `weak-word-review` 能力已退休，不再作为有效规格维护。

## 许可证

本项目采用 [MIT License](LICENSE) 开源。

你可以自由使用、复制、修改、合并、发布、分发、再许可或销售本软件的副本，但需要保留原版权声明和许可声明。本软件按“现状”提供，不附带任何明示或暗示的担保。

第三方依赖仍遵循其各自的许可证。
