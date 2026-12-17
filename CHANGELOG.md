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

- **更顺手的月历＋日程**：在月历下方查看所选日期的日程，并快速切换月份；也可以在经典月历与月历＋日程布局间选择。
- **农历与黄历信息**：日程中可查看订阅提供的农历、节气、节日和每日黄历内容，并可在设置中管理相关显示。
- **适配大屏**：平板和横向宽屏可使用分栏日历布局，在浏览日历时同时查看日程或周视图详情。
- **夜间显示更清晰**：改进深色与纯黑主题下的日历表面、日期、月份导航和事件卡片对比度。
- **更可靠的安装包**：提供可与系统版本并存的独立安装包；正式包在构建前校验签名配置，并在打包后核对证书指纹。
- **更稳定、更干净**：修复平板日程卡片在部分屏幕配置下的显示异常，并清理已下线的“导出到 SD 卡”文案。导出事件统一使用系统文件选择器。

### What's new

- **A more useful month-and-agenda view**: see the selected day's agenda below the month grid, jump between months, and choose between the classic calendar and month-plus-agenda layouts.
- **Lunar calendar and almanac details**: see subscribed lunar dates, solar terms, holidays and daily almanac information in the agenda, with display controls in Settings.
- **Better large-screen layouts**: tablets and wide landscape windows can use a two-pane calendar layout to view the agenda or week details alongside the calendar.
- **Clearer night display**: improved surface, date, month-navigation and event-card contrast in dark and pure-black themes.
- **More flexible installs**: a standalone app package can coexist with the system version; release builds verify signing configuration and certificate fingerprint.
- **More stable and cleaner**: fixed a tablet agenda-card display issue and removed the obsolete “Export to SD card” wording. Event export consistently uses the system file picker.
