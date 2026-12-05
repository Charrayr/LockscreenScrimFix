# LockscreenScrimFix（去除类原生安卓 16 / 17 锁屏壁纸压暗遮罩）

### 去除类原生安卓 16 / 17 锁屏壁纸压暗遮罩 · Remove the lockscreen wallpaper dim on near-stock Android 16 / 17

> 关键词：锁屏壁纸压暗遮罩、去除锁屏压暗、安卓 16 / 17、类原生 AOSP、LSPosed 模块、SystemUI hook、锁屏美化

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Platform: Android](https://img.shields.io/badge/Platform-Android%2016%2F17-3DDC84.svg)](https://www.android.com/)
[![Framework: LSPosed](https://img.shields.io/badge/Framework-LSPosed%20%2F%20Xposed-orange.svg)](https://lsposed.org/)

> **中文**：一个 LSPosed / Xposed 模块，去除**正常亮屏锁屏**时壁纸被压暗的效果，并消除上滑解锁瞬间的暗色闪烁。**不影响** AOD 息屏、锁屏下拉通知栏的可读性压暗，也不改动遮罩色调与屏幕亮度。

> **English**: An LSPosed / Xposed module that removes wallpaper dimming on the **normal awake lockscreen** and eliminates the dark flash during the unlock swipe. It **does not** affect AOD, the readability scrim of the lockscreen notification shade, scrim tint, or screen brightness.

> **声明 / Note**：本模块由 **AI 辅助开发**，基于对 SystemUI 的静态反编译分析与最小化 hook 实现。
> This module was **developed with AI assistance**, based on static decompilation analysis of SystemUI and a minimal hook implementation.

---

## 下载 / Download

**最新版本 / Latest release：[v3.3.0](https://github.com/Charrayr/LockscreenScrimFix/releases/latest)**

- 下载 APK：进入 Releases 页面，在 **v3.3.0** 下展开 **Assets**，点击 `LockscreenScrimFix-v3.3.apk`。
- Download APK: open the Releases page, expand **Assets** under **v3.3.0**, and click `LockscreenScrimFix-v3.3.apk`.

> 下载安装后在 LSPosed 中启用模块、作用域只勾「系统界面 System UI」，然后重启设备。
> After installing, enable the module in LSPosed with scope = System UI only, then reboot.

---

## 效果 / What it does

| 场景 / Scenario | 行为 / Behavior |
|---|---|
| 正常亮屏锁屏 / Normal awake lockscreen | 壁纸无压暗 / No wallpaper dim |
| 上滑解锁瞬间 / Unlock swipe | 无暗色闪烁 / No dark flash |
| 取消上滑 / Cancelled swipe | 壁纸保持明亮 / Stays bright |
| 锁屏下拉通知栏 / Notification shade on lockscreen | **保留**压暗（可读性）/ Dim **preserved** |
| 通知栏完全展开 / Shade fully expanded | **保留**压暗 / Dim **preserved** |
| QS 面板展开 / Quick Settings expanded | **保留**压暗 / Dim **preserved** |
| AOD / 息屏 / DOZE | 完全不干预 / Untouched |
| PIN / 图案界面 / PIN & pattern | 默认保留，可配置 / Preserved by default, configurable |
| 遮罩色调 / 亮度 / Tint & brightness | 不修改 / Unmodified |

## 工作原理 / How it works

对 SystemUI 反编译后确认，壁纸压暗的唯一最终写入口是 `ScrimView.setViewAlpha(float)`——它是 `mViewAlpha` 的唯一运行时写入者，直接驱动 `mDrawable.setAlpha(alpha * 255)`。上游的 `setScrimAlpha`、内部动画、Compose KeyguardTransition 订阅（上滑闪烁的来源）都汇聚到这里。模块只 hook 这一个收口点，在满足条件时把 alpha 归零。

**抑制**：`KEYGUARD` 稳态、PIN/图案 `BOUNCER`、解锁过渡。
**放行**：AOD / DOZE / 梦境、`SHADE_LOCKED`、下拉通知栏、QS 展开。

Decompilation shows a single final write point for the wallpaper dim: `ScrimView.setViewAlpha(float)`, the sole runtime writer of `mViewAlpha`, which drives `mDrawable.setAlpha(alpha * 255)`. All upstream paths (`setScrimAlpha`, internal animation, and the Compose KeyguardTransition subscription responsible for the swipe flash) converge here. The module hooks only this choke point and zeroes the alpha when appropriate. **Suppressed**: `KEYGUARD`, `BOUNCER`, unlock transitions. **Left alone**: AOD / DOZE / dreaming, `SHADE_LOCKED`, notification shade, QS.

## 兼容性 / Compatibility

面向 **Android 16 / 17 的类原生（AOSP-like）或采用相近 SystemUI 实现的系统**。

Targeting **near-stock (AOSP-like) Android 16 / 17, or systems using a similar SystemUI implementation**.

| 项目 / Item | 要求 / Requirement |
|---|---|
| Android | 16 / 17（类原生或相近 SystemUI）/ near-stock or similar |
| Hook 框架 / Framework | LSPosed（API ≥ 93）或兼容 Xposed 框架 |
| Root | Magisk / KernelSU + Zygisk（依框架要求） |
| 作用域 / Scope | 仅 `com.android.systemui` |
| 前置锚点 / Anchor | 存在 `com.android.systemui.scrim.ScrimView.setViewAlpha(float)` |

启动时会输出一行自检日志；锚点缺失会标记 `MISSING` 并安全地不生效，不会破坏 SystemUI。
A one-line self-check is logged at startup; a missing anchor is marked `MISSING` and the module safely no-ops.

## 配置项 / Configuration

`app/src/main/java/com/example/lockscreenscrimfix/Entry.java` 中的 `KEEP_BOUNCER_DIM = false` 改为 `true`，可在 PIN / 图案界面也保留压暗。
Set `KEEP_BOUNCER_DIM = true` in `Entry.java` to also keep the dim on the PIN / pattern bouncer.

## 许可与免责声明 / License & disclaimer

- 许可证：**GPL-3.0**，详见 [LICENSE](LICENSE)。/ License: **GPL-3.0**, see [LICENSE](LICENSE).
- 本项目为逆向工程研究成果，仅供学习与个人使用；修改 SystemUI 有风险，请自行承担后果。
- 作者及贡献者不对使用本模块造成的任何设备损坏、数据丢失或保修失效负责。
- Reverse-engineering research for learning and personal use. Modifying SystemUI is at your own risk; the authors are not liable for any damage, data loss, or warranty voidance.
