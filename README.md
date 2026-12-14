# 基础教育练习（Primary）— 浩科社区体验优化版

基于开源项目 [quaap/Primary](https://github.com/quaap/Primary)（`v0.3.3`，原作者 Tom Kliethermes，协议 `GNU GPL-3.0-or-later`）的社区体验优化版本。

- 浩科工具站详情页：[https://www.haoke.org/software/d11f08b922aa94c8](https://www.haoke.org/software/d11f08b922aa94c8)
- 上游项目：[https://github.com/quaap/Primary](https://github.com/quaap/Primary)（[F-Droid](https://f-droid.org/en/packages/com.quaap.primary/)）
- 开源协议：GNU General Public License v3.0 or later（见 [LICENSE](LICENSE)）

## 本版优化重点（0.3.3-haoke.1）

1. **中英文完整双语与严格系统首选语言切换**：按系统首选语言列表第 1 项自动切换简体中文（**基础教育练习**）与英文（**Primary**）；覆盖全部 16 个科目、关卡描述、口语时钟读法、设置、成绩总览与关于页；固定默认学习者内部存储键，切语不丢失或重复进度。
2. **核心缺陷修复**：
   - 修复英语拼写选择题漏加正确答案导致卡关的问题（上游 Issue #15），并为无英语 TTS 的设备提供优雅提示兜底；
   - 修复负算术题目生成 `Math.random() > 5` 恒假缺陷及选项循环边界；
   - 修复 `SharedPreferences.getStringSet` 原地修改导致的档案/科目记录丢失隐患与头像占用泄漏；
   - 支持默认学习者更换头像（上游 Issue #12）；
   - 修复内置键盘字符裁切（上游 Issue #8）、列数计算与未聚焦输入越界崩溃；
   - 数字排序新增「点选两个数字交换位置」，保留原拖拽排序；
   - 指针时钟升级抗锯齿高分表盘，支持中英文自然口语时间格式；
   - 修复倒计时/弹窗/返回生命周期回调泄漏与 `PopupWindow` 崩溃隐患；
   - 移除 `WRITE_EXTERNAL_STORAGE` 权限（零危险权限），CSV 日志改存应用专属文档目录并支持在设置中通过系统文件选择器导出。
3. **现代 Android 适配与界面打磨**：升级至 Gradle 8.9 + AGP 8.7.3 + AndroidX + `targetSdk 35`，支持浅色/深色/跟随系统主题与 Android 15 全面屏 Edge-to-Edge 适配；全新顶部 HUD 进度条释放练习区空间；关于页保留完整上游归属并新增浩科工具站外链入口。

---

# Primary — Haoke Community Edition

A community-enhanced Android build based on [quaap/Primary](https://github.com/quaap/Primary) (`v0.3.3`) by Tom Kliethermes, licensed under `GNU GPL-3.0-or-later`.

- Haoke Tools page: [https://www.haoke.org/software/d11f08b922aa94c8](https://www.haoke.org/software/d11f08b922aa94c8)
- Upstream repository: [https://github.com/quaap/Primary](https://github.com/quaap/Primary)

## Key Improvements (0.3.3-haoke.1)

- **Strict Primary-Language Bilingual Support (ZH / EN)**: Automatically selects Simplified Chinese (`基础教育练习`) for any primary `zh*` system language and English (`Primary`) for English or other primary languages without scanning secondary fallback locales.
- **Core Bug Fixes**: Fixed missing correct option in Spelling multiple choice (Issue #15) with graceful TTS fallback; fixed `Math.random() > 5` typo in negative math generation; fixed `SharedPreferences.getStringSet` in-place mutation data loss and avatar leak; enabled changing the Default learner's avatar (Issue #12); fixed in-app keyboard clipping and selection crash (Issue #8); added Tap-to-Swap alongside Drag-and-Drop in Sorting; upgraded analog clock to high-DPI anti-aliased rendering with natural ZH/EN fuzzy time strings; removed `WRITE_EXTERNAL_STORAGE` (zero permissions) in favor of scoped app storage and SAF CSV export.
- **Modern Android & UI Polish**: Migrated to Gradle 8.9 / AGP 8.7.3 / AndroidX / `targetSdk 35`, Light/Dark/System themes, Android 15 Edge-to-Edge insets, responsive top HUD, and clean About attribution.
