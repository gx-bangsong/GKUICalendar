# Standalone agenda view contract

Status: visual and behaviour decisions for the standalone 议程 view and its shared event cards.

## Event grouping and date column

- Events remain in chronological day groups. The localized abbreviated weekday sits above the day number.
- The date column appears only beside the first event of each day. Later event cards stay aligned without repeating the date.
- On phones the date column is 44dp wide; the weekday is one line. Tablet sizing remains defined by `values-sw600dp`.
- The existing selected-day highlight and event navigation behaviour are unchanged.

## Event cards

- Calendar events use an 事件色卡: a rounded card filled with the event's calendar color, with a theme foreground chosen for contrast.
- The same card corner radius is shared with 月历＋日程. No separate color bar, dot, or timeline line is shown.
- Keep title, time, and location when present. All-day events remain compact; invited and declined states, cancelled-title strike-through, and selection outlines retain their existing meanings.
- Subscription cards in 月历＋日程 are not event cards and keep their surface-colored style.

## Verification target

- The agenda list opens and groups events by day without date-column jumps.
- Phone and tablet layouts use their own date-column dimensions.
- Light, dark, and black themes keep card text legible against event colors.
