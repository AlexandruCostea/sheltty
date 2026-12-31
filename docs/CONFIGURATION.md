# Configuration reference

Every setting, command and text format in Sheltty. For how it works inside, see [ARCHITECTURE.md](ARCHITECTURE.md).

- [Commands](#commands)
- [sheltty.toml](#shelttytoml)
- [List items](#list-items)
- [Theme files](#theme-files)
- [The crab](#the-crab)

## Commands

Type them in the prompt. A name is not case sensitive.

| Command | What it does |
| --- | --- |
| `:crab` | Shows the crab, its moods and what triggers them |
| `:shortcuts` | Turns app shortcuts on or off. All are off at first |
| `:widgets` | Adds, removes, orders and changes the widgets on home |
| `:settings` | System bar, hidden apps and links to Android's settings |
| `:config` | Shows `sheltty.toml`, read-only. `export` saves a copy where you choose. `import` loads one, and nothing changes until you tap `done` |
| `:theme` | Opens the theme picker. A tap switches theme at once |
| `:reload` | Reads `sheltty.toml` again and refreshes the widgets |
| `:about` | Version, source code and licenses |
| `:privacy` | The privacy policy |

`<app>@` shows one app's shortcuts and actions, the same as holding the app. Text after the `@` filters its shortcuts.

## sheltty.toml

The home screen is described by this one file. The app's screens edit it for you and keep your comments. To edit it by hand, export it, change it and import it again.

```toml
[status_bar]
keep_system_bar = false

[theme]
name = "everforest"

[[widget]]
type = "stats"
stats = ["os", "uptime", "battery"]

[[widget]]
type = "list"
title = "shopping"
rows = 5
```

An empty file is valid. An unknown key is kept, and `:config` marks its line. A wrong value is refused with its line number, and the last good configuration stays in use.

| Key | Values | Default |
| --- | --- | --- |
| `status_bar.keep_system_bar` | `true` keeps Android's own status bar on screen | `false` |
| `theme.name` | a bundled theme: `gruvbox`, `everforest`, `kanagawa-dragon`, `espresso`, `matte-black`, `rose-pine` | `gruvbox` |

### Widgets

Each `[[widget]]` is one frame on home, in the order of the file.

| Key | Used by | Values | Default |
| --- | --- | --- | --- |
| `type` | all, required | `stats`, `list`, `screen-time`, `folder`, `app` | |
| `title` | all | the text on the frame | a name based on the type or its content |
| `rows` | all but `stats` | 1 to 12: items per page, or the height of an `app` widget in steps of 56 dp | 3 |
| `stats` | `stats` | any of `os`, `kernel`, `uptime`, `battery`, `memory`, `storage`, `apps`, `theme`, in the order to show them | all but `kernel` |
| `items` | `folder` | ids of apps and shortcuts | empty |
| `provider` | `app`, required | the other app's widget, as `package/class` | |
| `key` | `list`, `app` | links the widget to its saved data. Sheltty writes it | `list-1`, or `<provider>-1` for an `app` |

An id in `items` is `package/activity#profile` for an app and `package/shortcut#profile` for a shortcut. Picking them on the phone is easier than typing them.

**Leave `key` as it is, even though it is readable.** It ties a list to its items and an app widget to its setup. An import that no longer has a list's key deletes that list's items, and an app widget whose key is gone loses its setup. Sheltty warns you first. Export only holds `sheltty.toml`, not the items in your lists.

## List items

An item is plain text that is open or done. Nothing you type in it has a special meaning. Done items are crossed out and move to the bottom, and `clear` deletes them.

## Theme files

Themes are the `.toml` files in [`themes/`](../themes/), bundled when the app is built. They can't be added on the phone.

```toml
name = "example"

[colors]
background = "#282828"
surface    = "#1d2021"
foreground = "#d4be98"
muted      = "#b2a38d"
dim        = "#5a524c"
border     = "#45403d"
accent     = "#d8a657"
accent2    = "#89b482"
selection  = "#3c3836"
good       = "#a9b665"
warning    = "#e78a4e"
critical   = "#ea6962"

[style]
font_size   = 14
border_dp   = 1
corner_dp   = 0
gap_dp      = 8
shell       = "whelk"

[crab]
s = "foreground"
```

Everything above is required, except the `[crab]` part. A color role called `on_accent`, for text on `accent`, can be added; without it, that text uses `background`.

| `[style]` key | Values |
| --- | --- |
| `font_size` | 10 to 24 |
| `border_dp`, `corner_dp`, `gap_dp` | whole numbers from 0 |
| `shell` | `whelk`, `acorn`, `conch`, `cup`, `bottlecap`, `pinecone` |

`[crab]` recolors the crab: a pixel letter from the table below, then a color role.

To add a theme: copy a file in `themes/` and change it, add its license to [`themes/NOTICE.md`](../themes/NOTICE.md) if it is based on another palette, give it a label in `themeFlavorLabel` (`ThemePickerScreen.kt`), and run `make build`. The tests check its colors against the eye-comfort rules in [DESIGN.md](DESIGN.md#eye-comfort).

## The crab

Its mood is the first match from the top:

| Mood | When |
| --- | --- |
| asleep | from 23:00 to 7:00, or Do Not Disturb is on |
| hiding | no network |
| hot | battery over 40 °C |
| tired | battery under 15% and not charging |
| eating | charging |
| idle | anything else |

After 7 days without a restart it also gets barnacles.

It is drawn from the text layers in [`sprites/crab/`](../sprites/crab/), 18 × 13 characters each, stacked shell, mood, barnacles. One letter is one pixel and `.` is empty:

| Letter | Pixel | Color |
| --- | --- | --- |
| `s` | shell | `accent` |
| `d` | shell lines | `dim` |
| `h` | highlight | `foreground` |
| `r` | crab | `critical` |
| `o` | claw | `warning` |
| `e` | eyes | `foreground` |
| `p` | pupils | `background` |
| `z` | sleep | `muted` |
| `w` | sweat | `foreground` |
| `g` | food | `good` |
| `n` | barnacles | `muted` |
