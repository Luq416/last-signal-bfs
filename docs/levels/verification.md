# Last Signal · 阶段 5 关卡验证

2026-12-23，Windows、Java 17。在根目录执行 `.\gradlew.bat :core:gameplayCheck` 可复核下表。三个难度分别遍历种子 0–999，每个组合独立生成两遍。只把第一遍纳入统计，第二遍检查写出的地图文本、重试次数和输入序列是否相同。

## 随机关卡

| 难度 | 每关配置 | 读回后无伤拿钥匙并到达出口 | 不同地图文本 | 首次通过 | 总重试 / 最高 / 平均 |
| --- | --- | ---: | ---: | ---: | ---: |
| EASY | 2 刺、1 巡逻、2 心、1 盾 | 1,000 / 1,000 | 998 | 1,000 | 0 / 0 / 0.000 |
| NORMAL | 4 刺、巡逻和追击各 1、1 电线、1 心、1 盾 | 1,000 / 1,000 | 998 | 1,000 | 0 / 0 / 0.000 |
| HARD | 6 刺、三类敌人各 1、2 电线、0 心、1 盾 | 1,000 / 1,000 | 998 | 760 | 328 / 5 / 0.328 |

每关另有信号碎片、两道边界、单入口、单出口和一把钥匙。每张地图按“简单、挑战、休息”重复两次，六段不重复，接缝留 0–2 格。出发屋面长 7 格。敌人局限在两侧高一格、宽三格的槽中。槽前后有平地供起跳和落脚。已有 NEEDLES 片段时，它的两格地刺计入预算。关卡检查限制危险物的出生列距入口至少 8 格、距出口至少 5 格。

### 能从实验推出什么

1. **静态搜索**　[BfsLevelGenerator](../../core/src/de/tum/cit/fop/platformer/BfsLevelGenerator.java) 拼完所有地形和物体，再调用 [LevelChecker.checkGenerated](../../core/src/de/tum/cit/fop/platformer/LevelChecker.java)。用玩家同款 PlatformMotion 模拟普通移动、地面起跳和穿板，检查钥匙、锁和地刺。额外把所有电线当成通电，把三格敌人槽底列为禁落区。搜到的路线无需在这些危险位置落脚。这里没有推演敌人的实时位置。
2. **动态回放**　从时间零开始对真实 GameWorld 逐步输入同一路线。敌人和电线按游戏规则运动。要求捡钥匙并到达旗杆。掉命、消耗护盾或得到加速都会丢弃该候选。最多尝试 60 次，再失败则报错。每个种子和难度的两遍生成结果一致。读回回放额外核对每次起跳都在地面、冲刺冷却始终为零。
3. **改变时机**　[RouteCheck](../../core/checks/de/tum/cit/fop/platformer/RouteCheck.java) 把困难档同一张已验收地图重开，原地等待 120 个物理步，即 1 秒，再照走原路线。1,000 次中有 **323 次破盾或掉命**。该数字只统计接触后果，不能当作通关失败率。它说明单条输入序列对时机敏感。正常游玩可以等待守卫落地或调整起跳时刻。
4. **范围**　`levelTool check` 面向任意课程地图，只做一般静态搜索，不假定敌人有三格槽，也不模拟敌人、电线、加速或冲刺。搜索按落脚位置分组，失败时会提高精度，仍可能遗漏精细路线。所有结果只对应这版代码和上述样本，未评测真人难度。

### 各片段在验收地图中的出现次数

| 片段 | EASY | NORMAL | HARD |
| --- | ---: | ---: | ---: |
| STEP | 517 | 517 | 513 |
| CANOPY | 480 | 480 | 470 |
| BREAK | 505 | 505 | 514 |
| SLOPE | 498 | 498 | 503 |
| NEEDLES | 511 | 511 | 568 |
| SPAN | 482 | 482 | 470 |
| TOWER | 509 | 509 | 486 |
| GAP | 498 | 498 | 476 |
| SHELTER | 480 | 480 | 497 |
| LOFT | 528 | 528 | 521 |
| DECK | 501 | 501 | 486 |
| ARCADE | 491 | 491 | 496 |

## 正式关卡

阶段 5 在 2026-12-23 重新运行根目录 `sh gradlew build` 和独立的 `:desktop:flowCheck :desktop:dist`。上表三档种子、重试和延迟数据与阶段 4 一致。随机地图不放入新机关，回放从空收藏出发，不使用二段跳、冲刺或加速。五张正式图分别用空收藏、双能力各跑一次，走原有路线都能通关。第 4、5 关仍使用开局已有的冲刺。

### 扩展验收

| 检查 | 结果与边界 |
| --- | --- |
| [平台](../screens/riding.png) | 两种台面各跑 1,440 步，逐步核对脚底与台面位置和半步插值。测试贴墙、低顶、跳离、下穿，升降台另按 30 / 60 / 120 / 144 / 240 FPS 驱动。lift-yard 和 Switchyard 高处支路另用真实走跳输入回放。 |
| [塌落与破墙](../screens/cracking.png) | 开裂时仍有支撑，随后落到底层。远距离、反向和冲刺均不能开墙，贴近按 F 可穿过，重开恢复墙体。 |
| 宝箱与存档 | workshop 采集后测试第二次起跳、第三次按键受限、落地恢复、长冲刺距离和冷却、掉命与重开。桌面检查从旧整数进度和九行动作配置迁移，保留已经绑定给跳跃的 F。 |
| [密室](../screens/tape.png) | First light 与 archives 都用基础移动、下穿和破墙拿到两件收藏品并返回。两片时冲刺被挡，三片开门。桌面检查从隔离的 progress.json 重读到 5 关、2 项能力、2 件藏品。 |
| [配电](../screens/powered.png) | 无钥匙仍锁门，错误顺序、手动复位、重开、正确接通后到出口都通过。另测一张混合图，单拿钥匙不能越过供电条件。 |

[ExtensionCheck](../../core/checks/de/tum/cit/fop/platformer/ExtensionCheck.java) 随 gameplayCheck 运行。桌面截图由正式渲染器生成，音频后端静音。静态检查无法证明机关时序或谜题可解。真人操作手感、难度、试听与任意导入图的组合仍需单独评估。


### 零升级回放数据

[CampaignCheck](../../core/checks/de/tum/cit/fop/platformer/CampaignCheck.java) 读取实际文件，核对两侧边界、入口出口和钥匙的支撑，再用真实方向和动作输入跑到旗杆。以下是自动回放用时，计分使用整秒。五关都没有掉命，后两关消耗了护盾。

| 站点 | 时间 | 得分 | 方式 |
| --- | ---: | ---: | --- |
| [First light](../screens/start-first-light.png) | 5 秒 | 5,050 | 普通起跳，出口前拿加速 |
| [Switchyard](../screens/start-switchyard.png) | 7 秒 | 5,330 | 越过地刺与巡逻槽 |
| [Substation](../screens/start-substation.png) | 8 秒 | 4,820 | 从木板上越过追击区 |
| [Skybridge](../screens/start-skybridge.png) | 10 秒 | 5,400 | [冲刺跳](../screens/dash-lesson.png)越断桥 |
| [Beacon hill](../screens/start-beacon.png) | 13 秒 | 5,370 | 冲刺跳与高处取钥匙，[恢复广播](../screens/victory.png) |

## 可直接导入的三张样例

从 **Select level → Custom levels → Open .properties** 导入。桌面回放保存的地图与命令行按相同难度和种子生成的文件逐字节相同。下列画面由 `:desktop:flowCheck` 在 1680×540 的窗口中缩小镜头拍摄。

### [EASY · 种子 7](seed-7.properties)

STEP → TOWER → ARCADE → CANOPY → NEEDLES → LOFT，首次通过。

![简单档种子 7](../screens/seed-7.png)

### [NORMAL · 种子 42](seed-42.properties)

BREAK → SPAN → DECK → STEP → GAP → ARCADE，首次通过。

![普通档种子 42](../screens/seed-42.png)

### [HARD · 种子 999](seed-999.properties)

STEP → NEEDLES → SHELTER → SLOPE → GAP → LOFT，重试 1 次。

![困难档种子 999](../screens/seed-999.png)
