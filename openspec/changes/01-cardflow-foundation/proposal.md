# Proposal

## Why

CardFlow 目前只是一个没有本地 Git 仓库的 Android Studio 模板，无法追踪改动或同步到 GitHub、Gitee。远端核查发现 GitHub 空仓库使用 SHA-256，而 Gitee 空仓库使用 SHA-1；Git 2.56 尚不支持同一本地仓库直接兼容两种哈希格式。因此先建立 GitHub SHA-256 主仓与可重复的 Gitee SHA-1 镜像流程，并完成可运行基线。

## What Changes

- 在项目根目录建立使用 `main` 分支的 SHA-256 主仓库，只将 GitHub 配置为 `origin` 并完成首个基线提交。
- 新增标准库 Python 脚本 `tools/sync_gitee.py`，通过 `git fast-export` 与 SHA-1 裸仓中的 `git fast-import` 生成确定性的 Gitee 镜像提交并推送。
- 保持 `CardFlow` 为启动器中的应用名称，在应用首页展示中文名“词川”。
- 将模板的 Hello World 页面收敛为最小的首页外壳，作为后续词书功能的入口。
- 保留现有包名、Java + XML、Material 3 DayNight 主题和 API 37 工程配置，不加入自定义动画或第三方依赖。
- 在模拟器上确认基线可构建、安装和启动，并分别验证 GitHub 主仓推送与 Gitee 镜像同步。

## Capabilities

### New Capabilities

- `app-shell`: 定义应用启动标识、首页“词川”展示以及默认主题/动画基线。

### Modified Capabilities

- 无。

## Impact

- 影响 `MainActivity.java`、`activity_main.xml`、`strings.xml`、主题资源和项目版本控制配置。
- 新增 SHA-256 本地 Git 历史、GitHub `origin` 远端以及 `tools/sync_gitee.py` 镜像脚本；不把 Gitee 配置为主仓的直接推送远端。
- GitHub 与 Gitee 的提交哈希会因对象格式不同而不同，分别校验主仓哈希与镜像哈希。
- `02-wordbooks-and-data` 及后续计划都以此基线为前提。