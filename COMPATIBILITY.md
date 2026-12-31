# 版本兼容性与实测范围

## 结论

截至 2026-12-31，本模组 **1.1.0** 的支持范围为：

| 项目 | 支持范围 |
| --- | --- |
| Minecraft Java Edition | **26.1 – 26.4.1**（26.x 的正式版） |
| Fabric Loader | **0.18.6 – 0.20.1** |
| Java | **25**（Minecraft 26.x 本身也要求 Java 25） |
| Fabric API | 不需要 |

`fabric.mod.json` 中对应声明为：

```json
{
  "depends": {
    "fabricloader": ">=0.18.6",
    "minecraft": ">=26.1 <26.5",
    "java": ">=25"
  }
}
```

其中 **26.4.1 + Fabric Loader 0.20.1** 是原定目标组合，也是验证最充分的组合。26.1–26.4.1 的用户功能一致，仅名称自动补全的底层实现随版本不同（详见下文）。

## 实测版本矩阵

测试方式：每个版本由 Fabric Loom 1.20.2 根据 Mojang 与 Fabric 官方元数据下载客户端/服务端库，启动全新的专用服务器；把打包后的模组 JAR 放在 `run/mods`，通过 RCON 发送实际游戏指令，再检查服务器日志。每个版本使用独立的新存档。

| Minecraft | Fabric Loader | 测试的模组构建 | 结果 |
| --- | --- | --- | --- |
| 26.1 | 0.20.1 | 兼容层构建* | 通过 |
| 26.1.1 | 0.20.1 | 兼容层构建* | 通过 |
| 26.1.2 | 0.20.1 | 兼容层构建* | 通过 |
| 26.2 | 0.20.1 | 兼容层构建* | 通过 |
| 26.3 | 0.20.1 | 兼容层构建* | 通过 |
| 26.4 | 0.20.1 | 兼容层构建* | 通过 |
| 26.4.1 | 0.20.1 | 兼容层构建*、1.1.0 | 通过 |
| 26.1（最低 MC） | 0.18.6（最低 Loader） | 1.1.0 | 通过 |
| 26.4.1 | 0.18.6 | 1.1.0 | 通过 |
| 26.4.1 | 0.17.0 | 兼容层构建* | 能启动并通过指令测试，但 Mixin 报告“JAVA_25 高于子系统支持的 JAVA_22”，属于不受支持的配置，不计入支持范围 |
| 26.4.1 | 0.16.14 | 兼容层构建* | 失败：Mixin 不识别 `JAVA_25` 兼容级别 |
| 26.4.1 | 0.16.0 | 兼容层构建* | 失败：Fabric Loader 的 ASM 不支持 class file major version 69 |

\* 兼容层构建是在加入 26.1–26.3 兼容代码后、正式把版本号升到 1.1.0 之前打出的 JAR：它的版本号仍是旧的 1.0.0，但运行时代码与最终 1.1.0 相同。上表中仅改版本号和 `fabricloader` 最低声明的 1.1.0 构建，在最小/最大组合上又做了复测。

加入 26.1–26.3 的普通 Brigadier 名称补全回退后，最终 1.1.0 又分别在 26.1 + 0.20.1 与 26.4.1 + 0.20.1 上复测通过，日志验证标记为 `pos-ok-final-26.1` / `rotation-ok-final-26.1` 与 `pos-ok-final-26.4.1` / `rotation-ok-final-26.4.1`。

### 每个 Minecraft 版本实际执行的指令

以 `5.25 66.5 -7.75` 作为测试坐标，在每个版本上执行等价于下面的指令序列：

```mcfunction
/coordvar set home 5.25 66.5 -7.75
/coordvar set copy $home
/coordvar set bareName home
/coordvar get home
/coordvar set invalid+name 1 2 3
/summon minecraft:armor_stand $missing
/forceload add -16 -16 32 32
/execute positioned $home run setblock ~ ~ ~ minecraft:diamond_block
/execute if block 5 66 -8 minecraft:diamond_block run say pos-ok-<版本>
/setblock bareName minecraft:stone
/worldborder center $home
/execute rotated $home run say rotation-ok-<版本>
/forceload add $home $copy
/coordvar delete copy
/coordvar list
```

`say` 的文本写入服务器日志，用来证明前面的条件/坐标确实生效。各版本日志中均出现对应的 `pos-ok-*` 与 `rotation-ok-*`，且未出现模组相关的 `Exception` 或 `ERROR`：

| Minecraft | 日志中的位置验证标记 | 日志中的旋转验证标记 |
| --- | --- | --- |
| 26.1 | `pos-ok-26.1` | `rotation-ok-26.1` |
| 26.1.1 | `pos-ok-26.1.1` | `rotation-ok-26.1.1` |
| 26.1.2 | `rotation-ok-26.1.2`，另用 `data get entity ... Pos` 验证了 `x=5.25, z=-7.75` | 同左 |
| 26.2 | `pos-ok-26.2` | `rotation-ok-26.2` |
| 26.3 | `pos-ok-26.3` | `rotation-ok-26.3` |
| 26.4 | `pos-ok-26.4` | `rotation-ok-26.4` |
| 26.4.1 | `pos-ok-26.4.1` | `rotation-ok-26.4.1` |
| 26.1 + Loader 0.18.6 | `pos-ok-minrange` | `rotation-ok-minrange` |
| 26.4.1 + Loader 0.18.6 | `pos-ok-loader-0.18.6` | `rotation-ok-loader-0.18.6` |

这些测试同时覆盖了全部五类坐标参数：

- Vec3：`summon ... $home`、`execute positioned $home run setblock ~ ~ ~`
- BlockPos：`setblock bareName ...`
- Vec2：`worldborder center $home`
- Rotation：`execute rotated $home run say ...`
- ColumnPos：`forceload add $home $copy`

另外，在 26.4.1 + Loader 0.20.1 上还验证过：停止并重启服务器后变量从 JSON 重新加载、`$name` 与裸名称、把变量作为 `/coordvar set` 的值、无效名称与未知变量的错误反馈。

## Fabric Loader 下界的依据

模组使用 `JAVA_25` Mixin 兼容级别，并且 Minecraft 26.x 的类文件版本是 69（Java 25）。因此 Loader 必须同时满足：

1. 自带可读取 Java 25 类文件的 ASM；
2. 自带识别 `JAVA_25` 兼容级别的 Mixin；
3. Knot 的 Mixin 服务声明最高支持 Java 25，而不是只“勉强放行”。

- **0.16.0** 使用 ASM 9.6，读取 26.4.1 的 class 文件时直接报 `Unsupported class file major version 69`。
- **0.16.14** 已升级到 ASM 9.8，但自带 sponge-mixin 0.15.5 不认识 `JAVA_25`，启动失败。
- **0.17.0** 的 sponge-mixin 0.16.3 已认识该配置，因此专用服务器能启动并通过测试；但其 `MixinServiceKnot.getMaxCompatibilityLevel()` 返回 `JAVA_22`，日志明确警告“不受支持的配置，可能不稳定”。因此不把 0.17.x 作为受支持版本。
- **0.18.6** 的 `MixinServiceKnot.getMaxCompatibilityLevel()` 首次返回 `JAVA_25`，日志只记录 `Compatibility level set to JAVA_25`，无警告；专服实测通过。
- **0.20.1** 是测试时 Fabric 官方元数据中最新的稳定 Loader，已通过完整测试。

0.18.1–0.18.5 的 `getMaxCompatibilityLevel()` 仍为 `JAVA_22`；0.18.6 是第一个支持 Java 25 的 0.18.x 版本。

## Minecraft 范围与兼容层

### 为什么下界是 26.1

- Minecraft 从 26.1 开始不再混淆，类名直接是 Mojang 名称；本模组正是针对这套 26.x 类名与 API 编写。
- 更早的 1.21.11 及以前版本使用混淆后的类名、不同的指令/权限/网络参数 API，且 `fabric.mod.json` 的 `minecraft: ">=26.1 <26.5"` 会直接拒绝加载，因此不在支持范围内。
- 26.1 是 Fabric 元数据中最早的 26.x 正式版；26.1 的实测通过，因此将其作为下界。

### 26.1–26.3 与 26.4+ 的实际 API 差异

直接按 26.4.1 编译的代码在 26.1–26.3 上会因以下差异失败，因此代码中加入了兼容层：

| 差异 | 26.1–26.3 | 26.4 / 26.4.1 | 模组处理 |
| --- | --- | --- | --- |
| 原版指令树构建 | 在 `Commands` 构造器内直接调用各 `register` | 由 `Commands.registerVanillaCommands(...)` 统一调用 | Mixin 钩在两者都会调用的 `HelpCommand.register(CommandDispatcher)` 上 |
| 字符串参数 | Brigadier 的 `StringArgumentType.word()` | 新增可序列化的 `net.minecraft.commands.arguments.StringArgument` | `CommandArgumentCompat` 运行时检测并反射选择 |
| 权限谓词 | `PermissionProviderCheck` 直接可作 `Predicate<CommandSourceStack>` | 返回类型不再直接适配，需 `cast()`，且必须传 `PermissionProviderCheck` 实例 | 保存原始 `PermissionProviderCheck` 并转为 `Predicate`，避免调用新增的 `cast()` |
| `Vec3Argument.vec3()` | 返回 `Vec3Argument` | 返回 `ArgumentType<Coordinates>`，JVM 方法描述符不同 | `CommandArgumentCompat.position()` 用反射按方法名调用，规避返回类型变化 |
| 名称自动补全 | 普通 Brigadier 的 `SuggestionProvider` 即可 | 必须使用 `SuggestionProviders.serverOnly(...)` 的可序列化包装 | 26.4+ 用反射加载 `NameSuggestions`；26.1–26.3 使用 `CoordinateVariableCommands` 内的普通 Brigadier 回退 |

### 功能一致性

- **26.1–26.4.1**：创建、修改、删除、查询、列表、`$name`/裸名称坐标替换、JSON 持久化均可用。
- `/coordvar ... <名称>` 的变量名自动补全在全部支持版本上都保留：26.4+ 走 `SuggestionProviders.serverOnly(...)` 的可序列化包装，26.1–26.3 走普通 Brigadier `SuggestionProvider`（旧版的指令包会将其标记为“向服务端请求补全”）。
- 两种补全实现读取的都是同一份 `CoordinateVariableStore`，候选结果一致。

## 未测试的范围

- Minecraft 26.5 及以后：截至 2026-12-31 尚无正式版，未测试；`fabric.mod.json` 上限为 `<26.5`，因此 26.5 会被拒绝加载，直到完成适配并更新声明。
- 26.1–26.4.1 的预览版、RC 和 snapshot：没有逐个测试，不承诺兼容；支持范围只列正式版。
- 比 0.18.6 更旧的 Fabric Loader、比 0.20.1 更新的 Loader：未测试/尚无版本。`fabricloader: ">=0.18.6"` 不拒绝未来版本，但只有 0.18.6–0.20.1 经过验证。
- 未测试与其他模组的兼容性；本模组自身不依赖 Fabric API，也不要求服务器安装 Fabric API。
- 客户端界面只在开发/专用服务器链路上验证了指令逻辑，没有在每个版本上启动图形客户端逐一截图验证。

## 如何复现

在支持范围内的任意版本，准备 Java 25 和 Fabric Loader，将
`build/libs/coordinate-variables-1.1.0.jar` 放入 `mods`，启动游戏或服务器后执行：

```mcfunction
/coordvar set home 10.0 64.0 20.0
/coordvar set copy $home
/summon minecraft:armor_stand $home
/setblock $home minecraft:stone
/worldborder center $home
/coordvar list
```

如果服务器日志出现 `/coordvar` 的成功反馈、生成的盔甲架以及对应的方块改动，说明该版本可用。若需要重新跑全量矩阵，可在每个正式版下用新的存档启动专用服务器并重复上面的“每个 Minecraft 版本实际执行的指令”序列。
