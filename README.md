# 基础教育练习（Primary）— 浩科社区体验优化版

基于开源项目 [quaap/Primary](https://github.com/quaap/Primary)（`v0.3.3`，原作者 Tom Kliethermes，协议 `GNU GPL-3.0-or-later`）的社区体验优化正式版。

- **正式版下载入口（浩科工具站）**：[https://www.haoke.org/software/d11f08b922aa94c8](https://www.haoke.org/software/d11f08b922aa94c8)
- **上游项目**：[https://github.com/quaap/Primary](https://github.com/quaap/Primary)（[F-Droid](https://f-droid.org/en/packages/com.quaap.primary/)）
- **开源协议**：GNU General Public License v3.0 or later（见 [LICENSE](LICENSE)；新增纯 Java 浩科 Android v2 签名更新模块采用 Apache-2.0，与 GPLv3 兼容）

## 当前正式版信息（`0.3.3-haoke.1` / `versionCode 30301`）

| 项目 | 数值 |
|---|---|
| **对应源码标签 / 构建提交** | `v0.3.3-haoke.1`（`5842dda8e5b6d389f3de3ab8755f659ec14c36b3`） |
| **Application ID** | `com.quaap.primary.haoke`（独立包名，可与原版 `com.quaap.primary` 共存，不覆盖原版数据） |
| **系统要求与架构** | Android 5.0+（`minSdk 21` / `targetSdk 35`），纯 Java / 无原生 `.so` 库，通用全架构 |
| **正式安装包大小** | `2,876,691` 字节（约 `2.74 MiB`） |
| **正式安装包 SHA-256** | `2691c9ff495089273709717e59a43aeb09a3e2a7b0e6f37ffc1ea70dea0e4832` |
| **正式签名证书 SHA-256** | `c33b72cf714177fbbf2cea73d8b35146279b45bb41764807d980c61822856b0d`（RSA-4096，APK Signature Scheme v1 + v2） |

## 本版优化与新增功能

1. **「积木多巴胺 · Tactile Toy Blocks」全应用界面与图标重构**：
   - 全量重构全部 19 个页面与弹窗/菜单样式，采用实体 3D 积木按压微动效、清爽护眼浅蓝暖白卡片层次与完整深色模式对称色板；
   - 配套设计同风格 3D 粘土小校舍 Android 自适应图标（`mipmap-anydpi-v26` + 全密度回退图标），通过圆形 / 超椭圆 / 圆角方形三遮罩安全区校验。
2. **中英文完整双语与严格系统首选语言切换**：
   - 按系统首选语言列表第 1 项自动切换简体中文（**基础教育练习**）与英文（**Primary**）；覆盖全部 22 个科目、关卡描述、口语时钟读法、工具箱、设置、成绩趋势、关于页与更新弹窗；固定默认学习者存储键，切语不丢进度。
3. **新增 9 大核心学习能力（全部本地离线运行）**：
   - **错题本 + 错题专练**：自动收录答错题目，支持一键专练，连续答对 2 次自动移出掌握；
   - **自由组题口算 + 每日打卡目标**：自由组合加减乘除/填空/比大小、数值范围（10/20/50/100）、是否含负数、题量与输入方式；首页展示今日目标进度条与连续打卡天数；
   - **开放全部关卡开关（含家长计算验证）**：在设置中通过简单乘法验证即可跳过逐关解锁限制；
   - **练习页内置手写草稿纸**：各练习页顶栏一键呼出方格纸手写草稿浮层（支持撤销/清空/收起）；
   - **6 个小学高频新科目（总科目 16 → 22）**：括号填空（`M-B1`）、大小比较（`M-C1`）、有余数除法与两步混合运算（`M-R1`）、互动拨表盘（`TM-T3`）、元角分与购物找零（`TM-M1`）、长度/时间/重量常用单位换算（`TM-U1`）；
   - **60 秒 / 120 秒限时口算冲刺**：记录每分钟题数与个人历史最高纪录；
   - **一键生成 A4 打印口算卷 PDF（含独立答案页）**：原生 `PdfDocument` 排版，通过系统文件选择器保存，无需存储权限；
   - **成绩总览可视化**：新增近 7 天题量柱状图 + 正确率折线图，自动统计薄弱项、强项与平均每题耗时。
4. **核心上游缺陷修复与现代 Android 适配**：
   - 修复英语拼写选择题漏加正确答案（Issue #15）与缺失 TTS 卡死、负数算术 `Math.random() > 5` 缺陷、`SharedPreferences.getStringSet` 原地修改丢数据与头像泄漏、默认用户换头像（Issue #12）、内置键盘裁切（Issue #8）、数字排序新增点选交换、抗锯齿高分表盘；
   - 移除 `WRITE_EXTERNAL_STORAGE`（零危险系统权限），升级至 Gradle 8.9 / AGP 8.7.3 / AndroidX / `targetSdk 35`，支持浅色/深色/跟随系统主题与 Android 15 全面屏适配。
5. **浩科 Android v2 签名更新通知（零依赖纯 Java Ed25519）**：
   - 仅申请 `android.permission.INTERNET` 权限，仅向单域 `https://haoke.org` 请求经过 Ed25519 签名的只读版本摘要，严格校验包名、正式版签名证书指纹、有效期、单调版本号与纯文本更新说明；支持设置页与关于页手动检查、24 小时稍后提醒与忽略版本；无账号、无广告、无行为埋点与遥测。

## 构建方式与验证记录

- **构建环境**：JDK 17 + Android SDK（`compileSdk 35` / `buildTools` 35）+ 仓库内置 Gradle Wrapper 8.9：
  ```bash
  ./gradlew testReleaseUnitTest lintRelease assembleRelease
  ```
- **自动化验证（AUTO TESTED）**：`testReleaseUnitTest` **10/10 全部通过**（含核心算术/语言单测 4 项与纯 Java Ed25519 验签/防回滚/安全边界单测 6 项）；`lintRelease` **0 错误**；R8 混淆压缩、`zipalign` 与 `apksigner`（v1 + v2）校验通过。
- **真机实测（DEVICE TESTED）**：已在物理真机 OnePlus PKG110（Android `zh-CN`，`1080×2376`）完成正式包安装、自适应图标、首页、算术练习与手写草稿纸、互动拨表盘、错题本、自由组题、限时冲刺、A4 PDF 设置、成绩趋势、关于页更新入口及冷重启持久化验证，全程零崩溃。
- **已知限制**：独立包名 `com.quaap.primary.haoke` 不自动迁移原版 `com.quaap.primary` 私有数据；英文界面实机截屏、深色模式实机截屏与 SAF 实际落盘导出在当前轮次标为未实机测试（由资源完整性校验与自动单测覆盖）。

---

# Primary — Haoke Community Edition

A community-enhanced Android educational practice app based on [quaap/Primary](https://github.com/quaap/Primary) (`v0.3.3`) by Tom Kliethermes, licensed under `GNU GPL-3.0-or-later`.

- **Formal Release Download (Haoke Tools)**: [https://www.haoke.org/software/d11f08b922aa94c8](https://www.haoke.org/software/d11f08b922aa94c8)
- **Upstream Repository**: [https://github.com/quaap/Primary](https://github.com/quaap/Primary) ([F-Droid](https://f-droid.org/en/packages/com.quaap.primary/))
- **Current Release**: `0.3.3-haoke.1` (`versionCode 30301`, tag `v0.3.3-haoke.1`, build commit `5842dda8e5b6d389f3de3ab8755f659ec14c36b3`)
  - Application ID: `com.quaap.primary.haoke` (coexists cleanly with upstream `com.quaap.primary`; does not auto-migrate upstream private data)
  - Requirements: Android 5.0+ (`minSdk 21`, `targetSdk 35`), pure Java (no native `.so` libraries)
  - APK Size: `2,876,691` bytes (~`2.74 MiB`)
  - APK SHA-256: `2691c9ff495089273709717e59a43aeb09a3e2a7b0e6f37ffc1ea70dea0e4832`
  - Signing Cert SHA-256: `c33b72cf714177fbbf2cea73d8b35146279b45bb41764807d980c61822856b0d` (RSA-4096, APK Signature Scheme v1 + v2)

### Highlights

- **Style B "Tactile Toy Blocks" UI & Matching Adaptive Icon**: Full 19-screen visual and functional redesign with tactile 3D press motion, matched Day/Night palettes, and a custom adaptive schoolhouse launcher icon.
- **Complete Bilingual EN/ZH Support & 22 Subjects**: Strict primary-locale switching (`Primary` / `基础教育练习`) plus 9 new offline learning features (Mistake Notebook with 2-streak mastery, Custom Practice, Daily Goal & Streaks, Parent-verified Unlock All, Built-in Grid Scratchpad, 6 new primary-school subjects including interactive clock, 60s/120s Timed Sprint, A4 Printable PDF Worksheets with Answer Key, and 7-day Visual Analytics).
- **Privacy & Signed Updates**: Core learning works completely offline with zero dangerous permissions, zero ads, and zero telemetry. `INTERNET` is used solely for single-origin, pure-Java Ed25519-signed read-only update checks against `https://haoke.org`.
- **Build & Verification**: Build with JDK 17 + Gradle Wrapper 8.9 (`./gradlew testReleaseUnitTest lintRelease assembleRelease`). Verified with 10/10 release unit tests (`AUTO TESTED`), 0 `lintRelease` errors, and physical Android device testing (`DEVICE TESTED`, OnePlus PKG110 `zh-CN`) covering installation, core flows, persistence, and zero crashes.
