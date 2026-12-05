# 小课桌 K6 · 项目交接文档（HANDOFF）

> 交接基准日：2026-12-05 · 当前版本 **v1.7.1.0**（versionCode 11）· APK 178KB
> 本文档由全部工作日志（2026-11-28 ~ 2026-12-05）整理而成，是接手本项目的唯一入口。

---

## 1. 项目是什么

**小课桌 K6**（`com.k6.desk`）是一台安卓学习平板上的**管控型学习应用（kiosk）**，核心机制：

> **完成学习任务 → 解锁自由使用时间；任务没完成不能退出，重启不返还时长，锁定态切不走其他应用。**

- 学段与学科：六年级 + 九年级全学科（语文 / 数学 / 英语 / 物理 / 化学 / 科学 / 道法 / 历史）
- 教材版本可选：人教 / 北师大 / 苏教 / 外研 / 译林 / 苏科 / 沪教 / 教科
- 通关模型：单元「初通」（覆盖 100% + 正确率 ≥80% + 每知识点连对 ≥2）→ 复核（≥90%）→「已掌握」→ 学科综合测试 20 题 ≥90% 通关，才能换学科 / 换年级
- 家长侧：家长码（防暴力锁定）、一次性应急口令、网课白名单放行、字号四档、时长 / 题量 / 正确率阈值全部可调

**管控强度评估（设计结论）**：Device Owner + Lock Task Mode + 动态 Home 接管 ≈ 95%；剩余 5%（recovery 双清、刷机）软件层无解，需 MDM / 定制 ROM，必须写进用户协议。

仓库另含一条支线产出：`outputs/animation/` 的**数学动画**（三视图还原立体图形：教学海报、逐帧讲解 MP4、可旋转 3D 交互页），详见第 11 节。

---

## 2. 仓库结构

```
xiaokezhuo-k9/
├── HANDOFF.md                  # 本文档
├── README.md
├── k6-android/                 # Android 应用（源码 + 构建脚本 + 版本 APK 归档）
│   ├── AndroidManifest.xml     # versionCode 11 / versionName 1.7.1.0
│   ├── build.sh                # 无 Gradle 构建链（aapt2→javac→d8→zipalign→apksigner）
│   ├── java/com/k6/desk/
│   │   ├── core/               # TimeLedger / Prefs / Bank / Curriculum / Progress /
│   │   │                       # GuardService / Emergency
│   │   ├── kiosk/              # Kiosk / K6AdminReceiver / BootReceiver
│   │   └── ui/                 # 14 个 Screen + Ui / BarView / RingView
│   ├── assets/                 # curriculum.json（课程树）+ banks/*.json ×12（567 题）+ questions.json（旧库）
│   ├── res/                    # 图标 / strings / device_admin.xml
│   └── k6-desk-v*.apk          # v0.9.0~v1.4.0 + v1.7.1.0 归档（v1.4.1~v1.6.0 因内含旧金手指码已移除）
├── Mac/                         # Mac 版：原生 Swift/AppKit（学习闭环，无设备锁定），见 Mac/README.md
│   ├── Sources/                 # main / App / Models / Store / Theme / Screens
│   ├── assets/                  # 与 k6-android 共用的 curriculum.json + banks/*.json
│   └── build.sh                 # swiftc 编译 + 打包 .app
└── outputs/
    ├── k6-math-app/            # PRD、UI 稿、安装验收说明、专项说明 HTML、截图、APK 归档、配套工具表
    │   └── screens/            # 全部真机/模拟器截图（01~51）
    └── animation/              # 三视图动画（HTML 播放器 / MP4 / 3D 交互 / 渲染脚本 / 旁白音频）
```

不 入 库：`k6-android/build/`（43MB 构建中间产物）、`k6-android/release/`（签名 keystore，见第 9 节）、`outputs/animation/frames/` 与 `audio_full.wav`（渲染中间产物）。

---

## 3. 当前真机状态（2026-12-05 03:15 核实）

| 项 | 状态 |
|---|---|
| 设备 | 联想小新 Pad TB128FU（序列号已隐去），Android 13（API 33），ZUI 15.0.348，2000×1200 |
| 已装版本 | versionCode **11** / versionName **1.7.1.0**（含 v1.8 全部修复） |
| Device Owner | ✅ `com.k6.desk/.kiosk.K6AdminReceiver`，`dpm list-owners` 1 owner |
| LockTask | 锁定生效，Home 键被拦截；默认桌面已恢复为 `com.zui.launcher` |
| 学习计划 | 六年级 · 英语 · 人教版（PEP），知识点 4 个，已掌握 0 |
| 家长码 | 真机家长码为交付前自设值（值不写入文档）；开发者金手指保留码已在公开仓库前清空，见第 9 节 |
| 网课白名单 | 知林智学 `com.zhilinzhixue` 已放行；设备另有 ClassIn `cn.eeo.classin` 未放行 |
| adb | `~/.local/bin/adb`（软链至 `~/Library/Android/sdk/platform-tools`），USB 传输偶发断连，`adb reconnect offline` 恢复 |

**重新设置 DO 的前提**：退出设备上全部账号（联想账号退出即可，无需恢复出厂）→ `adb shell dpm set-device-owner com.k6.desk/.kiosk.K6AdminReceiver`。
**顺序约束：先设家长码，后设 DO**，否则设备锁定后谁拿到谁设码。

---

## 4. 技术架构

### 4.1 构建链（无 Gradle，零第三方依赖）

`./k6-android/build.sh` 一键完成：`aapt2 compile` → `aapt2 link -A assets` → `javac --release 17` → `d8 --min-api 26` → `zipalign` → `apksigner`（keystore 缺失时 keytool 自动生成）。产物 `k6-desk-v1.7.1.0.apk`。Java 17 取自 Android Studio 自带 JBR。

环境依赖：Android SDK `platforms/android-37.0` + `build-tools/36.0.0`；minSdk 26 / targetSdk 35。

### 4.2 核心机制

| 机制 | 实现 | 要点 |
|---|---|---|
| 时长账本 | `core/TimeLedger` 进程内单例 + `core/GuardService` 前台服务（specialUse） | Activity 只给 LEARN 计时，FREE 交给服务；退到桌面仍计时，归零拉回并锁定；重启不返还（elapsedRealtime + 当日账本） |
| 锁定 | `kiosk/Kiosk`：Lock Task Mode + `setLockTaskPackages` 白名单（自己 + 网课应用 + 家长放行） | `setScreen` 统一 `pinIfNeeded()`；`onBackPressed` 锁定时吞掉 |
| 桌面接管（v1.8 关键修复） | 动态：`lock()`→`takeHome()`；`unlock()`/自由时间→`releaseHome()` 恢复原桌面 | `Prefs.origHome` 记录接管前桌面包名；早期 `harden()` 永久接管导致「开始使用后桌面图标消失」已废弃 |
| 应急口令 | `core/Emergency`：`SecureRandom` 8 位现场生成 | 只存 `SHA-256(码\|有效期\|盐)`；20 分钟有效、一次性、连错 3 次销毁；应急模式是独立页面（HOME 类别下 `stopLockTask` 也回不来，需自行列出全部可启动应用），60 分钟窗口由 GuardService 回收 |
| 网课放行 | 白名单包直启，网课期间不扣时长 | **Android 11+ 必须在清单加 `<queries>`**，否则 `getPackageInfo` 抛 NameNotFound |
| 防刷 | <3.5s 答对只记「做过」不计掌握度；连续 5 题 <3s 强制停留 10s；跳过不计 answered、挪到队尾 | `Progress` 内 3.5s 阈值 + `QuizScreen.checkFastAnswer` |
| 选项防背题 | 每次进题重新打乱选项；同题上次正确答案位置强制换位；当日已出题排到队尾，题库抽完前不重复 | `MainActivity.lastAnswerPos` + `Prefs.servedIds` |
| 字号四档 | `Ui.text()` 单点缩放：标准 1.0 / 大 1.15 / 特大 1.30 / 超大 1.45，默认「大」 | 固定高度容器用 `Ui.minH()` 兜底防撑破；调档 `reRender()` 会滚回顶部，所以字号卡必须放家长页靠上位置 |
| 家长码防暴力 | 连错 5 次锁 10 分钟；全应用唯一校验入口 `askPin`（首页胶囊长按、锁定页、答题页胶囊、家长页、解除管控二次确认全走它） | 「解除设备管控」需二次校验家长码 |

### 4.3 数据层（全在 assets/，纯 JSON）

- `curriculum.json`：年级→学科→版本→单元→知识点(kp)+微课(ls)。单元属于版本，知识点跨版本通用，掌握度按知识点存，换版本不清零。
- `banks/*.json`：12 个题库 567 题 / 64 知识点（g6_math 由旧 questions.json 迁移并去重 284→231）。微课 `p` 结构为「每页 = 段落数组」（曾因写成扁平数组导致 `org.json` 解析全树失败、首页空白）。

---

## 5. 版本演进

| 版本 | 日期 | 要点 |
|---|---|---|
| v0.9.0 | 12-01 | 按 PRD 落地首版：首页/微课/单选/填空/判题/锁定/结算/家长设置，题库 126 题 |
| v1.0.0 | 12-03 | `GuardService` 前台服务（自由时间跨应用计时）；错题本；秒答检测；题库 284 题 |
| v1.1.0 | 12-03 | 变式重练（按 kp 取同知识点题，index 映射回原错题销账）；学习报告（近 7 天 + 薄弱知识点）；家长码防暴力 |
| v1.2.0 | 12-04 | 首次上真机（联想 Pad）：修大屏卡片拉伸、跳过刷题量漏洞，补「解除设备管控」安全阀 |
| v1.3.0 | 12-05 | 学习页纳入 pin、解除管控二次校验、口令失败后刷新 |
| v1.4.x | 12-05 | 真机打通 DO；一次性动态应急口令；应急独立页面；网课放行；移除出厂家长码（强制 4–6 位 setup）；金手指保留码 |
| v1.5.0 | 12-05 | 字号四档（标准/大/特大/超大，默认大）+ 灰阶对比度提升（INK2/INK3 与 LockScreen 反向提亮，WCUP 对比度 2.5→4.9 / 6.3→8.4 / 6.4→9.0），同版修订定稿 |
| v1.7.1.0 | 12-05 | **全学科 + 教材版本 + 年级选择 + 逐科通关解锁**（课程树 / 12 题库 567 题 / 学习地图 / 结果页 / 通关页）；v1.8 修复合并回此版本号：答错标红、选项去重换位、题库去重校订、动态桌面接管、微课解析修复、数字键盘裁切修复 |

> 注：截图目录中 `36~39-v18-*` 命名指「1.8 构建期间的验收截图」，对应修复已合并进 v1.7.1.0。

---

## 6. 主要界面截图索引

本轮（2026-12-05，真机 2000×1200，v1.7.1.0 实拍）新增 40~51：

| 文件（screens/） | 页面 | 说明 |
|---|---|---|
| `40-map-学习地图.png` | 学习地图 | 单元列表 / 掌握进度环 / 通关标准五条 |
| `41-home-首页.png` | 首页 | 今日任务进度环 + 微课 / 练习 / 错题本三卡 |
| `42-lesson-微课.png` | 微课页 | 分页课程内容 + 知识点 chips |
| `43-quiz-单选.png` | 答题（单选） | 2×2 选项 + 课本出处 chip + 提示/跳过 |
| `44-quiz-答对反馈.png` | 答对即时判题 | 绿色反馈 + 解析 |
| `45-quiz-答错红线.png` | 答错红线 | 错误红线 + 正确答案 + 解析 |
| `46-result-练习结果.png` | 单元练习结果 | 正确率 / 有效作答 / 覆盖 / 初通统计 |
| `47-wrongbook-错题本.png` | 错题本 | 错题列表 + 重练 |
| `48-parent-家长设置.png` | 家长设置（上） | 学习计划 / 设备管控 / 字号 / 时长·题量·正确率 |
| `49-parent-底部.png` | 家长设置（下） | 应急口令 / 网课放行 / 锁定与解锁 / 报告入口 / 修改家长码 |
| `50-report-学习报告.png` | 学习报告 | 今日四项 + 近 7 天条形图 |
| `51-lock-锁定页.png` | 锁定页 | 深色锁定态 + 统计 + 家长解锁码入口 |

历史截图 `01~39` 覆盖 v1.0~v1.8 各阶段验收（含真机 DO 流程、应急口令、字号档位对比、桌面恢复等），与 HTML 说明文档互相引用。

---

## 7. 环境与构建速查

```bash
# 构建
cd k6-android && ./build.sh          # 产物：k6-desk-v1.7.1.0.apk

# 安装（覆盖）
adb install -r k6-desk-v1.7.1.0.apk
# 降级安装（versionCode 变小时必须 -d，否则静默失败）
adb install -r -d k6-desk-v1.7.1.0.apk

# DO 状态核对（每轮收尾必做——应用内按钮可随时解除 DO）
adb shell dpm list-owners
adb shell dumpsys activity | grep -i locktask
```

---

## 8. 踩坑记录（接手必读）

1. **本机批量删除保护**：脚本 `rm -rf` 一次删 ≥50 个文件会被拦截且 `exit=0`，构建看似成功实则全跳过。构建目录一律「独立时间戳目录 / 覆盖写入」，不要删。
2. **IMMERSIVE_STICKY 吞首次触摸**：adb `input tap` 的第一次点击常被吞；点一次 → dump 确认 → 没反应再点。长按用 `input swipe x y x y 900`。
3. **坐标基准**：`uiautomator dump` 的 bounds 就是物理像素坐标（真机 2000×1200），可直接 `input tap`；但 Read 工具显示截图会降采样（系数 1.481），**按显示坐标点必然错位**。
4. **软键盘遮挡**：弹窗输入后按钮会上移，必须重新 dump 取坐标；PIN 输入框会叠旧内容，先 tap 聚焦 + 多次 `keyevent 67` 清空。
5. **`<queries>`**：Android 11+ 查询/拉起其他包（网课应用、HOME 桌面）必须清单声明，缺了静默返回 null。
6. **weight=1 + height=0 在 WRAP_CONTENT 的 ScrollView 里塌成 0**：依赖 weight 的整页不能包 scrollable；卡片内统计行用固定高度 `Ui.minH`。
7. **`org.json` 结构敏感**：微课 `p` 写成扁平数组会让整棵课程树加载失败、首页空白；解析器现在两种写法兼容，但新增字段仍要过 `Curriculum.load()` 的 lastError 诊断。
8. **降级安装**：`adb install -r` 装 versionCode 更小的包会静默失败（输出为空、版本不变），必须 `-r -d`。
9. **家长页滚动陷阱**：底部按钮点击触发 `reRender` → ScrollView 滚回顶部，下一个按钮坐标立即失效，每点一次重新 dump。
10. **DO 随时可能被应用内按钮解除**：每轮收尾 `dpm list-owners` 复核，不能假设上一轮的 DO 还在。
11. **Intel Mac 双显卡**：与本 app 无关但属本机环境事实——Metal 往 `.shared` 纹理写入会静默丢弃，GPU 写入一律 `.private`。
12. **GitHub 网络**：本机 `github.com` / `api.github.com` 直连可用；Release 资产（objects.githubusercontent.com）502，需走 `https://gh-proxy.com/` 镜像 + `curl -C -` 续传。

---

## 9. ⚠️ 安全注意事项（公开仓库，交付前必读）

1. **金手指保留码已清空**：`MainActivity.java` 顶部 `MASTER_ENABLED = false`、`MASTER_PIN = ""`（空值，无内置万能码）。这是 2026-12-05 公开仓库前完成的清理。若后续需临时调试，把 `MASTER_ENABLED` 置 `true` 并设一次性 PIN，验证完务必改回 `false` 并重新构建。
2. **真机家长码请自行管理**：本仓库不记录任何家长码明文。真机家长码为交付前自设值，交接后如需更换可在家长页「修改家长码」完成（需旧码验证）。
3. **签名 keystore 未入库**：`k6-android/release/k6.jks` 已被 `.gitignore` 排除。clone 后首次构建会自动生成**新** keystore → 签名不同 → **无法覆盖安装真机上已装的版本**（会提示签名冲突，需先卸载，而卸载会连带清除 Device Owner 与学习数据）。需要签名连续性时，请通过安全渠道单独传递 `k6.jks` 放回 `k6-android/release/`。
4. **build.sh 中 keystore 口令为明文**（`KS_PASS`）。仓库公开后口令已暴露，后续应改为环境变量注入，并考虑更换 keystore。
5. 应急口令机制本身不含密钥常量（`SecureRandom` 现场生成 + 摘要存储），公开源码不破坏其安全性。

---

## 10. 未完成事项 / 路线图

| 事项 | 状态 |
|---|---|
| 服务端对账（deviceId 账本防清库） | 未开始（清数据/恢复出厂目前仍可重置账本） |
| 有效时长 ≥ 配额 60% 的完成判定 | **有意偏离 PRD**：日题量 5–15 题只花 2–3 分钟，硬校验会卡死孩子；等日题量到 40+ 再开启 |
| 手写草稿纸 | 未开始 |
| TOTP 动态家长码 | 未开始（现为静态家长码 + 一次性应急口令） |
| 教师端 | 未开始 |
| 题库扩容 | 567 题 / 64 知识点；配套工具表（xlsx）含 41 知识点的 L1–L4 建议题量规划（合计 629 题） |
| 管控剩余 5% | recovery / 刷机无软件解，商业上建议预配置整机销售 + MDM |

---

## 11. 文档与产出索引（outputs/k6-math-app/）

| 文件 | 内容 |
|---|---|
| `PRD.html` / `小课桌K6-产品需求文档-v0.9.docx/.pdf` | 12 章完整 PRD（时长管控状态机、可行性 L0–L3 评估、验收 GWT） |
| `UI-设计稿-v1.html` | 6 屏高保真设计稿 + 设计 token |
| `安装与验收说明.html` | 随版本持续更新的安装/验收/机制说明（当前 v1.4+） |
| `家长设置入口指引.html` | 家长页全部入口的标注图与排查表 |
| `v1.7.1.0-全学科与学习地图.html` | v1.7.1.0 变更说明（课程树 / 通关标准 / 布局坑） |
| `v1.6-预览-灰阶与字号.html` | 灰阶/字号对比评审稿 |
| `GitHub同类项目调研.html` | 112 个去重仓库调研、许可合规表、零件采用路线 |
| `小课桌K6-配套工具表.xlsx` | 题目模板（19 列 + 下拉）/ 知识点树 / PoC 清单 |
| `screens/01~51.png` | 全部界面截图 |

**数学动画支线（outputs/animation/）**：三视图还原立体图形——教学海报 PNG、逐帧渲染讲解 MP4（53.57s，1080×1920）、自包含 HTML 播放器（SVG 逐块落下 + 语音旁白 + 字幕）、纯 Canvas 3D 可旋转交互页 `cube3d.html` 与第二题的 `outputs/q3-cubes.html`，渲染脚本 `render_video.py` / 校验脚本 `verify3d.py`。

---

*交接文档完 · 由工作日志自动整理生成*
