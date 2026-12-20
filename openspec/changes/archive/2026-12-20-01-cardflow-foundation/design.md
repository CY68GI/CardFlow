# Design

## Context

CardFlow 当前是 Android Studio 生成的空壳工程：包名为 `com.example.cardflow`，使用 Java 与 XML、Material 3 DayNight 主题、Gradle 9.6、AGP 9.4.1，`compileSdk/targetSdk` 为 37，`minSdk` 为 34。根目录已有 `.gitignore`，`app/.gitignore` 忽略模块构建目录。远端协议协商显示 GitHub 空仓库使用 SHA-256，Gitee 空仓库使用 SHA-1；两者都尚无提交。设计需遵守 `proposal.md` 与 `specs/app-shell/spec.md`。

## Goals / Non-Goals

**Goals:**

- 建立一个可在 Pixel 8 / API 37 模拟器构建、安装、启动的干净基线。
- 以 SHA-256 本地 `main` 主仓跟踪 GitHub `origin`，每次阶段完成可稳定推送。
- 通过确定性转换把同一文件历史镜像到 SHA-1 Gitee，主仓不配置易误用的直接 `gitee` push 远端。
- 固定启动器名称 `CardFlow` 与首页内部名称“词川”，但不改变包名和工程配置。

**Non-Goals:**

- 不要求 GitHub 与 Gitee 的提交哈希相同；不同对象格式必然产生不同的 64 位/40 位哈希。
- 不在本计划实现 Android 词库、数据库或学习页面。
- 不设计自定义主题色体系、图标重绘、3D 动画或第三方 UI 库。
- 不引入多模块、依赖注入、Compose 或 MVVM。

## Decisions

### 1. 本地主仓与 GitHub 使用 SHA-256

- 删除当前尚未推送的临时 SHA-1 `.git`，在工作区以 `git init --object-format=sha256 -b main` 建立正式本地主仓；文件内容不变。
- 主仓只配置 `origin = git@github.com:CY68GI/CardFlow.git`。阶段提交先落在本地 `main`，再执行 `git push -u origin main`。
- GitHub 远端协议能力为 `object-format=sha256`，主仓可直接推送；远端提交哈希应与本地 64 位 `HEAD` 完全一致。
- 不把 `gitee` 加为主仓远端，避免组员误执行 `git push gitee` 再次遇到格式不兼容错误。

### 2. Gitee 通过临时 SHA-1 裸仓做确定性镜像

- 新增 `tools/sync_gitee.py`，仅使用 Python 标准库。默认目标为 `git@gitee.com:CY68EWZRY/CardFlow.git`，也可用 `--remote` 或环境变量 `GITEE_URL` 指向测试裸仓。
- 脚本先校验当前仓库 `git rev-parse --show-object-format=storage` 为 `sha256` 且本地存在 `refs/heads/main`，然后在系统临时目录初始化 `--bare --object-format=sha1` 镜像仓。
- 通过二进制管道运行主仓的 `git fast-export refs/heads/main`，把流交给镜像仓的 `git --git-dir=<mirror> fast-import --quiet`；随后从镜像仓执行 `git push <remote> refs/heads/main:refs/heads/main`，不启用强制推送。
- 镜像转换保留提交作者、提交者、时间、消息、树内容和分支历史；转换不改变主仓任何对象。相同主仓历史重复转换得到相同 SHA-1，新增提交后转换结果应为前一次的 fast-forward。
- 脚本成功推送后读取 Gitee 的 `refs/heads/main`，确认它等于临时镜像仓的 SHA-1，并分别打印主仓 SHA-256 与 Gitee SHA-1，明确提示两种哈希预期不同。
- 选择 fast-export/fast-import 而不是维护第二个工作区，是因为它只读取已提交历史、无需手工复制文件，也不会让两个工作区的未提交修改互相污染。

### 3. 保留模板身份，仅通过资源区分两个名称

- `namespace`、`applicationId`、Java 包名继续保持 `com.example.cardflow`。
- `strings.xml` 中 `app_name` 保持 `CardFlow`，新增 `home_brand_name` 为“词川”；首页布局引用 `home_brand_name`，不把中文名硬编码进 Java。
- 启动器名称由 `@string/app_name` 提供，因此系统层显示 `CardFlow`；应用内部展示中文品牌“词川”。

### 4. 首页采用单个 Activity 的最小 XML 外壳

- 继续使用 `MainActivity` 作为唯一 launcher Activity，保留现有的 Edge-to-edge 系统栏处理。
- 将 Hello World 内容替换为一个居中的纵向布局：主标题“词川”、辅助说明 `CardFlow`；不创建额外导航或空按钮。
- 这是后续首页的占位外壳，`02-wordbooks-and-data` 会在同一布局中补充词书选择区域，不改变入口 Activity。
- 使用现有 Material 3 DayNight 主题和 XML 控件，不新增依赖，也不定制页面转场。

### 5. 先验证构建与镜像，再建立正式基线和推送

- 正式 SHA-256 提交前运行 `gradlew.bat assembleDebug`，并在 Pixel 8 / API 37 模拟器确认 `CardFlow`/“词川”首页正常。
- 提交前用 `git status --short --ignored` 检查 `local.properties`、`.gradle`、`.idea/` 和构建产物未进入暂存区，并在提交后用 `git show --stat --oneline HEAD` 复核。
- 先用脚本把主仓历史推送到系统临时目录中的本地 SHA-1 裸仓，确认主仓 SHA-256 与镜像 SHA-1 可重复且第二次为 fast-forward；再推送 GitHub，最后运行脚本同步 Gitee 并核对远端引用。
- 首次正式提交包含 Android 工程、忽略规则、OpenSpec 规划文件、`tools/sync_gitee.py` 与本计划的任务状态。

## Risks / Trade-offs

- [GitHub 与 Gitee 哈希不同被误认为同步失败] → 文档和脚本输出明确区分 64 位 SHA-256 主仓哈希与 40 位 SHA-1 镜像哈希，按各自远端实际引用校验。
- [fast-export 丢失特殊 Git 功能] → 当前仓库只有普通提交、无子模块、LFS 或签名标签；脚本限定用于本项目当前线性历史，若未来引入这些功能需重新评估镜像流程。
- [镜像脚本依赖 Python] → 使用环境已有 Python 3，仅依赖标准库；`02-wordbooks-and-data` 的词库预处理也将使用 Python，README 在收口计划中记录命令。
- [Gitee 远端历史分叉导致覆盖] → 脚本不强制推送；非快进时返回错误，要求人工检查远端，不静默重写备份历史。
- [误在主仓直接推送 Gitee] → 主仓不配置 `gitee` 远端，只保留 `origin`，统一使用镜像脚本。
- [SSH 认证或网络阻止推送] → GitHub 与 Gitee 分开验证错误；只修复 SSH key/主机信任配置，不把令牌、私钥或密码写入仓库或文档。
- [首次提交误带构建缓存或本机配置] → 暂存前后检查 `git status`、`git diff --cached --check` 与 `git show --name-only`，不使用 `git add -f` 添加忽略文件。

## Migration Plan

1. 保留当前已完成并通过模拟器验证的工作区文件；当前临时 SHA-1 `.git` 没有远端历史，可安全替换为正式 SHA-256 主仓。
2. 更新计划与镜像脚本，重新以 SHA-256 初始化 `main`、配置唯一 `origin`，创建正式基线提交。
3. 先向本地测试裸仓验证镜像确定性，再推送 GitHub；运行 `python tools/sync_gitee.py` 推送 Gitee 并核对两套哈希。
4. 后续每个小计划只向 `origin main` 提交和推送，随后运行同一镜像脚本同步 Gitee；若需回退，使用普通新提交，不改写已推送历史。