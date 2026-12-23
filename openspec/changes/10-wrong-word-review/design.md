# Design

## Context

本设计以 `08-word-search` 的可扩展底栏和 `09-learning-statistics-center` 的四项底栏为前提。现有主学习把每次错误写入 `word_learning.wrong_count` 与 `last_wrong_at`，并在活动轮 `learning_round_items` 中维护当轮队列和答错次数。`MasteryQueue` 已实现“确认后移除、答错后移到队尾直到全部确认”的纯 Java 队列语义；`learned-word-review` 只读展示全部已掌握词并按答错次数排序。

## Goals / Non-Goals

**Goals:**

- 在“练习”底栏内提供错词强化入口，并把当前词书已掌握且曾答错的词做成短轮互动复习。
- 复用统一答错字段和已有队列语义，答错立即持久化，正确只移除本轮且不清零历史错误。
- 严格隔离练习与主学习轮、掌握状态、每日统计和连续天数。

**Non-Goals:**

- 不保存或恢复练到一半的练习队列，不新增数据库表，不升级到 v5。
- 不修改现有只读“复习”列表，不提供拼写输入（由后续 `11-spelling-practice` 实现）。
- 不改变错词筛选阈值为可配置选项；首版固定 `wrong_count > 0`。

## Decisions

### 1. 练习入口嵌入主界面，实际复习使用专注 Activity

`MainActivity` 增加 `practice_container` 和 `PAGE_PRACTICE`，底栏最终为“首页、搜索、统计、练习、设置”。练习页是入口页，显示“错词强化复习”卡片、当前词书可复习数量和开始按钮；该数量在每次进入练习页、`onResume` 或切换词书后通过后台查询刷新。数量为 0 时按钮禁用并显示“暂无错词”。

点击开始后以 `bookId` 启动新的 `WrongReviewActivity`，活动期间不显示底栏，完成或返回后回到 `MainActivity` 的练习页并刷新数量。后续拼写练习可在同一练习页增加第二张卡片，不再增加底栏项。

### 2. 错词查询只取已掌握且答错次数大于 0 的词，并由 SQL 排序限量

新增轻量 `PracticeRepository`（后续拼写练习可复用）提供只读 `getWrongReviewCandidates(bookId, limit)` 与计数方法。候选 SQL 关联 `words` 和 `word_learning`，条件固定为：

```text
w.book_id = ?
AND wl.learned_at IS NOT NULL
AND wl.wrong_count > 0
ORDER BY wl.wrong_count DESC,
         CASE WHEN wl.last_wrong_at IS NULL THEN 1 ELSE 0 END,
         wl.last_wrong_at DESC,
         w.source_order ASC,
         w._id ASC
LIMIT ?
```

`limit` 为当前 `AppPreferences.getDailyGoal()`，即每日通知数量列表中的 N。未掌握词即使在活动主学习轮中已有 `wrong_count` 也不进入练习。查询结果包含完整 `Word` 与历史错误信息；同时以纯 Java `WrongReviewSelector`（或等价函数）做防御性去重和排序，便于固定数据 JUnit 测试。

### 3. 复用 `MasteryQueue` 的内存队列语义，不写 `learning_rounds`

`WrongReviewActivity` 把本轮候选词 ID 作为 `MasteryQueue.fromInitialSelection(...)` 的初始顺序，内存中仅保存队列、当前词和 `FRONT / REVEALED / SAVING / COMPLETE / EMPTY / ERROR` UI 状态。`MasteryQueue.recordMistake` 表示“又忘了”后移到队尾，`confirmKnown` 表示“记住了”后移出本轮；不调用任何主学习 `LearningRepository.confirmKnown / recordMistake`，因此不会创建或修改活动轮、掌握日期和每日统计。

队列不写数据库，也不在 `onSaveInstanceState` 中恢复；Activity 重建会重新查询并开始新的一轮。返回练习入口同样开始新会话，已持久化的错误次数仍会改变下一次排序。

### 4. 又忘了先原子更新统一错误字段，再推进内存队列

`PracticeRepository.recordWrongReviewMistake(wordId)` 使用单条参数化 `UPDATE word_learning SET wrong_count = wrong_count + 1, last_wrong_at = ? WHERE word_id = ? AND learned_at IS NOT NULL`，检查受影响行数必须为 1；不插入新行、不修改 `learned_at / learned_date`。时间由可注入 `LongSupplier` 提供，测试可固定；单条 UPDATE 本身原子，无需修改表结构。

点击“又忘了”时先进入 `SAVING` 并禁用按钮，后台成功后才执行内存 `queue.recordMistake(wordId)` 并显示下一张正面卡；若 UPDATE 失败或影响行数不为 1，保持 `REVEALED` 状态并提示保存失败，可重试。这样可以保证 UI 不会在数据库未更新时假装已经重排，也不会重复提交。

点击“记住了”不访问数据库，立即从本轮移除当前词并刷新；历史错误次数与最近答错时间原样保留。完成条件以内存队列为空为准。

### 5. 完成视图复用普通词条列表形式

完成时保持同一 `WrongReviewActivity`，隐藏卡片交互并显示“本轮复习完成”、原轮次顺序的单词/释义列表和底部“返回练习”。列表使用轻量 `BaseAdapter` 或复用现有单词/释义行布局，不依赖 `RoundCompleteActivity` 的数据库 round id。返回练习入口后由 `onResume` 重新查询可复习数量；本轮曾再次忘记的词可能因错误次数增加而排在候选更前。

## Risks / Trade-offs

- **练习答错会影响现有复习排序与统计累计答错** → 这是统一计数的预期行为；测试验证只改变 `wrong_count` 与 `last_wrong_at`，不改变掌握与每日数据。
- **轮转或进程重建丢失练习队列** → 明确为已确认的首版边界；所有已提交的“又忘了”已写库，重建后按最新错词重新开始，不假装恢复。
- **快速双击导致重复加错误或跳过** → `SAVING` 状态和按钮禁用在发起后台写入前生效，回调还校验当前词 ID 与请求编号。
- **查询到空集/词条在练习中不再符合条件** → 启动时若空集直接显示空状态；更新时要求 `learned_at IS NOT NULL`，若数据异常影响 0 行则显示失败，不损坏数据。
- **候选数大于每日目标** → 入口显示总候选数，实际一轮取排序前 N；完成一轮后再次进入自然处理下一批当前最需复习的词。

## Migration Plan

1. 先完成并归档 `08-word-search`、`09-learning-statistics-center`，在四项底栏基础上增加“练习”。
2. 增加只读候选查询与原子错误更新方法、纯队列/排序测试，再实现练习入口与 `WrongReviewActivity` 各状态。
3. 补充持久化、无副作用、重复点击和重建行为测试，运行完整构建/测试并更新 README。
4. 本变更不改数据库版本。回滚可移除练习菜单、入口页、Activity 与新查询方法；已由练习累计的答错次数作为历史数据保留。
