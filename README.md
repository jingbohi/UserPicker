# UserPicker 项目文档

> 更新日期：2026-12-19  
> 包名：`com.bo.userpicker`  
> 当前 APK：`/home/user/userpicker/UserPicker.apk`

## 1. 项目简介

`UserPicker` 是一个面向多开用户环境的 Android 用户管理小工具，安装并运行在用户 0，通过 Root 权限管理其他多开用户（当前实际为 10–49），并支持快捷启动/停止这些用户中的京东和微信、角标快捷启动滴滴，以及显示滴滴安装标记。

项目目标：

- 查看多开用户的启用、未解锁、已解锁状态。
- 批量启用、停用、全部停用已启用的多开用户。
- 通过角标一键启动指定用户的京东、微信或滴滴。
- 通过长按菜单启动/停止指定用户的京东或微信。
- 在已安装滴滴出行的用户序号左下角显示安装标记，并支持角标启动滴滴。
- 本次会话内成功启动过某用户的京东、微信或滴滴后，对应角标显示红底白框提醒（停用用户或停止应用后仍保持，退出重开后重置）。
- 右上角菜单提供“启动应用”“最小界面”操作提示开关，默认关闭并持久化保存。
- 底部提供用户 0 的京东、微信快捷启动按钮，点击后启动对应应用并最小化界面；弹窗支持最小化到后台并保留状态；退出时彻底结束任务和进程。
- 适配不同分辨率、屏幕密度和字体缩放，目标真机为小米 10S（MIUI）。

## 2. 运行与编译环境

- 最低 SDK：26（Android 8.0）
- 目标 SDK：29（Android 10）
- 当前测试设备：MIUI V12 / Android 10 模拟器 `emulator-5554`
- 当前物理分辨率：`1080×2340`，density `440`
- 已额外验证小分辨率：`720×1520`，density `320`
- 语言：Java，无第三方依赖
- 界面：纯代码构建布局，自绘 Canvas 控件
- 渲染：关闭硬件加速（`android:hardwareAccelerated="false"`），降低图形内存占用
- 权限：依赖 `su` Root 权限；需要在 APatch / FolkPatch 中为 `com.bo.userpicker` 授予 Root
- APatch 配置文件：`/data/adb/ap/package_config`

### 构建

```bash
cd /home/user/userpicker
./build.sh
```

构建脚本流程：

1. `aapt` 生成资源与 `R.java`
2. `javac` 编译 Java 源码（Java 8）
3. `D8` 生成 `classes.dex`
4. `aapt` 打包未签名 APK
5. 写入 `classes.dex`
6. `zipalign` 对齐
7. 使用 `debug.keystore` 和 `apksigner` 签名

产物：

```text
/home/user/userpicker/UserPicker.apk
```

### 安装

只安装到用户 0（不要省略 `--user 0`，否则会安装到所有多开用户）：

```bash
adb -s emulator-5554 install --user 0 -r /home/user/userpicker/UserPicker.apk
```

安装后可用以下命令确认只有用户 0 为 `installed=true`：

```bash
adb -s emulator-5554 shell 'dumpsys package com.bo.userpicker | grep "User .*installed="'
```

启动：

```bash
adb -s emulator-5554 shell am start -n com.bo.userpicker/.PickerActivity
```

> 在小米 10S 真机上安装后，需要先通过 Root 管理器给 `com.bo.userpicker` 授权，否则无法读取用户状态或执行用户操作。

## 3. 当前界面

弹窗基于 `Theme.DeviceDefault.Dialog`，关闭系统变暗背景和窗口切换动画：

- 宽度：`min(screenWidth × 0.92, 460dp)`
- 高度：自适应内容
- 竖屏固定
- 透明窗口背景 + 深色圆角面板（`#424242`，16dp 圆角）

从上到下依次为：

1. **标题行**：显示应用名称 `UserPicker`（与 `@string/app_name` 一致），居中显示，字号按可用宽度自适应；左上角为 38dp Canvas 自绘配置开关按钮（默认关闭，启用后变为青色高亮）；右上角为 38dp Canvas 自绘菜单按钮
2. **图例**：三项统一为 6 个汉字：
   - `用户尚未启用`
   - `已启用未解锁`
   - `已启用已解锁`
3. **用户网格**：
   - 固定 6 列
   - 根据 `dumpsys user` 的实际多开用户数量自动生成
   - 序号从 1 开始，对应实际用户号 10–49
   - 最后一行不足 6 个时自动居中
   - 每格右下角用较小字号显示实际用户号，点击该用户号可切换该用户的启用/停用状态
   - 左上角 `京` 表示已安装京东
   - 右上角 `微` 表示已安装微信
   - 左下角 `滴` 表示已安装滴滴（`com.sdu.didi.psnger`），点击可启动滴滴
   - 本次会话内成功启动过该用户的京东、微信或滴滴后，对应角标在字外绘制白色边框并在框内填充 `#D32F2F` 红色
   - 左上角配置开关启用后，点击已解锁用户的 `京`/`微`/`滴` 角标改为打开该用户对应应用的应用详情界面并最小化；未启用或未解锁用户不生效，仍按原校验提示
4. **操作按钮行**：`停用`、`启用`、`全停`，单行等宽排列
5. **底部图标行**：从左到右为 `退出 X`、`用户0京东 京`、`最小化 —`、`用户0微信 微`、`刷新`
   - 均为 38dp Canvas 自绘按钮，5 个按钮等距排列，最小化按钮保持居中
   - `微`、`京` 两个用户0启动按钮使用与刷新按钮一致的圆角底色、边框、按下态与禁用态；左上角配置开关使用同样的圆角底色与图标风格，启用后高亮显示
   - 右上角菜单按钮与底部按钮使用同样的圆角底色和图标风格
   - 刷新按钮仅在刷新时旋转

## 4. 状态与配色

`SquareCheckBox` 自绘每个序号格：

| 状态 | 填充 | 边框 | 文字 |
|---|---|---|---|
| 用户尚未启用 | 透明 / 深色背景（按下时 `#55FFFFFF`） | `#BDBDBD` | 白色 |
| 已启用未解锁 | `#E6B45E` 琥珀色 | `#F0C87A` | `#1B1B1B` |
| 已启用已解锁 | `#66BB6A` 绿色 | `#81C784` | `#1B1B1B` |
| 已选中 | `#4DD0E1` 青色 | `#B2EBF2` | `#102A2E` |

选中状态优先级最高，会覆盖用户状态颜色。

角标提醒配色：

| 角标情况 | 颜色 |
|---|---|
| 普通安装状态 | 跟随格子文字颜色（深色格白色 / 浅色格深色） |
| 本次会话内已触发提醒 | 文字本身不带描边；在字外绘制 `1.2dp` 白色 `#FFFFFF` 圆角边框，框内填充 `#D32F2F` 红色（与白色文字对比度约 4.98:1，按下时 `#B71C1C`），框内文字为与未启用用户相同的白色 `#FFFFFF` |

`京`、`微`、`滴` 三个角标均支持提醒样式，统一由对应应用成功启动后触发。

## 5. 交互说明

### 5.1 选择用户

- 点击格子中间或下半部分：切换该序号选中状态。
- 点击格子右下角的实际用户号：不切换选中状态，根据该用户当前状态执行切换：尚未启用时启用该用户，已启用（未解锁或已解锁）时停用该用户。按下用户号时显示圆角高亮反馈。
- 切换单个用户状态时会保留当前已选中的其他序号；操作成功后按原有延迟刷新流程更新该格状态。
- 按住并滑动：进入多选拖动；经过的格子按拖动方向设置为选中/未选中；从用户号开始滑动同样进入多选流程。
- 长按不改变选中状态；长按用户号同样打开该序号的长按菜单。

### 5.2 角标快捷启动（方案 A）

已安装应用时，序号格对应角标可作为快捷启动入口：

- 点击左上角 `京`：直接启动该用户的京东；若左上角配置开关已启用且该用户为已解锁状态（`RUNNING_UNLOCKED`），则改为打开该用户的京东应用详情界面。
- 点击右上角 `微`：直接启动该用户的微信。
- 角标按下时有圆角高亮反馈。
- 点击角标不会改变该序号的选中状态。
- 点击 `京`/`微`/`滴` 任一角标并通过安装/启用/解锁校验后，与底部用户 0 `京`/`微` 按钮一致：在启动对应应用的同时将界面最小化到后台（`moveTaskToBack(true)`，保留 Activity、选中状态与菜单），且不触发全局按钮禁用，底部按钮不会短暂变灰；校验失败时只提示原因，不最小化。
- 未安装对应应用时不显示角标，点击该角落按普通格子点击处理。
- 长按角标仍会打开四按钮菜单，不会误启动应用。
- 从角标开始滑动超过触摸阈值后，会取消角标点击并进入原滑动多选流程。
- 启动操作与长按菜单共用 `startAppForUser()` 校验：
  - 未启用：`请先启用该用户`
  - 已启用未解锁：`请先解锁该用户`
  - 未安装：`该用户未安装京东/微信`
- 角标命中区域随格子尺寸自适应：
  - 宽度：`min(26dp, 格子宽度 × 46%)`
  - 高度：`min(24dp, 格子高度 × 42%)`
  - 角标热区避开格子中心，中心区域仍用于选择。
- 点击左下角 `滴`：使用与 `京`/`微` 相同的校验与 Launcher 启动语义启动滴滴，成功后记录本次会话提醒并变色，不改变选中状态。未启用提示 `请先启用该用户`，已启用未解锁提示 `请先解锁该用户`。长按 `滴` 仍打开原四按钮菜单，从 `滴` 开始滑动仍进入多选流程。

**会话启动提醒标记：**

- 用户处于 `RUNNING_UNLOCKED` 且京东、微信或滴滴成功启动（命令返回成功）后，才记录对应应用已启动过；失败校验或命令失败不记录。
- 长按菜单中的 `启动京东` / `启动微信` 与角标点击共用同一执行逻辑，成功启动后也会记录并变色；`滴` 通过角标点击启动滴滴。
- 标记保存在 `PickerActivity` 的静态进程级集合，并同步写入 `onSaveInstanceState` 的 Bundle 以覆盖界面重建/进程重建；不写入 `SharedPreferences`。
- 标记后即使停止应用、停用该用户、刷新用户状态、取消选中、最小化后返回，甚至返回时创建了新的 `PickerActivity` 实例或任务，角标提醒样式仍保持不变。
- 点击角标后会立即最小化，而启动命令在后台线程完成后才写入标记；返回界面时 `onResume()` 会先把会话标记同步到全部序号格并强制重绘，避免后台写入或因切换任务创建新实例导致首次返回看不到变色，无需再次点击。
- 通过左下角 X 或返回键退出时清空会话标记并结束进程，重新打开 `UserPicker` 时标记清零，角标恢复默认颜色。
- 标记的是“本次会话是否触发过”，不读取系统进程/缓存状态；样式不使用文字描边，而是字外边框加内部填充。

### 5.3 长按菜单

长按序号格约 500ms 后，在弹窗内部居中显示 2×2 菜单：

- 标题：`序号 X（用户 Y）`
- 按钮：
  - `启动京东`
  - `停止京东`
  - `启动微信`
  - `停止微信`

菜单特性：

- 菜单是 `rootFrame` 内部浮层，不是 `PopupWindow`。
- 打开菜单不会改变选中状态，也不会触发布局尺寸跳动。
- 菜单打开时：
  - 点击菜单按钮：关闭菜单并执行对应操作。
  - 点击弹窗内其他任意位置（X、刷新、底部按钮、其他序号等）：只关闭菜单，第一次点击不触发下层控件。
  - 点击弹窗外部空白区域：只关闭菜单，不退出弹窗。
  - 按返回键：只关闭菜单，不退出弹窗。
  - 点击最小化按钮：正常最小化，菜单保留；恢复前台后菜单仍在。
- 菜单关闭后按返回键才执行退出。

### 5.4 底部按钮

- `停用`：停用所有已选中用户。
- `启用`：启用所有已选中用户。
- `全停`：先读取当前用户状态，只停用处于已启用状态的多开用户；没有已启用用户时提示 `没有已启用的用户`。
- 未选择用户点击停用/启用时提示 `请先选择序号`。

执行用户操作时：

- 立即禁用操作按钮、底部图标按钮和所有序号格，避免重复点击。
- 操作完成后不自动退出弹窗，通过 Toast 显示结果。
- 成功启用/停用后按 `200ms / 700ms / 1400ms / 2200ms` 延迟刷新状态。
- 当目标用户状态刷新到预期状态（或达到最大尝试次数）后，清空选中状态并恢复控件可用。
- 点击序号右下角用户号切换单个用户状态时使用同一启用/停用命令与刷新流程，但会保留当前已选中的序号。

### 5.5 启动/停止应用

长按菜单中的启动/停止应用：

- **启动京东/微信**：要求对应应用已安装，且用户状态为 `RUNNING_UNLOCKED`（绿色）。
- **停止京东/微信**：要求对应应用已安装，且用户已启用（非停止状态）。
- 执行期间禁用按钮和序号。
- 操作完成后不退出弹窗；启动成功是否显示 Toast 由右上角菜单“操作提示 → 启动应用”控制（默认关闭），停止成功及失败仍 Toast 提示结果。
- 启动成功同时写入本次会话角标提醒标记；停止应用不清除该标记。

**用户 0 快捷启动按钮：**

- 图标行中的 `京` 按钮启动用户 0 的京东，`微` 按钮启动用户 0 的微信。
- 点击 `京` 或 `微` 后，在执行启动命令的同时将界面最小化到后台（与最小化按钮使用同一套 `moveTaskToBack(true)` 逻辑，保留 Activity、选中状态与菜单）；多开用户角标点击也使用相同的最小化与不灰按钮行为。
- 使用与角标启动相同的 Launcher 解析和 `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_RESET_TASK_IF_NEEDED` 标志，目标用户固定为 `--user 0`。
- 用户 0 启动不调用全局按钮禁用状态，避免点击 `京`/`微` 时底部 `停用`、`启用`、`全停` 和图标按钮短暂变灰；依靠立即最小化防止重复点击。
- 启动命令失败时仍通过 Toast 提示失败原因。
- 不改变多开用户网格的角标提醒状态。
- 启动成功是否显示 Toast 同样受“操作提示 → 启动应用”控制；失败时显示失败提示。

### 5.6 刷新与解锁监听

- 手动点击刷新：旋转刷新按钮并重新读取状态，完成后 Toast `用户状态已刷新`。
- 打开/恢复界面 (`onResume`)：自动刷新，并延迟 700ms 再刷新一次。
- 监听系统广播 `Intent.ACTION_USER_PRESENT`：
  - 手机解锁时旋转刷新按钮。
  - 在 350ms、1200ms 后自动刷新用户状态。
- 刷新请求会合并：正在刷新时只记录待处理请求，避免并发读取。

### 5.7 最小化

- 点击底部中间最小化按钮调用 `moveTaskToBack(true)`。
- Activity、任务、进程、选中状态均保留，可从桌面图标重新打开同一个 `PickerActivity` 实例。
- 界面打开时若长按菜单仍显示，最小化后恢复仍保留菜单。
- 最小化前取消长按计时、取消角标按下状态、结束拖动状态。
- 最小化成功是否显示 Toast 由右上角菜单“操作提示 → 最小界面”控制（默认关闭）。

### 5.8 右上角操作提示菜单

- 标题行右上角放置 38dp `MenuButton`（三横线 Canvas 图标）。
- 点击后在弹窗右上角下方展开菜单，内容：
  - 标签：`操作提示`
  - 选项：`启动应用`、`最小界面`
- 两个选项默认关闭，使用 `SharedPreferences`（`userpicker_settings`）持久化保存。
- 开启“启动应用”后，角标或长按菜单成功启动微信、京东或滴滴时显示 Toast `已启动微信/京东/滴滴（用户 X）`。
- 开启“最小界面”后，最小化成功时显示 Toast `已最小化，可从桌面图标重新打开`。
- 菜单打开期间：
  - 点击选项立即切换勾选状态并保存，菜单保持打开；
  - 点击其他位置只关闭菜单并消费事件；
  - 按返回键只关闭菜单；
  - 点击最小化按钮正常最小化并保留菜单，恢复后菜单仍在。
- 操作失败的 Toast 不受这两个开关影响。

### 5.9 退出

退出入口：

- 底部左侧 X 按钮
- 返回键（菜单未打开时）
- 点击弹窗外部空白区域不会退出
- 点击弹窗外部空白区域在菜单打开时只关闭菜单

退出流程：

1. 按钮禁用、取消刷新和长按回调、清理浮层。
2. 根布局执行 160ms 淡出 + 缩小到 0.97 动画。
3. 动画结束后执行 `finishAndRemoveTask()`。
4. 延迟 100ms 执行 `Process.killProcess(Process.myPid())`，确保后台进程不残留。

因此 `最小化` 与 `退出` 有明确区别：最小化保留进程和状态，退出彻底结束任务与进程。

## 6. Root 命令与数据读取

### 6.1 读取用户状态和应用安装状态

单次 Root 命令读取四部分数据，使用 `__UP_SPLIT__` 分隔：

```bash
dumpsys user; a=$?; echo __UP_SPLIT__; \
dumpsys package com.tencent.mm; echo __UP_SPLIT__; \
dumpsys package com.jingdong.app.mall; echo __UP_SPLIT__; \
dumpsys package com.sdu.didi.psnger; exit $a
```

解析规则：

- `dumpsys user`：提取 `UserInfo{<id>:` 和对应的 `State: ...`
- `State: -1` 映射为未启用
- `State: RUNNING_UNLOCKED` 映射为已启用已解锁
- 其他运行状态映射为已启用未解锁
- `dumpsys package`：解析 `User <id>: ... installed=true/false`

### 6.2 启用/停用用户

启用：

```bash
am start-user <userId>
```

停用：

```bash
am stop-user -w -f <userId>
```

多个用户的操作会拼接到同一段 `su -c` Shell 中顺序执行，任一失败则最终返回非 0。

### 6.3 启动应用

微信包名：`com.tencent.mm`  
京东包名：`com.jingdong.app.mall`  
滴滴包名：`com.sdu.didi.psnger`（点击左下角 `滴` 角标启动滴滴；长按菜单暂不包含滴滴停止项）

启动前按桌面 Launcher 语义解析入口 Activity，并按点击桌面图标的方式启动：

```bash
comp=$(/system/bin/cmd package resolve-activity --brief --user <uid> \
  -a android.intent.action.MAIN -c android.intent.category.LAUNCHER <pkg> \
  2>/dev/null | /system/bin/tail -n 1)
case "$comp" in */*) ;; *) comp=<fallback>;; esac
/system/bin/am start --user <uid> \
  -a android.intent.action.MAIN -c android.intent.category.LAUNCHER \
  -f 0x10200000 -n "$comp" >/dev/null 2>&1
```

其中 `0x10200000` 为 `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_RESET_TASK_IF_NEEDED`，用于与桌面图标启动保持一致的入口 Activity 和任务复用行为。

回退入口：

- 微信：`com.tencent.mm/.ui.LauncherUI`
- 京东：`com.jingdong.app.mall/.MainFrameActivity`
- 滴滴：`com.sdu.didi.psnger/com.didi.sdk.app.launch.splash.SplashActivity`

### 6.4 停止应用

```bash
am force-stop --user <uid> <pkg>
```

## 7. 代码结构

```text
/home/user/userpicker/
├── AndroidManifest.xml
├── build.sh
├── debug.keystore
├── UserPicker.apk
├── artwork/
│   ├── generate_icon.py
│   ├── ic_launcher.svg
│   └── ic_launcher.png
├── res/
│   ├── mipmap-xxxhdpi/ic_launcher.webp
│   └── values/strings.xml
└── src/com/bo/userpicker/
    ├── PickerActivity.java
    ├── SquareCheckBox.java
    ├── ExitButton.java
    ├── MinimizeButton.java
    ├── RefreshButton.java
    ├── TextIconButton.java
    ├── ConfigButton.java
    └── MenuButton.java
```

### 文件职责

| 文件 | 职责 |
|---|---|
| `PickerActivity.java` | 主界面、窗口配置、网格触摸、角标点击、长按菜单、状态读取、用户操作、应用命令、会话启动标记、退出/最小化逻辑 |
| `SquareCheckBox.java` | 自定义序号格：状态配色、选中绘制、序号/用户号/京微滴角标、角标与用户号点击命中测试、按下反馈与提醒边框/内部红色填充 |
| `ExitButton.java` | Canvas 自绘退出 X 按钮 |
| `MinimizeButton.java` | Canvas 自绘最小化按钮 |
| `RefreshButton.java` | Canvas 自绘刷新按钮及旋转动画 |
| `TextIconButton.java` | Canvas 自绘单字按钮（用户0微信 `微`、用户0京东 `京`） |
| `ConfigButton.java` | Canvas 自绘左上角配置开关按钮，启用后高亮 |
| `MenuButton.java` | Canvas 自绘右上角菜单按钮 |
| `AndroidManifest.xml` | 包名、Activity 配置、主题、图标等 |
| `build.sh` | 本地 APK 构建脚本 |
| `artwork/generate_icon.py` | 方案 5“玻璃双人”图标生成脚本，输出 SVG 矢量母版与单套 192×192 WebP 图标 |
| `res/mipmap-xxxhdpi/ic_launcher.webp` | 唯一打包进 APK 的 192×192 WebP 应用图标（质量 95） |
| `artwork/ic_launcher.svg` | 方案 5 图标 SVG 矢量母版 |
| `artwork/ic_launcher.png` | 1024×1024 图标母版预览图 |

### 布局结构

```text
FrameLayout rootFrame
├── LinearLayout content
│   ├── FrameLayout titleRow
│   │   ├── ConfigButton 左上角配置开关
│   │   ├── TextView 标题
│   │   └── MenuButton 右上角菜单
│   ├── LinearLayout legend（3 项图例）
│   ├── LinearLayout grid（多行，每行最多 6 个 SquareCheckBox）
│   ├── LinearLayout buttons（停用 / 启用 / 全停）
│   └── LinearLayout iconRow（退出 / 用户0京东京 / 最小化 / 用户0微信微 / 刷新）
├── View menuCatcher（仅菜单打开时存在，覆盖整个弹窗内容）
└── LinearLayout menuPanel（仅菜单打开时存在：长按 2×2 菜单或右上角操作提示菜单）
```

> 注意：`menuCatcher` 使用 `rootFrame` 的当前实际宽高创建固定尺寸覆盖层，而不是 `MATCH_PARENT`。否则会撑大 `wrap_content` 的 `rootFrame`，导致菜单打开时弹窗高度跳变。

## 8. Manifest 关键配置

```xml
<uses-sdk android:minSdkVersion="26" android:targetSdkVersion="29" />

<application
    android:allowBackup="false"
    android:hardwareAccelerated="false"
    android:label="@string/app_name"
    android:theme="@android:style/Theme.DeviceDefault.Dialog">
    <activity
        android:name=".PickerActivity"
        android:excludeFromRecents="true"
        android:exported="true"
        android:launchMode="singleTop"
        android:screenOrientation="portrait"
        android:theme="@android:style/Theme.DeviceDefault.Dialog">
        ...
    </activity>
</application>
```

说明：

- 已移除 `android:noHistory="true"`，否则最小化到后台时 Activity 会被销毁，无法保留选中状态和菜单。
- 当前仍保留 `android:excludeFromRecents="true"`，最小化后通过桌面图标恢复。
- `launchMode="singleTop"` 配合 `moveTaskToBack` 保留原实例。
- `minSdkVersion="26"` 支持 Android 8.0 及以上，D8 使用 `--min-api 26`。
- `android:hardwareAccelerated="false"` 使用软件绘制，模拟器实测 PSS 从约 65 MB 降至约 38.5 MB。

## 9. 设计决策记录

1. **使用 Dialog 主题 + 透明窗口**：不显示系统窗口背景和动画，弹窗外观完全由根布局绘制。
2. **外部点击不退出**：在 `onTouchEvent` 中消费 `ACTION_OUTSIDE` 以及超出 Decor 范围的 `ACTION_UP`，不调用 `closeDialog()`。
3. **长按菜单不用 PopupWindow**：改为 `rootFrame` 内嵌覆盖层，避免焦点、点击穿透、最小化时生命周期和窗口尺寸问题。
4. **退出必须销毁进程**：仅 `finish()` 会留下缓存进程，看起来与最小化相似；因此退出使用 `finishAndRemoveTask()` + `killProcess()`。
5. **最小化保留任务**：采用 `moveTaskToBack(true)`，不销毁 Activity；通过 `keepMenuOnNextPause` 在最小化导致的 `onPause` 中保留长按菜单。
6. **角标直点与长按菜单并存**：角标负责一键启动，长按菜单保留启动/停止 4 个完整操作；点击角标不改变选中状态。
7. **底部按钮统一使用 Canvas 自绘**：退出/最小化/刷新保持统一视觉，刷新按钮只在刷新时有动画。
8. **所有界面尺寸按内容与屏幕自适应**：标题字号、图例字号、网格列宽/行高、角标热区均随屏幕宽度、密度和用户数量计算。
9. **关闭硬件加速以降低内存**：自绘界面较简单，软件绘制足以满足交互与短动画；同时避免 EGL/GL 图形缓冲区开销。模拟器 Android 10 实测 PSS 约 38.5 MB（优化前约 65 MB）。
10. **最低支持 Android 8.0**：不引入 AndroidX 和第三方库，保持 APK 精简；`minSdkVersion` 调整为 26，D8 使用 `--min-api 26`。
11. **滴滴角标启动**：某用户安装 `com.sdu.didi.psnger` 时在左下角绘制 `滴` 字角标，与右下角用户号分开；点击 `滴` 按与京东/微信相同的 Launcher 语义启动滴滴并在成功后记录会话提醒；长按仍打开原四按钮菜单。
12. **角标启动对齐桌面图标**：按 `ACTION_MAIN` + `CATEGORY_LAUNCHER` 解析入口 Activity，并使用 `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_RESET_TASK_IF_NEEDED` 显式启动，使目标 Activity 与任务复用行为尽量与点击该用户桌面图标一致。
13. **右上角操作提示菜单**：与刷新按钮统一为 38dp Canvas 按钮；菜单复用 `rootFrame` 内固定尺寸覆盖层机制，避免 PopupWindow 和弹窗尺寸跳动；选项默认关闭并持久化。
14. **角标会话提醒**：不额外读取应用进程，使用 `PickerActivity` 静态会话集合（并写入 `onSaveInstanceState`）记录本次进程会话成功启动过京东、微信或滴滴的用户，跨 Activity 实例/任务重建保持一致；提示样式为字外白色 `#FFFFFF` 边框 + 内部 `#D32F2F` 红色填充 + 白色文字（对比度约 4.98:1，按下时 `#B71C1C`），不给文字加描边；退出时清空并结束进程，重新打开后恢复默认。
15. **用户 0 快捷启动按钮**：在底部图标行按 `退出 / 京 / 最小化 / 微 / 刷新` 排列，5 个按钮等宽等距，最小化保持居中；`京`/`微` 复用 `TextIconButton` 统一圆角底样式，并复用多开应用的 Launcher 启动命令逻辑；点击任一按钮启动对应应用后都会将界面最小化到后台。
16. **多开用户角标点击最小化**：`京`/`微`/`滴` 角标通过校验后调用与应用启动共用的 `startAppForUser()` 分支，启动命令禁用按钮控制设为 false 并立即 `moveTaskToBack(true)`，与底部 `京`/`微` 按钮保持一致；长按菜单启动/停止应用仍保留原有按钮禁用与不主动最小化逻辑。
17. **右下角用户号切换启用/停用**：在 `SquareCheckBox.hitTestBadge()` 中为右下角用户号增加独立命中区域（`BADGE_USER_ID`），与 `京`/`微`/`滴` 角标热区互不重叠；点击后按当前状态复用 `am start-user`（启用）或 `am stop-user -w -f`（停用）流程，并保留当前勾选的多选序号。
18. **标题显示应用名**：标题行由 `选择要启用或停用的用户` 改为读取 `R.string.app_name`（当前为 `UserPicker`），保持居中与自适应字号。
19. **左上角配置开关**：标题行左上角增加 `ConfigButton`，默认关闭、`userpicker_settings` 中 `details_config_enabled` 持久化；点击切换启用态并变为青色高亮。启用后点击已解锁用户的 `京`/`微`/`滴` 角标或界面下方用户 0 的 `京`/`微` 按钮，改为通过 `android.settings.APPLICATION_DETAILS_SETTINGS` 打开对应用户的应用详情界面并最小化界面；该功能仅对已解锁用户生效，停止或锁定用户仍只提示 `请先启用该用户` / `请先解锁该用户`，不打开详情也不最小化。
20. **方案 5“玻璃双人”图标**：采用蓝青渐变背景、前后叠放的双用户玻璃圆盘和黄色对勾徽章；使用 `artwork/generate_icon.py` 以矢量参数绘制并输出 `artwork/ic_launcher.svg` 矢量母版与 1024×1024 母版 PNG；APK 内只保留一套 192×192 的 `res/mipmap-xxxhdpi/ic_launcher.webp`（质量 95），由系统按设备密度缩放，避免多密度 PNG 增大安装包；柔和阴影用径向透明渐变实现，保持 SVG 可缩放。

## 10. 当前验证情况

已验证：

- `1080×2340 / 440dpi` 与 `720×1520 / 320dpi` 下弹窗、网格、按钮、长按菜单、底部按钮行完整显示。
- 应用图标已替换为方案 5“玻璃双人”：`artwork/ic_launcher.svg` 矢量母版保留；APK 内只保留单套 `res/mipmap-xxxhdpi-v4/ic_launcher.webp`（192×192，约 8.2 KB）；APK 体积由 127,779 字节降至 49,633 字节（约减少 61%）。`adb install --user 0` 后确认仅用户 0 为 `installed=true`，用户 10–49 均为 `installed=false`；清理 `/data/system/theme_magic/customized_icons/com.bo.userpicker.png`、Nova 图标数据库及相关缓存后，MIUI 应用详情页正确显示新图标。
- 动态生成 40 个多开用户（序号 1–40，对应用户 10–49），最后一行居中。
- 点击选择、滑动多选、长按不改变选中状态。
- 角标直接点击启动京东/微信/滴滴的校验分支：
  - 未启用提示 `请先启用该用户`
  - 已启用未解锁提示 `请先解锁该用户`
  - 已选中用户点角标后保持选中
  - 长按角标打开菜单而非误启动
- 长按菜单在角标和格子中心均可打开。
- 菜单打开时点击最小化保留菜单；恢复前台后菜单仍在。
- 角标启动微信/京东/滴滴使用 `ACTION_MAIN + CATEGORY_LAUNCHER` 与 `0x10200000` 标志；在用户 10（`RUNNING_UNLOCKED`）实测成功启动微信 `LauncherUI`、京东 `MainFrameActivity`、滴滴 `SplashActivity`（随后进入 `com.didi.sdk.app.MainActivity`），并复用已有任务。
- 菜单打开时点击 X、刷新、停用/启用/全停、其他序号只关闭菜单，不触发下层操作。
- 菜单打开时点击弹窗外部空白只关闭菜单，Activity 保持前台。
- 返回键先关菜单，再按一次退出。
- 刷新按钮和手动刷新提示正常。
- 最小化后进程保留、原 Activity 实例和选中状态保留，默认最小化不弹 Toast。
- 右上角菜单在 `1080×2340 / 440dpi` 与 `720×1520 / 320dpi` 下显示正常；两个选项默认关闭、可勾选并持久化。
- 开启“启动应用”后启动成功弹 Toast，关闭后不弹；开启“最小界面”后最小化成功弹 Toast，关闭后不弹。
- 操作提示菜单打开时支持点击选项不关闭、点击其他位置/返回键只关闭菜单、点击最小化保留菜单。
- 角标/菜单启动应用成功后默认不弹 Toast。
- 底部用户 0 快捷启动按钮：在 `1080×2340 / 440dpi` 下 `退出 / 京 / 最小化 / 微 / 刷新` 五项等距排列、最小化居中，按钮顺序已与需求一致；`720×1520 / 320dpi` 下五项完整显示、最小化居中。
- 点击用户 0 `京` 按钮日志显示 `moveTaskToBack` 后 `START u0 ... com.jingdong.app.mall/.MainFrameActivity` 并进入京东；点击用户 0 `微` 按钮日志显示 `moveTaskToBack` 后 `START u0 ... com.tencent.mm/.ui.LauncherUI` 并进入微信；两次点击后 PickerActivity 任务均退到后台，重新打开后界面与按钮状态正常；点击期间不再触发底部按钮禁用变灰；默认不弹启动成功 Toast。
- 用户序号格左下角按 `com.sdu.didi.psnger` 安装状态显示 `滴` 标记。
- 右下角用户号切换启用/停用：`1080×2340 / 440dpi` 下先选中序号 2（用户 11），再点击序号 1 的右下角用户号 `10`，用户 10 由停止变为 `RUNNING_LOCKED`、序号 1 变为琥珀色，序号 2 的青色选中状态保持不变；再次点击用户号 `10`，用户 10 被停用回到 `State: -1`、序号 1 恢复深色，序号 2 仍保持青色选中；长按用户号仍打开 `序号 1（用户 10）` 长按菜单；标题行已显示 `UserPicker`；测试后已关闭并重新打开界面恢复默认。
- 配置开关：默认关闭且重装后保持持久化值；开启后按钮变为青色高亮并保存；点击已解锁用户 10 的 `京` 角标，日志先出现 `moveTaskToBack` 再出现 `START u10 ... android.settings.APPLICATION_DETAILS_SETTINGS`，进入用户 10 的京东应用信息界面；开启后点击底部用户 0 `京`/`微` 按钮，分别进入用户 0 的京东/微信应用详情界面；开启后点击未解锁用户 10 的 `京` 角标只提示 `请先解锁该用户`，不打开详情、不最小化；开启后点击已停止用户 10 的 `京` 角标只提示 `请先启用该用户`，不打开详情、不最小化；测试后已关闭配置开关并恢复用户 10 停止状态。
- 角标会话提醒与最小化：`1080×2340 / 440dpi` 下验证用户 10 点击 `京` 成功启动京东、点击 `微` 成功启动微信、点击 `滴` 成功启动滴滴（随后进入 `com.didi.sdk.app.MainActivity`），三次点击日志均先出现 `moveTaskToBack` 再出现对应 `START u10`，界面均最小化后进入对应应用；三个角标均显示字外白色边框 + 内部 `#D32F2F` 红色填充，文字为白色且无描边；点击 `滴` 不改变选中状态，长按 `滴` 仍打开长按菜单；停用用户 10 后三个提醒样式保持，且停用状态下点击 `滴` 只提示 `请先启用该用户`、不最小化；点击 X 退出并重新打开后恢复默认。
- 首次点击角标即变色：用户 10 为 `RUNNING_UNLOCKED` 时，生产构建点击 `京` 角标后立即最小化到用户 10 京东；通过桌面入口返回时即使新建了任务/Activity 实例，无需再次点击，`京` 角标已立即显示字外白色边框 + 内部 `#D32F2F` 红色填充；点击 `X` 退出后进程结束，重新打开 `UserPicker` 时提醒已清零并恢复默认。
- 退出后任务栈无 `PickerActivity`，`com.bo.userpicker` 进程不存在。
- 启用/停用/全停命令、长按菜单启动/停止微信/京东校验正常。
- 启动提醒验证使用 `RUNNING_UNLOCKED` 的用户 10；验证完成后已停止该用户，恢复所有多开用户停止状态。
- `minSdkVersion=26` 构建通过，APK 标识最低支持 Android 8.0，并在 Android 10 模拟器安装运行正常。
- 关闭硬件加速后 PSS 约 38.5 MB（原约 65 MB），界面与核心交互正常。

尚未完整验证：

- Android 8.0 / 8.1 真机或模拟器上的 Root 命令兼容性（`am start-user` / `am stop-user`、`dumpsys user` / `dumpsys package` 输出格式）。
- 小米 10S 真机上的 MIUI 后台策略、从桌面图标恢复任务、Root 授权和角标点击手感。
- 用户 10 的微信/京东启动、Activity 入口和任务复用已通过 `am start` 日志与 `dumpsys activity` 验证；尚未与 MIUI 桌面真实点击的动画和 MIUI 专有启动行为逐帧对比。
