# Design

## Context

`01-cardflow-foundation` 完成后，应用已有 `CardFlow` 启动名、“词川”首页外壳和可用的 Git 基线。原始数据位于项目外的 `C:\Download\Download_Temps`，其中 `CET4_edited.txt` 与 `CET6_edited.txt` 为 UTF-8 文本：CET4 含标题行和字母分组行，部分词条没有音标；CET6 基本逐行排列。数据只在开发阶段读取，APK 运行时不访问该目录。实现需满足 `specs/wordbook-library/spec.md`。

## Goals / Non-Goals

**Goals:**

- 把两个原始文本转换为结构统一、可审阅、可重复生成的 JSON 资源。
- 在首次启动时用单次事务完成词书导入，并让首页可靠展示、切换和记住词书。
- 继续使用 Java + XML 与少量原生 Android API，让初学者能解释每个类的作用。

**Non-Goals:**

- 不导入其余 11 个词库，不在运行时解析 TXT，不允许用户导入自定义文件。
- 不创建学习记录、会话表或待加强逻辑，这些分别由后续计划处理。
- 不使用 Room、网络下载或云端词库。

## Decisions

### 1. 离线预处理并提交生成后的 JSON 资源

- 在仓库的 `tools/` 中提供一个仅开发时运行的小型 Python 预处理脚本，接收两个源文件路径，生成 `app/src/main/assets/wordbooks/cet4.json` 与 `cet6.json`。
- 每个 JSON 词书包含 `code`、`name` 和 `words`；每个单词对象固定包含 `word`、`phonetic`、`partOfSpeech`、`meaning`、`sourceOrder`。源文件缺失音标或词性时保存为空字符串，缺失中文释义的标题/分组行直接跳过。
- 解析时保留原始顺序，按小写去空白后的词头在每个词书内去重；重复词头保留首次出现的有效词条，脚本输出导入/跳过数量供人工核对。生成结果纳入 Git，因此其他组员构建项目不依赖 `C:\Download` 是否存在。
- 脚本检查每个保留词条至少有英文词头和中文释义，并对行数、去重数、空字段数量和抽样词条输出摘要；JSON 使用 UTF-8 无 BOM。
- 选择“离线脚本 + 静态资源”而不是运行时解析，是因为原始格式差异主要在开发阶段解决，运行时只处理已经验证过的固定格式。

### 2. 使用 `SQLiteOpenHelper` 和稳定的词书/单词表

- 使用原生 `SQLiteOpenHelper`，数据库名 `cardflow.db`，初始版本为 1；不引入 Room 依赖。
- 表 `word_books` 保存 `_id`、`code`（`cet4`/`cet6`）、`name` 和 `sort_order`；表 `words` 保存 `_id`、`book_id`、`word`、`normalized_word`、`phonetic`、`part_of_speech`、`meaning`、`source_order`，并约束同一词书内 `normalized_word` 唯一。
- 数据库首次创建时开启外键，在同一事务中写入两本词书及全部词条；任一 JSON 无法读取、解析或插入失败时让整个创建事务回滚并上报错误，避免留下半本词书。下一次启动会重新尝试创建。
- 词书的 `code` 作为稳定业务标识；`SharedPreferences` 只保存当前选中的 `code`，不保存数据库自增 `_id`。

### 3. 后台准备数据，主线程只更新界面

- `MainActivity` 用显式状态区分“准备中”“可用”“失败”。`onCreate` 中通过单线程 `ExecutorService` 打开数据库、读取两个词书及 `COUNT(*)`，完成后用主线程 `Handler` 更新界面；Activity 销毁后不再把结果写回旧界面。
- `SharedPreferences` 使用独立文件 `cardflow_prefs` 和键 `selected_book_code`，默认值为 `cet4`；读取到不存在的 code 时回退到 CET4。
- 失败状态显示可读错误说明且不展示任何可学习入口；由于失败时数据库创建事务已回滚，用户重新启动应用即可重试。

### 4. 首页采用简单的单选控件与文本状态

- 使用 XML 中的 `RadioGroup` 放置 `CET4`、`CET6` 两个 `RadioButton`，旁边或下方显示各自实际词条数量；这是两个固定选项最简单、最易解释的选择控件。
- 选择变化时立即更新 `SharedPreferences` 并刷新当前状态。此时不创建“开始学习”按钮；该入口由 `03-card-study-round` 在词书准备成功后添加，避免出现无响应的占位控件。
- 准备中显示 `ProgressBar` 与“正在准备词库…”，失败显示错误文本，成功显示词书区域。全部文案放入 `strings.xml`。

## Risks / Trade-offs

- [原始词库正则漏解析或把标题误当单词] → 预处理脚本只接受含中文释义的候选行并输出统计和抽样；实现时对照 CET4/CET6 首尾与特殊行人工抽查，生成后的数量写入任务验证记录。
- [首次导入 6000 余条数据阻塞界面] → 全程放在单线程执行器与单个数据库事务中，主线程仅显示准备中状态和接收最终结果。
- [应用升级后重复导入或丢失数据] → 只在数据库首次创建时读取 assets；后续计划通过提升数据库版本和 `onUpgrade` 增表，不清空已有词书。
- [生成数据较大导致仓库膨胀] → 只提交清洗后的两个 JSON，不提交原始 13 个文本；JSON 规模仍适合课程仓库。
- [开发机已有不完整旧数据库] → 开发阶段遇到 schema/数据变化时清理测试应用数据后重装；正式升级由数据库版本管理。

## Migration Plan

1. 先运行脚本生成并检查两个 JSON，再加入 assets 与数据库代码。
2. 全新安装/清除应用数据后验证首次导入与数量；之后升级安装验证不会重复插入。
3. 若资源格式需调整，修改脚本并重新生成、提升相关校验记录；未发布前可通过清除应用数据重建，发布后只使用非破坏性 `onUpgrade`。