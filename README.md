# xiaokezhuo-k9 · 小课桌 K6

安卓平板上的管控型学习应用（kiosk）：**完成学习任务 → 解锁自由使用时间**。未完成不可退出、重启不返还时长、锁定态切不走其他应用。覆盖六年级 + 九年级全学科（语/数/英/物/化/科/道法/历史），教材版本可选，逐科通关解锁。

- 📦 当前版本：**v1.7.1.0**（versionCode 11，APK 178KB）
- 📱 真机：联想小新 Pad TB128FU（Android 13），Device Owner + Lock Task Mode
- 🧱 技术：Java，零第三方依赖，无 Gradle（aapt2 → javac → d8 → apksigner）
- 🗂 题库：12 个 JSON 题库 567 题 / 64 知识点
- 💻 另有 **Mac 版**（原生 Swift/AppKit，学习闭环，无设备锁定）见 [`Mac/`](Mac/)

## 快速开始

```bash
cd k6-android && ./build.sh          # 构建 k6-desk-v1.7.1.0.apk
adb install -r k6-desk-v1.7.1.0.apk  # 覆盖安装
```

环境依赖：Android SDK（platforms/android-37.0 + build-tools/36.0.0）、Android Studio 自带 JBR（Java 17）。

## 目录

```
k6-android/     应用源码、构建脚本、各版本 APK
Mac/            Mac 版（原生 Swift/AppKit，见 Mac/README.md）
outputs/
├── k6-math-app/    PRD、UI 稿、说明文档、全部界面截图（screens/）、配套工具表
└── animation/      数学动画支线：三视图讲解 MP4 / 3D 交互页 / 渲染脚本
```

## ⚠️ 交付前必读

1. 开发者金手指保留码（`MainActivity.java` 的 `MASTER_ENABLED` / `MASTER_PIN`）**已在公开仓库前清空**（`false` / 空值）。临时调试时置 `true` 后务必改回——详见 **[HANDOFF.md 第 9 节](HANDOFF.md)**。
2. 签名 keystore 不在仓库内（`k6-android/release/` 已忽略），clone 后重新构建会生成新签名，无法覆盖安装已有设备上的版本。

完整交接信息（版本演进、真机状态、核心机制、踩坑记录、路线图）见 **[HANDOFF.md](HANDOFF.md)**。
