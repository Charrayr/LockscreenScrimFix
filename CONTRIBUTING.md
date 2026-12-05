# 贡献指南 / Contributing

欢迎提交 Issue 与 Pull Request。为了让模块在新 ROM 上保持可靠，请尽量提供可复现的信息。

Issues and pull requests are welcome. To keep the module reliable across new ROMs, please provide reproducible information.

## 报告兼容问题 / Reporting a compatibility issue

请附上 / Please include:

1. 设备型号与 ROM 版本 / Device model and ROM version
2. Android 版本与 SystemUI 来源（AOSP / 厂商）/ Android version and SystemUI flavor
3. 启动自检日志 / The startup self-check log line
4. 复现步骤与期望行为 / Reproduction steps and expected behavior

## 提交代码 / Submitting code

- 保持热路径零分配：不要在 `beforeHookedMethod` 内拼接字符串或创建临时对象 / Keep the hot path allocation-free
- 新增抑制条件时，务必保证 AOD / 通知栏展开场景被放行 / When adding suppression rules, always leave AOD and expanded-shade scenarios alone
- 更新 `CHANGELOG.md` 与版本号 / Update `CHANGELOG.md` and the version number
- 确保 `assets/xposed_init` 与 `Entry.java` 的 `package` 一致 / Ensure `assets/xposed_init` matches the `package` in `Entry.java`

## 开发约定 / Development conventions

- 语言：Java 17 / Language: Java 17
- compileSdk 35，minSdk 26 / compileSdk 35, minSdk 26
- Xposed API 仅 `compileOnly`，不打包进 APK / Xposed API is `compileOnly`, never bundled

本项目采用 GPL-3.0，贡献即表示你同意以此许可证发布你的改动。
This project is GPL-3.0; contributing implies you agree to license your changes under the same terms.
