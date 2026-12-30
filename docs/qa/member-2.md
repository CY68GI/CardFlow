# 成员2答疑：离线词书与首次引导

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共题：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）
> 回答格式：一句话回答 → 代码实现 → 边界与异常 → 验证证据

## 负责范围

首次词库准备、内置 CET4／CET6 导入 SQLite、词书与每日数量选择、引导偏好首次保存。

**主要代码：** `CardFlowDatabaseHelper`、`assets/wordbooks/cet4.json`／`cet6.json`、`DailyGoalOptions`、`AppPreferences`、`MainActivity` 的 `loadWordBooks()`／`onWordBooksLoaded()`／`hasBothBooks()`／`showOnboarding()`／`confirmOnboarding()`。

## 问答

### Q1. 你负责什么？

**一句话回答：** 我负责首次启动时的离线词书准备，以及让用户选择词书和每日数量、确认后保存偏好的首次引导。
**代码实现：** 没有词书就没有可学习的词；没有引导就无法确定当前词书和每日目标。这两部分合起来是应用第一次可用之前的准备阶段。
**验证证据：** `CardFlowDatabaseHelper`、`DailyGoalOptions`、`AppPreferences` 和 `MainActivity` 引导方法。
**边界与异常：** 词书是内置只读资源，首次准备归本模块；后续在设置中改词书和目标由成员4负责。

### Q2. 你具体写了哪里？

**一句话回答：** 我主要写了 `seedWordBooks()` 的词书导入、每日目标与偏好的读写，以及 `MainActivity` 中加载词书和确认引导的方法。
**代码实现：** `CardFlowDatabaseHelper` 负责把 JSON 写入表；`DailyGoalOptions` 定义固定目标；`AppPreferences.completeOnboarding()` 一次保存词书、目标和完成标记；`onWordBooksLoaded()` 根据完成标记分流。
**验证证据：** 第 6 章“数据库表与活动轮索引”证据卡和 `AppPreferencesTest`。
**边界与异常：** 引导页只写偏好，不写掌握、学习轮或每日统计；正式学习由成员3、4继续处理。

### Q3. 怎么证明有效？

**一句话回答：** 新安装时能看到两本词书和正确数量，不确认退出会再次进入引导，确认后偏好保存且重开直接进首页。
**代码实现：** 代码层由 `AppPreferencesTest` 验证偏好解析与默认值，新库仪器测试验证 v4 结构；界面层通过全新数据实际启动和退出重开验证。
**验证证据：** 首次启动演示、`AppPreferencesTest`、`freshDatabaseUsesVersionFourSchemaWithoutLegacyTables`。
**边界与异常：** 自动化覆盖偏好与建库结构；不同设备的首次建库耗时仍需真机或模拟器实测。

### Q4. CET4、CET6 的词从哪里来，为什么第一次打开不用联网？

**一句话回答：** 词书是随 APK 放在 `assets/wordbooks` 里的规范化 JSON，首次启动只在本机导入，所以不需要网络。
**代码实现：** `cet4.json` 有 4540 个有效词条，`cet6.json` 有 2271 个；`CardFlowDatabaseHelper` 读取 JSON 后写入 `word_books` 和 `words`，之后选词、搜索和统计都查本地 SQLite。
**验证证据：** 两个资源文件与 `seedWordBooks()`；主界面词书标签直接使用查询到的词数。
**边界与异常：** 当前词书是内置版本，不能在线更新或由用户额外导入。

### Q5. 第一次启动具体怎样导入，为什么不会重复导入？

**一句话回答：** `onCreate()` 只在数据库第一次创建时调用 `seedWordBooks()`，它在事务里写入两本词书和词条；之后打开数据库不会再次执行建库导入。
**代码实现：** `seedWordBooks()` 遍历 `WORD_BOOK_ASSETS`，先插入词书行取得 `bookId`，再逐条插入该书的 `words`；`word_books.code` 唯一、`words(book_id, normalized_word)` 唯一，也在数据层避免重复词。
**验证证据：** `CardFlowDatabaseHelper.seedWordBooks()`、表唯一约束和五档启动实测。
**边界与异常：** 如果以后升级内置词书内容，需要另写版本迁移策略，不能靠每次启动重跑。

### Q6. 如果删掉导入事务会怎样？为什么说失败不会留下半套数据？

**一句话回答：** 没有事务时，第二本词书写到一半失败会留下第一本或不完整词条；有事务时任何插入异常都会整体回滚。
**代码实现：** `seedWordBooks()` 在 `beginTransaction()` 后导入两本书，全部完成后才 `setTransactionSuccessful()`，`finally` 结束事务；上层捕获异常后进入错误页，不显示引导或主界面。
**验证证据：** `CardFlowDatabaseHelper.seedWordBooks()` 的事务结构和 `MainActivity.showError()`。
**边界与异常：** 这是对导入过程异常的保护，不代表应用对人为篡改已安装数据库提供额外加密校验。

### Q7. 为什么每日数量用固定列表，不用输入框？

**一句话回答：** 固定列表能限制合法范围，让选词数量、预计天数和统计口径都可预测，也避免空值、负数或过大输入。
**代码实现：** 列表为 5、10、20、30、40、50、60、70、80、90、100，共十一档；`DailyGoalOptions.isValid()`、Spinner 和 `AppPreferences.setDailyGoal()` 都围绕同一列表校验。
**验证证据：** `DailyGoalOptions.VALUES`、引导页 Spinner 和 `AppPreferencesTest`。
**边界与异常：** 当前不支持用户输入任意整数目标。

### Q8. 用户没点“确认并开始”就退出，为什么重开仍是引导？

**一句话回答：** 只有 `completeOnboarding()` 会把 `onboarding_completed` 写成 `true`；单纯移动单选按钮或 Spinner 不会保存为已完成。
**代码实现：** 偏好默认 CET4、10、未完成；重开时 `onWordBooksLoaded()` 读到 `isOnboardingCompleted()==false` 就调用 `showOnboarding()`，并重新显示默认或已有合法偏好。
**验证证据：** `AppPreferences.completeOnboarding()` 与 `MainActivity.onWordBooksLoaded()`。
**边界与异常：** 已完成引导的用户以后再改词书和目标走设置页，不再回到首次引导。

### Q9. 应用怎么判断内置词书是否完整？如果缺一本会怎样？

**一句话回答：** 导入后查询 `word_books` 及每本词数，`hasBothBooks()` 必须同时找到 CET4 和 CET6；缺任何一本就显示错误而不进入引导或首页。
**代码实现：** `onWordBooksLoaded()` 先检查两本书是否存在，再用查询出的词数更新 CET4／CET6 选项标签；准备或读取抛错时 `showError()` 显示失败提示，避免用户进入空词书。
**验证证据：** `getWordBooks()` 的 `COUNT(words)` 查询、`hasBothBooks()`、`showError()`。
**边界与异常：** 完整性判断针对词书是否存在及可用词数，不是对每个词条做外部字典正确性校对。

---

<a id="member-3"></a>
### Q10. `seedWordBooks()` 怎样保证 CET4/CET6 不会只写进去一半？

**一句话回答：** 它在同一个 SQLite 事务里遍历两本内置 JSON，全部词书和词条插入成功才 `setTransactionSuccessful()`，任何空词书、空单词或运行时异常都会使事务在 `finally` 的 `endTransaction()` 时回滚。

**代码实现：**
- `CardFlowDatabaseHelper.onCreate()` 先调用 `createWordbookSchema()`、`createLearningSchema()`，在 `shouldSeedBuiltInWordBooks` 为真时调用 `seedWordBooks(db)`。
- `seedWordBooks()` 中 `db.beginTransaction()` 后遍历 `WORD_BOOK_ASSETS`，读取 `assets/wordbooks/cet4.json`、`cet6.json`；`words.length()==0` 抛 `JSONException`，空 `normalizedWord` 也抛异常，词书和词条都用 `insertOrThrow()`。
- 全部记录完成后 `db.setTransactionSuccessful()`；捕获到 `IOException | JSONException | RuntimeException` 时包装成 `IllegalStateException("Failed to prepare built-in wordbooks", error)`，没有成功标记的事务自动回滚。

**边界与异常：** `onCreate()` 是 SQLiteOpenHelper 首次建库路径，正常只走一次；若建库失败，`MainActivity.loadWordBooks()` 捕获异常显示错误，不进入不完整学习界面。

**验证证据：** `CardFlowDatabaseHelper.seedWordBooks()` 的 `beginTransaction/setTransactionSuccessful/endTransaction` 路径；`LearningRepositoryInstrumentedTest.freshDatabaseUsesVersionFourSchemaWithoutLegacyTables` 验证新库 v4 和六张业务表；模拟器清数据首启验证两本词书齐全后进入引导。

### Q11. `AppPreferences` 如何防止非法的词书代码、每日目标或错误类型破坏设置？

**一句话回答：** 所有合法值由 `DailyGoalOptions` 集中定义；写入前校验并抛 `IllegalArgumentException`，读取时对非法值回退默认，同时捕获历史数据类型错误 `ClassCastException`。

**代码实现：**
- `DailyGoalOptions` 的 `VALUES` 只读列表为 `[5,10,20,30,40,50,60,70,80,90,100]`，默认 `DEFAULT=10`，`isValidBookCode()` 只接受 `cet4`、`cet6`；`values()` 返回 `Collections.unmodifiableList`。
- `AppPreferences.setSelectedBookCode()`、`setDailyGoal()` 和 `completeOnboarding()` 先调用 `isValidBookCode/isValid`，非法参数抛 `IllegalArgumentException`。
- `getSelectedBookCode()`／`getDailyGoal()` 用 `resolveBookCode/resolveDailyGoal` 校验存储值并回退 CET4／10，并用 `try-catch (ClassCastException)` 处理旧版本或外部写入的错误类型。

**边界与异常：** `SharedPreferences` 以 `cardflow_prefs` 保存 `onboarding_completed`、`selected_book_code`、`daily_goal` 三个键；本模块负责引导首次写入，设置页更新由成员4复用同一个 `AppPreferences`。

**验证证据：** `AppPreferencesTest` 覆盖默认值、合法值和非法值回退；`DailyGoalOptions.values()` 与引导 Spinner 共用同一列表，代码中对 `ClassCastException` 有回退分支。

### Q12. 点击“确认并开始”到真正进入首页，`confirmOnboarding()` 做了哪些事？中途取消会怎样？

**一句话回答：** 它读取当前选择，调用 `AppPreferences.completeOnboarding()` 一次性写入三项偏好，再同步设置页和首页并切到首页；未点确认前不写完成标记，重开仍回引导。

**代码实现：**
- `MainActivity.confirmOnboarding()` 通过 `findBookByCheckedId(onboardingBookGroup.getCheckedRadioButtonId())` 找词书，空选择回退 CET4；`selectedGoal(onboardingDailyGoalSpinner)` 取得目标；`completeOnboarding(book, goal)` 后调用 `syncSettingsFromPreferences()`、`showSelectedBook(book)`、`showMainPage(PAGE_HOME)`。
- `AppPreferences.completeOnboarding()` 用同一个 `SharedPreferences.Editor` 连续 `putString(selected_book_code, ...)`、`putInt(daily_goal, ...)`、`putBoolean(onboarding_completed, true)`，最后 `apply()`。
- 启动时 `MainActivity.onWordBooksLoaded()` 只有两本词书通过 `hasBothBooks()` 才继续，随后读取 `isOnboardingCompleted()` 决定 `showOnboarding()` 或 `showMainPage(PAGE_HOME)`。

**边界与异常：** 如果词库没有两本齐全，`onWordBooksLoaded()` 显示错误而不进入主界面；如果用户只改了 Spinner／RadioButton 但没点确认，三项偏好没有写入，完成标记仍为 `false`。

**验证证据：** 模拟器清数据后按“5 词/天→确认并开始”进入首页，强停重开直接进入首页；不点确认退出重开仍进入引导；`AppPreferencesTest` 覆盖偏好读取默认／非法值。

