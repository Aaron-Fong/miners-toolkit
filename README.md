# 矿工助手 / Miner's Toolkit

面向 **Minecraft Java 版 26.3** 的 Fabric 模组：一套轻量的挖矿辅助工具。

[![Build](https://github.com/Aaron-Fong/miners-toolkit/actions/workflows/build.yml/badge.svg)](https://github.com/Aaron-Fong/miners-toolkit/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Release](https://img.shields.io/badge/release-v1.1.0-blue)](https://github.com/Aaron-Fong/miners-toolkit/releases)

## 功能

| 功能 | 说明 |
| --- | --- |
| 坐标面板 (HUD) | 游戏内**屏幕顶部居中**显示坐标、朝向、生物群系、注视中的方块、时间与 FPS，按 <kbd>F6</kbd> 开关 |
| 矿脉探测器 | 自定义物品，右键扫描周围 32×24 格范围内**已加载区块**的矿物，在动作栏报告最近矿脉的距离、方向与高度差，并如实说明本次扫描覆盖了多少区块、跳过了多少未加载区块 |
| 合成配方 | 钻石 + 铁锭×2 + 红石 → 矿脉探测器（有序合成，3×3 工作台） |
| 创造模式标签页 | 独立的「矿工助手」标签页 |
| `/mtk` 指令 | `/mtk` 查看模组与运行环境信息，`/mtk pos` 查看当前坐标与朝向 |

> 坐标数值与原版 F3 调试面板**完全一致**（都用无参 `Entity.getX()`）。
> 26.x 的 `Entity.getX(double)` 并**不是**插值坐标，不要拿它去对齐 F3。

## 运行依赖

- Minecraft `26.3`
- Fabric Loader `0.20.1` 及以上
- Fabric API `0.166.2+26.3`
- Java 25（26.3 官方要求）

## 安装

1. 安装 [Fabric Loader](https://fabricmc.net/use/installer/) 与 [Fabric API](https://modrinth.com/mod/fabric-api)。
2. 把 `miners-toolkit-<版本>.jar` 放进 `.minecraft/mods/`。
3. 启动游戏，按 <kbd>F6</kbd> 切换坐标面板。

也可以直接从 [Releases](https://github.com/Aaron-Fong/miners-toolkit/releases) 下载。

## 从源码构建

```bash
git clone https://github.com/Aaron-Fong/miners-toolkit.git
cd miners-toolkit

# 1) 生成贴图(仓库不保存二进制贴图,脚本用纯标准库实现)
python3 tools/make_textures.py

# 2) 构建(需要 JDK 25 + Gradle 9.8.2)
gradle build
```

产物在 `build/libs/miners-toolkit-<版本>.jar`。

> **为什么没有 `./gradlew`**：Gradle wrapper 的 `gradle-wrapper.jar` 是二进制文件，
> 本仓库通过 GitHub API 写入，二进制无法经 API 原样传输，因此不入库。
> 需要 wrapper 的话执行 `gradle wrapper --gradle-version 9.8.2` 即可生成。
> 构建脚本会在贴图缺失时明确报错，不会悄悄打出没有模型的 jar。

## 版本分支约定

本仓库会同时维护多个 Minecraft 版本的分支：

| 分支 | 对应 |
| --- | --- |
| `main` | 当前最新稳定版（现为 26.3 / Fabric） |
| `26.3` | 26.3 的长期维护分支 |

新增版本的做法：

1. 从 `main` 切出以 MC 版本命名的分支（如 `1.21.1`）；
2. 在该分支上改 `gradle.properties` 的 `minecraft_version` / `loader_version` / `fabric_api_version`，
   并按新版本的 API 调整代码；
3. 提交后打 tag（`v<版本>`），GitHub Actions 会自动构建并发布 Release。

## 源码结构

```
src/main/java/com/example/minerstoolkit/     公共端（服务端 + 客户端）
├── MinerToolkit.java      模组主入口
├── ModItems.java         物品与创造模式标签页注册
├── OreDetectorItem.java  矿脉探测器
└── ModCommands.java      /mtk 指令

src/client/java/com/example/minerstoolkit/client/   客户端专属
├── MinerToolkitClient.java  客户端入口
├── ModKeyMappings.java      F6 按键绑定
└── CoordinateHud.java       坐标面板（HudElement）

src/main/resources/
├── assets/minerstoolkit/    模型、语言文件、物品定义
└── data/minerstoolkit/      合成配方

tools/make_textures.py       用标准库生成像素贴图（无需 PIL）
```

## 给贡献者的 26.x API 提示

MC 26.x 相比旧版改动很大，下面几条是本项目踩过的坑（全部经 javap 对着真实 jar 核对过）：

- **物品必须 `Properties.setId(...)`**，否则 `Item` 构造器直接抛异常；
  物品定义 JSON（`assets/<ns>/items/<name>.json`）与 `models/item/<name>.json` 两个都要放。
- **`Entity.getX(double)` 不是插值坐标**（26.3 里是 `position.x + 包围盒宽 * p`）；
  原版 F3 用的是无参 `getX()`。
- **客户端群系不是"恒为平原"**：`getBiome → BiomeManager → getNoiseBiome → getChunk(BIOMES)`，
  区块已加载时返回真实群系，只有未加载才回落到硬编码的平原。
- **`Level.isLoaded(pos)` 会连 Y 越界一起判**，判定前先把 Y clamp 进 `[getMinY(), getMaxY())`。
- **合成配方目录是 `data/<ns>/recipe/`（单数）**，`result` 里写 `{"id": "..."}` 而不是 `{"item": "..."}`。
- **创造标签页不会和原版重叠**：Fabric API 的 `CreativeModeTabsMixin` 会取消原版的 (row,column) 重复检查，
  并把 mod 页签挪到独立分页。
- 写任何 API 前先 `javap` 核对真实签名，凭记忆写必错。

## 许可

[MIT](LICENSE)
