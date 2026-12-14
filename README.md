# 基础教育练习（Primary）— 浩科社区体验优化版

基于开源项目 [quaap/Primary](https://github.com/quaap/Primary)（`v0.3.3`，原作者 Tom Kliethermes，协议 `GNU GPL-3.0-or-later`）的社区体验优化版本。

- 浩科工具站详情页：[https://www.haoke.org/software/d11f08b922aa94c8](https://www.haoke.org/software/d11f08b922aa94c8)
- 上游项目：[https://github.com/quaap/Primary](https://github.com/quaap/Primary)（[F-Droid](https://f-droid.org/en/packages/com.quaap.primary/)）
- 开源协议：GNU General Public License v3.0 or later（见 [LICENSE](LICENSE)）

## 本版优化与新增功能（0.3.3-haoke.1）

1. **中英文完整双语与严格系统首选语言切换**：按系统首选语言列表第 1 项自动切换简体中文（**基础教育练习**）与英文（**Primary**）；覆盖全部 22 个科目、关卡描述、口语时钟读法、工具箱、设置、成绩趋势与关于页；固定默认学习者存储键，切语不丢进度。
2. **新增 9 大核心学习能力（纯离线 · 零权限）**：
   - **错题本 + 错题专练**：自动收录答错题目，支持一键专练，连续答对 2 次自动移出掌握；
   - **自由组题口算 + 每日打卡目标**：自由组合加减乘除/填空/比大小、数值范围（10/20/50/100）、是否含负数、题量与输入方式；首页展示今日目标进度条与连续打卡天数；
   - **开放全部关卡开关（含家长计算验证）**：在设置中通过简单乘法验证即可跳过逐关解锁限制；
   - **练习页内置手写草稿纸**：各练习页顶栏一键呼出方格纸手写草稿浮层（支持撤销/清空/收起）；
   - **6 个小学高频新科目（总科目 16 → 22）**：括号填空（`M-B1`）、大小比较（`M-C1`）、有余数除法与两步混合运算（`M-R1`）、互动拨表盘（`TM-T3`）、元角分与购物找零（`TM-M1`）、长度/时间/重量常用单位换算（`TM-U1`）；
   - **60 秒 / 120 秒限时口算冲刺**：记录每分钟题数与个人历史最高纪录；
   - **一键生成 A4 打印口算卷 PDF（含独立答案页）**：原生 `PdfDocument` 排版，通过系统文件选择器保存，零存储权限；
   - **成绩总览可视化**：新增近 7 天题量柱状图 + 正确率折线图，自动统计薄弱项、强项与平均每题耗时。
3. **核心上游缺陷修复与现代 Android 适配**：修复英语拼写选择题漏加正确答案（Issue #15）与缺失 TTS 卡死、负数算术 `Math.random() > 5` 缺陷、`SharedPreferences.getStringSet` 原地修改丢数据与头像泄漏、默认用户换头像（Issue #12）、内置键盘裁切（Issue #8）、数字排序新增点选交换、抗锯齿高分表盘；移除 `WRITE_EXTERNAL_STORAGE`（零系统危险权限），升级至 Gradle 8.9 / AGP 8.7.3 / AndroidX / `targetSdk 35`，支持浅色/深色/跟随系统主题与 Android 15 全面屏适配。

---

# Primary — Haoke Community Edition

A community-enhanced, 100% offline, zero-permission Android educational practice app based on [quaap/Primary](https://github.com/quaap/Primary) (`v0.3.3`) by Tom Kliethermes, licensed under `GNU GPL-3.0-or-later`.

- Haoke Tools page: [https://www.haoke.org/software/d11f08b922aa94c8](https://www.haoke.org/software/d11f08b922aa94c8)
- Upstream repository: [https://github.com/quaap/Primary](https://github.com/quaap/Primary)
