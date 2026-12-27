# Last Signal · 试玩、演示与答辩

2026-12-27 · Java 17 / libGDX · 个人版第 7 阶段

## 先让一位没看过说明的人试一次

用一个只放 JAR 的目录和新的演示账号。Windows、Linux 用 `java "-Duser.home=./demo-account" -jar last-signal.jar`。macOS 在 `java` 后加 `-XstartOnFirstThread`。演示前不要清除个人进度。首次玩家测试与课堂演示分开做。

| 观察点 | 请玩家做的事 | 通过信号 |
| --- | --- | --- |
| 目标 | 只说“试着恢复广播”，先不教按键 | 能复述先取钥匙再到旗杆，能自行起跳、暂停和继续。 |
| 迷路 | 第一关先从钥匙下走过，或在木板上下穿 | 能根据箭头和文字折返，在木板下面直接跳回屋面。 |
| 死因 | 第二关故意碰刺，第三关观察电线 | 能说出上次死因和重试方法。遮掉颜色信息后还能分辨平线、感叹号与锯齿。 |
| 难度 | 第四关在安全区试跳，再挑战五格缺口 | 能说出要等冷却、按住方向，在边沿同时跳和冲刺。记录尝试次数及首次卡住的位置。 |
| 显示 | 在 640×360 下改大 HUD、关闭震屏、减少闪烁，改一次跳跃键 | 能读出当前操作，角色受伤时保持可见。退出重开后设置保留。 |

下列记录来自程序回放与截图。上表留作真人试验，尚未收集首次玩家的成绩。

## 10 分钟演示顺序

提前在单独的演示账号用正常流程通一次五关，保留选关权限。课堂上用 **New game** 重新展示开场。某一关耗时超过预算时，按 Esc → Select level 切到下一段。全程使用正常关卡，最后才展示练习命令。

| 时间 | 操作 | 可以直接讲的要点 |
| --- | --- | --- |
| 00:00–00:40 | 展示文件夹中只有 JAR，启动并进入 [New game](screens/intro.png) | “城市停电了。Kit 要在五座屋顶依次找到钥匙，恢复广播。” 指出移动、跳跃和暂停键。 |
| 00:40–01:50 | [第一关](screens/start-first-light.png) 取碎片、起跳落地，先经过钥匙下方再回跳取钥匙，碰旗 | 让老师看锁图标、文字、箭头及旗杆变化。分数在触旗时锁定，随后播放[转场](screens/relay-link.png)。 |
| 01:50–02:45 | 第二关沿屋顶前进，接触地刺，读出[死因](screens/life-lost.png)，重试 | 说明扣命与整关重玩的差别。还有生命会保留已拾取内容，R 会复位本局机关。 |
| 02:45–03:40 | 第三关在电线前停下，看完一轮，再打开暂停设置 | 指出平线、感叹号、锯齿和倒计时。切换 [Screen shake、Reduce flashes、Large HUD](screens/accessibility.png)，回到游戏。 |
| 03:40–04:50 | 第四关练[冲刺跳](screens/dash-lesson.png)，第五关展示最后的断桥和[亮塔结局](screens/victory.png) | 先按住右移，冲刺就绪后在屋檐同时按空格和 Shift。说明前 3 关用普通跳即可，后 2 关把组合键作为主线要求。 |
| 04:50–05:55 | Select level → Custom levels → lift-yard，站在移动台上暂停，退出程序并从同一账号重启，点 Continue | 让老师核对脚底位置、平台方向和时间。读档恢复的是关卡状态，暂停期间计时保持冻结。 |
| 05:55–06:55 | 切到 power-room，先按错，再用 E 按 II → I → III 接线 | 错序会重置，通电后出口开放。接着打开 [archives](screens/badge.png)，演示下穿和面向 X 按 F。 |
| 06:55–07:55 | 打开一张课程图，再选 New EASY | 用一行 `x,y=id` 解释工厂。随机图先试跳搜索，再把完整输入交给真实游戏回放，只有通过后才保存。 |
| 07:55–08:50 | 展示 [Shop](screens/shop.png)、[Achievements](screens/achievements.png)、[Leaderboard](screens/leaderboard.png)。最后一张练习图按 F1，输入 `help`，再输入 `god` | 讲清正常结算入账和练习标记的区别。按 R 后仍显示 Unranked，重新从菜单选关恢复正常资格。 |
| 08:50–10:00 | 打开 [UML](../README.md#类继承关系与-uml)、ReleaseCheck 和下方实测表 | 从一个按键讲到物理步、事件与画面。用两组跳跃距离说明断桥设计，最后主动说出动态敌人的时间限制。 |

## 15 个老师可能问的代码问题

英文问题适合现场练习。答案中的类在 [core/src](../core/src/de/tum/cit/fop/platformer/) 中，桌面测试在 [desktop/checks](../desktop/checks/de/tum/cit/fop/platformer/) 中。

| # | Question | 简短回答 |
| --- | --- | --- |
| 1 | Why split the screen from the world? | `GameScreen.render()` 管输入、绘制和换页。`GameWorld.step()` 只推进规则，因此测试能在没有图形窗口时回放角色。 |
| 2 | How does an integer become a game object? | `LevelMap.read()` 把坐标和编号读成格子，未知编号记日志后跳过。`GameObjectFactory.create()` 根据编号创建对象，例如 4 是 Trap，5 是 PatrolEnemy。 |
| 3 | Where do you use polymorphism? | `GameObject.checkContact()` 统一判断接触，再动态调用 `onPlayerContact()`。`Trap.onPlayerContact()` 报告地刺，`Wire.onPlayerContact()` 只在通电时报告伤害。 |
| 4 | Why is a jump the same at different frame rates? | `GameWorld.advance()` 累加 delta，满 1/120 秒才走一步，剩余比例交给绘制。30 FPS 通常每帧走 4 步，144 FPS 有些帧只绘制。 |
| 5 | Why does one key press trigger only one jump? | `InputController.keyDown()` 记下按下动作，`takeJump()` 读取并清除请求。`direction()` 则持续读取方向，所以按住能跑。 |
| 6 | How can you jump up through a platform? | `PlatformMotion.step()` 区分上升与下降，下降才检测落脚面。`PlatformMotion.carry()` 先处理脚下移动平台带来的位移。 |
| 7 | What happens when the key is collected? | `GameWorld.collectKey()` 更新钥匙并通知监听器。`refreshExit()` 只在出口由锁定变开放时发开门事件，`tryExit()` 再检查是否满足通关条件。 |
| 8 | How does the player know what killed them? | `GameWorld.hit()` 处理护盾和保护时间，`loseLife()` 保存 DamageCause。坠落直接报告 FALL。`Hud.status()` 在重生时显示原因，失败页继续读取 `loss()`。 |
| 9 | How do you keep effects from hiding danger? | `WorldRenderer.draw()` 先调用 `PlayerEffects.backdrop()` 画粒子与残影，再画陷阱、电线和敌人。`drawWire()` 与伤害逻辑共用 `Wire.phase()`。 |
| 10 | How do you verify a generated map? | `BfsLevelGenerator.generate()` 调用 `LevelChecker.checkGenerated()`，用共用的 `PlatformMotion.step()` 搜索落脚点。`survives()` 再按真实时钟回放，拒绝掉命、破盾或加速的路线。 |
| 11 | How does pause avoid a time jump? | `GameScreen.pause()` 切到菜单，菜单重绘时不调用世界推进。`show()` 标记恢复首帧，`render()` 在该帧把 delta 置零。 |
| 12 | How does Continue restore a moving platform? | `CampaignProgress.checkpoint()` 保存地图和 `GameWorld.snapshot()`。再次启动时 `PlatformerGame.create()` 重建世界，`GameWorld.restore()` 恢复平台相位与乘坐关系。 |
| 13 | What if a save is invalid? | `CampaignProgress` 构造器验证版本、数据和 `checksum()`，损坏时提示并用空进度。首次改写先调用 `PlayerFiles.backUp()`，再由 `write()` 原子替换。CRC32 用来发现意外损坏。 |
| 14 | Can cheating or loading results grant extra rewards? | `DeveloperConsole.execute()` 执行修改命令后标记练习局。`CampaignProgress.checkpoint()` 排除练习结算，`Leaderboard.record()` 也检查。已结算的 Continue 由 `MenuScreen.resumeGame()` 直接显示结果。 |
| 15 | How are levels found inside a JAR? | Gradle 的 `worldIndex` 打包 `worlds/index.txt`。`LevelCatalog.custom()` 读取清单，只对实际磁盘目录调用 `list()`。`PackagedCheck.create()` 逐张打开并读回用户进度。 |

## 发布检查记录

| 检查 | 结果与边界 |
| --- | --- |
| 独立分发 | Windows Java 17 在项目外新建空目录，只复制 JAR，用 `java -jar` 启动，出现 Last Signal 窗口，正常关闭返回 0。另以隔离用户运行发行包，打开 6 张独立图、连续通关 5 站并读回进度。额外生成的 Easy 图保存到用户目录，刷新列表后可见。 |
| 输入与时间 | [ReleaseCheck](../core/checks/de/tum/cit/fop/platformer/ReleaseCheck.java) 在平地、无升级、持续右移下，分别向引擎传入 30、60、120、144、240 FPS 的 delta。逐物理步测最高点与首次落地点，五档均为普通跳高 2.05625 格、远 4.15625 格，冲刺跳高 2.05625 格、远 5.73125 格。 |
| 断桥与折返 | 起点在断桥前 2.5 格，每次推迟 1 个物理步再同时跳和冲刺。第四、五关各测 84 次，各有连续 44 次落稳，约 0.37 秒。另从两间密室及第 2 至 4 关各一处下层普通跳脱困，从第四关钥匙右侧回跳补拿。仅覆盖指定位置。 |
| 伤害与读档 | 地刺、通电、巡逻、追击、跳跃敌人和坠落均检查有余命、最后一命和重开。跨 JVM 核对乘台、练习标记和排行榜。 |
| 文件异常 | [导入失败提示](screens/map-error.png)保留在菜单底部。缺失、空白、缺入口或出口、非法坐标与溢出地图不会替换暂停的局。设置与存档测缺失、错类型、坏 JSON、旧格式、校验异常及改写前备份。 |
| 桌面 | [FlowCheck](../desktop/checks/de/tum/cit/fop/platformer/FlowCheck.java) 做 50 轮开关与暂停切换，受管纹理保持 6 张。暂停设置页传入 60 次 60 秒，前后世界快照相同。音频检查用静音后端统计调用。 |
| 随机图 | Easy、Normal、Hard 各 1,000 个种子，立即出发的回放均可普通跳取钥匙通关。静态检查、动态验证的范围见[生成实验](levels/verification.md)。 |

## 遗留问题，按严重程度排列

- **高影响，跨平台待验**　当前独立启动实测仅覆盖 Windows。Linux 和 macOS 的原生窗口、音频、文件选择器及最终启动命令仍需真机确认。
- **中等，首次玩家难度**　困难随机图晚 1 秒出发的对照实验中，323/1,000 次破盾或扣命。主线断桥窗口来自固定输入，首次玩家能否读懂提示、稳定操作仍需盲测。
- **中等，存储与外部地图**　用户目录只读或文件系统不支持原子替换时，修改可能仅留在内存。未做硬断电或磁盘故障测试。任意导入图的地形和机关可能本身无解，可按 R 或 Esc 退出。
- **较低，设备和极低帧率**　未真人试听、手动切焦点或实际点击系统选图框。单帧累计上限为 0.1 秒，持续低于 10 FPS 时模拟可能变慢。
