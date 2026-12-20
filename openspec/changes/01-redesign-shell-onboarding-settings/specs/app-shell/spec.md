# Spec Delta

## MODIFIED Requirements

### Requirement: 启动器显示应用名 CardFlow
应用安装后 MUST 在 Android 启动器中以 `CardFlow` 作为显示名称；首次使用且词库准备完成后 MUST 先进入首次引导，完成引导后的启动 MUST 进入带首页/设置底栏的主界面。

#### Scenario: 从启动器打开应用
- **WHEN** 用户新安装应用并从 Android 启动器点击 `CardFlow` 图标
- **THEN** 应用先完成词库准备，再进入首次引导，不会在确认引导前直接进入可操作的首页

#### Scenario: 完成引导后从启动器打开应用
- **WHEN** 用户已完成首次引导并再次从启动器点击 `CardFlow`
- **THEN** 应用直接进入带首页/设置底栏的主界面首页