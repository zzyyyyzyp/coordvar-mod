# Coordinate Variables（坐标变量）（100% AI）

面向 **Minecraft Java Edition 26.x + Fabric Loader** 的轻量模组：把一组三维坐标保存为有名字的“变量”，然后在任何要求输入坐标的原版指令位置用变量名代替具体坐标。

- 不依赖 Fabric API，只需要 Fabric Loader。
- 变量保存在每个存档自己的 JSON 文件中，重启游戏或服务器后仍然存在。
- 变量的值在**指令实际执行时**读取，因此修改后立即生效，指令函数也会使用最新值。

## 版本支持

| 项目 | 支持范围 |
| --- | --- |
| Minecraft Java Edition | **26.1 – 26.4.1**（26.x 正式版） |
| Fabric Loader | **0.18.6 – 0.20.1** |
| Java | **25** |

原定目标 **Minecraft 26.4.1 + Fabric Loader 0.20.1** 是验证最充分的组合。26.1–26.4.1 的功能一致，仅变量名补全的底层实现方式随版本不同。完整的实测矩阵、各版本结果与 API 兼容说明见 [COMPATIBILITY.md](COMPATIBILITY.md)。

## 安装

1. 安装上表范围内的 Minecraft JE 与 Fabric Loader（需要 Java 25）。推荐使用最新的 Minecraft 26.4.1 与 Fabric Loader 0.20.1。
2. 将构建好的模组文件放入游戏目录的 `mods` 文件夹：

   ```text
   coordinate-variable-mod/.minecraft/mods/coordinate-variables-1.1.0.jar
   ```

3. 启动游戏。进入存档（单人模式需要开启作弊）后即可使用 `/coordvar`。

成品也位于 `build/libs/coordinate-variables-1.1.0.jar`。

## 指令

根指令是 `/coordvar`。不带参数或使用 `/coordvar help` 会显示帮助。

| 指令 | 说明 | 权限 |
| --- | --- | --- |
| `/coordvar set <名称> <x> <y> <z>` | 创建坐标变量；如果名称已存在则修改它的值 | 权限等级 2（OP / Gamemaster） |
| `/coordvar remove <名称>` | 删除坐标变量 | 权限等级 2 |
| `/coordvar get <名称>` | 查看一个变量的值 | 所有能使用指令的玩家 |
| `/coordvar list` | 按名称排序列出当前存档的全部变量 | 所有能使用指令的玩家 |

`set` 也可以写成 `create`、`add`、`modify` 或 `update`；`remove` 也可以写成 `delete` 或 `del`。`set` 同时负责创建和修改。

`set` 的坐标位置遵循原版三维位置参数语法：可以使用绝对坐标、`~` 相对坐标或 `^` 局部坐标，也可以再引用另一个变量。相对坐标和局部坐标会在指令执行时按执行者位置计算，然后以绝对坐标保存。

示例：

```mcfunction
/coordvar set home 10.0 64.0 20.0
/coordvar set base 100 70 -200
/coordvar get home
/coordvar list
/coordvar set home 12.5 66.0 -8.25
/coordvar remove base
```

## 用变量代替坐标

有两种写法：

- 推荐写法：`$名称`，例如 `$home`、`$base.1`、`$123`。
- 简写：直接写名称，例如 `home`。名称以小写或大写英文字母、下划线开头时才能使用简写；以数字开头的名称必须写 `$名称`，例如 `$123`。

变量可以替换完整的坐标参数：

```mcfunction
/tp @s $home
/tp @s home
/summon minecraft:armor_stand $home
/setblock $home minecraft:stone
/fill $home $base minecraft:glass
/execute positioned $home run summon minecraft:armor_stand ~ ~ ~
/worldborder center $home
/forceload add $home $base
```

已适配的五种原版坐标参数：

| 参数类型 | 常见指令 |
| --- | --- |
| 三维位置（Vec3） | `tp`、`teleport`、`summon`、`particle`、`execute positioned` 等 |
| 方块位置（BlockPos） | `setblock`、`fill`、`clone`、`spawnpoint` 等 |
| 二维位置（Vec2） | `worldborder center` 等 |
| 列位置（ColumnPos） | `forceload add` 等 |
| 旋转（Rotation） | `execute rotated`、`tp ... <yaw> <pitch>` 等；读取变量的 x 作为 yaw、y 作为 pitch |

注意事项：

- 一个变量替换**整个**坐标参数，不能写成 `$home ~1` 或 `~$home`。如果需要有偏移，可配合 `/execute positioned $home run ... ~ ~ ~` 使用。
- 变量名区分大小写。
- `/coordvar set copy $home` 会把 `$home` 当前的值复制给 `copy`；之后修改 `home` 不会影响 `copy`。
- 在 `set` 的值位置也可以继续使用另一个变量，形成“按值复制”。没有“引用”语义，也不允许循环引用。
- 如果执行时变量不存在，指令会以“未知的坐标变量”失败，不会崩溃。

### 名称规则

名称长度 1–64，可用字符为 `A-Z`、`a-z`、`0-9`、`_`、`.`、`-`，首字符不能是 `.` 或 `-`。名称只能是 ASCII 字符，因此不需要引号。以数字开头的名称（例如 `123`）可以正常创建、修改、删除和用 `$123` 引用，但不能省略 `$`。

## 坐标数值说明

`/coordvar set` 使用原版的三维位置参数解析规则：整数形式的 **X、Z** 坐标会像 `/tp` 一样自动加 `0.5`，Y 不会。例如：

```mcfunction
/coordvar set home 10 64 20
```

实际保存的是 `x=10.5, y=64.0, z=20.5`。如果希望保存精确的整数，请写成小数：

```mcfunction
/coordvar set home 10.0 64.0 20.0
```

这样保存的就是 `10.0, 64.0, 20.0`，用 `$home` 替换到 `/tp`、`/setblock` 等指令时也分别遵循这些指令原有的取整规则。方块位置指令（如 `/setblock $home`）会把小数坐标向下取整到方块坐标。

## 存储

每个存档对应一个文件（单人游戏是存档文件夹；专用服务器是 `world` 文件夹）：

```text
<存档目录>/coordinate_variables.json
```

仅使用 `get` / `list` 查看时不会创建文件；第一次使用 `/coordvar set` 时自动创建。格式示例：

```json
{
  "version": 1,
  "variables": {
    "base": {
      "x": 100.0,
      "y": 70.0,
      "z": -200.0
    },
    "home": {
      "x": 12.5,
      "y": 66.0,
      "z": -8.25
    }
  }
}
```

实现细节：

- 每次 `set` / `remove` 都会立即写盘：先写同目录的 `coordinate_variables.json.tmp`，再原子替换目标文件；不支持原子移动的文件系统会退回普通替换。
- 如果写入失败，指令报错且内存中的变量保持不变。
- 如果 JSON 损坏、版本不支持、字段缺失或坐标不是有限数值，模组会把原文件重命名为 `coordinate_variables.json.corrupt-<时间戳>` 作为备份，然后以空变量表继续运行，不会悄悄丢掉损坏文件。
- 在外部手动修改文件后，需要重新进入存档 / 重启服务器才会重新读取。

## 构建

环境：JDK 25。项目使用 Minecraft 26.x 对应的非重映射 Loom 插件 `net.fabricmc.fabric-loom` 1.20.2，Minecraft 26.x 本身已不再混淆，因此没有 `mappings` 配置。

Windows：

```powershell
.\gradlew.bat build
```

Linux / macOS：

```bash
./gradlew build
```

构建产物在 `build/libs/coordinate-variables-1.1.0.jar`。本地开发运行可使用：

```powershell
.\gradlew.bat runServer
.\gradlew.bat runClient
```

首次运行服务器前，需要在自动生成的 `run/` 目录中把 `eula.txt` 的 `eula=false` 改成 `eula=true`。

## 实现概览

- `mixin/VanillaCommandsMixin`：钩在原版 `HelpCommand.register(CommandDispatcher)` 上追加 `/coordvar`。26.1–26.3 在原版 `Commands` 构造器内注册指令，26.4 改由 `registerVanillaCommands` 统一注册，而两者都会调用 `HelpCommand.register`，因此这一钩子覆盖全部 26.1–26.4.1。
- `mixin/CoordinateArgumentMixin`：向 `Vec3Argument`、`BlockPosArgument`、`Vec2Argument`、`ColumnPosArgument`、`RotationArgument` 的解析入口注入变量识别。
- `CoordinateVariableParser`：识别 `$name` 和裸 `name`，不匹配时恢复读取位置并交还原版解析器。
- `VariableCoordinates`：保存变量名，在实际取坐标时延迟查询当前存档的变量表。
- `CoordinateVariableStore`：按服务器实例（即按存档）缓存变量表，负责 JSON 读取、校验、立即持久化和损坏文件备份。
- `command/CoordinateVariableCommands`：`/coordvar` 指令树与权限检查。
- `command/CommandArgumentCompat`、`command/NameSuggestions`：在运行时适配 26.1–26.3 与 26.4+ 的字符串参数、权限谓词、`Vec3Argument.vec3()` 返回类型和名称补全差异；26.4+ 使用可序列化的服务端补全，26.1–26.3 使用普通 Brigadier 补全。
- `assets/coordinate_variables/lang/`：英文与简体中文反馈文本。

## 验证

开发时已在实际 Fabric 专用服务器上运行并验证：

- 7 个正式版 Minecraft（26.1、26.1.1、26.1.2、26.2、26.3、26.4、26.4.1）在 Fabric Loader 0.20.1 下全部启动并通过指令测试；
- 支持范围的最小组合（Minecraft 26.1 + Fabric Loader 0.18.6）和最大组合（26.4.1 + 0.20.1）均通过测试；
- `/coordvar` 的创建、修改、按值复制、删除、查询、列表和别名；
- `$name` 与裸名称在 `summon`（Vec3）、`setblock`（BlockPos）、`worldborder center`（Vec2）、`forceload add`（ColumnPos）、`execute rotated`（Rotation）中的替换；
- 不存在的变量、非法名称不会导致服务器异常；
- 在 26.4.1 上停止并重启服务器后变量仍然存在，JSON 文件内容与内存一致；
- 把打包好的 JAR 放入本机 `.minecraft` 的 `mods` 目录后，专用服务器可以加载并执行上述指令；
- 66 条独立断言覆盖名称校验、解析器回退、JSON 读写、覆盖顺序、删除持久化、损坏数据备份与非法数值拒绝。

逐版本的日志验证标记、失败案例与 API 差异见 [COMPATIBILITY.md](COMPATIBILITY.md)。

## 下载

参见[release](https://github.com/zzyyyyzyp/coordvar-mod/releases/tag/v1.1.0)。
