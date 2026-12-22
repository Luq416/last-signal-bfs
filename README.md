# Last Signal

停电后，维修员穿过屋顶，找到中继钥匙，再到出口恢复广播。这是基于 FoP 的 Java / libGDX 模板搭出的第一个可玩版本。

## 开始运行

用 IntelliJ IDEA 打开仓库根目录，选择 **Run (Gradle)**。在 Windows PowerShell 也可以运行以下命令。项目使用 Java 17。

```powershell
.\gradlew.bat :desktop:run
```

- **Generate BFS level** 随机生成一关，将 `.properties` 保存到本地的 `generated-worlds/`，再读取文件并进入游戏。按 Esc 回到菜单后，可以重新打开这一关。
- **Rooftop demo** 进入固定的屋顶示例。可以把课程关卡放进 `assets/worlds/`，或用 **Open .properties map** 直接选择文件。
- **方向键 / A、D** 移动，**空格 / 上方向键 / W** 跳跃，**下方向键** 从单向平台落下，**R** 重玩，**Esc** 回菜单。

## 先读哪几个文件

1. [BfsLevelGenerator.java](core/src/de/tum/cit/fop/platformer/BfsLevelGenerator.java) 先生成候选屋顶。每个屋顶记录左端、右端和高度。程序试跳并记录能落在其他屋顶上的跳跃。
2. 在同一个文件的 `search` 里，BFS 按队列顺序探索 `(所在平台, 是否已拿钥匙)`。找到带着钥匙到达出口的状态后，沿 `previous` 回溯并保留路线上的屋顶。
3. [PlatformMotion.java](core/src/de/tum/cit/fop/platformer/PlatformMotion.java) 是试跳和玩家操作共用的移动与碰撞规则。
4. [LevelMap.java](core/src/de/tum/cit/fop/platformer/LevelMap.java) 读写坐标，`GameObjectFactory` 将编号转换为物体。素材说明见 [ASSETS.md](assets/ASSETS.md)。

`3,8=0` 表示在 `(3,8)` 放一个墙块。坐标从左下角开始。课程编号为 `0` 墙，`1` 边界，`2` 出生点，`3` 出口，`4` 陷阱，`5` 敌人，`6` 钥匙。项目另用 `7` 表示单向平台。

## 关卡运行方式

- `GameObject` 统一处理碰撞范围。移动角色继承 `Actor`，固定物体继承 `TileObject`，其中钥匙、出口和陷阱通过 `Trigger` 实现接触行为。
- `GameScreen` 每帧从 `InputController` 采样输入，调用 `GameWorld.advance`。每累计 1/120 秒执行一次物理更新。方向可以持续生效，跳跃和下落按键只消费一次。
- `GameWorld` 先移动玩家，再依次处理触发物和巡逻敌人。拾取钥匙时，`Key` 隐藏自身，世界保存持钥匙状态并发出 `KEY_COLLECTED`。掉命后钥匙保留，按 R 重开则重置。
- `GameEvents` 将事件通知本局的监听者。`AudioManager` 播放音效，`RespawnProtection` 收到复活事件后启动保护与闪烁。以后可以注册成就监听者。
- `WorldRenderer` 根据相邻物理位置插值绘制，`CameraController` 跟随玩家，`Hud` 独立显示状态。`GameAssets` 分别管理应用共享资源和各个画面的资源。

## 阶段 1 回归检查

在根目录运行 `sh gradlew build`，Windows PowerShell 可运行 `.\gradlew.bat build`。只跑游戏逻辑回归时，运行 `sh gradlew :core:gameplayCheck` 或 `.\gradlew.bat :core:gameplayCheck`。

Gradle 的 `check` 会调用 `:core:gameplayCheck`。测试放在 `core/checks/`，不需要图形窗口、音频设备或第三方测试库。即使默认的 `:core:test` 显示 `NO-SOURCE`，也可以从 `:core:gameplayCheck` 下的两行 `Passed` 确认回放已执行。

- `GameplayCheck` 按重构前记录的按键帧回放两张固定地图，核对通关帧、事件顺序、巡逻敌人和陷阱伤害、掉命保留钥匙、重开重置。另将 30、60、120、144、240 FPS 下半秒的右移起跳与 60 个物理步的坐标对比。
- `RouteCheck` 生成种子 0–999 的关卡，在内存中按地图格式写出并读回，沿 BFS 路线给真实玩家发送移动和地面起跳输入。每关都要拿到钥匙、触发出口且保留三条命。若回放失败，先按报出的种子复查地图和回放路线。

手动检查时，进入 **Rooftop demo** 试跳并拿钥匙到旗杆。进入 **test-actors** 跳上木板拿钥匙，按 S 或下方向键落下，碰刺或敌人检查掉命、闪烁和音效，再按 R 检查重置。按 Esc 回菜单后选 **Generate BFS level**，用普通跳跃通关并观察镜头跟随。
