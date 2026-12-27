# Last Signal

23:07，停电让城市广播塔陷入沉默。五处避难所等着疏散指引。你扮演广播维修员 Kit，要沿屋顶找回五把中继钥匙，让调度员 Jo 再次接通全城。

[10 分钟演示、15 道答辩题与发布检查](docs/stage7.md) · [开场](docs/screens/intro.png) · [主线选关](docs/screens/small-levels.png) · [自定义关卡](docs/screens/custom.png) · [冲刺教学](docs/screens/dash-lesson.png) · [随机地图验证](docs/levels/verification.md) · [最低要求对照表](#最低要求对照表)

![停电后的第一处中继站](docs/screens/start-first-light.png)

## 开始运行

需要 JDK 17。用 IntelliJ IDEA 打开仓库根目录，选择 **Run (Gradle)**，或在根目录用 Windows PowerShell 执行以下命令。

```powershell
.\gradlew.bat :desktop:run
```

Git Bash、Linux 或 macOS 可运行 `sh gradlew :desktop:run`。首次运行 Gradle 需要下载项目已声明的依赖。要把游戏交给其他人，在项目根目录执行 `sh gradlew :desktop:dist`，Windows PowerShell 可用 `.\gradlew.bat :desktop:dist`。只需复制 `desktop/build/libs/last-signal.jar`。玩家安装 Java 17，在 JAR 所在目录打开终端，先用 `java -version` 确认运行环境。

| 平台 | 启动命令 | 默认数据目录 |
| --- | --- | --- |
| Windows PowerShell | `java -jar .\last-signal.jar` | `%USERPROFILE%\.last-signal` |
| Linux | `java -jar last-signal.jar` | `~/.last-signal` |
| macOS | `java -XstartOnFirstThread -jar last-signal.jar` | `~/.last-signal` |

macOS 需要让窗口系统运行在第一个线程，Gradle 的 JavaExec 任务已经加了这个参数。桌面版需要图形环境。此版本在 Windows 通过了独立启动，Linux 和 macOS 命令尚未在真机验证。

**文件位置**　`PlayerFiles` 以 Java 的 `user.home` 为准，在其下的 `.last-signal` 保存进度、按键选项和游戏生成的地图。此目录需要可写，设置与存档需要同目录原子替换。首次启动时，目标文件缺失才从当前工作目录分别复制旧的 `settings.json`、`progress.json`，保留原件。旧玩家可从原工作目录运行新版一次。之后更换启动目录不会切换账号。需要演示新档时，可在干净的 JAR 目录运行 `java "-Duser.home=./demo-account" -jar last-signal.jar`，macOS 还需加上述首线程参数。

### 操作

| 动作 | 默认输入 | 预期现象 |
| --- | --- | --- |
| 菜单 | 鼠标左键，或方向键、Enter / 空格、Esc | 选中项高亮并带双竖线，确认时有按键声，跳过锁定项，Esc 返回上层 |
| 移动 | A / D 或 ← / → | 松开停止水平移动，走出平台边缘会下落 |
| 跳跃 | 空格、W 或 ↑ | 从地面起跳，能从下方穿过木板 |
| 下穿 | S 或 ↓ | 站在单向木板上按一次下落，实心屋面不可穿过 |
| 冲刺 | 左右 Shift 任一键 | 沿输入方向或当前朝向冲刺。按住方向，在边缘同时按跳跃和冲刺可过长缺口 |
| 破墙 | F | 面向粉色 X 墙，贴近后按一次。冲刺仍会被墙挡住 |
| 操作开关 | E | 站在编号柜或红色复位台前按一次。路过时不会误触 |
| 缩放 | 鼠标滚轮或 = / - | 放大或缩小场景，HUD 保留在屏幕上 |
| 重玩 | R | 重置当前关的生命、拾取物、计时和敌人 |
| 控制台 | F1，可在 Settings 改键 | 开启后暂停，输入 help 后回车，Esc 返回 |
| 暂停 | Esc 或窗口失焦 | 冻结整局。Continue 继续，Restart 重开，Main menu 回主菜单 |

**Settings** 选择键位再按新键，冲突时提示原占用动作并保留旧绑定。Esc 始终能暂停或取消改键。音乐和音效每次调节 5%，支持全屏和 Restore defaults。设置通过 libGDX Json 保存在用户数据目录的 `settings.json`。启动时检查类型、音量和按键冲突。损坏时显示警告，使用默认值。

### 初次游玩与无障碍

先按 **New game → Begin**。开场会列出当前移动、跳跃和暂停按键。示例截图将跳跃改成了 J，默认仍可用空格。下方操作栏随改键更新。上方的锁、钥匙或旗帜图标配 `Locked`、`Key held` 或 `Open`，右侧箭头从 KEY 转向 EXIT。配电关先显示开关进度。丢命后上方保留 3 秒[原因与对策](docs/screens/life-lost.png)，最后一条命用尽时[结算页](docs/screens/game-over.png)保留最后一次死因。

| [Settings 选项](docs/screens/accessibility.png) | 默认值 | 改动 |
| --- | --- | --- |
| Screen shake | ON | 关闭后，受伤时的镜头偏移为零。 |
| Reduce flashes | OFF | 开启后重生角色保持可见，关闭冲刺残影和伤害火花，减少粒子，冻结菜单背景时间，跳过过关短转场。 |
| Large HUD | OFF | 放大[状态、提示和操作栏文字](docs/screens/large-hud.png)。长按键名会在各自栏内适当缩小。 |

[落地尘土](docs/screens/landing.png)和[拾取光点](docs/screens/pickup.png)先画，危险物后画。触旗立即结算，随后显示约 0.65 秒的[中继接通动画](docs/screens/relay-link.png)。可单击、按 Enter 或空格跳过，再确认下一步。

## 五关主线与故事

**New game → Begin** 从第一关开始。**Select level** 中，Ready 可挑战，Online 可重玩，Locked 需完成前一关。每关有一扇入口、一个带锁的旗杆、一把必取钥匙和左右两道实体边界。灰色边界带青色指示灯，独占贴图表的第 6 列第 1 行，列和行从 0 开始。两侧之外无法行走，屋顶缺口下方保留坠落风险。

| 站点 | 先观察或练习 | 再完成挑战 |
| --- | --- | --- |
| 01 [First light](assets/worlds/first-light.properties) | 平地练移动，低台阶下有连续屋面 | 跳到木板上拿钥匙，按下穿键回到屋顶，爬上出口的两级台阶 |
| 02 [Switchyard](assets/worlds/switchyard.properties) | 留在第一座木桥上，观察桥下地刺和蓝色巡逻机器人 | 捡爱心，跨单刺和巡逻槽，取高处钥匙后跨双刺 |
| 03 [Substation](assets/worlds/substation.properties) | 在桥上看哨兵警戒标志和电线形状，离桥后先取绝缘护盾 | 等平线或跳过电线，踩到哨兵上方的木板，取钥匙后越过双线和缺口 |
| 04 [Skybridge](assets/worlds/skybridge.properties) | 在入口平地练冲刺，站在桥上看橙色守卫每两秒起跳 | 等冲刺冷却完毕，在三枚碎片前的屋檐按住右移并同时按空格和 Shift，越过五格缺口，再看准守卫落地起跳 |
| 05 [Beacon hill](assets/worlds/beacon.properties) | 出门先看第一对地刺和巡逻槽，按前四关所学分段通过 | 越过追击区、双线和跳跃守卫，冲过断桥，取最后一把钥匙，登上塔顶 |

**开场**　Jo 在应急频道问 Kit 是否还在屋顶。Kit 听到了求救，答应重启五座中继站。主线的电台提示会随位置和改键变化。

| [关间通话](docs/screens/complete.png) | 电台里传来的消息 |
| --- | --- |
| 01 → 02 | Kit 说东侧屋顶已经接通。Jo 提醒他，电涌让巡逻机器人失控了。 |
| 02 → 03 | 诊所收到了广播，但线路仍有杂音。Kit 决定去变电站排查。 |
| 03 → 04 | 供电恢复稳定，空中连桥却断了。Jo 提醒 Kit 用冲刺背包跨过去。 |
| 04 → 05 | 五处避难所都在守听。Kit 请 Jo 打开麦克风，等最后一把钥匙就位。 |

**[结局](docs/screens/victory.png)**　Jo 终于能广播“东侧楼梯畅通，跟着灯光走！”Kit 听见整座城市的回应。塔身和居民楼的窗户重新亮起，塔顶向外发出信号波。回到[主菜单](docs/screens/restored.png)也能看到这座亮塔。

## 阶段 6 试玩与答辩

[主菜单](docs/screens/small-home.png) · [商店](docs/screens/shop.png) · [成就](docs/screens/achievements.png) · [控制台](docs/screens/console.png) · [排行榜](docs/screens/leaderboard.png) · [清除确认](docs/screens/clear-save.png)

同一用户数据目录共用一个 `progress.json`。暂停时就写入当前局，正常关闭程序时再次保存运行中的一局。通关立即写入结算，**Continue** 回到结算页，可选择下一关或重玩，不会重复入账。失败清除当前局，已解锁内容保留。新开一关后的下一次自动保存会替换旧局。

| 扩展 | 对应类 | 演示和预期现象 |
| --- | --- | --- |
| 半实心平台 | Platform、PlatformMotion | First light 从木板下跳起，落到板上，按 S 穿下去。 |
| 移动平台 | MovingPlatform、PlatformMotion | lift-yard 跳上蓝色台，松开方向键跟台移动，再搭升降台。 |
| 可破坏地形 | FragileTile、LevelMap | fault-line 等黄板塌落，重开后靠近粉墙按 F。 |
| 谜题 | PowerCircuit、PowerSwitch | power-room 按 E 依次接通 2、1、3。试一次错误次序观察复位。 |
| 存档与重置 | CampaignProgress、RunSnapshot、SettingsPanel | 在升降台上 Esc → Main menu → Exit，重启点 Continue。核对脚底位置和计时。Settings → Clear save 默认选 Cancel，确认 Yes 会删除进度、当前局、购物、成就和榜单，保留键位、音量和地图文件。 |
| 成就 | AchievementManager、GameEvents | 新档首次跳跃看 Liftoff 提示，主菜单 Achievements 检查进度。找到徽章和录音带各解锁一项。 |
| 隐藏区域 | HiddenRoom、SignalGate、RewardTile | archives 第一块木板下穿后向左破墙，第二块木板下穿后用 3 枚碎片开门。 |
| 控制台 | DeveloperConsole、InputController | F1 输入 help，观察暂停。试 set lives 9 看错误，再试 god、give key。Esc 返回。 |
| 排行榜 | Leaderboard、MenuScreen | 正常通关后在主菜单 Leaderboard 翻页。各关保留 10 条，分高优先，同分按物理步数少的优先，显示秒数。作弊通关后回来，记录不增加。 |
| 角色成长 | Reward、Player、Outfit、CampaignProgress | workshop 拿宝箱，试二段跳、长冲刺，重启仍可用。正常通关将当关碎片存入钱包，Shop 以 2 或 3 枚购买永久蓝色或红色维修服，已购可免费切换，不影响关内碎片门或分数。 |

**存档原理**　`GameWorld` 按固定地图顺序生成对象，`RunSnapshot` 记录位置、速度、脚下平台编号、冲刺和跳跃计时、生命、道具、钥匙、收集标记、敌人、机关、分数和未满一步的时间。加载先用存档内的地图文本建新世界，再恢复状态，不重放拾取事件。导入图无需保留原路径。镜头缩放、粒子、残影、短提示和音频播放位置不保存。

`CampaignProgress` 用 libGDX Json 将版本 1 的世界、成长、钱包、成就和各关榜单写进同目录临时文件，原子替换旧档。旧整数和旧版 completed/rewards 可读。结构错误、校验失败或版本不支持会显示警告，以空进度启动。损坏或不支持的进度及设置首次被替换前，会在旁边留下带唯一后缀的 `.bak` 副本。备份失败时保留原文件并提示写入失败。副本需要手动检查，游戏不会自动恢复它。CRC32 用来检测意外损坏。此本机排行榜不防人为修改文件。自定义关用文件名和地图内容摘要区分。

**成就与控制台**　[成就定义](assets/achievements.json) 的 event 对应 GameEvent，reward 可指定永久收获。事件触发后按 id 去重，依次弹出提示。控制台用两个 HashMap 分发命令和可写变量，回车执行，退格编辑。

```text
help
give key
give heart
give shield
give speed
give fragment
set lives 5
teleport 4 3
god
level 2
```

teleport 使用左下角为原点的空格坐标。god 切换无敌，坠落回出生点。level 可练习第 1 至 5 关。help 和错误输入不影响成绩。成功修改世界后本局为练习局，关掉无敌、按 R 或读档仍不能上榜，后续不再发放永久奖励、成就、碎片余额或主线解锁。通过菜单正常选关开始新局可恢复排名资格。

**复验**　运行 `./gradlew.bat :desktop:resumeCheck`，先跑桌面流程，再用第二个 JVM 打开隔离存档。截图和测试档位于 `build/flow-check/run/`。不要把个人存档放在这个测试目录。

## 自定义关卡

打开 **Select level → Custom levels**。列表每次进入时刷新，每页五张，可用滚轮或 Previous / More 翻页。

- 直接选择 [rooftop](assets/worlds/rooftop.properties)、`assets/worlds/` 或工作目录 `worlds/` 下的其他地图，以及用户数据目录或旧工作目录 `generated-worlds/` 里已有的地图。JAR 内置地图通过打包时生成的 `worlds/index.txt` 发现。正式关文件名保留给主线。旧测试地图已移到 `core/checks/worlds/`，不打入游戏包。
- **Open .properties** 导入其他路径的课程地图。导入失败显示错误并保留原来暂停的关卡。外部地图和生成地图均为单关，通关不会改变主线解锁进度。
- **New EASY / NORMAL / HARD** 生成、验证、保存到用户数据目录的 `generated-worlds/` 再读回一张地图。文件名为 `bfs-难度-无符号种子.properties`。同一版本用相同种子和难度可以复现。

## 阶段 5 试玩指南

从 **Select level → Custom levels** 直接选择下表的单关。五张图随桌面 JAR 打包，可用 More 翻页。主线前两关也有可选支路，跳过所有宝箱和密室仍能完成五关。

| 单关 | 试玩方法与预期现象 |
| --- | --- |
| [lift-yard](assets/worlds/lift-yard.properties) | 出门向右跳到蓝色双箭头平台，松开方向键看脚底贴住台面。到右端走上屋面，等升降台接近最低点时跳上去，再从高处跳向旗杆。S 可以下穿。[乘坐画面](docs/screens/riding.png) |
| [fault-line](assets/worlds/fault-line.properties) | 在黄色板上等约 0.75 秒，观察裂纹变长，板子塌落。R 重开后跑过三块板，贴住粉色 X 墙按 F 打开通道。[开裂画面](docs/screens/cracking.png) |
| [workshop](assets/worlds/workshop.properties) | 接触两个金色宝箱。按一次跳跃，在上升接近顶点时再按一次。落地前无法连续三跳。按 Shift 看长冲刺，重开后两只箱子保持打开。 |
| [archives](assets/worlds/archives.properties) | 第一处木板按 S，向左贴墙按 F，拿[维修徽章](docs/screens/badge.png)。回到木板正下方跳出。集齐 3 枚碎片，第二处木板按 S，向右通过绿灯门拿[应急录音带](docs/screens/tape.png)。少拿一枚时可以跳回去补。 |
| [power-room](assets/worlds/power-room.properties) | 独立配电关。[查看线索](docs/screens/power-room.png)，站到开关前按 E。按错会断电，红色 R 柜前按 E 只复位电路，键盘 R 重开整关。通电后走到右侧旗杆。[供电完成](docs/screens/powered.png) |

<details>
<summary>配电关解法</summary>

右侧的 **Ⅱ** 先接通，返回左侧接 **Ⅰ**，从下方向上跳到中间木板，接 **Ⅲ**。灯条逐个变绿，Power 变成 EXIT，旗杆的锁消失。关内没有钥匙、伤害或有限消耗品，复位时地板和上层木板始终保留。

</details>

**主线支路**　First light 出生点左边有二段跳宝箱。第一枚碎片下方是徽章通道，第三枚下方是录音带通道。第二枚在第一段凸起屋面上空。Switchyard 出生点左边有长冲刺宝箱，桥上方可搭横移台和升降台去拿黄色塌落板上的额外碎片。下层保留原通关路线。

**永久进度**　宝箱和两件藏品接触即保存，主线、独立关与导入图共用同一份收藏。重复拾取不叠加，死亡、R、New game 和恢复设置都会保留。独立关不能解锁主线关数。旧整数进度和仅含 `completed`、`rewards` 的旧档在下次保存时升级为版本 1。旧版九行动作设置会补齐新键，若 F 或 E 已绑定则保留原动作并为新动作分配空闲字母，以 Settings 显示为准。

## 规则和地图编号

课程地图为 UTF-8 的 .properties 文件，每个占用的格子一行，例如 `3,8=0`。原点在左下角，向右、向上为正。需要入口和出口。未知 ID 会记日志并跳过，无可见边界时左右隐形限位，下方坠落扣命。自定义地图可以有多把钥匙或多个出口。

| 编号 | 物体 | 识别与行为 |
| --- | --- | --- |
| 0 | 墙 | 实心屋面，按四邻选图。 |
| 1 | 边界 | 独占贴图，阻挡角色。 |
| 2 | 入口 | 重生点在门底部。 |
| 3 | 出口 | 有钥匙标记时需任意一把钥匙，有编号开关时需恢复供电。两者同时存在时都要完成，均无则直接开放。开门时播放一次 `door.ogg`。 |
| 4 | 地刺 | 下部红色尖刺接触扣命或破盾。 |
| 5 | 巡逻敌人 | 蓝色小怪以玩家基础速度的一半行走，碰墙、边界或缺口转向，两边都走不了就等待。 |
| 6 | 中继钥匙 | 金色钥匙，触碰后开锁。 |
| 7 | 单向平台 | 向上穿过，下降时可站立，按下穿键离开。 |
| 8 | 攻击敌人 | 红色尖盔，平时静止。玩家进入 5 格半径内时头顶出现感叹号，向玩家移动。遇墙、边界、地刺、电线或缺口停下，玩家离开范围后解除警戒。 |
| 9 | 跳跃敌人 | 橙色翅膀，每 2 秒在原列起跳一次，开阔处约跳 2 格，遇天花板会提前下落。 |
| 10 | 漏电电线 | [平线](docs/screens/wire-safe.png)安全 2 秒，[感叹号](docs/screens/wire-warning.png)预警 1 秒，[锯齿](docs/screens/wire-live.png)通电 1.5 秒，循环往复。底部短条表示当前阶段剩余时间，只有锯齿阶段会伤人。 |
| 11 | 爱心 | 初始 3 条命，每颗加 1，上限 5。满命时爱心留在原处。 |
| 12 | 加速 | 箭头使跑速提高到 1.5 倍，持续 5 秒，再拾取刷新时长。 |
| 13 | 护盾 | 蓝色盾牌抵挡一次地刺、电线或敌人伤害，破盾后有 0.5 秒离开危险区。最多持有一个，掉落直接扣命并保留护盾。 |
| 14 | 信号碎片 | 金色圆片，每枚加 200 分。 |
| 15 / 16 | 横移台 / 升降台 | 从标记处向右 / 上往返，速度每秒 2 格，单程最多 3 格。沿途给乘客预留一格净空，碰到墙、门或边界提前折返。 |
| 17 | 塌落板 | 首次踩上开始开裂，90 个物理步后失去支撑并下坠。离开不会中断倒计时。 |
| 18 | 可破坏墙 | 粉色 X 标记。面向它且间隔不超过 0.55 格，按破墙键移除一块。 |
| 19 / 20 | 能力宝箱 | 上箭头解锁二段跳，右箭头解锁长冲刺。 |
| 21 | 碎片门 | 本局 3 枚碎片点亮三盏灯并打开门，不消耗碎片。 |
| 22 / 23 | 密室藏品 | 维修徽章 / 应急录音带。上下用普通墙围住一格高的密室，背面封墙，入口分别放 18 / 21。开启后撤掉屋面遮挡。 |
| 24 / 25 / 26 | 供电开关 | 对应 I / II / III，按配电关线索接通。导入图按同一顺序略过未放置的编号。 |
| 27 | 复位台 | 红色柜前按操作键清零供电进度，保留时间、道具和位置。 |

基础冲刺持续 0.15 秒（约 2.36 格），长冲刺持续 0.225 秒（约 3.54 格），未按方向键时沿角色朝向。速度为基础跑速的 3 倍，按下起算冷却 1 秒。冲刺不叠加加速，撞到墙、边界或锁块立即停止，途中仍会受伤。音效复用提高音调的 `powerup.ogg`。

受伤或跌出地图扣 1 条命。还有生命时回到入口，敌人按原类型复位。默认有受伤变色、粒子、轻微震屏及 1.5 秒重生保护。钥匙、碎片、剩余加速时间和关卡计时保留，已收集物品不会重复出现。死亡保留本局机关状态。按 R 重开会恢复地形、平台起点和机关，清空临时物品与计时，永久收获保留。

[ScoreCalculator.java](core/src/de/tum/cit/fop/platformer/ScoreCalculator.java) 集中计算分数。每局从第一个物理步开始计时，取已过的整秒，通关或耗尽生命时冻结。总分为 `max(0, 3000 − 10 × 秒数) + 500 × 剩余生命 + 200 × 碎片数`。例如 7 秒通关，剩 4 条命、拿到 3 枚碎片，得分为 2930 + 2000 + 600 = 5530。

## 关卡工具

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
| `H` | 横移台 15 | `V` | 升降台 16 |
| `C` | 塌落板 17 | `X` | 可破坏墙 18 |
| `B` | 二段跳宝箱 19 | `D` | 长冲刺宝箱 20 |
| `G` | 碎片门 21 | `M` | 徽章 22 |
| `T` | 录音带 23 | `1` / `2` / `3` | 供电开关 24–26 |
| `R` | 复位台 27 | | |

在根目录用 PowerShell 执行。输出文件名需以 `.properties` 结尾，为保护已有地图，重复导出时请改用新文件名。

```powershell
.\gradlew.bat :core:levelTool --args="convert docs/levels/relay.txt generated-worlds/my-relay.properties"
.\gradlew.bat :core:levelTool --args="check generated-worlds/my-relay.properties"
.\gradlew.bat :core:levelTool --args="generate 42 generated-worlds/my-42.properties normal"
```

[TextMap](core/src/de/tum/cit/fop/platformer/TextMap.java) 集中定义字符。报错中的行、列从 1 开始。把第一行的 K 改成 ? 会报第 1 行第 9 列。漏掉 S 或 E 时在图末位置（最后一行的下一行第 1 列）报告缺少的标记。游戏只加载转换后的课程文件。可从 **Select level → Custom levels** 选取导出的关卡，或用 **Open .properties** 打开[已转换示例](docs/levels/relay.properties)。从左边起跳到木板拿钥匙，越过地刺和最后的缺口到达旗杆。

### 检查和生成

- [LevelTool](core/src/de/tum/cit/fop/platformer/LevelTool.java) 提供转换、检查、种子导出三个命令。地图读写仍由 [LevelMap](core/src/de/tum/cit/fop/platformer/LevelMap.java) 负责。
- [LevelChecker](core/src/de/tum/cit/fop/platformer/LevelChecker.java) 从入口开始，复制角色身体，用 [PlatformMotion](core/src/de/tum/cit/fop/platformer/PlatformMotion.java) 逐步模拟走、跳、落下和穿过单向平台。BFS 按队列搜索落脚位置和门锁状态，沿途判断地刺、钥匙和出口接触。到达出口后按前驱回溯，得到能重放的输入序列。有多把钥匙时取得任意一把即可。无钥匙地图直接找出口。
- **仅检查静态地形。** 不模拟敌人、电线时机、道具、移动台、破坏、碎片门开启或供电逻辑。动态关卡用 ExtensionCheck 实际回放，静态结果不能证明机关可解。落脚横坐标先按半格分组，失败时改用八分之一格并尝试空中停步或延迟移动。每条路线保留实际坐标。失败信息标明入口到钥匙或钥匙到出口的哪一段没找到路线，并给出接近目标的可达位置。采样仍可能漏掉特别精细的操作。
- [LevelPiece](core/src/de/tum/cit/fop/platformer/LevelPiece.java) 定义 12 个片段，每关选择 6 个，简单、挑战、休息两轮。[BfsLevelGenerator](core/src/de/tum/cit/fop/platformer/BfsLevelGenerator.java) 增加左右边界、安全屋面、敌人槽和道具。末尾难度参数可填 easy、normal 或 hard，省略时为 normal。
- [WallTiles](core/src/de/tum/cit/fop/platformer/WallTiles.java) 只看上下左右的 0 号墙。列按独立、左端、中间、右端取 0、1、2、3，行按单层、顶面、内部、底边取 2、3、6、7。编号 7 的单向木板保持原样。详见[素材说明](assets/ASSETS.md)。

**生成后的两道检查**　生成专用的静态搜索额外避开整条敌人槽底和电线伤害区。随后用真实 GameWorld 在零等待起步时回放，包括运动的敌人和电线周期，掉命、破盾或加速均拒绝，最多尝试 60 次。每档种子 0–999 的读回回放都通过。困难档相同路线晚一秒起步时，323/1,000 次破盾或掉命。任意地图的 check 命令只做静态检查，第四、五关的冲刺跳请用 CampaignCheck 复核。详见[分档数据和样例](docs/levels/verification.md)。

## 项目结构

| 位置 | 作用 |
| --- | --- |
| [core/src](core/src/de/tum/cit/fop/platformer/) | 游戏逻辑、地图与关卡工具、界面、渲染、音乐和设置 |
| [desktop/src](desktop/src/de/tum/cit/fop/platformer/DesktopLauncher.java) | LWJGL3 启动器、初始窗口、失焦回调和原有的本机文件选择器 |
| [assets](assets/ASSETS.md) | 贴图、字体、三段音乐、九个音效和 [worlds 地图](assets/worlds/) |
| [core/checks](core/checks/) | 无窗口回放、生成器与机制断言、两张内部测试图 |
| [desktop/checks](desktop/checks/de/tum/cit/fop/platformer/FlowCheck.java) | 桌面输入、菜单、设置存取、全屏与静音音频验证 |
| [docs/levels](docs/levels/verification.md) 与 [docs/screens](docs/screens/) | 可导入的示例、实验范围和游戏截图 |

### 类继承关系与 UML

`GameObject` 提供碰撞范围、接触判断和绘制接口。玩家和敌人通过 `Actor` 持有同一种物理身体。三类敌人复用 `Enemy` 的接触伤害与探路，各自重写 `update`。固定物体继承 `TileObject`，其中需要和维修员交互的物体继承 `Trigger`，通过 `Contacts` 把拾取、伤害或过关交给本局规则。地图编号到具体实例的映射集中在 `GameObjectFactory`。

下图展示关键继承、接口与持有关系。空心三角指向父类或接口，实心菱形表示组合。图中的 `Contacts`、`Painter` 定义在 `GameObject` 中，`Controls` 定义在 `GameWorld` 中。

```mermaid
classDiagram
    direction TB
    GameObject <|-- Actor
    GameObject <|-- TileObject
    GameObject <|-- MovingPlatform
    PlatformMotion --> MovingPlatform
    WorldRenderer *-- DeviceRenderer
    TileObject <|-- FragileTile
    TileObject <|-- SignalGate
    TileObject <|-- PowerSwitch
    Trigger <|-- RewardTile
    RewardTile --> Reward
    Player ..> Reward
    CampaignProgress --> Reward
    GameWorld *-- PowerCircuit
    PowerCircuit --> PowerSwitch
    GameWorld *-- HiddenRoom
    GameWorld *-- "0..*" MovingPlatform
    Actor *-- PlatformMotion
    Actor <|-- Player
    Actor <|-- Enemy
    Player *-- PlayerAnimator
    Enemy <|-- PatrolEnemy
    Enemy <|-- AttackEnemy
    Enemy <|-- JumpEnemy
    TileObject <|-- Wall
    TileObject <|-- Border
    TileObject <|-- Platform
    TileObject <|-- Entry
    TileObject <|-- Trigger
    Trigger <|-- Exit
    Trigger <|-- Key
    Trigger <|-- Trap
    Trigger <|-- Wire
    Trigger <|-- Pickup
    class Contacts {
        <<interface>>
        +collectKey()
        +unlock(Reward reward)
        +collect(Kind kind)
        +hit(DamageCause cause)
        +tryExit(Cell exit)
    }
    class Painter {
        <<interface>>
    }
    class Controls {
        <<interface>>
    }
    Contacts <|.. GameWorld
    Painter <|.. WorldRenderer
    Controls <|.. InputController
    GameWorld *-- Player
    GameWorld *-- "0..*" Enemy
    GameWorld *-- "0..*" TileObject
    GameWorld ..> GameObjectFactory
    GameObjectFactory ..> GameObject
    GameWorld --> LevelMap
    BfsLevelGenerator ..> LevelChecker
    BfsLevelGenerator ..> GameWorld
    LevelChecker ..> PlatformMotion
    Game <|-- PlatformerGame
    ScreenAdapter <|-- GameScreen
    ScreenAdapter <|-- MenuScreen
    PlatformerGame *-- MenuScreen
    PlatformerGame *-- "0..1" GameScreen
    PlatformerGame *-- LevelCatalog
    PlatformerGame *-- CampaignProgress
    LevelCatalog ..> Campaign
    GameScreen *-- GameWorld
    GameScreen *-- WorldRenderer
    GameScreen *-- InputController
    GameScreen *-- Hud
    GameScreen *-- DeveloperConsole
    GameWorld --> DamageCause
    GameWorld ..> RunSnapshot
    WorldRenderer *-- PlayerEffects
    WorldRenderer *-- CameraController
    PlayerEffects --> GameSettings
    Hud --> GameSettings
    MenuScreen *-- SettingsPanel
    PlatformerGame *-- GameAssets
    PlatformerGame *-- AudioManager
    PlatformerGame *-- AchievementManager
    PlatformerGame *-- GameSettings
    PlatformerGame *-- PlayerFiles
    CampaignProgress ..> RunSnapshot
    CampaignProgress ..> Leaderboard
    CampaignProgress ..> PlayerFiles
    GameSettings ..> PlayerFiles
```

### 从按键到画面

1. `PlatformerGame` 共享 `GameAssets`、`AudioManager` 和一个菜单，最多保留一局。`Campaign` 定义站点顺序、通话和提示。`CampaignProgress` 保存单局快照、解锁、钱包、成就、外观和每关前十。`LevelCatalog` 在载入前再检查锁关，单关的索引为 -1。
2. `GameScreen` 采样按键，`GameWorld.advance` 累加渲染帧的 delta，每 1/120 秒执行一次物理更新。方向键可持续生效，跳跃、下穿、冲刺、破墙和开关操作每次按下只消费一次。单帧最多累计 0.1 秒，持续低于 10 FPS 时游戏可能变慢。
3. `PlatformMotion` 同时供玩家和试跳使用。锁门只给玩家及对应的试跳副本增加碰撞。取得钥匙触发 KEY_COLLECTED，全部出口条件满足时触发 DOOR_OPENED。`GameEvents` 通知音频和重生保护监听器。暂停时仅重绘冻结画面，恢复第一帧不补算菜单时间。
4. `CameraController` 跟随插值后的角色。`Skyline` 把[现有背景图集](assets/platformer/tilemap-backgrounds_packed.png)中第 1 行前四格转为夜色云层。镜头每横移一格，云层移动 2 个界面单位，三层楼群分别移动 4、9、16 个单位。橙色平台、分阶段显示的电线和带深色衬底的收集品绘制在前景。
5. `PlayerAnimator` 按物理步从 [16 帧图集](assets/platformer/technician/technician.png)选动作。`WorldRenderer` 对齐脚底，向左时镜像，`PlayerEffects` 画残影、护盾和伤害效果。触碰开放出口时立即结算，维修员在实际触碰的旗杆处落地并拿出扳手。[动作预览](docs/technician.gif)和[早期测试图回放](docs/technician-level.gif)展示图集动作。

### 扩展机制如何配合

- `MovingPlatform` 按整数步数算出上一帧与当前物理步的台面位置。`PlatformMotion` 先处理平台带来的位移，再处理玩家输入。侧面沿用墙体碰撞，上升时检查头顶，下降时对齐台面。角色和平台用相同的插值比例绘制。
- `FragileTile` 处理两种破坏方式，`SignalGate` 根据碎片数开门。`LevelMap` 每局共用只读地图数据，单独记录失效的碰撞格。`HiddenRoom` 只在入口封闭时覆盖密室内部，重开不会改写原地图。
- `Reward` 为四项永久收获提供稳定的存档名称。`RewardTile` 处理触碰与已领取外观，`Player` 决定一次跳跃或冲刺的效果。无窗口回放使用独立的空收藏，不会读取真实存档。
- `PowerSwitch` 表示场景里的一台开关，`PowerCircuit` 记录接线顺序和复位，`GameWorld` 统一更新旗杆的实体碰撞与通关条件。`DeviceRenderer` 用已有白色像素画设备、裂缝与指示灯。

## 复核与手动演示

```powershell
.\gradlew.bat build
.\gradlew.bat :core:gameplayCheck
.\gradlew.bat :desktop:resumeCheck
.\gradlew.bat :desktop:packagedCheck
```

`build` 包含 `:core:gameplayCheck`，可在无图形、无声卡环境运行。Gradle 默认 test 显示 NO-SOURCE 时请查看 gameplayCheck 输出。桌面检查需单独运行，用 `build/flow-check/run/` 的测试存档、静音后端和真实帧缓冲，期间会短暂切换全屏。

- [GameplayCheck](core/checks/de/tum/cit/fop/platformer/GameplayCheck.java) 覆盖固定关、事件顺序、重生、未知编号、无边界和 30、60、120、144、240 FPS 一致性。`MechanicsCheck`、`PlayerAnimationCheck` 和 `LevelToolCheck` 分别覆盖独立机制、图集动作、文字转换和地形检查。
- [ExtensionCheck](core/checks/de/tum/cit/fop/platformer/ExtensionCheck.java) 复核五张独立关、第二关高处路线、第一关隐藏区域、五档帧率乘坐、碰墙、低顶、二段跳次数、存档外的重生行为及复位。桌面 FlowCheck 另测旧存档迁移、F / E 实际输入和四项永久收获读回。
- [CampaignCheck](core/checks/de/tum/cit/fop/platformer/CampaignCheck.java) 通过方向、跳跃和冲刺输入依次跑通五张正式地图，检查开门事件顺序和不掉命。第 4、5 关使用了冲刺，回放允许消耗护盾。第 1–3 关也通过了基础移动的静态搜索。
- [RouteCheck](core/checks/de/tum/cit/fop/platformer/RouteCheck.java) 对每档种子 0–999 各生成两遍，比较地图、重试次数和路线，再读回并用真实玩家验证。[详细结果](docs/levels/verification.md)单列延迟出发实验。
- [ReleaseCheck](core/checks/de/tum/cit/fop/platformer/ReleaseCheck.java) 逐步测量五档帧率的普通跳、冲刺跳，检查六类伤害、下层脱困、漏拿钥匙回跳和两处断桥的可用起跳时间。
- [PackagedCheck](desktop/checks/de/tum/cit/fop/platformer/PackagedCheck.java) 从临时目录中的发行 JAR 读取关卡清单，打开六张独立图、跑通五关，检查用户目录的存档与设置，再生成一张 Easy 图并重新枚举。运行时只额外加载验证类。
- [FlowCheck](desktop/checks/de/tum/cit/fop/platformer/FlowCheck.java) 通过 `:desktop:resumeCheck` 运行，从损坏设置恢复并改键，检查坏档备份、错误地图、无障碍选项和模拟一小时暂停，逐关检查解锁与重读、单关隔离、暂停和失败重玩。核对 50 轮切换后的受管纹理数量、三条音乐流互斥和释放、九种音效的播放调用。检查使用模拟选中文件的回调，没有点击系统文件对话框。

手动演示建议从第一关开始，漏拿钥匙时先碰锁，再回头补拿。第二关故意碰刺直至失败并重玩。第三关开盾后切到别的窗口，回来检查时间和敌人是否冻结，再继续游戏。第四关在断桥练冲刺跳，第五关完成后回主菜单看常亮的塔。最后试开一张自己的地图，试听主菜单、游玩和暂停的音乐交替，以及跳跃、破盾、开锁和结算音效。

## 最低要求对照表

按本阶段给出的 19 项逐一查阅实现。下表的“通过”指对应的代码、自动回放或文档检查已通过。涉及系统操作和声音的项目另列未实测部分。这里没有推断课程分数。

| 要求 | 对应的类 | 如何演示 | 是否通过 |
| --- | --- | --- | --- |
| 剧情 | Campaign、MenuScreen、Skyline | 从 Dead air 开始，看四次双人对话，终章查看亮塔与城市回应 | 通过，五关桌面回放和[结局](docs/screens/victory.png) |
| 任意课程地图 | LevelCatalog、LevelMap、GameObjectFactory、PlatformMotion | 在 Custom levels 打开 [relay.properties](docs/levels/relay.properties)，再试含未知 ID 的稀疏图 | 通过已测样例与导入回调。未知 ID 99 记录后跳过。系统文件对话框待手点 |
| 三种障碍 | Trap、Enemy、Wire | 02 碰刺与巡逻机器人，03 在红色电弧上停留 | 通过，三类接触均有伤害断言 |
| 重力 | PlatformMotion、Actor | 原地跳看上升、下降和落地，在缺口观察坠落 | 通过，固定步及五档帧率回放 |
| 左右移动、跳跃和下落 | InputController、Player、PlatformMotion | 01 左右转身，跳上钥匙木板，按 S 下穿 | 通过，含下穿和转身 |
| 生命 | GameWorld、RespawnProtection | 02 捡心、受伤、重生，耗尽后重玩 | 通过，三命开局、五命上限和 Game over |
| 钥匙和锁住的出口 | Key、Exit、GameWorld、Hud | 绕过钥匙碰锁，检查提示，再取钥匙回到旗杆 | 通过，锁块阻挡、开门事件顺序和五关结算 |
| 道具 | Pickup、GameWorld、ScoreCalculator | 01 拿碎片和箭头，02 加命，03 破盾 | 通过，四种效果、倒计时和单次收集 |
| 敌人状态 | Enemy、PatrolEnemy、AttackEnemy、JumpEnemy | 看巡逻掉头、红盔由待机转追击再受阻、橙色守卫周期起跳 | 通过，位置、状态和周期断言 |
| 受伤特效 | PlayerEffects、RespawnProtection、PlayerAnimator | 02 受伤后看后仰、红闪、粒子、震屏和短暂无敌 | 通过代码、重生闪烁和保护时长检查，动态观感待试玩 |
| HUD | Hud、UiCanvas、GameSettings | 比较拿钥匙前后的目标箭头，冲刺后看冷却和盾标 | 通过，[冲刺教学](docs/screens/dash-lesson.png)与[目标切换](docs/screens/wide-exit.png) |
| 菜单和暂停 | MenuScreen、GameScreen、DesktopLauncher | Esc → Settings → Main menu → Continue，核对位置、计时和电线 | 通过，另测失焦回调。实际 Alt+Tab 待手测 |
| 胜利和失败 | GameWorld、GameScreen、MenuScreen、CampaignProgress | 02 耗尽生命并重玩，05 通关后回主菜单 | 通过，[失败](docs/screens/game-over.png)、结局与进度重读 |
| 窗口与缩放 | CameraController、UiCanvas、PlatformerGame | 用滚轮缩放，在 Settings 切全屏再恢复 | 通过，[640×360](docs/screens/small-game.png)、[1680×540](docs/screens/wide-zoom.png)、[2560×1600](docs/screens/fullscreen-game.png) |
| 三种场景的音乐 | AudioManager、GameAssets、MenuScreen、GameScreen | 依次听主菜单 menu.mp3、游玩 background.mp3、暂停 standby.wav，再继续 | 三轨解码、互斥、恢复和释放通过，待真人试听 |
| 音效 | GameEvents、AudioManager | 跳跃、受伤、拿碎片、钥匙、开锁、强化、破盾、通关和失败 | 九个 OGG 均通过解码和静音播放调用检查，待真人试听 |
| 改键存盘 | Control、GameSettings、SettingsPanel | 尝试把跳跃设为 A，再改 J，重启检查；恢复默认不改关卡进度 | 通过，冲突、绑定生效、JSON 重读和损坏文件 |
| 面向对象 | GameObject、Actor、Trigger、Enemy、GameObjectFactory | 沿 UML 追踪 8 号敌人从工厂创建到多态更新、接触扣命 | 通过，继承与接口已对照源码，工厂与回放覆盖三类敌人 |
| 文档 | README、ASSETS.md、类及方法 JavaDoc | 按运行命令启动，查编号、类图、地图示例与验证范围 | 通过文档及本地链接检查，Mermaid 源码见上 |
