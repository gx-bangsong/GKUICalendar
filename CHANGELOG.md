# 更新日志 / Changelog

<!--
发布说明的来源。scripts/ci-build.sh 会把下面第一个 "## " 小节原样放进 GitHub Release 正文，
后面再自动附上安装说明和构建信息。发布前把这一节写好，两种语言都要写。

规则：
- 只有第一个 "## " 小节会被发布，历史版本往下放。
- 面向使用者写：说清楚"能看到什么变化"，不要写提交哈希、任务名或内部重构。
- 中英文条目一一对应，顺序一致。
- 小节为空或文件缺失时，release 构建会在 Gradle 启动前失败，不会发出空白说明。
- 发布后把 "未发布 / Unreleased" 改成版本号，并在上面新建一个空的未发布小节。

This file is the source of the release body. ci-build.sh copies the first "## " section into
the GitHub Release notes and appends the install notes and the build information. Keep both
languages in sync; an empty section fails the release build before Gradle starts.
-->

## 未发布 / Unreleased

### 本次更新

- **平板详情更易读**：事件详情面板使用当前主题的表面颜色，避免暗色主题下浅色文字落在浅色背景上。
- **月历区域背景统一**：工具栏颜色延伸到星期栏、月历与月份导航区域，所选日期的日程区域保留独立背景；AMOLED 纯黑主题仍保持纯黑。
- **日程星期标签更整洁**：修复星期标签重复内容，并在窄卡片中限制为单行、过长时省略。
- **双安装包可区分**：发布系统版与独立版 APK，包名分别为 `org.lineageos.etar` 和 `io.github.gxbangsong.gkuicalendar`；构建时核验包名、版本与签名，并为两个 APK 分别生成校验和。
- **更顺手的月历＋日程**：在月历下方查看所选日期的日程，并快速切换月份；也可以在经典月历与月历＋日程布局间选择。
- **农历与黄历信息**：日程中可查看订阅提供的农历、节气、节日和每日黄历内容，并可在设置中管理相关显示。
- **适配大屏**：平板和横向宽屏可使用分栏日历布局，在浏览日历时同时查看日程或周视图详情。
- **夜间显示更清晰**：改进深色与纯黑主题下的日历表面、日期、月份导航和事件卡片对比度。
- **更可靠的安装包**：提供可与系统版本并存的独立安装包；正式包在构建前校验签名配置，并在打包后核对证书指纹。
- **更稳定、更干净**：修复平板日程卡片在部分屏幕配置下的显示异常，并清理已下线的“导出到 SD 卡”文案。导出事件统一使用系统文件选择器。

### What's new

- **Clearer event details on tablets**: the event-details pane uses the active theme surface, avoiding light text on a light background in dark themes.
- **Consistent month-area background**: the toolbar color extends across the weekday row, calendar and month-navigation strip, while the selected-day agenda retains its separate surface; AMOLED pure black remains black.
- **Cleaner weekday labels**: fixed repeated weekday text and constrain long labels to one line with ellipsis in narrow agenda cards.
- **Distinct install packages**: releases include system and standalone APKs with application IDs `org.lineageos.etar` and `io.github.gxbangsong.gkuicalendar`; the build verifies package IDs, matching versions and signatures, and generates a checksum for each APK.
- **A more useful month-and-agenda view**: see the selected day's agenda below the month grid, jump between months, and choose between the classic calendar and month-plus-agenda layouts.
- **Lunar calendar and almanac details**: see subscribed lunar dates, solar terms, holidays and daily almanac information in the agenda, with display controls in Settings.
- **Better large-screen layouts**: tablets and wide landscape windows can use a two-pane calendar layout to view the agenda or week details alongside the calendar.
- **Clearer night display**: improved surface, date, month-navigation and event-card contrast in dark and pure-black themes.
- **More flexible installs**: a standalone app package can coexist with the system version; release builds verify signing configuration and certificate fingerprint.
- **More stable and cleaner**: fixed a tablet agenda-card display issue and removed the obsolete “Export to SD card” wording. Event export consistently uses the system file picker.
