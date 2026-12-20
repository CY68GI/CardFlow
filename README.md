# CardFlow / 词川

CardFlow 是一个使用 **Java + XML** 开发的本地单词闪卡背诵器，应用内展示中文名“词川”。项目用于期末小组作业，目标是完成一个稳定、可演示、可解释的背词闭环：选择词书、翻看卡片答案、提交三档评价、保存与继续学习、查看待加强词并优先复习。

## 当前功能

- 内置两本离线词书：
  - CET4：4540 个有效词条
  - CET6：2271 个有效词条
- 首次启动自动准备词库并显示数量；首次选择默认为 CET4，切换选择会被保存。
- 每轮最多 10 个不重复单词；先显示英文正面，点击“显示答案”后显示释义及非空音标、词性。
- 三档评价：“不认识”“模糊”“认识”；评价立即写入本地 SQLite。
- 自动记录本轮队列、当前位置和已提交评价；返回首页、关闭应用或强制停止后可以继续同一轮。
- 首页显示当前词书的已认识、待加强、未学习数量。
- 待加强页汇总“模糊”和“不认识”单词，按“不认识优先、同状态保持词书原始顺序”展示。
- 新学习轮优先安排待加强词，不足 10 个时按原始顺序用未学习词补足；“认识”单词不进入自动队列。
- 全部功能离线运行，不需要登录或网络。

## 暂不包含

- 发音、搜索、统计图、每日目标、连续学习天数。
- 登录、云同步、多设备同步。
- 自定义导入词书、手动编辑待加强词。
- 按日期计算的完整间隔重复算法。
- 设置页、重置进度、复杂动画。

界面保持初学者项目风格：标准 Activity、XML 布局、Material 3 默认主题、默认控件反馈和系统转场。

## 技术环境

- 语言：Java（源码兼容级别 11）+ XML
- 包名：`com.example.cardflow`
- 构建：Gradle 9.6，Android Gradle Plugin 9.4.1
- Android SDK：compileSdk / targetSdk 37，minSdk 34
- Gradle daemon JDK：25（见 `gradle/gradle-daemon-jvm.properties`）
- 数据库：原生 `SQLiteOpenHelper`，数据库名为 `cardflow.db`，当前版本 2
- 偏好设置：`SharedPreferences`（`cardflow_prefs`）
- 目标模拟器：Pixel 8 / Android API 37.0（extension level 22），x86_64 Google Play 镜像

依赖保持精简，主要使用 AppCompat、Material、ConstraintLayout、Activity 和 JUnit 4。

## 在 Android Studio 运行

1. 使用 Android Studio 打开项目根目录。
2. 确认已安装 Android SDK Platform 37.0（extension level 22）和对应 Build Tools。
3. 选择 Pixel 8 / API 37 模拟器并启动。
4. 等待 Gradle Sync 完成，选择运行配置 `app`，点击 Run。
5. 首次启动会显示“正在准备词库…”，模拟器上可能需要十几秒；完成后显示 CET4、CET6 及词条数量。

## 命令行构建与测试（Windows PowerShell）

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

Debug APK 位于：

```text
app\build\outputs\apk\debug\app-debug.apk
```

安装并启动（要求 `adb` 在 PATH 中，且模拟器已运行）：

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.example.cardflow/.MainActivity
```

当前本地 JUnit 共 19 个测试，覆盖队列优先级、10 词上限、待加强/未学习补足、去重、评价锁、计数一致性及最新状态转换。

## 词库预处理

生成的规范 JSON 已提交在：

```text
app\src\main\assets\wordbooks\cet4.json
app\src\main\assets\wordbooks\cet6.json
```

普通构建不要求原始 TXT 文件存在。若要重新从原始词库生成，可运行：

```powershell
$cet4 = "D:\your-data\CET4_edited.txt"
$cet6 = "D:\your-data\CET6_edited.txt"
python tools\preprocess_wordbooks.py `
  --cet4 $cet4 `
  --cet6 $cet6 `
  --output-dir app\src\main\assets\wordbooks
```

脚本会跳过标题/分组行、保留可选音标和词性、按规范化词头保留首次词条并输出统计。当前脚本只使用 Python 标准库。

## 项目结构

```text
app/src/main/java/com/example/cardflow/
  MainActivity.java            首页、词书选择、进度与学习入口
  StudyActivity.java           学习卡片、答案显隐、评价保存
  SummaryActivity.java         本轮结果统计
  WeakWordsActivity.java       待加强列表
  CardFlowDatabaseHelper.java  SQLite v2、词书导入、会话与进度事务
  StudyQueuePolicy.java        10 词队列与待加强优先规则
  StudySession.java            会话快照模型
  BookProgress.java            首页进度模型
  WeakWord.java / WeakWordAdapter.java
  Word.java / WordBook.java / Rating.java / StudyRound.java

app/src/main/assets/wordbooks/  内置 CET4/CET6 JSON
app/src/test/                   JUnit 4 纯规则测试
tools/preprocess_wordbooks.py   词库离线预处理
tools/sync_gitee.py             主仓到 Gitee 的 SHA-1 镜像脚本
openspec/                       规格、设计与归档记录
```

## 数据库概览

数据库版本为 2，包含：

- `word_books`、`words`：词书与词条。
- `word_progress`：每个单词最新状态（`KNOWN` / `UNCLEAR` / `UNKNOWN`）与更新时间。
- `study_sessions`：学习轮、词书、状态、当前位置与完成时间；部分唯一索引保证每本词书最多一个 `ACTIVE` 会话。
- `study_session_words`：有序队列及每张卡片的评价。

提交评价时，本轮 rating、单词进度、会话当前位置与最后一词的 `COMPLETED` 标记在同一 SQLite 事务中更新；失败时整笔回滚。

## Git 与远端同步

- 本地主仓库使用 **SHA-256**，主分支为 `main`。
- GitHub 是唯一直接推送远端 `origin`：`git@github.com:CY68GI/CardFlow.git`。
- Gitee 空仓库只支持 SHA-1，不配置为直接 push 远端；使用脚本转换为临时 SHA-1 裸仓后镜像推送：`git@gitee.com:CY68EWZRY/CardFlow.git`。
- GitHub 提交哈希是 64 位十六进制，Gitee 镜像哈希是 40 位十六进制；两者不同是对象格式不同导致的预期结果。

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

`sync_gitee.py` 默认推送 Gitee；也可用 `--remote` 指向本地测试裸仓。脚本不使用强制推送，并在推送后核对 Gitee 的 `refs/heads/main` 与生成的 SHA-1 镜像一致。SSH 密钥和认证信息只保留在本机，不写入仓库。

## 三分钟演示建议

演示前可清除测试数据，展示完整首次流程：

```powershell
adb shell pm clear com.example.cardflow
```

1. **0:00–0:30 词书与初始状态**：启动应用，指出首次准备状态、CET4 默认选中、CET4 4540 与 CET6 2271；切换到 CET6 再切回，展示选择持久化。
2. **0:30–1:15 一轮卡片**：在 CET4 点击“开始学习”，指出正面只显示单词与进度；点击“显示答案”，展示释义和可选音标/词性；对前几张分别选择“不认识”“模糊”“认识”，演示快速点击不会重复计数。
3. **1:15–1:50 中断与续学**：在未完成时返回首页，展示“已认识 / 待加强 / 未学习”和“继续学习（第 X / 10 张）”；强制停止并重开，继续同一张卡片。
4. **1:50–2:20 结果页**：快速完成剩余卡片，展示结果页总数和三类数量；点击返回首页。
5. **2:20–2:50 待加强闭环**：打开“待加强列表（N）”，展示排序和空字段隐藏；开始下一轮，指出待加强词排在新词前；把“不认识”重评为“认识”，返回首页展示已认识加一、待加强减一且列表移除。
6. **2:50–3:00 技术收口**：说明 SQLite 单事务保存、活动轮唯一索引、GitHub SHA-256 主仓与 Gitee SHA-1 镜像流程。

## OpenSpec

项目使用 OpenSpec 记录规格与分阶段计划。开发时可查看：

```powershell
openspec list
openspec list --specs
```

已完成计划归档在 `openspec/changes/archive/`，当前有效规格位于 `openspec/specs/`。