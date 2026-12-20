# Tasks

## 1. 主仓格式与版本基线

- [x] 1.1 运行 `gradlew.bat assembleDebug` 验证模板在 API 37 工具链下可构建，并确认生成 `app/build/outputs/apk/debug/app-debug.apk`；若失败，先修复本机构建配置，不把机器路径加入仓库
- [x] 1.2 删除尚未推送的临时 SHA-1 `.git`，执行 `git init --object-format=sha256 -b main`，只配置 `origin` 为 `git@github.com:CY68GI/CardFlow.git`；用 `git rev-parse --show-object-format=storage` 确认 `sha256`，并用 `git remote -v` 确认不存在直接 `gitee` 远端
- [x] 1.3 用 `git status --short --ignored` 核对 `local.properties`、`.gradle`、`.idea/` 中机器相关文件及 `build/` 产物不会被提交，并确认现有 OpenSpec 规划文件处于待提交列表

## 2. 应用外壳与品牌

- [x] 2.1 在 `strings.xml` 中保留 `app_name=CardFlow`，新增 `home_brand_name=词川`；将 `activity_main.xml` 改为展示“词川”和 `CardFlow` 的最简纵向首页外壳，并保持 `MainActivity` 为 launcher 入口；验证资源无硬编码且项目可编译
- [x] 2.2 保持现有 Material 3 DayNight 主题、Edge-to-edge 系统栏处理和默认转场，不添加动画或依赖；运行 `gradlew.bat assembleDebug` 并在 Pixel 8 / API 37 模拟器安装启动，确认启动器名称为 `CardFlow`、首页可见“词川”且无崩溃

## 3. Gitee 镜像与基线推送

- [x] 3.1 新增仅依赖 Python 标准库的 `tools/sync_gitee.py`：校验主仓为 SHA-256、导出 `main` 到临时 SHA-1 裸仓、快速导入后推送到指定 Gitee 地址并核对远端 SHA-1；用 `--help` 和本地临时 SHA-1 裸仓验证成功路径，确认相同历史二次转换哈希一致、新增提交后转换可 fast-forward
- [x] 3.2 运行 `git diff --check` 与 `git status --short`，暂存工程、忽略规则、OpenSpec 规划与镜像脚本并创建 SHA-256 基线提交；用 `git show --stat --oneline HEAD` 确认不含 `local.properties`、`.gradle/`、`.idea/` 或 `build/` 产物，并确认本地 `HEAD` 为 64 位 SHA-256
- [x] 3.3 执行 `git push -u origin main`，运行 `python tools/sync_gitee.py` 同步 Gitee；用 `git ls-remote origin refs/heads/main` 确认 GitHub 哈希等于本地 SHA-256 `HEAD`，确认 Gitee 哈希等于脚本报告的 40 位镜像 SHA-1，并再次运行脚本确认相同主仓历史生成同一镜像哈希且同步成功

## Workflow follow-up

- 模拟器验证、GitHub 主仓推送和 Gitee 镜像同步完成后，归档 `01-cardflow-foundation`，再开始 `02-wordbooks-and-data` 的 apply 流程。