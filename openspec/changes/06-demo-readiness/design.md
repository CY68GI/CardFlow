# Design

## Context

完成 `05-weak-word-review` 后功能范围已经冻结：CardFlow 可在 Pixel 8 / API 37 模拟器导入 CET4/CET6、完成 10 词一轮、保存并续学、查看待加强并优先复习。本计划不新增行为或数据库结构，只验证这些行为、修复阻塞缺陷、编写可复现文档并同步 GitHub 主仓与 Gitee 镜像。由于没有 spec 级行为变化，`.openspec.yaml` 已设置 `skip_specs: true`。

## Goals / Non-Goals

**Goals:**

- 用本地 JUnit 覆盖最容易出错的纯规则，用目标模拟器覆盖数据库、页面跳转、生命周期与演示流程。
- 提供一份组员和老师都能照着执行的 `README.md` 与短演示脚本。
- 确保本地 SHA-256 `main` 与 GitHub `origin` 指向同一提交，并用镜像脚本生成对应的 SHA-1 Gitee 历史；接受两边哈希因对象格式不同而不同。

**Non-Goals:**

- 不添加登录、发音、搜索、统计图、每日目标、重置进度、云同步或设置页。
- 不为了“更高级”重写为 Room、ViewModel、Compose 或新增第三方依赖。
- 不保证与 Pixel 8 / API 37 之外设备的兼容性测试覆盖。

## Decisions

### 1. 自动化测试只覆盖纯规则，避免引入额外测试框架

- 用现有 JUnit 4 为 `StudyQueuePolicy` 的输入/输出编写本地单元测试：待加强优先顺序、超过 10 个截断、不足用未学习补齐、只有待加强、只有新词、两者皆空、不重复与不包含已认识。
- 为状态计数/轮次评价的纯逻辑补测试，确保“不认识 + 模糊 + 认识 = 总数”、同一轮单词不重复、重复提交只计数一次，以及“认识”使单词离开待加强。
- 不新增 Robolectric/Espresso 扩展。SQLite 事务、Activity Intent 和真实生命周期通过模拟器走查验证；`gradlew.bat testDebugUnitTest` 与 `assembleDebug` 作为每次提交前的命令检查。

### 2. 在目标 AVD 上按固定脚本做端到端走查

- 使用用户提供的 Pixel 8 / API 37 配置，先卸载旧测试包或清除应用数据，得到干净首次启动状态。
- 走查顺序：首次准备与默认 CET4 -> 切换 CET6 并重启 -> 开始一轮且抽查正面/答案隐藏 -> 混合选择三类评价 -> 中途返回首页 -> 强制停止并重开 -> 从同一张继续 -> 完成并核对结果页 -> 查看待加强列表与数量 -> 开始下一轮确认待加强先出现 -> 将待加强词评为“认识”并确认移出。
- 每个失败都记录操作步骤、期望、实际和是否可稳定复现。只修复违反现有 proposal/spec/design 的缺陷；若属于新功能想法，记录下来但不在本计划实现。

### 3. README 以“新组员能运行、老师能演示”为组织方式

- 根目录 `README.md` 包含：项目名称 CardFlow/词川、作业目标、当前功能范围、明确暂不做的功能、Java + XML + SQLite 技术栈、SDK/AGP/Gradle/JDK 环境、Pixel 8 / API 37 AVD 说明。
- 给出实际验证过的构建、测试、安装命令（Windows 下 `gradlew.bat assembleDebug`、`gradlew.bat testDebugUnitTest`、`adb install -r ...`），以及 Android Studio 运行入口和词库预处理脚本的可选用法。
- 记录远端：`origin` GitHub 是唯一直接推送远端，Gitee 由 `python tools/sync_gitee.py` 镜像；给出每阶段提交、`git push origin main`、运行镜像脚本及分别核对哈希的流程，不写入任何密钥或私人认证信息。
- 增加“三分钟演示建议”：展示词书、完成或续学一轮、查看结果与待加强；由于每轮 10 词，演示时可快速对前几张给出不同评价以保证能在短时间内走到总结。

### 4. 收口提交与 Gitee 镜像同步使用可核对步骤

- 最终检查顺序：`git status --short` 无意外文件 -> `git diff --check` -> `gradlew.bat testDebugUnitTest` -> `gradlew.bat assembleDebug` -> 模拟器走查通过 -> README 与当前行为一致。
- 提交信息按计划范围保持单一，例如 `docs: finalize demo readiness` 或针对修复的 `fix: ...`；最终推送 `origin main` 并运行 `python tools/sync_gitee.py`；GitHub 哈希与本地 64 位 `HEAD` 一致，Gitee 哈希与脚本报告的 40 位镜像 SHA-1 一致。
- 如 GitHub 非快进，先拉取并核对提交再合并/变基；镜像脚本对 Gitee 不强制推送，发生非快进时先检查镜像历史。任一远端不可用时保留另一侧结果，并在交付说明中明确未同步的远端及错误。

## Risks / Trade-offs

- [开发过程中的旧数据使走查结果不可信] → 正式走查前清除应用数据/卸载重装，并按首次启动重新导入，避免沿用开发期损坏的数据库。
- [规则测试通过但真实页面/数据库仍失败] → 自动化只负责纯逻辑，必须完成完整的模拟器脚本；不使用“仅构建成功”替代端到端验收。
- [修复过程中悄悄扩大功能范围] → 每个修复先对应一条现有规格或明确缺陷；没有对应规格的新想法只记录，不纳入本次提交。
- [README 命令在组员环境不可复现] → 所有命令在最终工作区实际运行一次，注明 Windows 与 Android Studio 操作；生成词库已纳入仓库，因此不要求组员拥有 `C:\Download\Download_Temps`。
- [GitHub 与 Gitee 权限或网络状态不同] → 分别检查 GitHub push/远端 HEAD 与镜像脚本的 Gitee 推送结果；认证问题只影响对应远端，不在仓库写入凭据，也不掩盖失败。

## Migration Plan

1. 先补纯逻辑测试并运行，再执行一次干净安装的模拟器端到端走查。
2. 按严重度修复阻塞与规格偏差，每修一项重跑受影响命令和关键路径。
3. 编写并核对 README，完成最终测试、提交、GitHub 推送与 Gitee 镜像同步；若需回退，只回退对应普通提交，不改写已推送历史。