# Spec Delta

## REMOVED Requirements

### Requirement: 待加强集合由最新评价决定
**Reason**: 新学习模型不再使用“模糊/待加强”状态，未记住的词会在本轮持续重排直到确认知道。
**Migration**: 使用 `learned-word-review` 的已掌握词复习列表，并按累计答错次数排序。

### Requirement: 待加强列表展示完整词条与当前状态
**Reason**: “待加强”页面被只读的已背复习页面取代，不再展示“不认识/模糊”当前状态。
**Migration**: 已背复习条目改为展示单词、音标、词性、释义和“答错 N 次”。

### Requirement: 首页显示待加强入口与数量
**Reason**: 首页改版后不再显示待加强数量；当天完成后改为显示“复习”入口。
**Migration**: 由 `daily-learning-dashboard` 和 `learned-word-review` 的首页“复习”入口取代。

### Requirement: 新学习轮优先选择待加强单词
**Reason**: 新学习轮按未学习词开始，答错词只在本轮内重排，不再有跨轮待加强优先队列。
**Migration**: 使用 `card-study-round` 的每日目标选词和动态重排规则。

### Requirement: 待加强状态随复习结果更新
**Reason**: 不再维护三档状态，错误信息统一保存为累计答错次数与最近答错时间。
**Migration**: 使用 `study-progress` 的统一答错计数和 `learned-word-review` 的排序查询。

### Requirement: 新队列规则不改变已保存的未完成轮
**Reason**: 待加强优先队列被移除，活动轮只由新的掌握式队列和每日目标规则管理。
**Migration**: 由 `study-progress` 的活动轮恢复规则覆盖。