# Proposal

## Why

提供的 13 个原始词库格式不一致，不能直接在界面中稳定使用；第一版只需要 CET4 与 CET6 两个词书。应用需要把原始文本转成统一、可重复导入的数据，并让用户能在首页看到和切换词书。

## What Changes

- 从 `CET4_edited.txt` 和 `CET6_edited.txt` 清洗并规范化出单词、音标、词性和中文释义，生成随 APK 打包的静态资源。
- 首次启动时在事务中把两个词书导入 SQLite，避免每次打开应用都解析文本。
- 首页展示 CET4、CET6、当前选中的词书及实际导入的词条数量，并允许用户切换。
- 使用 `SharedPreferences` 保存当前词书选择，重新启动后继续显示上一次选择。
- 提供词库准备中、准备失败等技术状态，保证数据未就绪时不会进入学习流程。

## Capabilities

### New Capabilities

- `wordbook-library`: 管理内置 CET4/CET6 词书的首次导入、展示、选择和选择状态保存。

### Modified Capabilities

- 无。

## Impact

- 新增词库预处理产物到 `app/src/main/assets/`，新增 SQLite 建库/导入代码和首页词书界面。
- 修改 `MainActivity.java`、首页 XML、资源文件以及必要的数据库辅助类。
- 原始 `C:\Download\Download_Temps` 文件不参与 APK 运行时读取，仅作为离线清洗来源。
- 依赖 `01-cardflow-foundation` 的工程与版本控制基线。