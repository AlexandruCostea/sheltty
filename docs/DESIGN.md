# Sheltty design

## Brief
Sheltty should feel like a terminal you enjoy living in: one monospace font, thin square frames and a prompt that is always within reach. It is calm, dark and warm, easy on the eyes and almost free of motion, so the phone feels quiet. Words and glyphs do the work instead of icons and effects, and the pixel art hermit crab is the one playful touch.

## Design source
This file is the contract: screens never use a value that isn't listed here. The numbers live in `theme/LauncherDimens.kt`, `theme/LauncherTypography.kt`, `theme/LauncherSpacing.kt` and the files in [`themes/`](../themes/). Reference screens, when there are any, go in `docs/design/`.

## Color roles
There are six themes, all dark and warm: gruvbox (the default), everforest, kanagawa-dragon, espresso, matte-black and rose-pine. Each theme file sets these roles:

| Role | Used for |
| --- | --- |
| background | the screen, and behind title tabs |
| surface | the prompt, text fields, the `:config` file, disabled main buttons |
| foreground | main text |
| muted | secondary text |
| dim | shading only (a swatch, the crab's shell lines), never text |
| border | frame borders and dividers |
| accent | focus, the selected row's marker, matched letters, buttons |
| on-accent | text on accent |
| accent2 | command names, the stats header and labels |
| selection | behind a selected row or tab |
| good | done, applied, less screen time |
| warning | something missing, more screen time |
| critical | errors, remove and uninstall |

### Eye comfort
The Rust tests check these on every bundled palette:
- Body text sits between 7:1 and 12:1 against the background. `muted`, `accent`, `accent2`, `good`, `warning` and `critical` reach at least 4.5:1 on the background and the surface, and so does `on-accent` on `accent`.
- No pure white and no pure black.
- No saturated blue (hue 190 to 250°, saturation above 40%) except in `border` and `selection`.

There are no light themes.

## Layouts
| Window width | Widgets |
| --- | --- |
| Under 600 dp | 1 column |
| 600 to 839 dp | 2 columns |
| 840 dp and wider | 3 columns |

The status bar, the widgets and the prompt are stacked at every width, and the widgets scroll. With more than one column, widgets are dealt out in turn from the left. Frames keep the same padding and title tabs at every size.

From a font scale of 1.5, content that sits side by side stacks instead. Check screens at 360 dp wide with font scales 1.5 and 2.0.

## Type
- Family: JetBrains Mono Nerd Font (bundled, SIL OFL), Regular and Bold.
- Sizes follow the theme's `font_size`, 14 sp in every bundled theme: label is 2 less (12), body is the same (14), input is 2 more (16). Header, 9 more (23), is only the fallback for stock Material titles; no screen uses it.
- Label is for captions and stats lines, body for rows and text, input for the prompt, text fields and screen titles. Bold marks names and active items.
- Line height: 1.35 times the font size.

## Spacing, borders, corners, motion
- Spacing scale (dp): 4, 8, 12, 16, 24. Screen padding is 16. Frames sit 8 apart (the theme's `gap_dp`).
- Touch targets are at least 48 dp, except a frame's title tab.
- Borders are 1 dp in `border` (the theme's `border_dp`). A focused or selected frame's border is in `accent`.
- Corners are 0 dp by default. A theme's `corner_dp` can round them.
- The only motion is sliding between the pages of a full screen and its tab row. Nothing moves when the system animator duration scale is 0.

## Components
Pieces used by more than one screen or widget live in `ui/common/`; look there before writing a new one.

- **StatusBarRow:** at least 28 dp tall. Network on the left, clock in bold and date in the middle, battery on the right. Every screen starts with it.
- **ScreenFrame:** the shape of every full screen: status bar, title, subtitle, content, notice line, footer buttons.
- **NoticeLine:** `ok` and the text in `good`, or `!` and the text in `critical`. It sits above the prompt or the footer.
- **StatsBlock:** the crab (18 × 13 pixels at 7 dp) beside the phone's model in bold, a divider and `label value` lines. The header and labels are in `accent2`, values in `foreground`, then a row of 8 swatches. The crab goes above the lines when there is no room beside them. A tap on it opens `:crab`.
- **CrabSprite:** shell layer, mood layer, then barnacles, drawn as square pixels in palette roles. Barnacles stack on any mood. One mood at a time, swapped without animation. Its content description names the shell and the mood, for example "Hermit crab in a whelk, eating".
- **EmptyHome:** with no widgets, the space above the prompt shows two centered `muted` lines: "no widgets yet" and "type :widgets to add one", with `:widgets` in `accent`.
- **TitledFrame:** a border with a title tab in `muted` around every widget, built in or another app's. Content is inset 12 dp. On home the tab ends in a pencil in `muted`, and a tap renames the widget in place: a 48 dp tall field on `surface` with an `accent` border, in the prompt's text style and as wide as the frame, which pushes the content down. While a name is edited on home, the prompt's box is hidden (notices and errors still show) and swipe up does not open search.
- **WidgetEditorScreen:** `:widgets` lists the widgets with ↑ ↓ × buttons, and the selected one opens its options inline: title, then rows with − and +, or the stats lines to show. A widget from another app also shows `drawn by`, and `reconfigure` when it has a setup screen.
- **WidgetPager:** `1–3 / 9` in `muted` with ↟ ↑ ↓ ↡ buttons, under a widget whose items don't fit its rows.
- **FolderItemsScreen:** the screen behind a folder's `+`: a filter field, then a `[x]` / `[ ]` row per app or shortcut, the ones picked at opening first.
- **AppWidgetFrame:** a TitledFrame around another app's widget, with an `app widget` tag in `muted` at the right end of the top border. The app draws the inside, with the theme's colors where it uses the system's. A widget not linked on this phone shows a `bind` button instead.
- **WidgetPicker:** a search field, the built-in widgets, then other apps' widgets grouped under their app's name. Each app row has the preview in a 96 × 56 dp frame, the widget's name, its default size in `muted`, and `+ add`. A note at the bottom explains Android's per-app permission.
- **UnavailableFrame:** the same frame as the working widget, with an `unavailable` tag in `warning`, one bold `warning` line starting with `!` naming what is missing and one `muted` line saying what to do. It has a button only when there is something to do here, such as `remove`.
- **ListRow:** `[ ]` in `muted` or `[x]` in `good`, then the item. Done items in `muted` and struck through. ↑ ↓ buttons show while reordering.
- **UsageBar:** the app name in a 104 dp column, a 10 dp tall bar in `accent` scaled to the top app, then the time and the number of opens in `muted`. At a large font the bar goes under them.
- **ConfigScreen:** `sheltty.toml` in the label size on `surface`, with line numbers in `muted`; tables in `accent` bold, keys in `accent2`, strings in `good`, numbers and booleans in `warning`, comments in `muted`. The line of an unknown key sits on `selection` with `?` beside its number, and the line of an error is in `critical` with `!`. An imported file that is not applied yet says so in `warning`, and `reading the file…` in `muted` stands in that place while a picked file is read, with `done` disabled. The footer is two rows: `export` and `import`, then `cancel` and `done`; `export` is hidden while importing, and each pair shares its row also at a large font.
- **PromptBar:** a box on `surface`, at least 48 dp tall, with the text and a block caret in `accent`. Its border is in `accent` during search. Empty, it says `apps or :command` in `muted`.
- **ResultRow:** 48 dp tall. The app name has its matched letters in `accent`. The selected row sits on `selection` with a `>` marker, and secondary text on it is in `foreground`. An app with N enabled shortcuts ends in `+N` in `accent`, bold, with the accessibility text "N shortcuts, hold to see them" and the long-click label "shortcuts and app actions". Shortcut rows have no `+N` and no `@` colouring.
- **BlankSearch:** search with nothing typed. The `muted` header `recent · N apps` and up to 8 recent apps and shortcuts, newest first (`no recent apps yet` when there are none), then the header `all · N apps · N commands`, every visible app from A to Z (the recent ones again), a divider and every command. The headers scroll with the rows.
- **AppActionList:** search after holding an app, or typing `<app>@`. The header `<app> · shortcuts` is `muted`. When the app has no shortcuts, a `muted` line `no shortcuts for <app> yet` sits above the rows. Rows are ResultRows: the app with `* default` (`*` in `accent`, shown only when nothing follows the `@`), then its shortcuts, a 1 dp `border` divider, and `other shortcuts…` (`add shortcuts…` when there are none), another divider, then `app info`, `uninstall` (in `critical`) and `hide` (in `muted`). The selection rules stay: the selected row sits on `selection` with `>`, and the held app stays selected while the text before `@` is its label.
- **EnabledShortcutRow:** an enabled shortcut on the `:shortcuts` screen: `›` in a small frame, its label, its app in `muted`, and × to turn it off.
- **ThemeSwatchRow:** the theme's name and a one-word note, plus 8 color chips. The active theme is marked with `*` and sits on `selection`.
- **ItemsHeader:** a summary and its buttons, an optional second line right under the summary, and 16 dp below it.
- **DoneButton:** filled in `accent`, the full width of the footer, or its share of a row beside another button. Disabled: `muted` text on `surface` with a `border` border, and it ignores taps.
- **ConfirmDialog:** a `background` box with a `border` frame and no elevation: a title, the message (it scrolls when it doesn't fit), then `cancel` and the confirm button, which stay visible. Lines naming a loss are in `warning` and start with `!`. Back or a tap outside dismisses it.
- **Tab row:** in the full screens of lists, folders and screen time, the row moves only as far as needed to show the active tab, with a 24 dp peek on each side. The active tab has a `*`, an `accent` border and `selection` behind it. Lists show their count of open items.
- **ScreenTimeScreen:** one swipeable page per day with tabs without counts (`today`, `yesterday`, then the date), today last; each has the total and unlocks with the change line under them, then a scrolling list of UsageBars.

## Do and don't
- Do: use one monospace family and align to a character grid. Show every state with a glyph or word as well as a color (▲▼, `*`, `>`). Cut long names with an ellipsis or wrap them, never clip.
- Do: center a "nothing here" message on full screens and pickers, and left-align it inside a widget frame or where it explains one section of a longer screen or of search results.
- Don't: use shadows, gradients, blur, pill buttons or Material elevation, hardcode colors in screens, or set text in `dim`.
