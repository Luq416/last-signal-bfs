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

2026-12-27，桌面个人版 main，阶段 7 的实现、文档和 Windows 回归已完成。本轮在 71cddbb 及阶段 6 未提交工作上继续，未提交 Git。没有更改地图布局、编号、物理参数或依赖。接下来按 [演示和首次试玩表](docs/stage7.md) 做真人盲测与跨平台复测，后续阶段等待安排。以下旧条目保留作历史记录。

- **分发与存盘**　`desktop/build/libs/last-signal.jar` 仅需 Java 17 和图形桌面。设置、进度及游戏生成的地图已移到 Java 用户主目录下的 `.last-signal`。首次缺少目标文件时从旧工作目录复制同名 JSON，保留原件。读取失败的文件在首次替换前保留独立 .bak。选择器继续识别旧地图目录。JAR 内置关卡通过 worlds/index.txt 发现。
- **体验**　开场教目标和实际按键，HUD 说明当前位置、目标、伤害原因与重试方法。电线用平线、感叹号、锯齿配计时条。设置可关闭震屏、减少闪烁或放大 HUD。尘土、拾取和冲刺效果排在危险物后方。触旗立即结算，接通动画可跳过。
- **遗留项**　Linux 和 macOS 的独立启动、真实试听、手动切焦点、系统选图框和首次玩家的难度反馈待验。自动暂停测试模拟一小时。导入图可能无解，已测的下层与回跳点不能覆盖任意位置。困难档相同路线晚一秒有 323/1,000 次破盾或掉命。文件系统需支持原子替换，未做硬断电实测。

2026-12-26，桌面个人版 main 阶段 6 基于 71cddbb，开始时工作区干净。已完成存档、商店、成就、控制台、排行榜及十项扩展回归。本地未提交。下一步按 README 阶段 6 试玩与答辩表真人复测，后续阶段等待安排。

- **阶段 6**　同一工作目录内的 progress.json 版本 1 保存一个活动关卡或结算、原地图、永久内容、钱包、成就和每关前十。暂停、通关和运行中正常关闭会存盘，失败清当前局。兼容两种旧档。Settings → Clear save 需确认，保留设置。普通通关入账碎片，Shop 提供两款永久配色。Achievements 有十项，Leaderboard 按分数降序、同分计时升序。F1 可改键，作弊局重玩、读档保持练习状态。菜单重新选关可正常排名。
- **限制**　只恢复玩法状态，不保存缩放、音频进度和瞬时特效。坏档提示后以新档开始，后续保存可能覆盖坏档。CRC32 检测意外损坏，不能防本机人为改档。文件系统需支持同目录原子替换。未做强制断电或磁盘故障实测。

2026-12-23，阶段 5 后续微调基于 070e79b，第二关两台移动平台降低一格，升降台箭头分开显示，修复从屋顶走上升降台时穿过台面的问题。等待真人复测。

个人独立版对应桌面的 `last-signal-bfs`，IDEA 显示名配置为 `personal`，远程仓库为 `Luq416/last-signal-bfs`。

2026-12-23，桌面个人版 main 已完成阶段 5 实现与本机回归，起点 ac39cb3，开始时工作区干净。阶段 5 按用户要求提交至个人仓库 main。Windows 独立包由 :desktop:dist 生成到 desktop/build/libs/last-signal.jar。下一步按 README 的阶段 5 试玩指南检查手感、难度和试听，后续阶段等待用户安排。

- **主线与存档**　First light → Switchyard → Substation → Skybridge → Beacon hill。Kit 和 Jo 从停电求救到恢复疏散广播，五处中继各需一把钥匙，左右都有码 1 的专属实体边界。前三关支持基础跳跃，后两关设计了五格断桥，按提示用冲刺跳。最后点亮塔身和城市，主菜单保持亮塔。New game 从开场开始，已通关数量、两项能力和两件藏品保存在 progress.json，兼容旧整数文件，恢复设置不清进度。Continue 从阶段 6 起可跨进程恢复单局。
- **自定义与课程地图**　Select level → Custom levels 列出其他 worlds 地图、rooftop 和 generated-worlds，支持单关导入与三档生成。test-actors 与 test-mechanics 原样移至 core/checks/worlds，不打入 JAR。原编号 0–14 兼容，15–27 为新机关和收藏。下一新编号为 28。五张新单关排在生成文件之前。仍可用 :core:levelTool 转换文字图、检查地形和导出种子，generate 可在末尾加 easy、normal 或 hard，默认为 normal。
- **画面和音频**　角色沿用 16 帧维修员，0 号墙按四邻选图。GameAssets 加载原背景表的云层，Skyline 以不同速度绘制楼群和广播塔。主菜单、游玩、暂停分别使用 menu.mp3、background.mp3、standby.wav。第三首为本地合成的 16 秒循环。设置保存在 settings.json。
- **机制**　GameObjectFactory 创建物体，GameWorld.advance 每秒 120 个固定物理步，PlatformMotion 供玩家和 BFS 共用。两侧 Shift 冲刺，锁门提示“需要钥匙”，无钥匙且无编号开关的地图直接开放。5 为巡逻敌人，8–14 为攻击敌人、跳跃敌人、电线、爱心、加速、护盾、信号碎片。普通墙仍挡住冲刺。冲刺碎墙仅是后续备选。
- **阶段 5**　First light 与 Switchyard 出生点左边各有一个永久能力宝箱。第一关有两处木板下方的密室，F 破坏粉色墙，3 枚碎片开另一扇门。第二关有移动台和塌落板的可选高处路线。Custom levels 的 power-room 独立配电，E 操作，错误顺序或红色复位台清零，R 重开。F 和 E 均可改键。独立图与导入图也可解锁永久能力和藏品，主线关数仅由正式关推进。
- **当前验证范围**　:core:gameplayCheck 已覆盖五张正式关的零升级和全升级通关、两条主线支路、五张扩展单关、旧地图、独立机制、动画、五档帧率及三档各 1,000 个种子。每张生成图拼完再检查，避开槽底和电线接触区，随后按真实时钟回放。立即出发的验收路线均可无伤通关，无需冲刺、加速或消耗护盾。困难档相同输入晚 1 秒有 323/1,000 次破盾或掉命。旧阶段数据只对应当时版本。见 docs/levels/verification.md 和 README 最后的 19 项对照表。
- **遗留项**　真人试玩难度、扬声器试听、手动 Alt+Tab 和实际系统文件选择器操作待确认。无可见边界的导入地图只限制左右，下方坠落扣命，顶部没有硬限制。单帧最多累计 0.1 秒，持续低于 10 FPS 时模拟可能变慢。一般静态检查忽略敌人、电线时机及增益，不能验证冲刺跳、移动台、地形破坏、碎片门或供电，搜索采样也可能遗漏精细路线。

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
| 2026-12-23 | 阶段 4 · 五站广播主线与最低要求 | 文件见下。沙箱内 Gradle 缓存锁与 Git Bash 启动受限，在沙箱外根目录 sh gradlew build 通过，最终 2 项执行、6 项已是最新。另跑 :desktop:dist、:desktop:flowCheck、独立 JAR 隐藏窗口首帧与本地音频解码。五关依次通关、三档共 3,000 次读回回放、50 轮切换、三路音乐互斥释放和九个音效调用均通过。静音测试，未真人试玩、试听、手动切焦点或点击系统对话框。 |
| 2026-12-23 | 阶段 5 · 机关、成长、密室与独立配电关 | 文件见下。五项逐项完成后均用 gradlew.bat :core:compileJava :core:compileRegressionJava :desktop:compileJava --offline --console=plain 编译通过。沙箱限制 Gradle 缓存锁与 Git Bash，沙箱外根目录 sh gradlew build 最终通过，3 项执行、5 项已是最新。:desktop:flowCheck :desktop:dist 通过。五关零升级及双能力、两条支路、五张单关、三档 3,000 次读回与旧档迁移通过。已核对截图与 JAR。未真人试玩、试听、手动切焦点或点击系统文件对话框。 |
| 2026-12-23 | 第二关上台难度微调 | 更新 assets/worlds/switchyard.properties、ExtensionCheck.java 和 AGENTS.md。从爱心位置左跳，360 个起跳时刻中能落稳的从 16 个增至 136 个。普通跳高处路线、五关、三档 3000 张图、sh gradlew build 和 :desktop:dist 通过。未真人试玩，旧截图仍为调整前高度。 |
| 2026-12-23 | 升降台方向和碰撞修复 | 更新 DeviceRenderer、Actor、GameWorld、MovingPlatform、PlatformMotion 和 AGENTS.md。临时回放在 lift-yard 与可降至屋顶下方的测试图分别验证上升和下降各 10 次，均连续乘坐两周期。上下台、从下方跳起和 84 组方向与高度差组合通过。sh gradlew build、三档 3,000 次基础路线回放与 :desktop:dist 通过。未真人试玩。 |
| 2026-12-26 | 阶段 6 · 存档和外围系统 | 文件见下。PowerShell 初始 PATH 没有 sh，沙箱内 Windows wrapper 受 Gradle 缓存锁限制。补上 Git bin 后在沙箱外根目录运行 sh gradlew build、:desktop:resumeCheck（含 :desktop:flowCheck）与 :desktop:dist 通过。五关、五档帧率、三档共 3,000 次基础路线、六处读档后各 240 步回放、旧档、损坏、商店、十项成就、作弊、前十排序和清档均通过。第二个 JVM 验证 Continue 恢复移动平台乘坐和练习状态，未上榜。已核对截图与 JAR 内容。未真人试玩、试听、手动切焦点或点击系统对话框。 |
| 2026-12-27 | 阶段 7 · 首次试玩与独立分发 | 文件和验证见下。Git Bash 启动报 0xC0000022，根目录 sh gradlew build 和 sh gradlew :desktop:dist 均未进入 Gradle。Windows wrapper 离线重跑构建、打包、桌面与独立包验证，13 项全部执行成功。项目外空目录单 JAR 窗口正常启动与退出。Linux、macOS、首次真人试玩与设备实测仍待验证。 |

### 阶段 7 文件清单

基线为个人版 main...origin/main，开始时 32 项已修改、12 项未跟踪，均来自既有工作。以下 Java 名省略扩展名。阶段 6 清单列出的文件保留其原有功能。本轮新增 4 个 Java 类，删除 1 个重复提示类。未改团队仓库或玩家真实存档。

| 范围 | 本轮文件 | 完成内容 |
| --- | --- | --- |
| 原因与交互 | 新增 DamageCause，更新 GameObject、GameObjectFactory、Enemy、AttackEnemy、JumpEnemy、PatrolEnemy、Trap、Wire、GameWorld、Player、GameEvent | 传递六种伤害来源、护盾和复活提示，增加落地事件，统一角色术语。 |
| 界面和表现 | 更新 GameScreen、Hud、UiCanvas、MenuScreen、DeveloperConsole、AchievementManager、SettingsPanel、Campaign、CameraController、GameAssets、WorldRenderer、PlayerEffects、AudioManager，移除 KeyPrompt | 将重复提示并入 HUD。统一按钮与确认音、教学、接通过渡、特效绘制顺序、电线外形与相机安全区。 |
| 目录和兼容 | 新增 PlayerFiles，更新 PlatformerGame、GameSettings、CampaignProgress、LevelCatalog、LevelMap | 统一目录、旧档复制、坏档保留及原子写入，新增三项显示设置，避免坐标溢出。 |
| 构建和验收 | 新增 ReleaseCheck、PackagedCheck，更新 ExtensionCheck、GameplayCheck、FlowCheck、ResumeCheck、build.gradle、desktop/build.gradle | 移除未用版本字段，隔离账户，补充失误恢复、跳跃、故障文件、界面与发行包检查。 |
| 文档 | 新增 docs/stage7.md，更新 README.md、assets/ASSETS.md、AGENTS.md | 启动、UML、试玩、10 分钟演示、15 道答辩题、限制和图例。 |
| 截图 | docs/screens/ 新增 accessibility、large-hud、life-lost、landing、pickup、relay-link、wire-safe、wire-warning、wire-live、map-error，共 10 张 PNG | 通过真实帧缓冲导出。开场和大字示例采用测试改键 J。 |
| 截图更新 | docs/screens/ 既有 43 张 PNG，含 achievements、after-skybridge、after-substation、after-switchyard、all-online、badge、clear-save、complete、conflict、console、corrupt-settings、cracking、custom、dash-lesson、fullscreen-game、fullscreen-home、fullscreen-pause、game-over、intro、leaderboard、power-room、powered、restored、riding、seed-7、seed-42、seed-999、shop、small-game、small-home、small-levels、small-settings、start-beacon、start-first-light、start-skybridge、start-substation、start-switchyard、tape、victory、wide-exit、wide-game、wide-pause、wide-zoom | 使用当前游戏重新回放原场景，阶段 6 截图原件留在本地忽略目录 build/phase7/phase6-images/。 |

既有修改中，本轮未改 Actor、Control、FragileTile、InputController、Key、MovingPlatform、Pickup、PlatformMotion、PlayerAnimator、PowerCircuit、RespawnProtection、Leaderboard、Outfit、RunSnapshot 和 assets/achievements.json。其余既有文件是在阶段 6 内容上继续更新。

**验证**

- 使用项目内隔离的 `.gradle/phase7-home` 和本机缓存，在根目录执行 `.\gradlew.bat --offline --no-daemon --console=plain --warning-mode=all build :desktop:dist :desktop:resumeCheck :desktop:packagedCheck --rerun-tasks`。包含 :core:gameplayCheck 和 :desktop:flowCheck。13 项实际执行，未见编译警告。JDK 语法树扫描 80 个源文件、110 个具名类型、563 个显式方法和构造器，无缺失注释。私有成员也纳入 javadoc -Xdoclint:all,-missing 检查，结果通过。
- 五站普通与升级回放、独立关、基础跳跃三档各 1,000 种子、六种伤害、五处下层返回、第四关回跳补钥匙通过。30、60、120、144、240 FPS 模拟输入均跳高 2.05625 格、普通跳远 4.15625 格、冲刺跳远 5.73125 格。第四、五关断桥各测 84 个起跳时刻，各有 44 个连续成功。
- 测试缺失和损坏文件、迁移与备份、50 轮界面切换、暂停模拟一小时、两个 JVM 间恢复乘台与练习标记。项目外空目录只放发行 JAR，以隔离用户启动 java -jar，窗口标题 Last Signal，正常关闭返回 0。另以发行包类路径验证六张单关、五关主线、进度重读和生成图保存及重新发现。
- 手动复测按 [阶段 7 试玩表](docs/stage7.md) 执行。第一次打开时应能看懂钥匙到旗杆的目标，失误后可读死因，关闭震屏和减少闪烁后再碰地刺，角色应保持可见。按 Esc 暂停，重新启动后用 Continue 回到原位。

### 阶段 6 文件清单

个人版 main 开始时无既有改动。下表 Java 名省略扩展名。没有改团队仓库或玩家存档。

| 范围 | 新增 | 更新 | 完成内容 |
| --- | --- | --- | --- |
| 关内快照 | RunSnapshot | GameWorld、Actor、Player、PlayerAnimator、PlatformMotion、Enemy、JumpEnemy、PatrolEnemy、RespawnProtection | 记录运动、计时、动作、平台接触和敌人状态，恢复时不重发事件。 |
| 机关和拾取 | — | FragileTile、MovingPlatform、Wire、PowerCircuit、Key、Pickup | 还原地形、平台、电路、周期和拾取标记。 |
| 持久化和菜单 | Leaderboard、Outfit | CampaignProgress、PlatformerGame、GameScreen、MenuScreen、SettingsPanel、WorldRenderer | 单槽 JSON、旧档、读写提示、清除确认、外观、钱包、成绩与翻页。 |
| 成就和控制台 | AchievementManager、assets/achievements.json、DeveloperConsole | Control、InputController、Hud | 事件去重、弹窗、改键、命令和练习标记。 |
| 验收 | ResumeCheck | desktop/build.gradle、FlowCheck | 隔离存档、真实输入回放和第二进程读档。 |
| 说明与截图 | docs/screens/ 下的 achievements、clear-save、console、leaderboard、shop 五张 PNG | README.md、AGENTS.md、docs/screens/ 的 complete、restored、small-home、small-settings 四张 PNG | 十项演示、命令、验证路径与限制。 |

### 阶段 5 文件清单

个人版 main...origin/main 开始时没有修改或未跟踪文件，以下均为本阶段工作。Java 文件省略扩展名。仅提交至个人仓库，未改团队仓库。

| 范围 | 新增 | 更新 | 完成内容 |
| --- | --- | --- | --- |
| 物理与地形 | MovingPlatform、FragileTile、DeviceRenderer | PlatformMotion、GameObject、GameObjectFactory、LevelMap、TextMap、WorldRenderer | 轨道往返、同步插值、碰撞限位、地形破坏、每局隔离与设备像素图案。 |
| 成长和收藏 | Reward、RewardTile、HiddenRoom、SignalGate | Player、CampaignProgress、GameScreen、GameWorld、Campaign | 二段跳、长冲刺、即时存档、密室遮挡、徽章、录音带和碎片门。 |
| 谜题、操作和提示 | PowerCircuit、PowerSwitch | Control、GameSettings、SettingsPanel、InputController、Hud、AudioManager、GameEvent、LevelCatalog、LevelTool | 供电顺序、复位、出口判定、改键兼容、状态提示、共用音效、地图排序和静态检查范围。 |
| assets/worlds 地图 | lift-yard、fault-line、workshop、archives、power-room 五份 properties | first-light、switchyard 两份 properties | 五张可直接试玩的单关和两张主线的可选内容。 |
| 验收 | ExtensionCheck | CampaignCheck、GameplayCheck、LevelToolCheck、FlowCheck | 正式关、设备、旧进度与按键迁移、完整回放、字符串转换和截图。 |
| 文档 | docs/screens/ 下的 riding、cracking、badge、tape、power-room、powered 六张 PNG | README.md、AGENTS.md、assets/ASSETS.md、docs/levels/verification.md，docs/screens/ 的 custom、small-game、small-settings、start-first-light、start-switchyard 五张 PNG | 试玩表、编号、UML、机制讲解、素材和验证边界。 |

### 阶段 4 文件清单

起始 Git 状态为 main...origin/main，无既有修改或未跟踪文件。下表 Java 名省略扩展名。阶段 4 文件随本次提交收录，临时验证代码、隔离存档和构建产物留在 Git 忽略的 build 目录中。

| 范围 | 新增或移动 | 更新 | 完成内容 |
| --- | --- | --- | --- |
| 关卡与教学 | assets/worlds/ 的 first-light、switchyard、substation、skybridge、beacon 五份 properties；Campaign | Hud | 电台对白、位置提示、分段教学、可见边界和必需钥匙。 |
| 流程 | CampaignProgress | .gitignore、PlatformerGame、GameScreen、LevelCatalog、MenuScreen | 开场、进度独立存盘、逐关开放、自定义分页、选择难度和结局。 |
| 声画 | assets/Music/standby.wav | AudioManager、GameAssets、CameraController、Skyline、WorldRenderer、assets/ASSETS.md | 三场景循环曲，云层与楼群视差，危险物和物品辨识，终章亮塔。 |
| 生成 | — | BfsLevelGenerator、LevelPiece、LevelChecker、LevelTool | 三种数量预算、安全出发区、槽底禁落、静态搜索与动态回放。 |
| 检查和打包 | CampaignCheck，原 assets/worlds/test-actors.properties 和 test-mechanics.properties 移到 core/checks/worlds/ | GameplayCheck、RouteCheck、FlowCheck、desktop/build.gradle | 新旧地图、延迟出发实验、顺序解锁、改键、模拟选择文件回调、生成图重开、桌面各尺寸、音频事件、地图索引和独立 JAR。 |
| 文档 | docs/screens/ 新增 intro、custom、dash-lesson、restored、all-online、start-first-light、start-switchyard、start-substation、start-skybridge、start-beacon、after-switchyard、after-substation、after-skybridge 共 13 张 PNG | README.md、AGENTS.md、docs/levels/verification.md 和 seed-7、seed-42、seed-999 三份 properties，docs/screens/ 的原 19 张 PNG | UML、对照表、手测步骤、分档数据、证据图与可导入样例。 |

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
