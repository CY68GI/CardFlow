# Tasks

## 1. 可扩展底栏与搜索页面外壳

- [x] 1.1 更新 `app-shell` / `onboarding-and-settings` 对应的实现约束：为底栏新增带图标的“搜索”菜单项，将 `MainActivity` 页面状态扩展为首页/搜索/设置三态并保持启动默认首页；用仪器测试验证三项底栏可见、往返切换不叠加页面且首页/设置原行为不回归
- [x] 1.2 在 `activity_main.xml` 的 `screen_container` 内加入搜索输入框、搜索按钮、结果 `ListView` 及加载/空结果/失败提示容器，确保搜索页保留底栏并适配系统栏；用 Pixel 8 仪器测试验证搜索控件显示且底栏仍可点击

## 2. 搜索查询与结果展示

- [x] 2.1 实现可独立单元测试的查询标准化与子串/排序规则：去除首尾空白、英文转小写、空查询识别、`%`/`_`/反斜杠转义和完全匹配优先；新增 JUnit 测试覆盖英文大小写、中文、空白、通配符和排序场景且全部通过
- [x] 2.2 实现只读单词搜索数据访问：限定当前 `book_id`，关联 `words` 与 `word_learning` 返回单词、音标、词性、释义、是否已掌握和累计答错次数；新增仪器测试验证 CET4/CET6 隔离、英文/中文匹配、完全匹配优先、原始顺序和 0 答错不显示，全部通过
- [x] 2.3 实现结果行模型、`BaseAdapter` 与异步搜索状态：提交查询后在后台读取并在主线程显示结果，隐藏缺失音标/词性及 0 次数，处理空白查询、无结果和查询失败，使用请求编号忽略过期回调；仪器测试验证结果字段、空状态和快速重复提交不会显示旧结果
- [x] 2.4 验证搜索严格只读并显示最新状态：在仪器测试中记录搜索前后 `word_learning` 与 `daily_book_stats` 数据不变，并在把某词置为已掌握后重新提交同一查询确认状态更新

## 3. 文档与集成验证

- [x] 3.1 更新 `README.md` 的底栏说明与“单词搜索”功能说明，记录当前支持首页/搜索/设置且搜索只读；人工核对 README 不包含“底栏只提供首页和设置”的过期描述
- [x] 3.2 在 Pixel 8 / API 37 模拟器完成集成验证：运行 `gradlew.bat testDebugUnitTest lintDebug assembleDebug connectedDebugAndroidTest` 全部通过，并人工验证首次引导、首页、设置、搜索间切换及无结果/查询成功界面

## Workflow follow-up

- 审查通过后归档 `08-word-search`，同步 `word-search` 新主规格与 `app-shell`、`onboarding-and-settings` 的修改。
- 后续 `09-learning-statistics-center`、`10-wrong-word-review`、`11-spelling-practice` 按顺序实施，继续复用可扩展底栏。
