# Design

## Context

`03-card-study-round` 已完成连续一轮界面，但 `StudyRound` 只在内存中，退出即丢失。现有 SQLite 版本 1 只有词书与单词。本计划把学习状态和未完成轮持久化，同时保持 03 的卡片展示与三档评价流程不变。行为契约见 `specs/study-progress/spec.md`。

## Goals / Non-Goals

**Goals:**

- 在 SQLite 中以事务保存单词最新状态和未完成学习轮，支持每本词书最多一个活动轮。
- 首页准确显示三类进度并可从同一张未评价卡片继续。
- 继续使用 `SQLiteOpenHelper`、单线程执行器和 `Handler`，不引入 Room 或复杂状态框架。

**Non-Goals:**

- 不实现待加强优先排序和待加强页面，队列组成规则保持不变，仅将队列持久化。
- 不保存完整历史统计、每日目标、连续天数或已完成轮列表。
- 不支持多设备同步或账号。

## Decisions

### 1. 数据库升级到版本 2，采用三张职责清晰的新表

- `word_progress`：`word_id` 主键、`status`（`KNOWN`/`UNCLEAR`/`UNKNOWN`）、`updated_at`。没有记录即“未学习”；同一单词只保留最新状态。
- `study_sessions`：`_id` 自增主键、`book_id`、`status`（`ACTIVE`/`COMPLETED`）、`current_index`（下一待答位置，0 到 `total_count`）、`total_count`、`created_at`、`completed_at`。在 `book_id` 上建立只匹配 `status='ACTIVE'` 的部分唯一索引，保证每本词书最多一个活动轮。
- `study_session_words`：`session_id`、`position`、`word_id`、`rating`（未答为 `NULL`），主键为 `(session_id, position)`，并约束同一轮 `word_id` 唯一。保存有序队列以及每张卡片最终评价。
- 在 `onCreate` 中创建全部 v2 表；`onUpgrade` 从 1 到 2 只新增这三类表与索引，不删除或重建 `word_books`、`words`。外键指向 `word_books`/`words`，开启外键约束。

### 2. 用单个事务同时保存评价、状态、位置和完成标志

- 新增数据访问方法按“处理一张卡片”的事务执行：先读取活动轮并确认 `current_index` 对应的 `position` 尚无 `rating`；随后写入 `study_session_words.rating`，对 `word_progress` 执行插入或更新，再把 `current_index` 加一；若达到 `total_count`，同事务把轮标记为 `COMPLETED` 并写入完成时间。
- 事务成功后才向界面返回“已保存”；任何 `SQLException` 都回滚、保持当前卡片并显示错误，不推进 UI。
- 以 `(session_id, current_index)` 作为幂等检查：若重复保存已被推进的位置则拒绝或视为无操作，因此双击、回调重复或进程中断不会重复计数或跳卡。
- 此方案比在 SharedPreferences 保存大 JSON 更容易查询计数并保持原子性，也比 Room 不增加注解处理和额外依赖。

### 3. 活动轮创建与恢复集中在仓储方法中

- `getOrCreateActiveSession(bookId)` 在事务中先查询该词书的活动轮；存在时直接返回。不存在时用现有队列策略选择最多 10 个未学习单词，创建 `ACTIVE` 会话和按位置排列的 `study_session_words`；没有可选单词时返回空结果，不插入空会话。
- 进入学习页时加载活动轮：按 `position` 读取单词和已有评价，`current_index` 指向第一张 `rating IS NULL` 的卡片，已评价卡片不会重新出现。
- `StudyActivity` 的 Intent 改为携带词书 ID/当前会话 ID（或由词书 ID 获取活动轮）；每次评价调用后台事务，按钮在保存期间禁用。成功后使用事务返回的最新索引/计数更新界面；最后一张后进入结果页。
- 返回键只结束当前 Activity，不删除活动轮；`MainActivity.onResume` 重新查询当前词书状态，因此返回首页和切换词书都能看到最新结果。

### 4. 首页在每次恢复时重新计算状态

- 数据访问层用一条聚合查询或三条简单 `COUNT` 得到：总词数、`KNOWN` 数、`UNCLEAR` 与 `UNKNOWN` 合计、未学习 = 总数 - 已评价数。显示前校验已认识 + 待加强 + 未学习 = 总数。
- 同时查询当前词书是否有 `ACTIVE` 会话及其 `current_index/total_count`。存在时主按钮显示“继续学习”及本轮进度；不存在且存在未学习单词时显示“开始学习”；不存在且无可学习单词时显示提示并禁用主按钮。
- 切换词书后取消或忽略旧请求结果，以选中词书的 code 作为结果归属；所有数据库访问继续放在单线程执行器上。

### 5. 生命周期与并发保持显式简单

- 每个 Activity 持有一个短生命周期的单线程 `ExecutorService`；在 `onDestroy` 关闭，并用 `isFinishing()/isDestroyed()` 或请求代号阻止过期回调更新界面。
- 旋转屏幕时数据库中的已提交评价和活动轮自然保留，重新加载即可恢复；未提交的保存仍在后台完成或回滚，UI 重建后以数据库为准。
- 不引入 `ViewModel/LiveData`；对于单一线性读写的课程项目，这能减少概念数量，但必须保留“后台写、主线程渲染、结果归属校验”三条约束。

## Risks / Trade-offs

- [数据库升级脚本出错导致旧词书不可用] → `onUpgrade(1,2)` 只执行 `CREATE TABLE/INDEX IF NOT EXISTS`，不执行 `DROP`；在保留 v1 数据的安装上验证升级，异常时保留原库并修复迁移后再测。
- [保存中退出或来电导致状态不一致] → 状态更新与索引推进放在同一 SQLite 事务中；重进时以数据库的 `current_index` 和 `rating` 为准。
- [按钮重复提交同一评价] → 界面保存期间禁用按钮，数据库再按当前 `position` 与未评价条件检查；两层共同保证幂等。
- [首页查询结果晚到覆盖新词书] → 请求携带词书 code/版本号，回调前比对当前选择；切换词书时忽略旧结果。
- [长时间使用后活动轮残留或重复] → 部分唯一索引限制每本词书一个 `ACTIVE`；创建前查活动轮，完成时在同一事务更新状态。
- [SQLite 主线程卡顿] → 所有打开、建表、读写与聚合都在工作线程，主线程只显示加载态和最终文本。

## Migration Plan

1. 将数据库版本升到 2，在 `onCreate` 与 `onUpgrade(1,2)` 中创建新表/索引；不重建词书数据。
2. 用已有 v1 测试数据升级并检查原词书数量不变，再验证新活动轮、评价与首页计数。
3. 若需回滚应用版本，开发阶段可清除测试数据重装；发布后不通过降级数据库破坏用户进度，修复问题应使用 v3 迁移。