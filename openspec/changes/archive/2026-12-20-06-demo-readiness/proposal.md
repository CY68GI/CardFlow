# Proposal

## Why

功能和流程完成后，还需要在目标模拟器上验证数据导入、完整一轮、退出续学和待加强复习，并留下可复现的 README 与提交记录。最后一个计划只做质量收口和交付，不再扩大功能范围。

## What Changes

- 为队列生成、评价状态转换、待加强筛选等纯规则补充本地 JUnit 测试。
- 在 Pixel 8 / API 37 模拟器上完成首次安装、词书切换、完整一轮、返回/强停后继续、待加强复习和空状态走查。
- 修复走查中发现的阻塞问题和影响演示的数据、界面或状态错误，不添加讨论范围之外的新功能。
- 编写根目录 `README.md`，记录项目简介、环境要求、构建运行方式、远端仓库、核心规则和演示步骤。
- 完成最终检查后提交改动并推送到 GitHub 主仓，再通过镜像脚本同步 Gitee。

## Capabilities

### New Capabilities

- 无。本计划只包含测试、缺陷修复、文档和版本控制收口，不引入新的外部行为。

### Modified Capabilities

- 无。

## Impact

- 影响测试代码、`README.md` 以及走查发现的具体实现或资源文件。
- 不改动已约定的学习规则和页面范围；默认不新增依赖。
- 依赖并验证 `01-cardflow-foundation` 至 `05-weak-word-review` 的连续执行结果。
- 按 OpenSpec schema 约束，本 change 在 `.openspec.yaml` 中声明 `skip_specs: true`。