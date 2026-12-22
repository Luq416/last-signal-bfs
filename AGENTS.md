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

截至 2026-12-22，阶段 1（重构）、阶段 2（角色、障碍和道具）和维修员图集已按用户要求分三次提交并同步至个人仓库 `main`（截至 `f98b3ba`）。2026-12-23，维修员接入、阶段 3 和阶段 3.5 均已通过本机构建，按用户要求分三次提交到个人仓库 `Luq416/last-signal-bfs` 的 `main` 分支。下一步可按 README 做真人试玩和试听，后续阶段等待用户安排。

- **阶段 3.5**　墙体按四邻自动选图，行 2、3、6、7 分别用于单层、表面、内部、底边。地图格式和运动规则不变。用 `:core:levelTool` 转换文字图、检查地形或复现种子。12 个片段每关抽取 6 个，简单、挑战、休息走两轮。种子 0–999 各生成两次，复现一致，1,000 关读回回放均成功，998 种不同布局，平均重试 0.000 次。分布、截图和地图见 `docs/levels/verification.md`。

- **阶段 3**　主线顺序 rooftop、test-actors、test-mechanics。导入和随机地图为单关。Esc 或失焦暂停，本次运行回到主菜单可 Continue。设置自动写入工作目录 settings.json。操作和手测见 README，截图在 docs/screens/。应用共享贴图、字体和音频。静音回放已覆盖菜单、结算、暂停、改键、音乐互斥与窗口模式，未真人试听或手动 Alt+Tab。

- **主角动画**　所有关卡使用 16 帧广播维修员图集。`PlayerAnimator` 按固定物理步选帧，绘制时对齐脚底，向左时镜像。通关立即计分，维修员在实际触碰的出口落地并拿出扳手。回放已核对转身、眨眼、冲刺、受伤重生和通关动作。
- **后续备选**　用户提到以后可能加入冲刺撞碎墙，等后续阶段明确要求再做。现在普通墙仍挡住冲刺，未新增墙体类型或地图编号。

- **现有实现**　`GameObjectFactory` 负责从地图创建物体及重生时创建角色。`GameObject` 统一检查接触。`GameScreen` 协调输入、画面与切屏，`GameWorld.advance` 累加 delta，按每秒 120 个物理步处理规则。音效和重生闪烁监听本局事件。物理与 BFS 仍可脱离图形界面运行。
- **阶段 2**　左右 Shift 冲刺，锁门提示“需要钥匙”，无钥匙地图直接开放。锁门碰撞仅由 `GameWorld` 为玩家设置。`5` 仍为巡逻敌人，`8–14` 依次为攻击敌人、跳跃敌人、漏电电线、爱心、加速、护盾、信号碎片。后续新编号从 15 开始。规则、计分和试玩路线见 README。
- **自动验证**　常规 `:core:gameplayCheck` 覆盖三张固定地图、独立机制、维修员动画、五档帧率和种子 0–999。阶段 2 另用构建产物回放种子 0–9999，逐关写出、读回，再用真实玩家的基础移动和地面起跳拿钥匙、到达出口，全部保留三条命。种子 196、231、600 的路线先经出口屋顶再折返，已让回放控制器第一次经过时瞄准锁旁的地面。以上 10,000 种子对应旧版生成器。新版本的验证范围见阶段 3.5。
- **画面与音效**　临时隐藏窗口用 libGDX 回放完整新关，确认残影、盾圈、敌人警示、电线三个阶段、锁门中文提示、受伤红闪与粒子、开门和 5530 分结算。9 个 OGG 文件均能解码，回放关闭音频。尚未真人试玩、试听或确认 IDEA 窗口标题刷新。
- **已知风险**　隐形边界目前只限制左右移动，下方为坠落死亡，顶部没有硬限制。单帧最多累计 0.1 秒，持续低于 10 FPS 时模拟可能变慢。静态 BFS 逐步检测钥匙、锁、出口和地刺，忽略敌人、电线时机及道具效果。按落脚位置分组，未找到路线时仍可能存在精细跳法。

## 已完成阶段

| 日期 | 阶段 | 改动与验证 |
| --- | --- | --- |
| 2026-12-22 | 项目基线检查 | 读完 32 个 Java 文件、构建配置、两份说明和两张地图，查看地形与角色贴图表。未改源码。Git Bash 启动受限，改用 `gradlew.bat build --offline --no-daemon --console=plain` 构建成功。未试玩或批量验证随机地图。 |
| 2026-12-22 | 协作规则与进度记录 | 仅新增根目录 `AGENTS.md`，记录总规则、阶段流程、当前实现及风险。已核对 Git 状态。`sh gradlew build` 因 Git Bash 启动受限未执行到 Gradle，改用 `gradlew.bat build --offline --no-daemon --console=plain` 构建成功。未改玩法，未试玩。 |
| 2026-12-22 | IDEA 配置 | 本机 .idea/gradle.xml 和 .idea/misc.xml 均指定 temurin-17。IDEA 同步成功。Git Bash 受限，改用 `gradlew.bat build --offline --no-daemon --console=plain` 构建成功。未试玩。 |
| 2026-12-22 | 个人版命名 | .idea/.name 改为 personal。Git Bash 启动受限，改用 gradlew.bat build --offline --no-daemon --console=plain 构建通过。未确认窗口刷新，未试玩。 |
| 2026-12-22 | 个人版流程补充 | 仅更新 `AGENTS.md`，明确工作目录核对与逐阶段记录。Git Bash 启动受限，`sh gradlew build` 未启动 Gradle，改用 `gradlew.bat build --offline --no-daemon --console=plain` 构建成功。未试玩。 |
| 2026-12-22 | 阶段 1 · 重构与回归 | 调整 GameObject、GameObjectFactory、GameWorld、GameScreen、InputController、AudioManager 六个 Java 文件，分步编译通过。新增 GameplayCheck.java 和 RouteCheck.java，更新 core/build.gradle、README.md 与 AGENTS.md。Git Bash 启动受限，`sh gradlew build` 未启动 Gradle。改用 `gradlew.bat build --offline --no-daemon --console=plain --rerun-tasks`，7 项任务全部执行成功。固定地图、五档帧率、种子 0–999 及独立画面对比通过。未真人试玩或试听。 |
| 2026-12-22 | 阶段 2 · 角色、障碍和道具 | 新增 10 个文件，更新 22 个文件，明细见下。沙箱内 Git Bash 启动受限，沙箱外重跑 `sh gradlew build` 成功，6 项执行、1 项已是最新。三张固定地图、五档帧率、独立机制和 1,000 个随机种子通过。另做 10,000 个种子的基础跳跃回放、隐藏窗口回放和 OGG 解码检查。桌面 JAR 已包含新图及音效。未真人试玩或试听。 |
| 2026-12-22 | 维修员图集与预览 | 新增 `assets/platformer/technician/technician.png` 和 `technician.atlas`、`docs/technician.gif`、`docs/technician-level.gif`、`docs/technician-prompt.txt`，更新 README.md、assets/ASSETS.md、AGENTS.md。临时 libGDX 回放验证 16 帧、脚底对齐及测试关 5530 分结算，两份 GIF 分别解码 48、106 帧。根目录 `sh gradlew build` 通过，桌面 JAR 包含两份图集文件。未替换正式角色，未真人试玩。 |
| 2026-12-22 | 维修员接入游戏 | 新增 2 个 Java 文件，更新 11 个 Java 文件和 3 份文档，明细见下。根目录 `sh gradlew build` 通过，6 项执行、1 项已是最新。核对了 JAR 中的图集和动画类。三张固定地图、独立机制、动画、五档帧率与 1,000 个随机种子通过。隐藏窗口回放正式 GameScreen，确认测试关 5530 分结算、重开、触电重生和转身眨眼。回放 GIF 完整解码 106 帧。未真人试玩或试听。 |
| 2026-12-23 | 阶段 3 · 游戏流程 | 文件见下。沙箱内 Git Bash 启动受限，在沙箱外根目录 `sh gradlew build` 通过，5 项执行、2 项已是最新。固定关、动画、五档帧率和 1,000 种子通过。`:desktop:flowCheck` 通过，640×360、1680×540、2560×1600 全屏和三种结算已截图。50 轮切换受管纹理保持 6 张，静音后端检测两条曲目互斥且退出释放。验证了暂停回调，未手动切换焦点、试听或做长期堆分析。 |
| 2026-12-23 | 阶段 3.5 · 关卡工具 | 文件见下。沙箱内 Git Bash 启动受限，在沙箱外根目录 `sh gradlew build` 通过，6 项执行、1 项已是最新。静态地图、16 种拼贴、字符报错及 1,000 个种子回放通过。另跑转换、检查、种子导出和 `:desktop:flowCheck`，保存 3 个随机关卡截图及地图。未真人试玩，样本未触发重试分支，未评估敌人和电线时机。 |

### 阶段 3.5 文件清单

以上一阶段末尾为基线，保留维修员和阶段 3 工作。Java 文件省略扩展名。

| 范围 | 新增 | 更新 | 完成内容 |
| --- | --- | --- | --- |
| 墙体 | WallTiles | GameAssets、WorldRenderer、assets/ASSETS.md | 放大核验贴图，按相邻墙选择行列，不改原地图或碰撞。 |
| 制作工具 | TextMap、LevelTool、LevelChecker、LevelPiece | core/build.gradle、BfsLevelGenerator、PlatformMotion | 离线命令、逐格 BFS、片段库及拼接。物理类只增加复制状态的构造器。 |
| 验收 | LevelToolCheck | GameplayCheck、RouteCheck、FlowCheck | 地形检查、真实角色回放、重复种子、统计与截图。 |
| 示例和记录 | docs/levels/ 下的 relay.txt、relay.properties、seed-7.properties、seed-42.properties、seed-999.properties、verification.md，docs/screens/ 下的 seed-7.png、seed-42.png、seed-999.png | README.md、AGENTS.md，docs/screens/ 下的 complete、fullscreen-game、fullscreen-pause、game-over、small-game、small-levels、victory、wide-exit、wide-game、wide-pause、wide-zoom 共 11 张 PNG | 手测与答辩说明、验收数据、示例地图和拼贴后的新截图。 |

### 阶段 3 文件清单

开始时已有维修员接入的 14 处修改与 2 个未跟踪文件，详见下方原清单。本阶段在此基础上修改，Java 文件省略扩展名。

| 范围 | 新增 | 更新 | 完成内容 |
| --- | --- | --- | --- |
| 流程 | LevelCatalog | PlatformerGame、GameScreen、MenuScreen、DesktopLauncher、GameWorld、LevelMap | 主线、导入、保留当前局面、失焦暂停与结算统计。 |
| 设置和资源 | GameSettings、Control、SettingsPanel | InputController、AudioManager、GameAssets、.gitignore | JSON、可重绑键位、音量、全屏与应用级资源释放。 |
| 绘制 | UiCanvas、Skyline | CameraController、Hud、WorldRenderer | 动态视口、缩放、夜景、操作提示与目标箭头。 |
| 验收 | desktop/checks 下的 FlowCheck、docs/screens/ 的 16 张 PNG | desktop/build.gradle、README.md、assets/ASSETS.md、AGENTS.md | 单独的桌面回放任务、操作说明和验收记录。 |

### 维修员接入文件清单

开始时个人版 `main` 工作区干净。下列 Java 文件省略扩展名。临时回放和截图仅保存在 Git 忽略的 `build/technician-integration/` 内。

| 范围 | 新增 | 更新 | 完成内容 |
| --- | --- | --- | --- |
| 角色 | PlayerAnimator | Player、Actor、Enemy | 根据玩家动作选帧，敌人继续使用原有两帧动画。 |
| 图集与绘制 | — | GameAssets、Sprite、WorldRenderer、PlayerEffects | 加载并检查图集，切换玩家贴图，处理左右朝向、脚底位置、冲刺残影和受伤效果。 |
| 出口 | — | GameObject、Exit、GameWorld | 记录实际触碰的出口，用于通关后的维修动作。保持钥匙判定、碰撞和结算时机。 |
| 检查 | PlayerAnimationCheck | GameplayCheck | 检查动作、方向、落地和多出口地图的维修位置。 |
| 文档 | — | README.md、assets/ASSETS.md、AGENTS.md | 更新试玩说明、图集用法及进度。 |

### 阶段 2 文件清单

以本轮开始时桌面个人版的文件内容为准，Java 文件省略扩展名。开始时已有未提交和未跟踪文件，保留既有工作。

| 范围 | 本轮新增 | 本轮在原文件上更新 | 完成内容 |
| --- | --- | --- | --- |
| 输入与物理 | — | InputController、Player、Actor、PlatformMotion | 双 Shift 单次输入、朝向、倍率、冲刺冷却与碰墙中断，支持玩家专属碰撞。 |
| 关卡与规则 | Pickup、Wire、ScoreCalculator | LevelMap、GameObject、GameObjectFactory、GameWorld | 解析和创建编号 8–14，处理锁门、重生、道具、伤害、电线时序和分数。 |
| 敌人 | PatrolEnemy、AttackEnemy、JumpEnemy | Enemy | 共用探路和接触伤害，按子类实现状态转换，重生恢复原类型。 |
| 声画与操作反馈 | PlayerEffects、KeyPrompt | GameScreen、Hud、CameraController、WorldRenderer、Sprite、GameEvent、AudioManager、RespawnProtection | 角色与道具外观、提示、计时、冷却、开门声、受伤反馈及结算。 |
| 地图与检查 | assets/worlds/test-mechanics.properties、MechanicsCheck | GameplayCheck、RouteCheck | 检查关卡、物品效果、出口、敌人、计分、角色移动和生成路线。 |
| 文档 | — | README.md、assets/ASSETS.md、AGENTS.md | 记录编号、素材位置、手动试玩、阶段进度与验证范围。 |

开始前已有改动且本轮未动的文件包括 `BfsLevelGenerator.java`、`MenuScreen.java`、`PlatformerGame.java`、`DesktopLauncher.java`、`core/build.gradle` 和 `assets/worlds/test-actors.properties`。临时检查及截图仅在被忽略的 `build/phase2-audit/` 下。
