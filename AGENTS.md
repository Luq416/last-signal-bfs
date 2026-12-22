# Last Signal 项目协作规则与进度

Last Signal 是基于 Java 17 和 libGDX 的 2D 平台游戏。停电后，维修员穿过屋顶，找到中继钥匙，恢复城市广播。

## 每次开始工作前

1. 先完整阅读项目根目录的 `AGENTS.md`，确认当前进度和本次任务。
2. 在项目根目录执行 `git status --short --branch`，记录分支、已有修改和未跟踪文件，保留用户及队友的工作。用 `git rev-parse --show-toplevel` 核对本机工作目录。个人版使用 `C:\Users\ZORO\Desktop\last-signal-bfs`，不要误改同名副本或团队仓库。
3. 首次接手时通读全部项目源码、`README.md` 和 `assets/ASSETS.md`。后续根据任务复核相关文件及变更。
4. 按用户分阶段给出的任务工作，每次只做当前阶段。发现范围外的问题时记录风险，等用户安排。不要自动提交 Git。

## 开发规则

### 技术与代码质量

- 使用 Java 17 和 libGDX，所有界面都用 libGDX 实现。
- 不新增第三方库，不使用 Ashley 或 gdx-ai。需要 JSON 时使用 libGDX 自带的 `com.badlogic.gdx.utils.Json`。
- 每个类只承担一项清晰的职责。命名明确，避免重复逻辑，不保留注释掉的代码。
- 为每个类和方法编写简洁、准确的 JavaDoc，包括构造器、私有方法和重写方法。

### 地图兼容性

保持课程地图的 `.properties` 格式，每个占用的格子写成 `x,y=id`，坐标原点在左下角。保留现有编号及含义。

| 编号 | 物体 |
| --- | --- |
| 0 | 墙 |
| 1 | 边界 |
| 2 | 入口（出生点） |
| 3 | 出口 |
| 4 | 陷阱 |
| 5 | 敌人，默认巡逻 |
| 6 | 中继钥匙 |
| 7 | 单向平台 |

- 必须能够打开任意符合格式的课程地图。遇到未知编号时记录日志并跳过该物体，继续加载其余内容。没有可见边界时使用隐形边界。
- 新物体从编号 8 开始分配，在 `README.md` 中记录编号和含义。同步检查 `LevelMap` 的编号校验和 `GameObjectFactory` 的对象创建逻辑。

### 物理与随机关卡

- 保留由 `delta` 累加驱动的固定步长物理。移动速度不能随渲染帧率改变。
- `BfsLevelGenerator` 的试跳和玩家移动共用 `PlatformMotion`，避免分开维护两套物理规则。
- 修改物理后，必须验证生成的随机关卡能靠基础移动和普通跳跃拿到钥匙、到达出口，不依赖冲刺、二段跳等额外能力。记录验证方式、范围和结果。

### 素材与音效

- 优先复用 `assets/` 中已有的素材和音效。需要新素材时先告知用户，不自行下载。
- 使用贴图前先打开图片，核对实际内容、位置和朝向，不能只依据文件名或文档选择。

## 每个阶段结束时

1. 在项目根目录运行 `sh gradlew build`。若环境阻止运行，说明原因和实际执行的替代命令，分别记录结果。
2. 每完成一个阶段，立即更新本文件的「当前进度」，写明最新状态、遗留问题和下一步。同步在「已完成阶段」追加日期、阶段名称、改动文件、验证结果和未验证事项。保留历史记录，不把未完成的工作列为已完成。
3. 再次检查 Git 状态，与开始时对照。列出本阶段改动的文件，逐项说明完成情况，明确区分既有改动。
4. 给出手动试玩步骤和预期现象。用通俗中文解释新增类的职责和关键设计，方便团队成员答辩。明确说明未验证内容。

## 当前进度

个人独立版对应桌面的 `last-signal-bfs`，IDEA 显示名配置为 `personal`，远程仓库为 `Luq416/last-signal-bfs`。

截至 2026-12-22，阶段 1（只重构，保留玩法）已完成，Gradle 构建和自动回归通过。阶段 2 未开始，等待用户指定下一步。

- **现有实现**　`GameObjectFactory` 负责从地图创建物体及重生时创建角色。`GameObject` 统一检查接触。`GameScreen` 协调输入、画面与切屏，`GameWorld.advance` 累加 delta，按每秒 120 个物理步处理规则。音效和重生闪烁监听本局事件。物理与 BFS 仍可脱离图形界面运行。
- **自动验证**　`build` 通过 `check` 运行 `:core:gameplayCheck`，检查两张固定地图、掉命与重开、五档帧率和 1,000 个种子。详见 README。另用临时 libGDX 回放核对本次构建与重构前工作区，5 组共 3,700 帧状态、事件序列及 745 个画面采样校验值一致。画面对比不在常规构建内。
- **待验证**　尚未真人试玩或试听音效，未确认 IDEA 窗口标题刷新。
- **已知风险**　没有钥匙的地图可以加载，但出口要求已持有钥匙。隐形边界目前只限制左右移动，下方为坠落死亡，顶部没有硬限制。单帧最多累计 0.1 秒，持续低于 10 FPS 时模拟可能变慢。BFS 以落到钥匙平台作为取钥匙的判断，未模拟完整的拾取和敌人、陷阱交互。

## 已完成阶段

| 日期 | 阶段 | 改动与验证 |
| --- | --- | --- |
| 2026-12-22 | 项目基线检查 | 读完 32 个 Java 文件、构建配置、两份说明和两张地图，查看地形与角色贴图表。未改源码。Git Bash 启动受限，改用 `gradlew.bat build --offline --no-daemon --console=plain` 构建成功。未试玩或批量验证随机地图。 |
| 2026-12-22 | 协作规则与进度记录 | 仅新增根目录 `AGENTS.md`，记录总规则、阶段流程、当前实现及风险。已核对 Git 状态。`sh gradlew build` 因 Git Bash 启动受限未执行到 Gradle，改用 `gradlew.bat build --offline --no-daemon --console=plain` 构建成功。未改玩法，未试玩。 |
| 2026-12-22 | IDEA 配置 | 本机 .idea/gradle.xml 和 .idea/misc.xml 均指定 temurin-17。IDEA 同步成功。Git Bash 受限，改用 `gradlew.bat build --offline --no-daemon --console=plain` 构建成功。未试玩。 |
| 2026-12-22 | 个人版命名 | .idea/.name 改为 personal。Git Bash 启动受限，改用 gradlew.bat build --offline --no-daemon --console=plain 构建通过。未确认窗口刷新，未试玩。 |
| 2026-12-22 | 个人版流程补充 | 仅更新 `AGENTS.md`，明确工作目录核对与逐阶段记录。Git Bash 启动受限，`sh gradlew build` 未启动 Gradle，改用 `gradlew.bat build --offline --no-daemon --console=plain` 构建成功。未试玩。 |
| 2026-12-22 | 阶段 1 · 重构与回归 | 调整 GameObject、GameObjectFactory、GameWorld、GameScreen、InputController、AudioManager 六个 Java 文件，分步编译通过。新增 GameplayCheck.java 和 RouteCheck.java，更新 core/build.gradle、README.md 与 AGENTS.md。Git Bash 启动受限，`sh gradlew build` 未启动 Gradle。改用 `gradlew.bat build --offline --no-daemon --console=plain --rerun-tasks`，7 项任务全部执行成功。固定地图、五档帧率、种子 0–999 及独立画面对比通过。未真人试玩或试听。 |
