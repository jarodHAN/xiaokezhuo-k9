# 小课桌 K6 · Mac 版

原生 **Swift / AppKit** 实现的 macOS 桌面版，复用同一套课程与题库数据（`curriculum.json` + `banks/*.json`），提供完整学习内容闭环：选年级/学科/版本 → 首页 → 单元微课 → 练习（单选/填空，即时判题）→ 结果 → 错题本 → 学习报告 → 家长设置。

> 说明：macOS 没有 Android 的 Device Owner / Lock Task Mode 管控机制，因此本版本**不含「锁定不可退出」**，仅保留学习内容与进度闭环。设备管控能力仅存在于 `k6-android/` 版本。

## 目录

```
Mac/
├── Sources/
│   ├── main.swift        # 入口
│   ├── App.swift         # AppDelegate + 窗口 + 路由
│   ├── Models.swift      # 数据模型 + JSON 解析（DataCenter）
│   ├── Store.swift       # 进度与设置（UserDefaults）
│   ├── Theme.swift       # 颜色 / 字号四档 / 通用控件
│   └── Screens.swift     # 各屏幕 + 答题会话
├── assets/               # curriculum.json + banks/*.json（与 Android 共用数据）
├── Info.plist
└── build.sh              # swiftc 编译 + 打包 .app
```

## 构建与运行

```bash
cd Mac && ./build.sh       # 产物：build/小课桌K6.app（双击即可运行）
# 或直接跑编译出的二进制（开发调试，从 Mac/ 目录启动以找到 assets）
./build/K6DeskMac
```

依赖：仅需 macOS 自带的 `swiftc`（Command Line Tools / Xcode），无任何第三方库。

## 功能对照（相对 Android 版）

| 能力 | Android（k6-android） | Mac 版 |
|---|---|---|
| 选年级/学科/教材版本 | ✅ | ✅ |
| 单元微课（分页） | ✅ | ✅ |
| 练习（单选 + 填空，即时判题/解析） | ✅ | ✅ |
| 错题本 + 重练 | ✅ | ✅ |
| 学习报告（今日 + 近 7 天） | ✅ | ✅ |
| 家长设置（字号/题量/正确率/清空进度） | ✅ | ✅ |
| 通关判定（初通/掌握/综合测试） | ✅ | 简化（连对 2 次记掌握） |
| 时长账本 + 前台服务 | ✅ | — |
| Device Owner / Lock Task 锁定 | ✅ | —（macOS 无此机制） |
| 应急口令 / 网课放行 / 桌面接管 | ✅ | — |

## 数据来源

`assets/` 下的 JSON 由 `k6-android/assets/` 复制而来（同一份内容）。修改题库或课程树时请同步两处，或改为运行时读取 `../k6-android/assets/`（`DataCenter.assetURL` 已内置该回退路径）。
