# 第 0 轮基线：范围、假设与接口台账

> 成员 C（钟）的提交链：pr/r0-baseline → pr/r1-config-core → pr/r2-config-ui → pr/r3-resources。  
> 状态：第 0 轮契约与基线；后续三轮的提交都基于这里。

## 1. 四轮怎么走完（PR 拆分）

| 顺序 | 分支（base） | 范围 | 主要结果 |
|---|---|---|---|
| 1 | pr/r0-baseline（main） | 第 0 轮：范围、假设、字段/接口台账、基线 | 本文件、开发参考 README |
| 2 | pr/r1-config-core（pr/r0-baseline） | 第 1 轮：配置数据核心 | AppConfig、校验、编解码、SharedPreferences 持久化、ConfigManager、单元/仪器测试 |
| 3 | pr/r2-config-ui（pr/r1-config-core） | 第 2 轮：阈值与报警设置页面 | 入口按钮、配置页面、字段错误、保存反馈、恢复默认确认、表单解析 |
| 4 | pr/r3-resources（pr/r2-config-ui） | 第 3 轮：资源管理 | PermissionHelper、AppDirs、AppLogger、系统权限与诊断页、蓝牙权限迁移 |

每个分支的 base 是上一个分支：**先看上一个 PR 合并，再合下一个**；这样每个 PR 只显示自己这一小阶段的 diff，不会把 4 轮合成一个大 PR。  
如果评审要求直接以 main 为 base，就按上表从 1 到 4 依次 merge/rebase 上一分支后再提。

## 2. 范围口径（H1）

按《NIBPMonitor 成员 C 开发执行手册》的简化后成员分工：

- **C（钟）**：配置管理 + 资源管理 + 公共 UI + 集成联调。
- **A（王）**：网络通信（蓝牙）改造、实时观察改造、辅助计算抽离补全、报警。
- **B（罗）**：数据存储与回顾、报告打印。
- 整体移除：多床观察、病人及设备管理（表中仅预留病人 ID 字段，不做 UI）。

文档里“最终保留 7 个业务模块”和紧接着的清单（实际 8 个：A 4 + B 2 + C 2）冲突。第 0 轮按 **8 个清单** 暂记，并保留为待确认项 D1。

## 3. 假设（后续所有“满足退出条件”都依赖它们）

- **H1**：保留清单按 8 个模块；C 按简化后分工。
- **H2**：这次没有 A/B 现场确认。用户授权 C 先按提议的 v1 接口做完，再拿 demo 给 A/B 看；文中“已确认”只表示“用户授权 + 可评审台账”，不代表 A/B 已签字。
- **H3**：所有阈值和默认值都是 demo 暂定值，不是临床标准（具体默认见 `4）。
- **H4**：体温 double/°C、脉搏 int/次/分、血压阈值 int/mmHg 3 个分级起算值、复测间隔 int/分钟；分类算法归 A，C 只存阈值。
- **H5**：单进程；配置在应用私有 SharedPreferences 的一个字符串 key 中用带 schemaVersion=1 的整份快照保存；写失败/损坏/空白有回退和 warning。
- **H6**：本轮只做 C 的契约；第 2/3 轮会在 demo 中必要时对 A 负责文件做最小接入（配置入口 MainActivity、蓝牙权限调用点），真实团队里应由对应 owner 评审后采用。
- **H7**：无 GitHub 正式 review 前，本地分支/独立审查为用户查看 demo 的临时替代；正式 A/B 确认和 main 合并等团队流程仍待完成。
- **H8**：验证以 JDK 17.0.16 + Gradle 8.6 + AGP 8.4.2 的本机结果为准；真机为小米 Pad 8 Pro（adb 型号 25091RP04C，Android 17 / API 37，用户告知 OS 4.06.0.XPYCNXM.D02）。

## 4. 配置字段台账 v1（供第 1 轮实现）

| 字段 | 含义 | 类型/单位 | 校验范围 | Demo 默认 |
|---|---|---|---|---|
| temperatureLowC | 体温低限 | double/°C | 30.0 ≤ low < high ≤ 45.0 | 36.0 |
| temperatureHighC | 体温高限 | double/°C | 同上 | 37.3 |
| systolicGrade1MinMmHg | 收缩压 1 级起算值 | int/mmHg | 50–300；g1<g2<g3 | 140 |
| systolicGrade2MinMmHg | 收缩压 2 级起算值 | int/mmHg | 同上 | 160 |
| systolicGrade3MinMmHg | 收缩压 3 级起算值 | int/mmHg | 同上 | 180 |
| diastolicGrade1MinMmHg | 舒张压 1 级起算值 | int/mmHg | 30–200；g1<g2<g3 | 90 |
| diastolicGrade2MinMmHg | 舒张压 2 级起算值 | int/mmHg | 同上 | 100 |
| diastolicGrade3MinMmHg | 舒张压 3 级起算值 | int/mmHg | 同上 | 110 |
| pulseLowBpm | 脉搏低限 | int/次/分 | 20–250；low<high | 60 |
| pulseHighBpm | 脉搏高限 | int/次/分 | 同上 | 100 |
| consecutiveAbnormalCount | 连续异常触发次数 | int/次 | 1–20 | 3 |
| retestIntervalMinutes | 复测间隔 | int/分钟 | 1–1440 | 15 |

**接口（第 1 轮实现、全队统一入口）**：ConfigManager.getInstance(context) →
getConfig() / validateConfig(candidate) / saveConfig(candidate) / resetToDefaults() / getLastLoadWarning()。  
`saveConfig` 返回 SUCCESS / VALIDATION_FAILED / STORAGE_FAILED；失败时当前配置不变；读损坏数据回退默认并留 warning。其他模块不得直接读 SharedPreferences。

## 5. 第 0 轮退出条件

| 原退出条件（执行手册） | 本 demo | 依赖假设 |
|---|---|---|
| A/B 确认字段、单位、默认值、接口；未决有 owner | 本文件 `4 是 C 的 v1 台账，未决见 `6；A/B 确认未发生 | H2 |
| 7 个 vs 8 个口径统一 | 按 8 个暂记 + D1 | H1 |
| 基线 build/unit test 通过 | 在原始 49e93fb 上实测：assembleDebug + testDebugUnitTest → BUILD SUCCESSFUL in 15s（JDK 17.0.16 / Gradle 8.6 / AGP 8.4.2） | 无（实测） |
| 配置页入口和蓝牙权限由谁改、避免冲突 | 第 0 轮不写 UI；第 2 轮由 C 做配置入口、第 3 轮由 C 做最小蓝牙权限迁移，A/B 应复核（H6） | H6 |

## 6. 未决项

| 编号 | 未决项 | 暂定 | Owner |
|---|---|---|---|
| D1 | 文档“7 个 vs 清单 8 个”不一致 | 按清单 8 个 | 团队负责人/文档维护人 |
| D2 | 临床默认值、单位、阈值上下限 | `4 demo 暂定值 | A/B + 产品负责人 |
| D3 | 字段名/API 名是否接受 | v1 台账（C 提议） | A/B 评审 |
| D4 | 入口/蓝牙权限改动的正式 owner | C 提补丁、对应 owner 复核 | C + A |
| D5 | 真机 SharedPreferences 测试 | 后续已实测通过（第 1 轮期间解锁后 4 tests） | 已关闭 |

> 可复现命令：在仓库根执行 .\\gradlew.bat testDebugUnitTest；真机测试需可用的 Android 设备/模拟器。
