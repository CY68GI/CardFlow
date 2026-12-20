# Tasks

## 1. 规则测试

- [ ] 1.1 扩展本地 JUnit 4 测试，覆盖 `StudyQueuePolicy` 的优先顺序、10 词上限、待加强不足补新词、只有待加强、只有新词、全空、去重和排除已认识；运行 `gradlew.bat testDebugUnitTest`，确认所有测试通过且无需新增测试依赖
- [ ] 1.2 补齐学习状态转换测试：三类评价计数之和等于总数、重复评价不会重复计数、待加强重评“认识”后移出、重评“模糊/不认识”后更新状态；运行 `gradlew.bat testDebugUnitTest` 验证通过

## 2. API 37 模拟器端到端验收

- [ ] 2.1 在 Pixel 8 / API 37 模拟器卸载旧包或清除应用数据后全新安装，按首次启动验证“正在准备词库”-> CET4 默认选中 -> 两本词书数量大于 0 -> 切换 CET6 -> 强停重开仍为 CET6；记录实际词条数量
- [ ] 2.2 从 CET4 开始一轮，验证正面隐藏答案、显示答案、三类评价、快速重复点击、中途返回首页、强停重开后续学同一队列下一张、最后一词进入结果页且数量一致；发现偏差时按现有 spec 记录复现步骤
- [ ] 2.3 完成待加强闭环验收：确认列表/数量/排序、新轮优先待加强再补新词、活动轮不被重排、重评“认识”后移出；同时检查待加强为空状态和无更多可学习词时的首页提示，并记录任何失败项

## 3. 修复、文档与交付

- [ ] 3.1 对 2.1–2.3 发现的规格偏差逐项修复且不扩展功能范围；每项修复后重跑受影响单元测试、`gradlew.bat assembleDebug` 和对应模拟器路径，确认无回归并保留可核对提交
- [ ] 3.2 编写根目录 `README.md`，包含项目简介、当前功能、非目标、环境与 Pixel 8 / API 37 AVD、实际可用的构建/测试/安装命令、词库预处理说明、GitHub 主仓与 Gitee 镜像流程和三分钟演示脚本；逐条核对文档不含密钥且命令与当前工程一致
- [ ] 3.3 执行最终交付检查：`git status --short` 无意外文件、`git diff --check` 通过、`gradlew.bat testDebugUnitTest` 与 `gradlew.bat assembleDebug` 通过、模拟器演示脚本可走通；提交最终改动并推送到 `origin main`，运行 `python tools/sync_gitee.py` 同步 Gitee；用 `git ls-remote` 确认 GitHub 哈希等于本地 SHA-256 `HEAD`，且 Gitee 哈希等于脚本报告的 SHA-1 镜像

## Workflow follow-up

- 全部验收、GitHub 推送与 Gitee 镜像同步完成后，归档 `06-demo-readiness` 并保留归档后的项目规格。