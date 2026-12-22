# Last Signal

停电后，维修员穿过屋顶，找到中继钥匙，再到出口恢复广播。这是基于 FoP 的 Java / libGDX 模板搭出的第一个可玩版本。

**广播维修员**　[动作演示](docs/technician.gif) · [关卡预览](docs/technician-level.gif) · [透明图集](assets/platformer/technician/technician.png) · [切帧说明](assets/ASSETS.md#4-radio-technician-animation)。所有关卡默认使用橙色工装、青色围巾的维修员。

`GameAssets` 在启动时加载独立图集，关闭游戏时统一释放。`PlayerAnimator` 利用物理步选择眨眼、奔跑、跳跃、下落、冲刺和落地姿势。加速会同步提高跑步动画的播放速度。`WorldRenderer` 按脚底对齐并在向左时镜像，`PlayerEffects` 负责冲刺残影、受伤后仰和红闪。触碰开放的出口时立即结算，角色在接触的旗杆处落地并掏出扳手。此动作只改变画面，碰撞箱、计分和 BFS 规则保持原样。

## 开始运行

用 IntelliJ IDEA 打开仓库根目录，选择 **Run (Gradle)**。在 Windows PowerShell 也可以运行以下命令。项目使用 Java 17。

```powershell
.\gradlew.bat :desktop:run
```

- **New game** 按顺序进入 Rooftop crossing（rooftop）、Night patrol（test-actors）、Relay station（test-mechanics）。前两关可选 Next，第三关恢复广播后进入 Victory。生命耗尽进入 Game over。每关独立计分。
- **Select level** 可从任一主线关开始。额外的课程地图放在 `assets/worlds/`，也可以用 **Open .properties** 导入。**Random level** 保存到 `generated-worlds/` 再读回。导入和随机地图为独立关，完成后可以重玩或回主菜单。
- **Esc** 或切出游戏暂停，选择 Main menu 后可用 **Continue** 原地继续。只保留本次运行中的一局，开始另一关会替换它。关闭程序后仅保留设置和地图。菜单可用鼠标，或方向键选择、Enter 确认、Esc 返回。
- **A、D / 左右方向键** 移动，**空格 / 上方向键 / W** 跳跃，**S / 下方向键** 从单向平台落下，**左或右 Shift** 冲刺，**R** 重玩，**滚轮或 =、-** 缩放。上方箭头先指向最近的钥匙，解锁后或无钥匙时指向最近的出口。底栏显示每项操作的首选键。
- **Settings** 点击任意键位再按新键，冲突时提示并保留原键。Esc 始终能暂停或取消改键。音乐和音效每次调节 5%，全屏开关和 Restore defaults 立即生效。libGDX Json 将所有设置保存在工作目录的 `settings.json`，启动时校验类型、范围和重复键。损坏时显示警告并采用默认设置，再次修改设置时保存。

### 流程验收与答辩

1. 在第三关拿到加速后按 Esc 或切换窗口，等几秒再进设置，返回主菜单后继续。敌人、电线、时间、加速和冲刺应从原处接着运行。暂停时切换到 menu.mp3，恢复时从原位置续播 background.mp3。
2. 尝试把 Jump 设成 A，应提示冲突。改成 J 后回到游戏，检查底栏和实际跳跃，再重启验证保存。进入设置调音量、切换全屏并恢复默认。
3. 在小窗口和超宽窗口缩放、走到两端再跳，观察角色始终在横纵中间 80%，地图外能看到夜景。过第一关检查下一关，第二关耗尽生命检查重玩，第三关通关检查胜利和收集数。
4. 可单独执行 `.\gradlew.bat :desktop:flowCheck`，会短暂切换全屏，使用 `build/flow-check/run/` 的测试设置并保存截图。测试使用静音音频后端，检查调用顺序和释放。示例见[小窗口](docs/screens/small-home.png)、[超宽](docs/screens/wide-game.png)、[全屏](docs/screens/fullscreen-game.png)、[结算](docs/screens/victory.png)。

`PlatformerGame` 只保留一局和一个可复用菜单。暂停时 `MenuScreen` 只画上一帧，不调用 `GameWorld.advance`。恢复后第一帧丢弃菜单期间的时间差。`LevelCatalog` 负责主线顺序和读写地图。`Control` 定义默认键，`SettingsPanel` 接收改键和调节操作，`GameSettings` 校验并保存。`UiCanvas` 统一换算鼠标位置和界面尺寸，`Skyline` 用像素块绘制城市。镜头每个轴先在地图内跟随，视野大于地图时尽量完整显示地图，再限制角色到中心的距离不超过视野的 40% 减去半格，给角色留出宽度。

## 阶段 3.5 · 关卡制作

### 用文字画地图

把下图保存成 UTF-8 文本，也可直接用 [relay.txt](docs/levels/relay.txt)。从上往下画，每个字符占一格，允许行长度不同。底行对应 y=0，最左列对应 x=0。

```text
........K...........
.......===..........
.S..*...^......*..E.
######.#####..######
######.#####..######
```

| 字符 | 物体与编号 | 字符 | 物体与编号 |
| --- | --- | --- | --- |
| 空格或 `.` | 空格子，不输出 | `#` | 墙 0 |
| `\|` | 边界 1 | `S` | 入口 2 |
| `E` | 出口 3 | `^` | 地刺 4 |
| `P` | 巡逻敌人 5 | `K` | 钥匙 6 |
| `=` | 单向平台 7 | `A` | 攻击敌人 8 |
| `J` | 跳跃敌人 9 | `~` | 电线 10 |
| `+` | 爱心 11 | `>` | 加速 12 |
| `O` | 护盾 13 | `*` | 信号碎片 14 |

在根目录用 PowerShell 执行。输出文件名需以 `.properties` 结尾，为保护已有地图，重复导出时请改用新文件名。

```powershell
.\gradlew.bat :core:levelTool --args="convert docs/levels/relay.txt generated-worlds/my-relay.properties"
.\gradlew.bat :core:levelTool --args="check generated-worlds/my-relay.properties"
.\gradlew.bat :core:levelTool --args="generate 42 generated-worlds/my-42.properties"
```

[TextMap](core/src/de/tum/cit/fop/platformer/TextMap.java) 集中定义字符。报错中的行、列从 1 开始。把第一行的 K 改成 ? 会报第 1 行第 9 列。漏掉 S 或 E 时在图末位置（最后一行的下一行第 1 列）报告缺少的标记。游戏只加载转换后的课程文件。可从 **Select level** 选取导出的关卡，或用 **Open .properties** 打开[已转换示例](docs/levels/relay.properties)。从左边起跳到木板拿钥匙，越过地刺和最后的缺口到达旗杆。

### 检查和生成

- [LevelTool](core/src/de/tum/cit/fop/platformer/LevelTool.java) 提供转换、检查、种子导出三个命令。地图读写仍由 [LevelMap](core/src/de/tum/cit/fop/platformer/LevelMap.java) 负责。
- [LevelChecker](core/src/de/tum/cit/fop/platformer/LevelChecker.java) 从入口开始，复制角色身体，用 [PlatformMotion](core/src/de/tum/cit/fop/platformer/PlatformMotion.java) 逐步模拟走、跳、落下和穿过单向平台。BFS 按队列搜索落脚位置和门锁状态，沿途判断地刺、钥匙和出口接触。到达出口后按前驱回溯，得到能重放的输入序列。有多把钥匙时取得任意一把即可。无钥匙地图直接找出口。
- **仅检查静态地形。** 不模拟敌人、电线时机和道具效果。落脚横坐标先按半格分组，失败时改用八分之一格并尝试空中停步或延迟移动。每条路线保留实际坐标。失败信息标明入口到钥匙或钥匙到出口的哪一段没找到路线，并给出接近目标的可达位置。采样仍可能漏掉特别精细的操作。
- [LevelPiece](core/src/de/tum/cit/fop/platformer/LevelPiece.java) 定义 12 个片段，记录难度、左右地面高度和机制。[BfsLevelGenerator](core/src/de/tum/cit/fop/platformer/BfsLevelGenerator.java) 用种子依次选两轮简单、挑战、休息片段。六段互不重复，拼好后检查整张地图，失败才重新拼接，最多尝试 60 次。种子 0–999 的实际通关率为 100%，平均重试 0.000 次。[分布、截图与可玩样例](docs/levels/verification.md)。
- [WallTiles](core/src/de/tum/cit/fop/platformer/WallTiles.java) 只看上下左右的 0 号墙。列按独立、左端、中间、右端取 0、1、2、3，行按单层、顶面、内部、底边取 2、3、6、7。编号 7 的单向木板保持原样。详见[素材说明](assets/ASSETS.md)。

`3,8=0` 表示在 `(3,8)` 放一个墙块。坐标从左下角开始。课程编号为 `0` 墙，`1` 边界，`2` 出生点，`3` 出口，`4` 陷阱，`5` 敌人，`6` 钥匙。项目另用 `7` 表示单向平台。

## 阶段 2 的规则与地图编号

| 编号 | 物体 | 识别与行为 |
| --- | --- | --- |
| 3 | 出口 | 有钥匙的地图先显示锁块。碰到时提示“需要钥匙”，取得任意一把钥匙后移除所有锁块，播放一次 `door.ogg`。没有钥匙的地图一开始就能通关。 |
| 5 | 巡逻敌人 | 蓝色小怪以玩家基础速度的一半行走，碰墙、边界或缺口转向，两边都走不了就等待。 |
| 8 | 攻击敌人 | 红色尖盔，平时静止。玩家进入 5 格半径内时头顶出现感叹号，向玩家移动。遇墙、边界、地刺、电线或缺口停下，玩家离开范围后解除警戒。 |
| 9 | 跳跃敌人 | 橙色翅膀，每 2 秒在原列起跳一次，开阔处约跳 2 格，遇天花板会提前下落。 |
| 10 | 漏电电线 | 绿灯安全 2 秒，黄灯火花预警 1 秒，红灯电弧通电 1.5 秒，循环往复。底部短条表示当前阶段剩余时间，只有红灯阶段会伤人。 |
| 11 | 爱心 | 初始 3 条命，每颗加 1，上限 5。满命时爱心留在原处。 |
| 12 | 加速 | 箭头使跑速提高到 1.5 倍，持续 5 秒，再拾取刷新时长。 |
| 13 | 护盾 | 蓝色盾牌抵挡一次地刺、电线或敌人伤害，破盾后有 0.5 秒离开危险区。最多持有一个，掉落直接扣命并保留护盾。 |
| 14 | 信号碎片 | 金色圆片，每枚加 200 分。 |

冲刺沿按键方向持续 0.15 秒，未按方向键时沿角色朝向。速度为基础跑速的 3 倍，按下起算冷却 1 秒。冲刺不叠加加速，撞到墙、边界或锁块立即停止，途中仍会受伤。音效复用提高音调的 `powerup.ogg`。

受伤或跌出地图扣 1 条命。还有生命时回到入口，敌人按原类型复位。角色变红约 1 秒，伴有粒子、轻微震屏及 1.5 秒重生保护。钥匙、碎片、剩余加速时间和关卡计时保留，已收集物品不会重复出现。按 R 重开会清空上述状态。

[ScoreCalculator.java](core/src/de/tum/cit/fop/platformer/ScoreCalculator.java) 集中计算分数。每局从第一个物理步开始计时，取已过的整秒，通关或耗尽生命时冻结。总分为 `max(0, 3000 − 10 × 秒数) + 500 × 剩余生命 + 200 × 碎片数`。例如 7 秒通关，剩 4 条命、拿到 3 枚碎片，得分为 2930 + 2000 + 600 = 5530。

## 关卡运行方式

- `GameObject` 统一处理碰撞范围。移动角色继承 `Actor`，固定物体继承 `TileObject`，其中钥匙、出口和陷阱通过 `Trigger` 实现接触行为。
- `GameScreen` 每帧从 `InputController` 采样输入，调用 `GameWorld.advance`。每累计 1/120 秒执行一次物理更新。方向可以持续生效，跳跃、下落和冲刺按键只消费一次。
- `GameWorld` 根据地图和持钥匙状态，只为玩家的 `PlatformMotion` 设置额外碰撞类型。BFS 的试跳副本也按取钥匙前后的状态设置锁门。钥匙从未持有变成已持有时，世界依次发出 `KEY_COLLECTED` 和 `DOOR_OPENED`。
- `Enemy` 集中处理接触伤害与探路。`PatrolEnemy` 自己决定何时转向，`AttackEnemy` 根据玩家位置追踪，`JumpEnemy` 只控制起跳时机。`Wire` 用同一个阶段控制伤害和画面。`Pickup` 只在效果生效后隐藏。
- `GameEvents` 将事件通知本局的监听者。`AudioManager` 播放音效，`RespawnProtection` 收到复活事件后启动保护与闪烁。以后可以注册成就监听者。
- `WorldRenderer` 根据相邻物理位置插值绘制，`CameraController` 跟随玩家。`PlayerEffects` 负责残影、护盾光圈、受伤反馈和镜头偏移。`Hud` 固定在屏幕上，`KeyPrompt` 用像素字绘制中文提示，避免依赖系统字体。`GameAssets` 统一管理整个应用的资源。

## 回归检查

在根目录运行 `sh gradlew build`，Windows PowerShell 可运行 `.\gradlew.bat build`。只跑游戏逻辑回归时，运行 `sh gradlew :core:gameplayCheck` 或 `.\gradlew.bat :core:gameplayCheck`。

Gradle 的 `check` 会调用 `:core:gameplayCheck`。测试放在 `core/checks/`，不需要图形窗口、音频设备或第三方测试库。即使默认的 `:core:test` 显示 `NO-SOURCE`，也可以从 `:core:gameplayCheck` 下的五行 `Passed` 确认回放已执行。

- `GameplayCheck` 回放两张原有固定地图，核对通关帧、事件顺序、巡逻敌人和陷阱伤害、掉命保留钥匙、重开重置。将 30、60、120、144、240 FPS 下的普通跳跃和冲刺起跳与 60 个物理步的坐标、冷却对比。
- `MechanicsCheck` 用小地图逐项验证冲刺、锁门、无钥匙地图、四种道具、掉落、重生保护、电线和三种敌人，再在 `test-mechanics` 做一次完整按键回放，检查开门事件和 5530 分结算。
- `PlayerAnimationCheck` 记录玩家发出的绘制请求，检查待机两帧、跑步八帧、向左冲刺、起跳下落、落地和多出口地图的维修位置。
- `LevelToolCheck` 覆盖墙体 16 种邻接状态、字符坐标和错误提示、不规则地形、空中拾取、折返、单向平台和两段失败定位。
- `RouteCheck` 对种子 0–999 各生成两次，对照路线和地图文本，写出再读回。每关都用真实玩家回放，要求拿到钥匙、触发出口且保留三条命，不使用冲刺或加速。

### 手动试玩 test-mechanics

1. 向右走到爱心附近再按 Shift，观察残影、音效和冷却条，确认被第一格矮墙挡住。跳过墙，捡箭头和护盾，走过地刺应只破盾。
2. 在电线前观察完整周期。踏进红色电弧检查扣命、重生与闪烁。按 R 重玩，在绿灯或黄灯时通过。想单独验证坠落时，可跳过地刺保留护盾，再走进电线右侧的缺口。
3. 从缺口左缘跳上木板，观察红色敌人的感叹号，越过矮墙后观察蓝色巡逻和橙色原地跳跃。留意高处两枚碎片。
4. 从最后的木板下方走到旗杆，检查“需要钥匙”和锁块碰撞。向左跳上木板拿钥匙，听开门声，返回旗杆检查结算。按 R 再次确认计时和物品重置。

手动检查时，进入 **Rooftop crossing** 试跳并拿钥匙到旗杆。进入 **test-actors** 跳上木板拿钥匙，按 S 或下方向键落下，碰刺或敌人检查掉命、闪烁和音效，再按 R 检查重置。按 Esc 后选 **Select level → Random level**，用普通跳跃通关并观察镜头跟随。
