# Tasks

## 1. 词库预处理与资源

- [x] 1.1 新增 `tools/preprocess_wordbooks.py`，读取 `C:\Download\Download_Temps\CET4_edited.txt` 与 `CET6_edited.txt`，跳过标题/分组行、保留可选音标与词性、按规范化词头保留首次词条并写出 UTF-8 JSON；运行脚本并用其摘要核对两本词书均大于 0 条、含中文释义、原始顺序保留且重复词头不再输出
- [x] 1.2 生成并检查 `app/src/main/assets/wordbooks/cet4.json`、`cet6.json`，确认每项字段为 `word/phonetic/partOfSpeech/meaning/sourceOrder`，抽查首尾及至少一个无音标词条，确保没有把 `A`、`大学英语四级大纲单词表` 等标题写为单词；验证脚本对错误输入路径返回非零退出码

## 2. 数据库与首次导入

- [x] 2.1 实现基于 `SQLiteOpenHelper` 的 `cardflow.db` v1，创建 `word_books` 与 `words` 表及唯一/外键约束，并在首次创建的单个事务中读取两个 JSON 导入全部词书和词条；清除应用数据后首次打开，核对每本词书记录数与其 JSON 词条数一致且无重复 `normalized_word`
- [x] 2.2 实现首次导入失败时整事务回滚并把错误交给界面，成功时统计两本词书数量；通过临时缺失/损坏测试资源和正常资源分别验证失败后不留下半本可学习词书、恢复资源并重新启动可重新导入成功
- [x] 2.3 在 `MainActivity` 中用单线程执行器与主线程回调加载数据库状态，界面提供“准备中”“可用”“失败”三种可见状态；用空数据首次启动确认准备中状态可见、完成显示词书、工作线程异常时显示失败文案且不崩溃

## 3. 首页选择与验证

- [x] 3.1 更新 `activity_main.xml` 和 `MainActivity.java`：使用 `RadioGroup` 显示 CET4、CET6 及各自实际数量，无保存选择时默认选中 CET4；在模拟器验证准备完成后两本词书和数量均可见且 CET4 被选中
- [x] 3.2 将选择写入 `SharedPreferences` 的 `cardflow_prefs/selected_book_code`，读取无效值时回退 `cet4`；在模拟器切换 CET6 后强停并重开，确认仍选中 CET6 且数量对应 CET6，再清除应用数据确认恢复默认 CET4
- [ ] 3.3 在 Pixel 8 / API 37 模拟器完成首次安装、失败状态检查、双词书切换与重启恢复走查，运行 `gradlew.bat assembleDebug`，提交本计划改动并推送到 GitHub `origin main`，再运行 `python tools/sync_gitee.py` 更新 Gitee 镜像；核对工作区干净、GitHub HEAD 等于本地 SHA-256 且 Gitee 等于脚本输出的 SHA-1 镜像

## Workflow follow-up

- 验证、GitHub 推送和 Gitee 镜像同步完成后，归档 `02-wordbooks-and-data`，再开始 `03-card-study-round` 的 apply 流程。