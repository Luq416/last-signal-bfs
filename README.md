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
4. [LevelMap.java](core/src/de/tum/cit/fop/platformer/LevelMap.java) 负责读写坐标。[GameScreen.java](core/src/de/tum/cit/fop/platformer/GameScreen.java) 用编号对应的贴图绘制物体。原模板的素材说明见 [ASSETS.md](assets/ASSETS.md)。

`3,8=0` 表示在 `(3,8)` 放一个墙块。坐标从左下角开始。课程编号为 `0` 墙，`1` 边界，`2` 出生点，`3` 出口，`4` 陷阱，`5` 敌人，`6` 钥匙。项目另用 `7` 表示单向平台。
