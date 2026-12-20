# Design

## Context

v2 只有 `word_progress`（三档状态）、`study_sessions`/`study_session_words`（单次队列）和 6811 个词条。新流程需要累计答错次数、已掌握时间、每日词书完成记录以及可重复入队的活动轮。现有原始词库、`SQLiteOpenHelper` 和单线程执行器可继续复用。行为将在 03–05 定义，本计划 `skip_specs: true`。

## Goals / Non-Goals

**Goals:**

- 定义 v3 表结构，使“确认知道/答错重排/每日统计/复习排序”都能使用持久化事实计算。
- 保持词书与词条不变；对旧学习进度做一次明确重置。
- 提供可在后台调用的仓储方法与可纯 JUnit 测试的日期/队列规则。

**Non-Goals:**

- 不完成新的 Activity 页面。
- 不在本计划删除旧表和旧 Activity，保证过渡期间项目可编译。
- 不实现登录、同步、音频或间隔重复。

## Decisions

### 1. v3 保留词书并清除旧学习状态

- `DATABASE_VERSION` 升为 3；`onCreate` 创建全部新表；`onUpgrade(2,3)` 只新增新表并清空 `word_progress`、`study_session_words`、`study_sessions` 的旧学习数据，不删除 `word_books`、`words`。
- 旧表在 02、03 过渡阶段暂时保留，05 清理计划再通过 v4 迁移删除。
- 新模型的状态由事实直接表达：`learned_at != NULL` 为已掌握；`wrong_count` 为累计答错次数；每日数量从当天首次掌握记录统计。

### 2. 使用四组新表

- `word_learning`：`word_id` 主键（外键 words）、可空 `learned_at`、可空本地日期 `learned_date`（`YYYY-MM-DD`）、`wrong_count INTEGER NOT NULL DEFAULT 0`、可空 `last_wrong_at`。无行或 `learned_at NULL` 表示未掌握。
- `learning_rounds`：`_id`、`book_id`、`status`（`ACTIVE`/`COMPLETED`）、`initial_count`、`pending_count`、`created_at`、`completed_at`；在 `book_id` 上建立 `status='ACTIVE'` 的部分唯一索引。
- `learning_round_items`：`round_id`、`word_id`、`initial_position`、`pending_order`、`confirmed`（0/1）、`round_wrong_count`、`last_attempt_at`；主键 `(round_id, word_id)`，同轮 `initial_position` 与 `pending_order` 唯一。失败时把 `pending_order` 改成当前最大 `pending_order + 1`，形成持久化 FIFO 重排。
- `daily_book_stats`：`book_id`、`study_date`、`learned_count`、`completed`（0/1）、`goal_at_completion`、`completed_at`，主键 `(book_id, study_date)`。它保存每日计数与不可被后续目标修改取消的完成事实。
- 保留外键和 `ON DELETE CASCADE`，所有写入在事务中完成。100 词不过是 100 行小事务，不新增数据库或第三方依赖。

### 3. 仓储操作按“一个用户动作一个事务”组织

- `getOrCreateActiveRound(bookId, dailyGoal)`：事务内先查活动轮；无活动轮时按 `source_order` 取最多 `dailyGoal` 个 `word_learning.learned_at IS NULL` 的单词，创建轮次与初始项；没有未学习词返回空。
- `confirmKnown(roundId, wordId, today, dailyGoal)`：校验活动轮和队首未确认项；把项标记已确认、`pending_count--`；若该词首次确认，则写 `learned_at/learned_date` 并增加当日 `daily_book_stats.learned_count`；若 `pending_count=0` 标记轮完成；同一事务更新当日完成（达到目标或词书无未学习词）。
- `recordMistake(roundId, wordId)`：校验活动轮与队首；全局 `wrong_count+1`、`last_wrong_at=now`、本轮 `round_wrong_count+1`，并把该项 `pending_order` 移到队尾。
- `reconcileDailyCompletion(bookId, date, dailyGoal)`：设置目标改变时调用；已完成记录保持不变；未完成时若 `learned_count > 0` 且达到新目标则标记完成。
- 查询方法：`getRoundSnapshot`、`getBookLearningSummary`、`getTodayBookState`、`getCompletedDates`、`getLearnedReviewWords`、`getHomeDashboardState`。所有 DB 访问继续放单线程执行器。

### 4. 把日期、连续天数和队列计算做成纯 Java

- 新增 `DailyLearningCalculator`（java.time）：`computeStreak(Set<LocalDate>, LocalDate today)`、`estimatedDays(remaining, goal)`、`newRoundSize(unseen, goal)`、`isDayCompleted(learned, goal, bookFinished)`。
- 连续天数：今天完成则从今天向前数；今天未完成但昨天完成则从昨天向前数；否则为 0。同一日期多本词书完成在去重集合中只算一天。
- `学习队列`和数值计算不依赖 Android，可直接 JUnit 测试；SQLite 事务通过模拟器/数据库夹具验证。
- 日期统一用设备本地 `LocalDate.now()` 格式化为 ISO 字符串；测试注入固定日期，避免跨午夜测试不稳定。

## Risks / Trade-offs

- [v3 清空旧进度] → 这是新语义下避免错误继承三档状态的明确取舍；保留词书与词条，01 的偏好不受影响。
- [跨午夜学习] → 每张确认动作开始时生成一次本地日期并在同一事务使用；页面恢复时重新取日期，避免同一动作跨日不一致。
- [重复点击/回调导致重复计数] → 仓储验证当前活动轮与队首未确认词；UI 同时禁用保存中按钮。
- [100 词队列更新 `pending_order`] → 用 `SELECT MAX(pending_order)+1`，在单事务内完成；词数规模很小。
- [旧 UI 仍写 v2 表] → 02 先并存新表；03 切换写路径，05 删除旧表。

## Migration Plan

1. 在保留 v2 测试数据库的基础上实现 v3 新表与 `onUpgrade(2,3)`，验证词书数量不变、旧进度清空、新表存在。
2. 先写纯 Java 规则测试，再接 SQLite 仓储；用本地裸 SQLite 或模拟器数据库导出核对事务原子性。
3. 05 再做 v4 删除旧表，避免在页面尚未切换前丢失编译依赖。