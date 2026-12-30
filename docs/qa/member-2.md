# 成员2答疑：离线词书与首次引导

> 对应答辩稿：[docs/答辩稿.md](../答辩稿.md) · 全员公共答疑：[common.md](common.md)
> 适用版本：CardFlow v1.3.0（versionCode 5）

## 负责功能概述

- **负责功能：** 内置 CET4／CET6 离线词书打包、SQLite 建库与词书导入、首次引导中的词书和每日数量选择、首次偏好保存。
- **功能作用：** 保证新安装应用无需联网就有完整词书，并在开始学习前确定当前词书、每日目标和首次引导完成状态。
- **主要负责文件：** `CardFlowDatabaseHelper.java`、`assets/wordbooks/cet4.json`、`cet6.json`、`DailyGoalOptions.java`、`AppPreferences.java`、`MainActivity.java`。
- **核心类与方法：** `CardFlowDatabaseHelper.onCreate()`、`createWordbookSchema()`、`createLearningSchema()`、`seedWordBooks()`、`readAssetJson()`；`AppPreferences.completeOnboarding()`；`DailyGoalOptions.values()`；`MainActivity.loadWordBooks()`、`confirmOnboarding()`。
- **共享边界：** `MainActivity` 的引导方法归本成员，首页与设置监听归成员4；`CardFlowDatabaseHelper` 的正式学习表读写由成员3等按模块使用，本成员负责新库初始化和词书导入。

## 功能实现答疑

### Q1. 内置 CET4／CET6 词书怎样打包和读取？用了哪些方法？

**功能目标：** 让应用首次启动不联网即可获得两本完整离线词书。

**实现步骤：**
1. 将预处理后的 JSON 放在 `app/src/main/assets/wordbooks/cet4.json` 与 `cet6.json`，分别包含 4540、2271 条有效词条。
2. `CardFlowDatabaseHelper` 用 `WORD_BOOK_ASSETS` 保存资源路径，`seedWordBooks()` 按顺序遍历。
3. `readAssetJson(assetPath)` 通过 `appContext.getAssets().open()` 读取字节流，再解析为 `JSONObject`／`JSONArray`。

**关键方法：**
- `CardFlowDatabaseHelper.readAssetJson()`：读取并解析 asset JSON。
- `CardFlowDatabaseHelper.seedWordBooks()`：遍历 `WORD_BOOK_ASSETS` 写入数据库。
- `CardFlowDatabaseHelper.requireString()`／`normalizeHeadword()`：校验字段并生成规范化词头。

**边界与异常：** 词书是只读内置资源，不支持用户导入或在线下载；空词书、空单词或 JSON 解析失败会抛异常，不能带着空数据继续。

**验证证据：** 断网清空数据后首次启动，词库准备完成后引导页显示 CET4 4540、CET6 2271；`freshDatabaseUsesVersionFourSchemaWithoutLegacyTables` 验证资源已写入表。

### Q2. 新安装时六张业务表怎样创建？用了哪些方法？

**功能目标：** 新库一次建立 v4 需要的词书表、学习表和每日统计表。

**实现步骤：**
1. `CardFlowDatabaseHelper.onCreate(SQLiteDatabase)` 是首次打开不存在数据库时的入口。
2. 先调用 `createWordbookSchema(db)` 创建 `word_books`、`words` 及索引，再调用 `createLearningSchema(db)` 创建 `word_learning`、`learning_rounds`、`learning_round_items`、`daily_book_stats`。
3. `onConfigure()` 开启 `setForeignKeyConstraintsEnabled(true)`，`onUpgrade()` 处理旧版本到 v4 的结构升级与旧表清理。

**关键方法：**
- `CardFlowDatabaseHelper.onCreate()`：新库建表总入口。
- `createWordbookSchema()`／`createLearningSchema()`：六张业务表与唯一索引。
- `onConfigure()`／`onUpgrade()`：外键和旧版本迁移。

**边界与异常：** 新库和升级库走不同路径；`CREATE TABLE IF NOT EXISTS` 与旧版清理逻辑避免旧表残留，数据库版本固定为 4。

**验证证据：** `LearningRepositoryInstrumentedTest.freshDatabaseUsesVersionFourSchemaWithoutLegacyTables` 验证六张表存在且旧表不存在；`CardFlowDatabaseHelper` 的建表 SQL 包含 `idx_one_active_round_per_book`。

### Q3. `seedWordBooks()` 怎样用事务导入两本词书并防止半套数据？

**功能目标：** 两本词书和全部词条要么全部写入，要么全部回滚。

**实现步骤：**
1. `onCreate()` 在 `shouldSeedBuiltInWordBooks` 为真时调用 `seedWordBooks(db)`。
2. `seedWordBooks()` 先 `db.beginTransaction()`，遍历两本 JSON；每本书先 `insertOrThrow()` 写 `word_books`，再循环 `words` 写 `words`。
3. 所有词条写入成功后才 `db.setTransactionSuccessful()`，`finally` 统一 `db.endTransaction()`；捕获 `IOException|JSONException|RuntimeException` 后包装成 `IllegalStateException`。

**关键方法：**
- `seedWordBooks(SQLiteDatabase)`：事务入口与两本书循环。
- `readAssetJson()`：读取单个词书 JSON。
- `insertOrThrow()`／`setTransactionSuccessful()`／`endTransaction()`：写入与提交／回滚。

**边界与异常：** 词书 `words.length()==0`、词头为空或插入异常都会跳过成功标记并回滚；`MainActivity` 捕获准备异常后显示错误，不进入不完整学习界面。

**验证证据：** 代码事务路径位于 `CardFlowDatabaseHelper.seedWordBooks()`；清空数据首启模拟器验证两本书齐全后进入引导；`freshDatabaseUsesVersionFourSchemaWithoutLegacyTables` 验证表结构。

### Q4. 首次启动怎样加载词书并分流 loading／error／引导／主界面？用了哪些方法？

**功能目标：** 在后台准备数据库，并根据词书准备结果和引导偏好决定首个页面。

**实现步骤：**
1. `MainActivity.onCreate()` 调用 `loadWordBooks()`，先 `showPreparing()` 显示“正在准备词库…”。
2. `databaseExecutor` 中创建 `CardFlowDatabaseHelper` 并调用 `getWordBooks()`，结果通过 `mainHandler.post()` 回到主线程，且检查 `loadRequestId`、`isFinishing()`、`isDestroyed()`。
3. `onWordBooksLoaded()` 先调用 `hasBothBooks()`；不齐走 `showError()`，齐全则设置词书选项并读取 `AppPreferences.isOnboardingCompleted()`，决定 `showOnboarding()` 或 `showMainPage(PAGE_HOME)`。

**关键方法：**
- `MainActivity.loadWordBooks()`：后台打开数据库并查询词书。
- `onWordBooksLoaded()`：准备完成后的分流。
- `showPreparing()`／`showError()`／`showOnboarding()`／`showMainPage()`：四种界面状态。

**边界与异常：** 数据库异常在主线程调用 `showError()`；Activity 已销毁或请求号过期时忽略旧回调，避免后台线程直接改 UI。

**验证证据：** 清空数据首次启动看到 loading 后进入引导；异常路径由 `MainActivity` 的 try/catch 与 `showError()` 控制；正常路径由 Pixel 8 模拟器逐页验证。

### Q5. 应用怎样判断两本词书是否齐全？缺一本会怎样？

**功能目标：** 只有 CET4 和 CET6 都存在时才允许进入引导或主界面。

**实现步骤：**
1. `MainActivity.onWordBooksLoaded()` 接收 `getWordBooks()` 返回的列表。
2. `hasBothBooks(books)` 分别用 `findBookByCode(books, "cet4")` 和 `findBookByCode(books, "cet6")` 查找。
3. 两个结果都非 null 才继续更新选项；任一缺失则 `Log.e()` 并调用 `showError()`。

**关键方法：**
- `MainActivity.hasBothBooks()`：判断两本词书记录是否齐全。
- `MainActivity.findBookByCode()`：按书代码查找词书。
- `MainActivity.showError()`：显示“词库准备失败”。

**边界与异常：** `hasBothBooks()` 只检查两条词书记录是否存在；词条非空和导入完整性由 `seedWordBooks()` 的事务保证，不能把“存在”说成逐条校验所有词条内容。

**验证证据：** 正常模拟器启动两本词书显示 4540／2271；`onWordBooksLoaded()` 的缺失分支会停留在错误页，`MainActivity` 不会调用 `showMainPage()`。

### Q6. 首次引导的词书单选、每日数量 Spinner 怎么绑定？用了哪些方法？

**功能目标：** 让首次用户在固定词书和固定每日数量列表中选择。

**实现步骤：**
1. `onWordBooksLoaded()` 调用 `updateBookOptionLabels()`，把数据库词数写进 `onboardingCet4Button`／`onboardingCet6Button` 等控件。
2. `bookCodeToRadioId()` 把偏好中的 `cet4`／`cet6` 映射到 RadioButton ID，`selectDailyGoal(spinner, goal)` 根据 `DailyGoalOptions.values().indexOf(goal)` 设置 Spinner。
3. `selectedGoal(spinner)` 从当前位置取回每日目标，位置非法时回退 `DailyGoalOptions.DEFAULT`。

**关键方法：**
- `MainActivity.updateBookOptionLabels()`、`bookCodeToRadioId()`、`selectDailyGoal()`、`selectedGoal()`。
- `DailyGoalOptions.values()`：固定 `[5,10,20,30,40,50,60,70,80,90,100]`。
- `AppPreferences.getSelectedBookCode()`／`getDailyGoal()`：读取上次偏好。

**边界与异常：** Spinner 只展示固定列表，不能用输入框写入任意值；`selectedGoal()` 对非法位置回退默认值 10。

**验证证据：** 引导页实测显示 CET4（4540 词）、CET6（2271 词）和 10 词／天，展开列表可选 5～100；`AppPreferencesTest` 覆盖目标默认与非法值回退。

### Q7. 点击“确认并开始”后 `confirmOnboarding()` 怎样保存偏好并进入首页？

**功能目标：** 一次确认同时确定词书、每日目标和引导完成标记。

**实现步骤：**
1. `MainActivity.confirmOnboarding()` 用 `findBookByCheckedId(onboardingBookGroup.getCheckedRadioButtonId())` 获取当前词书，空选择回退 CET4。
2. `selectedGoal(onboardingDailyGoalSpinner)` 读取目标，调用 `AppPreferences.completeOnboarding(book.getCode(), dailyGoal)`。
3. 随后 `syncSettingsFromPreferences()` 同步设置页控件，`showSelectedBook(book)` 更新当前书展示，最后 `showMainPage(PAGE_HOME)` 进入主界面。

**关键方法：**
- `MainActivity.confirmOnboarding()`：确认按钮入口。
- `AppPreferences.completeOnboarding()`：一次性写入 `selected_book_code`、`daily_goal`、`onboarding_completed=true`。
- `MainActivity.syncSettingsFromPreferences()`、`showSelectedBook()`、`showMainPage()`。

**边界与异常：** 找不到词书时直接 `return`，不保存半套偏好；`completeOnboarding()` 对非法 code／goal 抛 `IllegalArgumentException`，防止写入坏值。

**验证证据：** 模拟器选择 CET4／5 后点确认进入首页，强停重开直接进入首页；设置页显示同样的 5 词／天。

### Q8. 用户没点“确认并开始”退出时，重开仍进入引导的逻辑怎么实现？用了哪些方法？

**功能目标：** 未完成首次设置前，不把用户标记为已完成引导。

**实现步骤：**
1. `AppPreferences.isOnboardingCompleted()` 读取 `cardflow_prefs` 中的 `onboarding_completed`，默认值为 `false`。
2. 只有 `confirmOnboarding()` 调用 `completeOnboarding()` 才会把它写成 `true`。
3. 重开应用时 `onWordBooksLoaded()` 在两本词书齐全后重新检查该布尔值，为 `false` 就调用 `showOnboarding()`。

**关键方法：**
- `AppPreferences.isOnboardingCompleted()`：读取完成标记。
- `AppPreferences.completeOnboarding()`：唯一写入完成标记的引导入口。
- `MainActivity.onWordBooksLoaded()`／`showOnboarding()`：启动时恢复引导。

**边界与异常：** 用户只移动 RadioButton 或 Spinner 不会调用 `completeOnboarding()`；应用进程被杀或 Activity 重建也不会自动变成完成状态。

**验证证据：** 清空数据打开引导后不点确认直接强停，重开仍显示“先完成学习设置”；点确认后重开直接显示首页。

### Q9. `AppPreferences` 怎样校验并回退非法词书、每日目标和错误类型？

**功能目标：** 防止 SharedPreferences 中的坏值破坏引导、设置和学习逻辑。

**实现步骤：**
1. `DailyGoalOptions.isValidBookCode()` 只接受 `cet4`／`cet6`，`isValid()` 只接受固定列表值。
2. `setSelectedBookCode()`、`setDailyGoal()`、`completeOnboarding()` 写入前校验，非法值抛 `IllegalArgumentException`。
3. 读取时 `resolveBookCode()`／`resolveDailyGoal()` 对列表外值回退 CET4／10；`getSelectedBookCode()`／`getDailyGoal()` 捕获 `ClassCastException`，处理旧版本类型不匹配。

**关键方法：**
- `DailyGoalOptions.isValid()`／`isValidBookCode()`。
- `AppPreferences.resolveBookCode()`／`resolveDailyGoal()`。
- `AppPreferences.getSelectedBookCode()`／`getDailyGoal()`。

**边界与异常：** 三个键名分别为 `onboarding_completed`、`selected_book_code`、`daily_goal`，存放在 `cardflow_prefs`；读取回退不主动改写原值，但下次合法写入会覆盖。

**验证证据：** `AppPreferencesTest` 覆盖默认值、合法值、越界目标和非法词书回退；`AppPreferences` 代码中的 `ClassCastException` 分支覆盖错误类型。

### Q10. `DailyGoalOptions` 怎样固定每日数量？设置页怎样复用同一套值？

**功能目标：** 让引导页和设置页共享同一份合法目标和默认值。

**实现步骤：**
1. `DailyGoalOptions` 定义 `DEFAULT=10`、`BOOK_CET4="cet4"`、`BOOK_CET6="cet6"` 和私有不可变列表 `VALUES=[5,10,20,30,40,50,60,70,80,90,100]`。
2. `values()` 返回 `Collections.unmodifiableList(VALUES)`，页面用 `indexOf()`／`get()` 在 Spinner 位置和目标值之间转换。
3. 设置页 `MainActivity.setupSettingsListeners()` 读取选中位置后调用 `DailyGoalOptions.values().get(position)`，再写入 `AppPreferences.setDailyGoal()`。

**关键方法：**
- `DailyGoalOptions.values()`／`isValid()`。
- `MainActivity.selectDailyGoal()`／`selectedGoal()`。
- `MainActivity.setupSettingsListeners()`：设置页 Spinner 监听。

**边界与异常：** 列表外的目标无法通过 UI 产生，直接写偏好也会被 `AppPreferences` 拒绝或回退；活动轮创建时只使用当前目标作为上限，不修改旧轮大小。

**验证证据：** 引导和设置两个 Spinner 均使用 `DailyGoalOptions.values()`；`AppPreferencesTest` 验证 5、10、100 合法和 15、101 等非法值回退。

### Q11. 设置页修改词书和每日目标时怎样写入偏好？用了哪些方法？

**功能目标：** 让用户在完成引导后继续调整当前词书和目标。

**实现步骤：**
1. `MainActivity.setupSettingsListeners()` 为 `settingsBookGroup` 和 `settingsDailyGoalSpinner` 注册监听器。
2. 词书单选变化时调用 `findBookByCheckedId()`，若不是程序同步布局则 `appPreferences.setSelectedBookCode(selected.getCode())`，再刷新当前书与首页。
3. 目标变化时读取 `DailyGoalOptions.values().get(position)`，若与当前不同则 `setDailyGoal()` 并调用 `reconcileDailyGoal(newGoal)`。

**关键方法：**
- `MainActivity.setupSettingsListeners()`：设置页监听。
- `AppPreferences.setSelectedBookCode()`／`setDailyGoal()`：写入对应偏好。
- `MainActivity.reconcileDailyGoal()`：目标变更后的完成状态重算入口。

**边界与异常：** 存在 `updatingSettingsBookGroup` 之类的程序同步标志，避免程序初始化控件时反过来触发保存；无效选择不会写入。

**验证证据：** 模拟器中设置改词书后重启仍保留，改目标后首页预计天数和今日状态刷新；`AppPreferencesTest` 与设置页仪器测试路径覆盖持久化。

### Q12. 词书准备和首次引导的持久化逻辑怎么验证？用了哪些测试方法？

**功能目标：** 证明新库结构、词书数量、偏好默认值和首次分流均可复现。

**实现步骤：**
1. 纯逻辑测试验证 `AppPreferences` 的默认 CET4／10、合法值、非法值回退。
2. 仪器测试打开真实 SQLite，验证版本 4 和六张业务表，并用测试数据库检查 `getWordBooks()`。
3. 模拟器清空应用数据，断网启动，等待词库导入完成后检查引导页和词书数量。

**关键方法：**
- `AppPreferencesTest`：词书代码与每日目标规则。
- `LearningRepositoryInstrumentedTest.freshDatabaseUsesVersionFourSchemaWithoutLegacyTables`：建库结构。
- `MainActivity.loadWordBooks()`／`onWordBooksLoaded()`：真实启动路径。

**边界与异常：** 测试不能替代所有真机的首次导入耗时；真机首次启动仍需等待应用完成本地导入，不把“无网络导入”说成“零耗时”。

**验证证据：** 当前项目测试总数为 JUnit 12 个测试类／51 项、Pixel 8／API 37 仪器测试 12 个测试类／35 项；模拟器首次启动实测两本词书齐全后进入首次引导。
