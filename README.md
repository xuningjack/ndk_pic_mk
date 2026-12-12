# ndk_pic

用 Kotlin 和 Jetpack Compose 对照同一张图的亮度、对比度处理：一条路径在 Kotlin 里逐像素计算，另一条通过 JNI 进入 NDK。两条路径使用同一套定点公式，界面会给出耗时，并检查像素是否一致。

截图来自 Android 17（API 37）arm64 模拟器，参数为默认的亮度 -20%、对比度 +20%。

## 运行界面

<table>
  <tr>
    <td>打开后显示原图，并记录整图解码耗时。当前设备是 API 37、arm64-v8a。</td>
    <td>Java 路径处理完整分辨率，这一次耗时 97 ms。天空和地面变暗，灰阶被对比度拉开。</td>
    <td>同一参数走 NDK，这一次耗时 25 ms。画面与 Java 结果一致。</td>
    <td>对照会再跑一遍两条路径。像素一致；Java 已热身，所以这里是 30 ms 对 22 ms，NDK 快 1.4 倍。</td>
  </tr>
  <tr>
    <td><img src="images/01-original.png" alt="原图界面" width="220"></td>
    <td><img src="images/02-java.png" alt="Java 处理界面" width="220"></td>
    <td><img src="images/03-ndk.png" alt="NDK 处理界面" width="220"></td>
    <td><img src="images/04-compare.png" alt="Java 与 NDK 对照界面" width="220"></td>
  </tr>
</table>

仓库里原来没有示例图片，所以上面的图是一张生成的色卡：天空、地面、八个色块和一条灰阶，用来看亮部和暗部的变化。

## 实现架构

界面只负责展示和计时。像素计算放在不依赖界面的处理层，NDK 只接收整型参数，避免浮点在 Kotlin 和 C 两侧各算一次。

```mermaid
flowchart TB
    screen["BenchScreen<br/>Compose"]
    model["BenchViewModel"]
    javaProc["JavaImageProcessor"]
    nativeProc["NativeImageProcessor"]
    math["ColorMath / ProcessParams"]
    bridge["NativeImageBridge"]
    cfile["native_image.c"]

    screen --> model
    model --> javaProc
    model --> nativeProc
    javaProc --> math
    nativeProc --> bridge
    bridge --> cfile
```

一次点击的顺序：

1. `BenchScreen` 把按钮和滑杆交给 `BenchViewModel`。
2. ViewModel 在 `Dispatchers.Default` 上处理像素，主线程只更新界面，避免大图卡住。
3. Java 路径调用 `ColorMath`。NDK 路径把已经算好的亮度偏移和对比度系数传给 `libndk_pic.so`。
4. C 代码按行写入新的像素数组，不改原图。对照模式用 `contentEquals` 比较两条结果。

源码按这个边界分目录：

| 目录 | 职责 |
| --- | --- |
| `app/src/main/java/.../ui` | Compose 界面、主题、ViewModel |
| `app/src/main/java/.../domain` | 像素缓冲、参数、定点公式、`ImageProcessor` |
| `app/src/main/java/.../processing` | Java 实现、JNI 桥、Bitmap 和像素数组的转换 |
| `app/src/main/cpp` | CMake 与 `native_image.c` |

`minSdk` 是 24，`targetSdk` 是 36，`compileSdk` 是 37.2。编译用到 37.2 是因为 Compose BOM `2026.12.00` 要求这个版本；运行时行为仍按 target 36，Android 17 设备可以安装。界面使用边缘到边缘布局，并用 `enableOnBackInvokedCallback` 接上系统返回。

## 设备覆盖

下面是 2026 年 10 月 Google Play 七日内活跃设备的版本分布（Android Studio 使用的统计）：

| Android | API | 占比 |
| --- | --- | --- |
| 17 | 37 | 0.9% |
| 16 | 36 | 25.4% |
| 15 | 35 | 14.7% |
| 14 | 34 | 15.3% |
| 13 | 33 | 11.8% |
| 12 | 31 | 9.6% |
| 11 | 30 | 10.5% |
| 10 | 29 | 5.7% |
| 9 | 28 | 3.1% |
| 8.1 及更早 | ≤27 | 约 2.9% |

API 24 及以上约占 99.5%。Android 5 和 6 合计大约 0.5%，也跑不了当前的 Jetpack，所以最低版本定在 Android 7.0。这样 Android 7 到 Android 17 的原生设备都能安装。

原生库只保留现在还有设备的 ABI：

| ABI | 原因 |
| --- | --- |
| `arm64-v8a` | 2019 年以后的手机，以及 Play 要求的 64 位库 |
| `armeabi-v7a` | 仍在使用的 32 位 ARM 手机 |
| `x86_64` | 模拟器和少量 Intel 设备 |

`armeabi`、`mips` 和 32 位 `x86` 已从构建里去掉。三个 ABI 的 LOAD 段都按 16 KB 对齐（`0x4000`），Android 15 及以上使用 16 KB 页的设备可以加载这个库。

## 亮度与对比度

旧实现有三处会让结果和耗时都不可信：对比度写回时用的仍是亮度结果；`>> 16 + 128` 因为加法优先级更高，实际位移变成了 144 位；NDK 取像素时从 `(1, 1)` 开始，少了一圈并且和 C 侧的下标对不齐。Java 用 `ARGB_4444`，NDK 用 `RGB_565`，两边也不可能像素相同。

现在的公式两边共用。亮度先做偏移，再绕 128 做对比度，最后夹到 0–255：

```text
offset = (int)(brightness * 255)          // 默认 -0.2 → -51
factor = (int)((1 + contrast) * 65536)    // 默认 0.2 → 78643
channel = clamp(channel + offset)
channel = clamp((((channel - 128) * factor) >> 16) + 128)
```

C 侧对负数使用向下取整的除法，和 Kotlin `Long.shr` 一致。默认参数下，255 变成 219，128 变成 66，0 仍是 0。单元测试覆盖这几个点。

## 构建与验证

需要 JDK 17 或更高版本，以及 Android SDK、CMake 3.31.6、NDK 29。

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

`testDebugUnitTest` 的 6 个用例已通过。debug 包已安装到 API 37 的 arm64 模拟器，原图、Java、NDK 和对照四个界面都能点通，对照结果为像素一致。
