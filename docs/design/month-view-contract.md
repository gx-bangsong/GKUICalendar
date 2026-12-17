# Month view contract (GKUICalendar)

Status: project constraints for the 月历＋日程 work. These are project decisions. They are not claimed as Material mandates. Where a rule comes from official guidance, `.agents/skills/android-material-calendar/references/official-sources.md` says so.

## 1. Navigation

- Four views: 日、周、月、议程.
- Exactly one 月 entry. The separate 月历＋当天日程 entry is removed. Hiding its text or pointing it at the same page is not acceptable.
- DAY/WEEK/MONTH/AGENDA keep their existing values. Nothing is renumbered.

## 2. Month layout setting

- Settings: 月视图布局 → 经典月历 / 月历＋日程. Stored under `preferences_month_layout` (`classic` or `agenda`).
- 月历＋日程 is a layout inside MONTH. It is not a separate view or home mode.
- Layout choice and expand state are separate states. Expanding or collapsing never changes the layout value.
- Changing the layout while in 月 refreshes the layout and keeps the browse month, the selected date, and the list position.
- New-user default: a fresh install whose app UI language is Chinese (`zh`) starts in MONTH with 月历＋日程 (`preferences_month_layout`=`agenda`, `preferred_startView`=MONTH). The language is the resources configuration, not location, IP or time zone. Other new installs keep the existing defaults.
- "Fresh" means the preference file had no keys before any default was written. Upgrades, restored backups and any install with state keep their values. The marker `month_first_run_v1` only makes the decision run once. Later choices of classic, start view or language are never overwritten.
- Intent priority is unchanged. Detail-view and day extras, ACTION_EDIT, and the target event or date of notifications, widgets, search and external Intents are used before the start-view default.

## 3. Legacy HOME values

- Legacy HOME(6), in saved state and in the local `preferences_home_layout` value `new`, maps to MONTH plus 月历＋日程.
- A legacy value never falls back to week, never crashes, and never loses an explicit choice.
- The migration reads the old key and does not clear other preferences.
- Notifications, widgets, and external Intents are not rewritten. Their target events are kept.

## 4. Toolbar

- The Toolbar shows the browsing month. It omits the year when browsing the current year and includes the year for another year. In 月历＋日程 only, it may append the selected date's civil-day distance inline (for example, “3 天前” / “3 天后”; today is “今天”); it never substitutes a formatted calendar date for that distance. The distance can be disabled independently in General settings. The Toolbar has exactly one 今天 action.
- No fixed 月历＋当天日程 caption. No in-page month title or prev/next buttons. A horizontal strip below the grid shows seven month chips (three before, the browsing month, and three after). Month chips show only the month; when the visible range crosses into another year, a plain-text numeric year appears between December and January rather than inside a chip. The strip can be disabled independently in General settings.
- Selecting a month chip preserves the selected day number, clamping to the target month's last day when necessary. 今天 updates the browse month, the selected date, the day list, the FAB date, month chips, and relative-day label together.

## 5. Month swipe

- Left and right swipes on the month grid change the month.
- A swipe needs horizontal dominance over vertical movement, a touch slop, and at least 64dp of travel (project choice).
- Touches within 24dp of either edge of the window are ignored, so the drawer edge gesture keeps working (project choice). The edges are the window's, not the screen's, so split-screen is handled.
- A second pointer cancels the swipe.
- Cell taps still select the date.

## 6. Schedule area and handle

- The selected-date area is split: a fixed date column on the left and the selected day's event cards or empty state on the right. The selected day is the only loaded day; this is not an all-month event stream.
- In the date column, the localized weekday appears above the large day number. Do not append the month/year there; the browsing month already appears in the Toolbar. The date column has no hard vertical divider.
- The handle is a small rounded bar at the top centre of the schedule area. Its touch target is at least 48dp.
- Drag up collapses the grid to the selected week. Drag down expands it. On release the state snaps by position (halfway) or by fling velocity (800 px/s).
- A tap on the handle toggles the state. No long-press is required.
- A press during an animation takes over at the current visual position. An animation that was cancelled cannot jump to its old target.
- No modal, no scrim, no covering of the Toolbar, and no jump to agenda, week, or day.
- The collapsed state keeps the handle and the left date column usable. It is the 周历＋当天日程 state: the selected week and the day list (project choice, not a new view or nav entry).
- While collapsed, a left or right swipe, and the TalkBack previous and next actions, move the selection by one week on the same weekday. The step uses civil days, so month, year and leap-day boundaries are handled. The browse month follows the selected day, so the collapsed grid always shows the selected week, and expanding shows the month of the selected day.
- While expanded, the same swipe and actions move by month. A day tap in the collapsed week only updates the list, the FAB date and the selection.
- The Toolbar keeps one month title and one 今天 in both states.
- Vertical list scrolling never collapses the month.
- Touch handling uses touch slop, handles pointer cancel and multi-touch, and converts coordinates without `MotionEvent.getRawX(int)`, which needs API 29 (minSdk is 23).
- Keyboard: DPAD up collapses, DPAD down expands, and Enter or Space toggles.
- Accessibility: the handle has a state description (English "Month shown" / "Month hidden"; Chinese locales use their own translations), a named toggle action, and a click equivalent. The grid has previous-month and next-month accessibility actions.

### Why the handle is a custom view (round 2 evaluation)

- `BottomSheetBehavior` supports dynamic peek heights. The collapsed height could therefore be "one week row plus the title". That is not the reason it is not used.
- The reasons are structural. The Behavior owns the drag and nested scroll of the whole sheet. That would compete with the month swipe on the grid and with the day list's own scroll. The wide (tablet and landscape) layout places the grid and list side by side, which the sheet does not model.
- `BottomSheetDragHandleView` is designed for the Behavior and is not used.

This is a project decision made in this round. It has not been checked on device. Revisit it if device results show the custom handle fails TalkBack, keyboard, or smoothness checks.

## 7. Automatic collapse (measured, not a fixed threshold)

- The automatic state is a space downgrade. It is not a user choice and it is not a Material rule.
- The check uses the real numbers for this window: the measured weekday and month-chip rows, the 48dp handle, the measured row height at the current font scale, and six rows. The selected-day area keeps at least 120dp (experimental parameter).
- If the expanded grid does not fit, lunar labels are hidden first, because they are secondary text. If it still does not fit, the grid is auto-collapsed.
- The user's choice and the automatic state are stored separately. An explicit "expanded" stays stored during a downgrade and applies again once there is room. An explicit "collapsed" always holds.
- The automatic state is recomputed on every layout pass (rotation, split-screen, size change). An expired downgrade is never reused.
- A normal window with room for six rows and the list minimum is not collapsed.

## 8. Phone and tablet

- Phone and tablet, portrait and landscape, share the same semantics.
- At a 600dp app-window width, the grid and selected-day list display side by side and the handle is hidden. The breakpoint is window-based, so split-screen and resizable windows adapt. Large-window behavior is specified in `docs/design/large-screen-calendar-contract.md`.
- The large Month entry always uses 月历＋日程 even when the saved compact-window preference is 经典月历. Compact windows continue to honor that preference.

## 9. Cells, markers, and cards

- Each day cell has three slots from top to bottom: the day number (a square of at least 28dp, larger at large font), the lunar label (only when shown), and a dot row (5dp, after a 2dp margin).
- Lunar text follows `pref_lunar_mode` per day, using the same rule as the classic month view (`LunarHelper.getLunarInfo`). OFF shows nothing. CONTEXTUAL (臨近節日) shows text only inside a festival window. ALWAYS shows text on every day. A festival or solar-term day is bold in the primary colour. Both enabled modes reserve the lunar slot, so the row height does not change with the day content. A day with no text has an empty label, never old text. A change of any lunar setting drops the old labels at once and reloads the month.
- Every slot is sized from the same formulas that the grid uses for the row height. Slots never overlap. The day number and the dots do not shrink.
- The selected date uses a filled `colorPrimary` circle sized to the day numeral, with `colorOnPrimary` text; an unselected today uses a 1dp primary outline. Neither state fills the whole cell. If today is selected, the filled selected state wins.
- Large font grows the row, up to the room the layout allows. When the room is not enough, the lunar slot is hidden before the grid is collapsed. The schedule list is never squeezed below its minimum.
- The lunar label may shrink its width (one line) to fit a cell. That is a width fallback, not evidence of large-font support.
- Multiple events show as dots in the dot row, up to three.
- Enabled subscription daily content (birthdays, work shifts, rest days, and 万年历宜忌) appears as cards in the schedule area. Every matching birthday and rest day is shown. The almanac card includes the Gregorian year-month-day and full lunar year-month-day above its 宜/忌 text. Almanac content is a separate subscription provider, with independent 宜 and 忌 controls; enabling/disabling it does not change lunar labels. Cards do not open the subscription management page.
- Calendar events in 月历＋日程 use the same 事件色卡 as the standalone 议程 view: the event color fills the rounded card, text uses the higher-contrast theme foreground, and title, time, and available location remain visible. Subscription cards use a neutral `colorSurfaceVariant` background, a `colorOnSurface` default icon/body foreground, and a rounded, low-elevation style; explicit category icon colors are retained only when they meet 3:1 contrast. Avoid the accent `colorSecondaryContainer` so icons stay distinct. The month-agenda selection and month chips use the theme's soft secondary-container state, with clear contrast in light and dark themes.
- When the user returns from another screen (settings, subscriptions, birthdays, shifts), the lunar labels, the month markers, and the day list are reloaded. The month, the selection, and the list position are kept.

## 10. Lifecycle

- The loader is created with the view and shut down when the view is destroyed. Results from a destroyed view are discarded.
- A new view reloads normally.
- View references are cleared when the view is destroyed. Touch and layout listeners and animations are removed.

## 11. Colour and AMOLED

- Use theme roles only (`colorSurface`, `colorSurfaceVariant`, `colorOnSurface`, and similar).
- Pure-black themes set `colorSurfaceContainer` to the background. Cards therefore use `colorSurfaceVariant` so they keep a visible level above the background.
- The black background (`colorBackgroundBlack`) applies to the Black theme, to Dark with pure black on, and to System with a dark system and pure black on. It also sets the window background. The rule is in `ThemeRules`.
- Theme changes apply on return. The month screen keeps the effective theme key from its creation. When the key differs in `onResume` (for example the pure black switch changed in settings), the screen is recreated once. The month state (browse month, selection, expand state, list position) is kept.
- In 月历＋日程, the Toolbar's `colorSurfaceContainer` continues across the weekday row, month grid, and month-chip strip. The selected-day schedule/list keeps its separate `month_agenda_schedule_background_color`; do not paint it with the Toolbar surface. Pure-black AMOLED mode keeps both surfaces black.

## 12. Round scope limits (not permanent)

- Not in this round: Material upgrade, Expressive, Compose, native libraries, targetSdk changes, holiday data, todo data, and the legacy dialog refactor.
- Classic view behaviour, mini-month clicks, and external Intents must not change.

## 13. Settings sub-pages

- Settings sub-pages follow `docs/design/settings-md3-contract.md`: standard Material 3 on Material Components 1.12.0, with the lunar calendar subscreen as the sample. This does not change the month view rules above.
