>  最后更新：2026-12-23

固定版本：AGP 8.4.2 + Gradle 8.6 + Gradle JDK 17
## 1\. 项目简介
NIBPMonitor 是一个 Android 医疗信号采集应用：通过蓝牙连接采集设备，读取并显示双通道体温、无创血压（袖带压、收缩压、舒张压、平均压、脉率）等数据。
仓库描述里的项目目标是“两参（BloodPressure \& Temperature）信号处理、参数超限报警与报警记录打印系统”；当前源码以采集显示链路为主，具体功能以代码为准。
### 1.1 主要源码

|文件|作用|
|-|-|
|`app/src/main/java/com/leyutek/nibpmonitor/MainActivity.java`|主界面入口：显示数据、界面逻辑|
|`app/src/main/java/com/leyutek/nibpmonitor/BluetoothListActivity.java`|蓝牙扫描、配对和选择设备|
|`app/src/main/java/com/leyutek/nibpmonitor/BluetoothService.java`|蓝牙连接、收发线程和连接状态管理|
|`app/src/main/java/com/leyutek/nibpmonitor/tool/PackUnpack.java`|数据协议常量、打包与解包|
|`app/src/main/java/com/leyutek/nibpmonitor/tool/ProParaBoardData.java`|体温、血压参数模型和解析结果|
|`app/src/main/res/`|布局、图片、颜色、字符串等资源|
|`app/src/test/`、`app/src/androidTest/`|示例单元测试、仪器测试|
```text
NIBPMonitor/
├─ app/
│  ├─ build.gradle              # app 模块配置
│  ├─ proguard-rules.pro
│  └─ src/main/                 # 源码、资源、AndroidManifest.xml
├─ gradle/wrapper/             # Gradle Wrapper（必须提交）
├─ build.gradle                # 根配置：AGP 版本、仓库
├─ gradle.properties           # 团队共享的 Gradle 参数
├─ settings.gradle
├─ gradlew / gradlew.bat       # 用 Wrapper 构建的入口
├─ local.properties            # 本机 SDK 路径（不提交）
└─ .gitignore
```

## 2\. 项目概述
### 2.1 准备环境

* 安装 Android Studio 能支持 AGP 8.4.2 的版本。
* 安装 **JDK 17**。2023.3.1 通常自带 JDK 17；2026.1.3 要在 Gradle JDK 里另外选择 JDK 17。
* 在 SDK Manager 安装：**Android SDK Platform 28**、**Android SDK Build-Tools 34.0.0**、**Platform-Tools**。

### 2.2 旧项目副本与本机文件

* 已经有旧项目副本、并且 Sync 报错的：先关闭 Android Studio，删除项目根目录的 `.idea` 文件夹和所有 `\\\*.iml` 文件，再重新打开根目录。
* 如果提示 `SDK location not found`：在 SDK Manager 装好 Platform 28，然后让 Android Studio 重新设置本机 SDK 路径。`local.properties` 不要提交。

## 3\. 当前已知限制

* 项目还在使用 `compileSdk / targetSdk 28`、Android Support Library 28 和旧版依赖。这是旧项目遗留，不是本次版本升级造成的。
* 暂时没有配置正式版签名；做 release 前需要另建签名配置，并且签名文件/密码绝不能进仓库。
* 没有强制 CI；每次提交前至少自己跑 `assembleDebug` 和 `testDebugUnitTest`。
* 如果要做 targetSdk 升级、AndroidX 迁移或大批依赖升级，请单独开任务，不要顺手和普通功能改动混在一起。

## 4\. 参考资料

* [Android Studio 版本与 AGP 兼容表](https://developer.android.com/studio/releases)
* [Android Gradle plugin 8.4 发行说明](https://developer.android.com/build/releases/agp-8-4-0-release-notes)
* [Gradle 8.6 兼容性说明](https://docs.gradle.org/8.6/userguide/compatibility.html)
* [GitHub 官方 Android `.gitignore` 模板](https://github.com/github/gitignore/blob/main/Android.gitignore)
* [Git 中文入门](https://git-scm.com/book/zh/v2)

## 5\. 数据存储与回顾、单日报告导出模块（2026-12-27 新增）

本轮在不升级 SDK/依赖、不引入第三方库、不迁移 AndroidX 的前提下新增：

* **数据层**：`nibpmonitor.db` v1（`measurement` / `alarm` / `waveform`），`MeasurementDao` / `AlarmDao` / `WaveformDao`，单线程 `HealthRepository`；血压测量完成时旁路写入测量与 CUFF/TEMP1/TEMP2 波形。体温/导联快照由采集会话持有，不依赖界面“开始监测”显示开关。`alarm` 表仅提供存储/查询，不合成阈值报警；健康评估与阈值判读不在本轮范围。
* **回顾 UI**：`HistoryListActivity`（倒序按日分组、单日筛选、空态）、`RecordDetailActivity`（全部字段、关联报警显示、自定义波形回放：播放/暂停/拖动/倍速/CUFF 与双通道体温）、`TrendActivity`（选日期、三泳道折线趋势）。
* **报告**：`HealthStatsProvider` + `MockHealthStatsProvider`、`DailyReportAssembler`、单日 `PdfDocument` 分页 PDF（`ReportPdfRenderer` / `ReportPagination`）、`PdfRenderer` 在线预览（翻页/缩放）、`AppDirs.getReportsDir()` 唯一文件导出及显式失败/日志。系统打印、区间报告/区间趋势、健康评估和 `ThresholdAlarmRecorder` 占位报警已移到后续分支，不在本 PR 范围。
* **入口**：主界面“历史记录”“日报 / 报告”；历史列表/趋势/详情均可达日报。
* **日期选择**：日报、历史筛选、趋势统一使用 `CalendarDatePicker` 日历网格弹窗，点选日期后确认（不再使用滚轮/Spinner 形式）。

验证命令：

```bat
.\gradlew.bat assembleDebug --console=plain
.\gradlew.bat testDebugUnitTest --console=plain
.\gradlew.bat connectedDebugAndroidTest --console=plain
```

截至整改后本地验证：JVM 单测 **89** 个通过（0 失败/错误/跳过）；`Pixel_6_API_36` 仪器测试 **12** 个通过（DAO CRUD + 真实单日 PDF 渲染冒烟）；`assembleDebug` 成功。`lintDebug` 为既有 **1 个** `ExpiredTargetSdkVersion` error（targetSdk 28 为基线既有）和 **157** 个 warning（基线 158，无新增 warning；ButtonStyle 仅对项目自定义平板按钮加了显式 lint 忽略）。
