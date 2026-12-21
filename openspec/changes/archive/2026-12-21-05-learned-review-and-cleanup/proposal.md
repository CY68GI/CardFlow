# Proposal

## Why

新描述不再使用“模糊/待加强”状态，而需要查看已经背过的单词，并按实际答错次数突出更需要复习的词。同时，旧三档流程和待加强页面若继续留在项目中，会与新模型产生两套冲突逻辑。

## What Changes

- 新增已背复习页：列出当前词书全部已掌握单词，显示英文、音标、词性、中文释义、累计答错次数。
- 复习列表按答错次数降序、最近答错时间降序、词书原始顺序升序排列。
- 首页在当天当前词书显示“已背”时，在“开始学习”旁增加“复习”按钮并进入复习页；未完成当天目标时不显示该入口。
- 复习页为只读查看，不修改单词状态或错误次数。
- 移除旧 `WeakWordsActivity`、旧待加强优先规则、旧三档 `SummaryActivity` 及被新流程取代的模型/布局/测试入口。
- 数据库清理旧 v2 进度/会话表，只保留词书、新学习统计、每日记录与新学习轮表。
- 保留内置词库；旧 `weak-word-review` capability 正式退休，由新的已背复习能力取代。

## Capabilities

### New Capabilities

- `learned-word-review`: 定义已掌握单词复习列表、答错次数排序、字段展示和首页“复习”入口。

### Modified Capabilities

- 无。

## Removed Capabilities

- `weak-word-review`: 由 `learned-word-review` 和本轮掌握式循环取代，不再维护独立的三档“待加强”集合。

## Impact

- 在 `05` 归档时会按 `retire_capabilities: true` 删除旧 `weak-word-review` 主规格。
- 新增复习页/适配器/布局；修改首页按钮区、Manifest、数据库迁移与资源。
- 删除旧待加强、旧三档结果页、旧队列策略和对应布局/测试，减少重复实现。