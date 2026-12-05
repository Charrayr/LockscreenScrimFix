# GitHub Release 创建指引 / How to create the release

这一步需要在网页上完成（连接器只有只读权限，无法创建 Release）。
This must be done in the browser — the connector is read-only and cannot create releases.

## 步骤 / Steps

1. 打开 / Open: https://github.com/Charrayr/LockscreenScrimFix/releases/new
2. **Tag version**: `v3.3.0` （输入后回车创建 tag / press Enter to create the tag）
3. **Release title**: `v3.3.0 — LockscreenScrimFix`
4. **Description**: 复制下面「Release 正文」的内容 / paste the body below
5. **Attach binaries**: 把 `dist/LockscreenScrimFix-v3.3.apk` 拖进 Assets 区域
   （路径 / path: `C:\Users\Administrator\Downloads\LockscreenScrimFix\dist\LockscreenScrimFix-v3.3.apk`）
6. 勾选 / check **Set as the latest release**，点击 / click **Publish release**

发布后，README 的 `[v3.3.0](releases/latest)` 链接和下面的直链都会生效：
After publishing, the README link and the direct URL below will work:

```
https://github.com/Charrayr/LockscreenScrimFix/releases/latest/download/LockscreenScrimFix-v3.3.apk
```

---

## Release 正文 / Release body（复制以下全部内容）

```
English:

LockscreenScrimFix v3.3.0 — remove the lockscreen wallpaper dim on near-stock Android 16/17.

This module is developed with AI assistance, based on static decompilation of SystemUI and a minimal hook.

Features
- Removes wallpaper dimming on the normal awake lockscreen.
- Eliminates the dark flash during the unlock swipe.
- Keeps the dim on the lockscreen notification shade, expanded shade and QS (readability).
- Does not touch AOD / DOZE, scrim tint or screen brightness.

Requirements
- Android 16 / 17, near-stock (AOSP-like) or similar SystemUI.
- LSPosed (API >= 93) or a compatible Xposed framework, with System UI scope only.

Install
1. Download and install the APK below.
2. Enable the module in LSPosed; scope: System UI (com.android.systemui) only.
3. Reboot.

Source code and full documentation: https://github.com/Charrayr/LockscreenScrimFix
License: GPL-3.0

---

中文：

LockscreenScrimFix v3.3.0 —— 去除类原生 Android 16/17 锁屏壁纸压暗。

本模块由 AI 辅助开发，基于对 SystemUI 的静态反编译分析与最小化 hook 实现。

功能
- 正常亮屏锁屏：壁纸无压暗。
- 上滑解锁瞬间：无暗色闪烁。
- 锁屏下拉通知栏 / 完全展开 / QS 展开：保留压暗（可读性）。
- 不改动 AOD / 息屏、遮罩色调与屏幕亮度。

要求
- Android 16 / 17 类原生（AOSP-like）或相近 SystemUI 实现的系统。
- LSPosed（API >= 93）或兼容 Xposed 框架，作用域只勾 System UI。

安装
1. 下载并安装下方 APK。
2. 在 LSPosed 中启用模块，作用域只勾「系统界面」（com.android.systemui）。
3. 重启设备。

源码与完整文档：https://github.com/Charrayr/LockscreenScrimFix
许可证：GPL-3.0
```
