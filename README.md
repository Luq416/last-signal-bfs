# Last Signal

停电后，维修员穿过屋顶和各个维修区，找到中继钥匙，再登上发射塔恢复广播。项目基于 FoP 的 Java / libGDX 模板。

## 开始运行

用 IntelliJ IDEA 打开仓库根目录，选择 **Run (Gradle)**。在 Windows PowerShell 也可以运行以下命令。项目使用 Java 17。

```powershell
.\gradlew.bat :desktop:run
```

- **Campaign** 从最远已解锁的关卡开始。先到安全屋顶，找到这一关的中继钥匙，再碰出口。通关时解锁下一关，按 **Enter** 继续。进度保存在本机。
- **选关列表** 用 **↑ / ↓** 选择关卡。选中的关卡用金色文字高亮，列表会自动滚动，让按钮完整可见。按 **Enter** 或点击按钮打开已解锁的关卡。确认锁定关卡时，菜单会提示需要先通过哪一关。也可以用鼠标滚轮或拖动右侧滚动条浏览列表。
- **Endless BFS** 从第 1 轮开始，每次按 **Enter** 前进时生成下一张地图。整局共用三条命，结束时显示完成轮数，按 **R** 开始新一局。生成的地图在 `generated-worlds/endless/`，可用 **Open .properties map** 重开单张文件。
- **Open .properties map** 可直接选择地图文件。主菜单列表里还有 `assets/worlds/` 的其他地图、**Rooftop demo** 和 **Generate BFS level** 单关生成入口。
- **方向键 / A、D** 移动，**空格 / 上方向键 / W** 跳跃，**下方向键** 从单向平台落下，**R** 重玩。游玩时 **Esc** 暂停或继续，暂停时 **Enter** 返回菜单。到达出口或用完生命后，**Esc** 直接回菜单。

## 主线地图

| 关卡 | 地形与主要挑战 |
|---|---|
| 01 Roof Access | 安全屋顶、断层、第一次遇到尖刺，绕到上层取钥匙，再越过巡逻屋顶。 |
| 02 Transmitter Deck | 在巡逻平台和上方通道之间选路，折返爬塔并从上层跨过消失的下层屋顶。 |
| 03 Service Shaft | 在维修竖井左右折返，从顶层取钥匙，再从高到低跳下。 |
| 04 Solar Array | 躲避分散的尖刺，选择绕过巡逻敌人的高低路线，登上太阳能板架。 |
| 05 Ventilation Works | 走出低矮屋檐后先跳过尖刺，落地后再跳过缺口。下到进气口取钥匙，再从另一侧爬出去。 |
| 06 Freight Terminal | 从货运起重机下到仓储区，再沿货堆和高处踏板离开。 |
| 07 Storm Drain | 从屋顶下到排水渠低处，再沿单向平台爬到对岸。 |
| 08 Relay Maze | 从底层走到最右侧楼梯，再向左折返到高处拿钥匙，最后横穿上层。 |
| 09 Antenna Spine | 窄屋顶接连升高，组合尖刺、巡逻敌人和高低落点。 |
| 10 Last Broadcast | 拿到最后一把中继钥匙后跨过暴露屋顶，登上主发射塔。 |

## 项目结构

核心代码位于 `core/src/de/tum/cit/fop/platformer/`。[PlatformerGame.java](core/src/de/tum/cit/fop/platformer/PlatformerGame.java) 是入口，负责共享资源和画面切换。其余代码按职责放在六个包里。

| 包 | 职责 |
|---|---|
| `screen` | `MenuScreen` 处理菜单，`GameScreen` 读取按键并协调一帧的更新与绘制。 |
| `level` | `LevelMap` 表示网格与课程格式，`LevelFiles` 读写地图文件，`Campaign` 定义主线顺序。 |
| `generation` | `BfsLevelGenerator` 用候选屋顶和可跳跃路线生成关卡。 |
| `object` | `GameObject` 保存公共数据，各子类定义自己的碰撞或接触行为。 |
| `gameplay` | `LevelSession` 管理一局的状态，`PlatformMotion` 处理移动碰撞，`PatrolEnemy` 管理敌人的巡逻。 |
| `render` | `LevelRenderer` 绘制关卡和 HUD，`VisualAssets` 加载画面所需的素材。 |

### 菜单输入与滚动

菜单打开时，`Stage` 用 `setKeyboardFocus(levelList)` 把上下键和回车交给关卡列表，用 `setScrollFocus(levelList)` 把鼠标滚轮交给同一个列表。`bindCampaignKeys()` 响应按键并更新 `selectedIndex`，`revealSelectedLevel()` 调用 `scrollTo()` 确保选中的按钮完整可见。键盘确认和鼠标点击都通过 `openCampaign()` 检查关卡是否已解锁。[MenuScreen.java](core/src/de/tum/cit/fop/platformer/screen/MenuScreen.java)

### 地图对象的继承关系

```mermaid
classDiagram
    class GameObject {
        <<abstract>>
        +x() int
        +y() int
        +tileId() int
        +isSolid() boolean
        +supportsLanding() boolean
        +contact() Contact
    }
    GameObject <|-- Wall
    Wall <|-- WorldBorder
    GameObject <|-- OneWayPlatform
    GameObject <|-- Entry
    GameObject <|-- Exit
    GameObject <|-- Trap
    GameObject <|-- Enemy
    GameObject <|-- Key
    LevelMap *-- "0..*" GameObject : 地图对象
```

### 游戏运行时的类关系

```mermaid
classDiagram
    PlatformerGame ..> MenuScreen : 创建
    PlatformerGame ..> GameScreen : 创建
    PlatformerGame ..> VisualAssets : 加载样式
    PlatformerGame *-- LevelFiles : 读写地图
    PlatformerGame ..> Campaign : 主线顺序
    PlatformerGame ..> BfsLevelGenerator : 生成无尽轮次
    MenuScreen --> LevelFiles : 读取所选文件
    MenuScreen ..> BfsLevelGenerator : 生成
    LevelFiles ..> LevelMap : 读写
    BfsLevelGenerator ..> LevelMap : 创建
    BfsLevelGenerator ..> PlatformMotion : 试跳
    GameScreen *-- LevelSession : 更新状态
    GameScreen *-- LevelRenderer : 绘制
    LevelSession --> LevelMap : 使用
    LevelSession *-- PlatformMotion : 玩家移动
    LevelSession *-- "0..*" PatrolEnemy : 巡逻敌人
    PatrolEnemy *-- PlatformMotion : 敌人移动
    PatrolEnemy --> Enemy : 出生位置
    LevelRenderer ..> LevelSession : 读取状态
    LevelRenderer ..> VisualAssets : 加载贴图
```

### 从 BFS 开始读

在 [BfsLevelGenerator.java](core/src/de/tum/cit/fop/platformer/generation/BfsLevelGenerator.java) 里，随机数先决定屋顶高度、间距、单向平台和陷阱。然后 `search` 按队列顺序探索 `(所在平台, 是否已拿钥匙)`，找到出口后沿 `previous` 回溯。试跳与真实操作使用同一个 [PlatformMotion.java](core/src/de/tum/cit/fop/platformer/gameplay/PlatformMotion.java)。无尽模式前十轮逐渐增加地形难度，之后继续使用新种子生成关卡。

`3,8=0` 表示在 `(3,8)` 放一个墙块。坐标从左下角开始。课程编号为 `0` 墙，`1` 边界，`2` 出生点，`3` 出口，`4` 陷阱，`5` 敌人，`6` 钥匙。项目另用 `7` 表示单向平台。

[LevelMap.java](core/src/de/tum/cit/fop/platformer/level/LevelMap.java) 将这些编号读成对象。[LevelRenderer.java](core/src/de/tum/cit/fop/platformer/render/LevelRenderer.java) 根据编号选择贴图。素材说明见 [ASSETS.md](assets/ASSETS.md)。
