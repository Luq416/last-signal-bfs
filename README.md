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

## 项目结构

核心代码位于 `core/src/de/tum/cit/fop/platformer/`。[PlatformerGame.java](core/src/de/tum/cit/fop/platformer/PlatformerGame.java) 是入口，负责共享资源和画面切换。其余代码按职责放在六个包里。

| 包 | 职责 |
|---|---|
| `screen` | `MenuScreen` 处理菜单，`GameScreen` 读取按键并协调一帧的更新与绘制。 |
| `level` | `LevelMap` 表示网格与课程格式，`LevelFiles` 读写地图文件。 |
| `generation` | `BfsLevelGenerator` 用候选屋顶和可跳跃路线生成关卡。 |
| `object` | `GameObject` 保存公共数据，各子类定义自己的碰撞或接触行为。 |
| `gameplay` | `LevelSession` 管理一局的状态，`PlatformMotion` 处理移动碰撞，`PatrolEnemy` 管理敌人的巡逻。 |
| `render` | `LevelRenderer` 绘制关卡和 HUD，`VisualAssets` 加载画面所需的素材。 |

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
    MenuScreen *-- LevelFiles : 持有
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

在 [BfsLevelGenerator.java](core/src/de/tum/cit/fop/platformer/generation/BfsLevelGenerator.java) 里，`search` 按队列顺序探索 `(所在平台, 是否已拿钥匙)`，找到出口后沿 `previous` 回溯。它用 [PlatformMotion.java](core/src/de/tum/cit/fop/platformer/gameplay/PlatformMotion.java) 试跳。同一套移动和碰撞规则也用于玩家操作。

`3,8=0` 表示在 `(3,8)` 放一个墙块。坐标从左下角开始。课程编号为 `0` 墙，`1` 边界，`2` 出生点，`3` 出口，`4` 陷阱，`5` 敌人，`6` 钥匙。项目另用 `7` 表示单向平台。

[LevelMap.java](core/src/de/tum/cit/fop/platformer/level/LevelMap.java) 将这些编号读成对象。[LevelRenderer.java](core/src/de/tum/cit/fop/platformer/render/LevelRenderer.java) 根据编号选择贴图。素材说明见 [ASSETS.md](assets/ASSETS.md)。
