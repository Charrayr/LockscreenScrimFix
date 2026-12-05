# 更新日志 / Changelog

本仓库记录从 v3.0 起「去锁屏壁纸压暗」模块的稳定演进。更早的 v1.x / v2.x 为诊断版本，未纳入此仓库。
This repository tracks the stable evolution of the lockscreen wallpaper dim remover from v3.0 onward. Earlier v1.x / v2.x builds were diagnostic-only and are not included.

## 3.3.0

- 精简重构，行为与 3.2.0 完全一致 / Refactor only; behavior identical to 3.2.0
- 移除冗余的 `setScrimAlpha` 钩子 / Removed the redundant `setScrimAlpha` hook
- 去掉所有逐次日志，仅保留启动自检 / Removed all per-invocation logs, kept a single startup self-check
- 反射字段句柄加载时缓存，热路径零装箱零分配 / Cached reflection fields at load time; zero boxing, zero allocation on the hot path
- dex 体积 -24%，代码行数 355 → 271 / dex size -24%, 355 → 271 lines

## 3.2.0

- 修复：锁屏下拉通知栏 / QS 展开时压暗被误伤的问题 / Fixed accidental dim removal when the notification shade / QS is expanded on the lockscreen
- 判断逻辑改为「肯定式放行」/ Switched to allow-list based suppression
- 解锁过渡纳入 4 个标志（going away / fading away / dismissing from touch / flinging to dismiss）

## 3.1.0

- 适配 Android 16 AOSP SystemUI / Added Android 16 AOSP SystemUI support
- 目标识别改为 `mScrimBehind` 引用优先、`mScrimName` 兜底 / Target identification prefers `mScrimBehind` reference, falls back to `mScrimName`
- `setViewAlpha` 查找增加「单 float 参数 + 名称含 viewalpha」兜底 / Added fallback method lookup for renamed ROMs
- 启动自检日志，锚点缺失时告警 / Startup self-check with warnings for missing anchors

## 3.0.0

- 定位到真正的写入收口点 `ScrimView.setViewAlpha(float)` / Identified the real choke point `ScrimView.setViewAlpha(float)`
- 解决上滑解锁瞬间的暗色闪烁 / Fixed the dark flash during the unlock swipe
- 补齐 `assets/xposed_init`，修复 LSPosed 不识别模块的问题 / Added `assets/xposed_init` so LSPosed recognizes the module
