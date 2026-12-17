# Large-screen calendar contract

## Scope and activation

- Large-screen mode follows the current app window width, not device model or orientation: `screenWidthDp >= 600`.
- Resizing across the breakpoint switches between compact and large layouts. Narrow windows use the existing compact presentation.
- The large-screen layout contains no wallpaper, illustration, or decorative background image. Use existing theme surfaces and event colors.

## Navigation bar

- A compact, single-selection segmented control switches among Agenda, Day, Week, and Month.
- The current date range is the Toolbar title; visible previous/next-period and Today actions remain available. Existing drawer navigation continues to work and stays synchronized with the selected segment.
- Week and Day use a time grid in the main pane. The selected event's details appear in a neighboring pane; an unobtrusive prompt is shown before an event is selected.
- Standalone Agenda keeps its event-list and event-detail split behavior on wide windows.
- The large-screen sidebar mini-month keeps its compact size and tap-to-navigate behavior, but follows the same month-grid visual language: themed surface, subdued weekday labels, a filled rounded selected-day marker, and an outlined today marker. Do not use the legacy selected-week band, weekend-specific red/blue text, or hard-coded light colors. Lunar rows and event dots remain exclusive to the main month grid where there is room.

## Month

- On large windows, Month always uses the month-grid plus selected-day agenda, regardless of the saved compact-device month-layout preference.
- The month grid and its existing month chips occupy the left side; only the selected date's event cards or empty state appear on the right. The selected date remains the same civil date when switching views.
- The month preference remains stored and continues to control compact-window Month presentation.

## Layout and behavior

- Two-pane proportions adapt to the available window width. Day/Week put the event-detail pane before the time grid; Month keeps the month grid before the selected-day agenda.
- Selecting an event updates the detail pane without replacing the time grid. Changing the selected calendar mode removes the prior detail pane and synchronizes the selected segment.
- Date navigation and Today continue to update the active view through `CalendarController`; no interaction switches into a different mode unexpectedly.
- Pure-black and other theme modes remain surface-driven; panels and cards must not introduce hard-coded white backgrounds.
