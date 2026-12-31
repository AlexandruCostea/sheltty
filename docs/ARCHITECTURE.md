# Sheltty: how it works

This document explains the technical side of Sheltty: what the app does, what it is built with, how Kotlin and Rust talk to each other, and what each directory holds.

Related files: [README](../README.md) (building), [CONFIGURATION.md](CONFIGURATION.md) (every command, setting and file format), [DESIGN.md](DESIGN.md) (look and components).

## Contents

1. [App overview](#1-app-overview)
2. [Tech stack](#2-tech-stack)
3. [The Rust bindings](#3-the-rust-bindings)
4. [Architecture at a glance](#4-architecture-at-a-glance)
5. [Rust core, from the models up](#5-rust-core-from-the-models-up)
6. [Kotlin app, from the platform to the UI](#6-kotlin-app-from-the-platform-to-the-ui)
7. [Walkthroughs](#7-walkthroughs)
8. [Repository directories](#8-repository-directories)
9. [Build and tests](#9-build-and-tests)

---

## 1. App overview

### What it is

Sheltty is an Android home app (a launcher) that looks like a terminal. The home screen is a list of framed widgets with a prompt under it. You open apps by typing their name, and you reach the app's own screens by typing commands such as `:widgets`. A pixel-art hermit crab next to the system stats changes mood with the state of the phone.

It has no internet permission, no account and no analytics.

### What the user sees

| Part | What it does |
| --- | --- |
| Status bar row | Clock, date, network and battery, drawn by Sheltty. Android's own status bar is hidden unless `keep_system_bar` is on. |
| Widgets | `stats` (system info and the crab), `list` (to-do or shopping list), `screen-time`, `folder` (apps and app shortcuts) and `app` (a widget from another app). |
| Prompt | Fuzzy search over apps, enabled app shortcuts and commands. Tap it, swipe up, or type on a hardware keyboard. |
| App mode | Hold an app, or type `<app>@`, to see its shortcuts plus app info, uninstall and hide. |

The commands are `:crab`, `:shortcuts`, `:widgets`, `:settings`, `:config`, `:theme`, `:reload`, `:about` and `:privacy`. None of them takes an argument: the rest is done with the buttons on their screens.

Widgets are laid out in 1 column below 600 dp of width, 2 columns from 600 dp and 3 from 840 dp.

### How it fits into Android as a launcher

Android treats an app as a launcher when one of its activities declares the `HOME` category. When the user presses Home, Android starts the activity of the chosen home app. Sheltty has three activities:

| Activity | Manifest entry | Role |
| --- | --- | --- |
| `MainActivity` | `MAIN` + `HOME`, and `MAIN` + `LAUNCHER` for its app icon, `singleTask` | The home screen. Sheltty leaves itself out of its own app list. Pressing Home while it is running calls `onNewIntent`, which closes any open screen, clears the search and scrolls to the top. |
| `SecondaryHomeActivity` | `MAIN` + `SECONDARY_HOME`, `singleTop` | The same screen on an external display. It is an empty subclass of `MainActivity`. |
| `PinItemActivity` | `CONFIRM_PIN_SHORTCUT`, `CONFIRM_PIN_APPWIDGET` | Handles "add to home screen" requests from other apps. It is transparent and closes at once. |

These Android services do the launcher work:

| Android API | Used for |
| --- | --- |
| `LauncherApps` | Listing and starting apps of every profile (personal and work), app info, and reading, pinning and starting app shortcuts. Its callback reports installs and removals. |
| `AppWidgetHost`, `AppWidgetManager` | Showing widgets that belong to other apps. |
| `UsageStatsManager` | Screen time, only after the user turns on usage access. |
| `RoleManager` | The "default home app" link in `:settings`. |

Android only gives app shortcuts to the current default home app. Until Sheltty is the default, shortcuts are missing and the app shows a warning.

Permissions:

| Permission | Why |
| --- | --- |
| `REQUEST_DELETE_PACKAGES` | The `uninstall` action. Android still asks the user. |
| `ACCESS_NETWORK_STATE` | Shows wifi, mobile data, ethernet or offline. |
| `BIND_APPWIDGET` | Hosting widgets. When Android does not allow a silent bind, Sheltty shows the system dialog. |
| `PACKAGE_USAGE_STATS` | Screen time. The user grants it in Android's settings. |

`make checkManifest` fails if a release build asks for anything outside the allowed list. The launcher never builds or runs shell commands, despite its look.

### Where data is stored

There is no database. Everything is in the app's private storage, in plain text files and two small preference stores.

| Data | Location | Format | In cloud backup |
| --- | --- | --- | --- |
| Configuration: theme, status bar, widgets | `files/sheltty.toml` | TOML | yes |
| Items of each list widget | `files/lists/<key>.txt` | Text, one item per line: `- ` for open, `x ` for done | yes |
| Hidden apps, enabled shortcuts, widget bindings | `files/datastore/sheltty.preferences_pb` | Preferences DataStore | yes |
| How often and when each app was opened | `files/datastore/launch_history.preferences_pb` | Preferences DataStore | **no** |
| Current screen, query and prompt mode | Android saved instance state | three strings | no |

Bundled with the app and read-only: the default `sheltty.toml`, the themes, the crab's layers, the privacy policy and the license texts. They are assets inside the APK.

Points to know:

- **`sheltty.toml` is the source of truth for the home screen.** The widget editor, theme picker and settings all edit this file. Comments and unknown keys survive the edits. The file does not exist until the first change; until then the bundled default is used.
- **`key` links the file to data outside it.** `list` and `app` widgets get a readable key: `list-1`, or the provider and a number, such as `com.example/com.example.Clock-1`. The provider is part of it so that an imported file never shows another app's widget. For a list it names the text file. For an app widget it points to the Android widget id stored in DataStore, because that id only means something on one device.
- **File writes are atomic.** Text goes to a temporary file, is synced to disk, then renamed over the old one. A crash leaves either the old or the new version.
- **Screen time is never stored.** It is worked out from Android's own events each time.
- **Launch history is left out of cloud backup** by `res/xml/data_extraction_rules.xml`, which is why it has its own store. A direct phone-to-phone transfer can still include it.

---

## 2. Tech stack

### App

| Tool or library | Version | What it does here |
| --- | --- | --- |
| Kotlin | 2.5.0 | All Android code |
| Jetpack Compose (BOM) | 2026.12.00 | The whole UI: `ui`, `foundation`, `material3` |
| Activity Compose | 1.13.0 | Hosts Compose in an activity. Also brings in ViewModel, lifecycle and saved state |
| DataStore Preferences | 1.3.0 | The two preference stores |
| Kotlin coroutines and Flow | 1.9.0 (tests use 1.11.0) | Background work and streams of state |
| JNA | 5.19.1 | Lets Kotlin call the native Rust library |

Compose describes the UI as functions of state: when the state changes, the affected functions run again. Flow is a stream of values over time. Sheltty joins the two: repositories expose Flows, view models combine them into one state object, and Compose draws it.

There is no dependency injection library, navigation library, database or mocking library.

### Rust core

| Crate | Version | What it does here |
| --- | --- | --- |
| `uniffi` | 0.33.0 | Generates the bridge between Rust and Kotlin |
| `nucleo-matcher` | 0.3.1 | Fuzzy matching and scoring for search |
| `toml` | 1.2.3 | Reads `sheltty.toml` and themes, with the position of each value for error messages |
| `toml_edit` | 0.25.22 | Edits `sheltty.toml` without losing comments or spacing |
| `thiserror` | 2.0.21 | Defines the error type |

### Build and checks

| Tool | Version | What it does here |
| --- | --- | --- |
| Gradle | 9.9.4 | Builds the app and runs Cargo |
| Android Gradle Plugin | 9.5.3 | Android builds: compile SDK 37.2, target SDK 37, min SDK 31 (Android 12) |
| R8 | 9.6.3 | Shrinks release builds. Pinned because the bundled version did not give identical builds |
| Rust toolchain | 1.100.1, edition 2024 | Pinned in `rust/rust-toolchain.toml` |
| Android NDK | 28.2.13676358 | Linker and system libraries for the Rust build |
| `cargo-ndk` | 4.1.2 | Runs Cargo with the right NDK settings for each processor type |
| `cargo-llvm-cov` | 0.9.4 | Rust tests with line coverage |
| Kover | 0.9.11 | Kotlin line coverage |
| ktlint plugin, clippy, rustfmt, Android lint | | Style and static checks |
| `cargo-about` | 0.9.3 | Writes the license notices of the Rust crates |

---

## 3. The Rust bindings

### Why there is a Rust part

The Rust core holds logic that needs no Android: search ranking, parsing and editing the config, themes, lists, stats text and the crab. It takes plain data and returns plain data. It has no Android APIs, reads no files, starts no threads and keeps no state between calls.

### The pieces

Android can load native libraries (`.so` files), but Kotlin and Rust do not share memory layouts, strings or errors. Three pieces close the gap:

1. **UniFFI** (a Rust library and a code generator) produces matching glue on both sides from annotations in the Rust code.
2. **The native library**, `libsheltty_core.so`, holds the compiled Rust code plus UniFFI's C-style entry points.
3. **JNA** (Java Native Access) loads that library and connects Kotlin `external fun` declarations to its entry points. No C or JNI code is written by hand.

```text
 Kotlin repository
      |  searchAppsAndCommands(entries, ...)          ordinary Kotlin call
      v
 generated Kotlin  (package ...sheltty.core)
      |  lower: write the arguments into byte buffers
      v
 JNA  ---------------------------------------->  libsheltty_core.so
                                                      |  UniFFI scaffolding
                                                      |  lift: bytes -> Rust values
                                                      v
                                                 api::search_apps_and_commands()  ->  services::search_service
      ^                                               |
      |  lift: read the result, free the buffer       |  lower: result -> bytes
      +-----------------------------------------------+
```

### What is written in Rust

Everything is declared in the Rust source with macros. There is no separate interface file.

```rust
// lib.rs: sets up UniFFI for the crate
uniffi::setup_scaffolding!();

// models/search.rs: a struct that can cross the border
#[derive(uniffi::Record)]
pub struct SearchEntry { pub id: String, pub label: String, /* ... */ }

// api/search.rs: a function Kotlin can call
#[uniffi::export]
pub fn search_apps_and_commands(apps: Vec<SearchEntry>, commands: Vec<String>, query: String, max_entries: u32)
    -> SearchResults { search_service::search_apps_and_commands(&apps, &commands, &query, max_entries) }

// api/error.rs: an error that becomes a Kotlin exception
#[derive(Debug, thiserror::Error, uniffi::Error)]
pub enum CoreError { /* InvalidTheme, InvalidSprite, InvalidConfig, InvalidList */ }
```

`rust/sheltty-core/uniffi.toml` sets the Kotlin package of the generated code: `io.github.alexandrucostea.sheltty.core`.

### How types map

| Rust | Kotlin |
| --- | --- |
| `String` | `String` |
| `u8`, `u32`, `u64`, `i32` | `UByte`, `UInt`, `ULong`, `Int` |
| `bool` | `Boolean` |
| `Vec<T>` | `List<T>` |
| `Option<T>` | `T?` |
| struct with `uniffi::Record` | `data class` |
| enum without fields | `enum class` (`ScreenTime` becomes `SCREEN_TIME`) |
| enum with fields, such as `Command` | `sealed class` |
| `Result<T, CoreError>` | returns `T`, throws `CoreException` |
| `parse_config` | `parseConfig` |

### How the bindings are generated

Two Gradle tasks, written in `buildSrc/` and set up in `app/build.gradle.kts`, run before every build (`preBuild` depends on both). Gradle skips them when no Rust input changed.

1. **`buildRustAndroid`** runs `cargo ndk --platform 31 -t arm64-v8a -t x86_64 build --release -p sheltty-core`. It writes one `.so` per processor type to `app/build/rustJniLibs/`: `arm64-v8a` for phones and `x86_64` for emulators and some tablets. It also removes build machine paths from the libraries, so two machines can produce the same file.
2. **`generateUniffiKotlin`** builds the core for the computer doing the build, then runs the small `uniffi-bindgen` program on it. The macros stored a description of every exported item inside the library; the program reads it (UniFFI calls this library mode) and writes one Kotlin file to `app/build/generated/uniffi/kotlin/`.

Both folders are added to the app's source sets. **They are generated: never edit or commit them.** The host library from step 2 is used again by the Kotlin unit tests.

### What happens during a call

Taking `searchAppsAndCommands(...)`:

1. Kotlin calls the generated function `searchAppsAndCommands`.
2. Simple numbers are passed directly. Strings, lists and records are **lowered**: each generated `FfiConverter` writes its fields one after the other into a `RustBuffer`, a block of memory allocated by Rust.
3. JNA calls the entry point `uniffi_sheltty_core_fn_func_search_apps_and_commands`.
4. The UniFFI code in Rust **lifts** the bytes back into Rust values, takes over the argument buffers, and calls the real function.
5. The result goes back the same way. Kotlin reads it into data classes, then frees the buffer.

So all data is **copied** both ways. Nothing is shared, and there are no Rust objects for Kotlin to close. The price is that each call costs something, which leads to the rules below.

### Errors and panics

Each call also carries a status that Rust fills in only when something goes wrong:

| Status | Meaning | In Kotlin |
| --- | --- | --- |
| 0 | Success | the return value |
| 1 | The function returned `Err(CoreError)` | `CoreException.InvalidConfig(line, reason)` and so on |
| 2 | The Rust code panicked | `InternalException` |

UniFFI catches panics, which is why `panic` stays at `unwind` in `rust/Cargo.toml`. A panic would still be a bug: exported code must not use `unwrap()`, `expect()` or `panic!`.

UniFFI builds the Kotlin exception's `message` from its fields (`line=3, reason=...`), not from the `#[error("...")]` text in Rust. Use the `reason` and `line` fields when showing an error.

### Safety check at startup

The first time the bindings are used, they load the library and compare a UniFFI version number and a checksum for every function. If the Kotlin file and the `.so` come from different versions of the Rust code, the app stops with "UniFFI API checksum mismatch" instead of misreading memory. A clean rebuild fixes it.

### Rules for using the bridge

- **One big call, not many small ones.** Send the whole app list to `searchAppsAndCommands` once. Never call Rust per row or from a composable.
- **Never on the main thread.** Calls block until done. Repositories wrap them in `withContext(Dispatchers.Default)`.
- **Only `api/` exports functions**, and those functions only delegate.
- **Text positions are counted in characters, not in Kotlin's UTF-16 units.** An emoji is one character in Rust and two units in Kotlin. `state/StyledRange.kt` converts the config positions; the result list handles search matches.
- **Keep rules for R8.** The bindings are reached only through JNA, so R8 would see them as unused; `app/proguard-rules.pro` keeps `com.sun.jna.**` and the generated `core` package.

### Adding a function

1. Add any new types to `models/` with `uniffi::Record` or `uniffi::Enum`.
2. Write the logic in `services/`, with tests in `rust/sheltty-core/tests/services/`.
3. Export a thin wrapper in `api/` with `#[uniffi::export]`, and list it in `api/mod.rs`.
4. Run `cargo test` in `rust/`, then any Gradle build. The Kotlin function appears in the `core` package.
5. Call it from a repository in `data/`, off the main thread.

---

## 4. Architecture at a glance

```text
 MainActivity   lifecycle and wiring
      |
      v
 ui/          Compose screens. Draw state, report taps.
   ^  state          |  callbacks
   |                 v
 state/       View models. Combine data into UI state, handle actions.
   ^  Flow           |  suspend calls
   |                 v
   |          domain/     Steps that join several repositories.
   |                 |
   |                 v
 data/        Repositories. Own the data and its rules.
   |     \
   |      \---->  core/ (generated)  ---->  Rust: api -> services -> validators, utils
   |  interfaces                                   (all of them use models)
   v
 platform/    Android adapters: apps, widgets, files, usage, system.
```

Imports only point down. `ui/` uses `state/`, `theme/` and value types from `data/` and `domain/`, never `platform/`, a repository or a `domain/` step. `state/` uses `domain/` and `data/`, `domain/` uses `data/`, and `data/` uses nothing above it. `theme/` uses no other layer. All may use `core/`. `platform/` implements the interfaces and wires things up, so it also imports `ui/` for the two widget interfaces, the callback groups and widget names. `MainActivity` sees everything.

- **State flows up, actions flow down.** Screens never change data directly.
- **State and events.** What a screen shows is state, a `StateFlow` in a view model. What the activity must do once, such as opening a file picker or a system page, is an event: `HomeEffect`, `SettingsEffect` and `ConfigEffect`, sent through `oneShotEventFlow`. Notices are events too, on the `NoticeBus`. The add-widget step is state, not an event, because it must survive the activity being recreated.
- **Messages are data.** `state/` returns a `UserMessage`, such as `CouldNotOpen(label)`, and `ui/common/UserMessageText.kt` words it from `strings.xml`.
- **`data/` does not call Android system services.** It declares interfaces such as `AppSource`, `SystemSource` and `WidgetHost`, and `platform/` implements them. Tests use fakes instead. DataStore, an AndroidX library, is the one Android-side dependency.
- **Objects are wired by hand.** `platform/AppContainer` creates the repositories and adapters once per process. `ViewModelFactories.kt` builds view models from it, so an activity on a second display shares the same data. Pin requests use it too, so a pinned widget shows up on the home screen without a reload.
- **Work stops when nobody is looking.** The screens and `MainActivity` collect state only while the activity is started, and the flows behind it use `WhileSubscribed(0)`. The stats timer does not run in the background.

---

## 5. Rust core, from the models up

Path: `rust/sheltty-core/src/`. Calls go `api` → `services` → `validators` and `utils`. All of them use `models`.

### `models/`: the data shapes

Plain structs and enums, most of which cross to Kotlin.

| File | Main types |
| --- | --- |
| `config.rs` | `Config`, `StatusBarConfig`, `ThemeConfig`, `ConfigValue`, `UnknownKey` |
| `widget.rs` | `WidgetConfig`, `WidgetKind`, `StatKey` and the widget defaults |
| `config_highlight.rs` | `HighlightedConfigLine`, `ConfigHighlightSpan`, `ConfigHighlightKind`: the colours of the `:config` screen |
| `search.rs` | `SearchEntry` (input), `MatchedEntry`, `MatchedCommand`, `SearchResults` |
| `list.rs` | `ListItem`: its line, its text and whether it is done |
| `theme.rs` | `Theme`: 13 colours, a style and crab colour overrides |
| `crab.rs` | `CrabStateInput`, `CrabMood`, `CrabState`, `CrabPixelKind`, `Sprite` |
| `stats.rs` | `RawStats` (raw numbers), `FormattedStats` (ready text) |
| `command.rs` | `Command`, one variant per `:command` |

`ConfigIssue` and `ListIssue` are internal: a line number and a reason, turned into `CoreError` in `api/error.rs`.

### `utils/`: small helpers

`bytes` (GiB text), `text` (byte offset to line number) and `uptime` (`3d 4h 12m`).

### `validators/`: checking single values

`config_validator` and `theme_validator` check the type and range of one value and give a readable reason, such as `widget[0].rows: expected an integer from 1 to 12`.

### `services/`: the logic

| Service | What it does |
| --- | --- |
| `config_service` | Parses `sheltty.toml`. Fills in defaults, and lists unknown keys with their line instead of failing. |
| `config_edit_service` | Adds, removes, moves and changes widgets or single values, keeping comments. It also creates the widget keys. The result is parsed again before it is returned, so an edit can't produce a broken file. |
| `config_highlight_service` | Splits each line into coloured parts for the `:config` screen, and marks lines with unknown keys. |
| `search_service` | Ranks apps, shortcuts and commands. The score is the fuzzy match plus a small bonus for apps opened often, worth at most about one matched letter. An empty query gives recent entries, then everything. A query starting with `:` only matches commands. |
| `list_service` | Reads and edits lists: add, tick, swap and clear done items. The text of an item is never interpreted. Untouched lines keep their exact bytes. |
| `theme_service` | Parses a theme. Every colour and style value is required, except `on_accent`, which falls back to `background`. `[crab]` is optional. |
| `crab_state_service` | Picks the crab's mood (first match wins: asleep, hiding, hot, tired, eating, idle). Seven days of uptime add barnacles. |
| `crab_sprite_service` | Stacks text layers into one sprite. |
| `stats_service` | Turns raw numbers into the lines of the system info widget. |
| `command_service` | Parses a line starting with `:` into a `Command`. |

### `api/`: the exported functions

| File | Functions |
| --- | --- |
| `config.rs` | `parse_config`, `add_widget`, `remove_widget`, `move_widget`, `update_widget`, `set_config_value`, `add_missing_widget_keys`, `highlight_config` |
| `list.rs` | `parse_list_items`, `add_list_item`, `toggle_list_item_done`, `swap_list_lines`, `remove_done_list_items` |
| `search.rs` | `search_apps_and_commands` |
| `theme.rs` | `parse_theme` |
| `crab.rs` | `choose_crab_state`, `stack_layers_into_sprite`, `stack_layer_sets_into_sprites` |
| `stats.rs` | `format_stats` |
| `command.rs` | `parse_command` |
| `error.rs` | `CoreError` |

Editing functions take the whole text and return the new text. Kotlin reads and writes the files.

---

## 6. Kotlin app, from the platform to the UI

Path: `app/src/main/java/io/github/alexandrucostea/sheltty/`.

### `platform/`: Android adapters

Thin classes that call Android, and the helpers that need an activity or a `Context`.

| File | Role |
| --- | --- |
| `AppContainer`, `ViewModelFactories` | The process-wide objects, and the view models built from them |
| `AndroidAppSource`, `AndroidShortcutSource` | Apps and shortcuts of every profile through `LauncherApps` |
| `LauncherAppsEvents`, `LauncherAppsQueries` | `LauncherApps` callbacks as a Flow, and queries Android may refuse |
| `AndroidConfigSource`, `AndroidListFileSource`, `AtomicFileWriter` | The config and list files, with atomic writes |
| `AssetReader`, `AssetThemeSource` | What ships in the APK: crab layers, about texts, version name and themes |
| `AndroidDocumentSource` | Files the user picks for export and import |
| `AndroidSystemSource`, `DeviceClock` | Battery, network, memory, storage, uptime, Do Not Disturb, and the phone's clock |
| `AndroidUsageSource` | Usage events and the usage access page |
| `AndroidWidgetProviderSource`, `AndroidWidgetPreviews`, `WidgetProviderInfoCache` | Installed widget providers, their previews, and Android's details about each provider, kept for reuse |
| `AndroidWidgetHost`, `HostedWidgetViewsAdapter`, `HostedViewOwners` | The one widget host (ids, binding, views, sizes, colours), one activity's view of it, and which activity holds each widget's view |
| `AddWidgetStepHandler` | Opens the bind dialog or setup screen that adding a widget needs, and posts the result |
| `PinRequestHandler` | Accepts another app's request to pin a shortcut or a widget |
| `SystemScreenLauncher` | System settings, the source code page and the file pickers |
| `HardwareKeyMapper`, `StatusBarVisibility` | Keys to prompt actions, and showing or hiding Android's status bar |
| `ActionGroups` | Builds the groups of callbacks the screens take from the view models |
| `PinItemActivity`, `SecondaryHomeActivity` | The two extra activities from section 1 |
| `LastUsedDisplay` | Remembers the display last used, so apps open there |
| `ShelttyDataStore` | Creates the two DataStore files |

### `data/`: repositories

| Directory | Role |
| --- | --- |
| `config/` | `ConfigRepository` owns `sheltty.toml`: the file is read and written only through it, one operation at a time. On an error it keeps the last good config. `ConfigHighlighter` colours the file. |
| `apps/` | `AppsRepository` joins the app list with launch counts and hidden apps, and runs the search. `LaunchHistory` stores the counts and `HiddenApps` the hidden ones. An app id is `package/activity#profile`. |
| `shortcuts/` | Enabled app shortcuts. They are off until the user enables them. `AppShortcutIndex` groups them by app. |
| `lists/` | `ListsRepository`: the items of every list, and clean-up of files no widget owns. |
| `widgets/` | `WidgetBindings` links a widget key to an Android widget id. `WidgetCatalogRepository` searches providers and the built-in widgets' names. |
| `usage/` | `ForegroundSessions` turns raw events into sessions, `AppVisitCounter` counts opens and `ScreenTimeCalculator` joins them into days. This logic is in Kotlin, not Rust. |
| `system/` | `StatsRepository` (every 5 seconds and on changes) and `StatusRepository` (also on each new minute). |
| `themes/` | `ThemeRepository` loads and switches themes. |
| `crab/` | Loads the crab's layers and caches the sprites. |
| `about/`, `commands/` | The bundled texts (split into blocks by `MarkdownBlockParser`), and command parsing through Rust. |
| Top level | `LabelOrder`, `LabelSearch` and `PreferenceSets` are shared helpers. |

### `domain/`: steps across repositories

`widgets/AddWidgetFlow` adds or rebinds another app's widget step by step. `widgets/RemoveWidget` removes a widget entry and deletes its list or widget id. `config/ReloadConfigAndCleanUp` loads `sheltty.toml` and cleans up after it. `config/FindImportLosses` works out what an import would delete. Section 7 walks through `AddWidgetFlow` and `ReloadConfigAndCleanUp`.

### `state/`: view models

| Directory | Role |
| --- | --- |
| `home/` | `HomeViewModel` runs commands and actions. `HomeUiStateProducer` combines the home data into `HomeUiState`, with the stats and crab sprite from `HomeStatsWithSpriteProducer`. `ThemeStateProducer` loads the theme and its crab sprites. `HomeLayout` picks the column count. |
| `navigation/` | `Screen` lists every destination. `ScreenNavigator` holds the current one, and `ScreenSavedStateCodec` turns it into a string for saved state. |
| `prompt/` | `PromptController` holds the query, mode, selection and error. `PromptSearch` returns search results, or one app's actions (built by `AppActionRowsBuilder`). |
| `widgets/` | `WidgetUiStateProducer` turns config entries into `WidgetUiState` objects with their data. `WidgetEditorViewModel` is behind `:widgets` and the folder item picker, with `WidgetEditorRowsBuilder`. |
| `shortcuts/` | `ShortcutsViewModel`, and `ShortcutPickerOptionsBuilder` for its picker lists |
| `config/`, `themes/`, `settings/`, `usage/`, `about/` | One view model for each of those screens |
| Top level | `NoticeState` (short messages such as `theme: gruvbox`), `UserMessage`, `EventFlow` (one-time events), `UsageAccess` (opens the usage access page, or posts a notice when it can't) and `StyledRange` (text positions) |

Navigation is a `Screen` value in the state. `ShelttyApp` draws the matching screen. Back first closes an open picker (`MainActivity`), then goes through `HomeViewModel.goBack()`, where `ScreenNavigator` decides where it leads and search closes last.

### `theme/`: from theme file to design tokens

Turns the Rust `Theme` into Compose values: `LauncherPalette` (colours), `LauncherTypography` (JetBrains Mono text styles), `LauncherSpacing`, `LauncherShape` and the fixed sizes in `LauncherDimens`. `MaterialMapping` feeds the same colours to Material 3, `CrabPixelColors` colours the crab, and `WidgetColors` passes the palette to widgets from other apps.

### `ui/`: Compose screens

Only drawing and input. Screens read tokens through `LauncherTheme` and do not hardcode colours or sizes.

Screens take state and callbacks. A `*Route` composable next to a screen, such as `SettingsRoute`, collects its view model's state and passes its functions on. `ScreenChrome` carries the status bar and notice, `PromptActions` and `WidgetActions` group callbacks.

| Directory | Contents |
| --- | --- |
| Top level | `ShelttyApp` (picks the screen), `ScreenViewModels` and `ThemeErrorScreen` |
| `home/` | `HomeScreen`, its widget column, `StatsBlock`, `EmptyHome` and swipe up to search |
| `prompt/` | The prompt box (`PromptBar`), search results and app actions (`AppActionList`) |
| `crab/` | `CrabScreen` and `CrabSprite` |
| `common/` | Shared parts: `StatusBar`, `ScreenFrame`, `PagedScreen`, `TitledFrame`, buttons, rows, texts, dialogs and the search field. Look here before adding a component. |
| `widgets/` | One composable per widget type, the `:widgets` editor and the provider picker |
| `lists/`, `folders/`, `usage/` | Full-screen versions of those widgets |
| `config/`, `settings/`, `shortcuts/`, `themes/`, `about/` | The screens behind the commands |
| `theme/` | `ShelttyTheme`, which provides the tokens to everything below it |

### `MainActivity.kt`

The meeting point with Android, holding only lifecycle and wiring. It creates the view models, starts and stops the widget host with the activity, registers the result launchers, collects the home state (for drawing and for what only the activity can do) and the effects, and forwards keys, Back and Home presses. The work itself is in the `platform/` helpers above.

---

## 7. Walkthroughs

### Opening an app

1. The user types `ma`. `PromptBar` reports it, and `HomeViewModel.changeQuery` hands it to `PromptController`, which saves the query.
2. The search flow notices the change. `AppsRepository.searchAppsShortcutsAndCommands` sends all visible apps, enabled shortcuts and commands to Rust in one call, on a background thread.
3. Rust returns at most 20 ranked entries, plus the matching commands, with the positions of the matched letters. The result list draws them.
4. Enter opens the selected entry through `LauncherApps`.
5. On success the launch is counted in `LaunchHistory` and the search closes. If Enter came before the results caught up, the search runs again first, so an old result is never opened.

### Changing the theme

1. A tap in the `:theme` picker calls `ThemePickerViewModel.selectTheme`.
2. `ThemeRepository.selectTheme` checks that the theme exists and parses.
3. `ConfigRepository.setValueAtPath` asks Rust to change `theme.name` in the text, then writes the file.
4. The new config is emitted. `ThemeRepository.configuredTheme` loads the theme, `ThemeStateProducer` holds it, `HomeUiStateProducer` puts it into `HomeUiState`, and `ShelttyTheme` redraws everything with the new tokens.

### Reloading the config

`ReloadConfigAndCleanUp` runs when the home view model is created, on `:reload` and after an import. It loads the file, keeping the last good config on an error. If the load worked, it then deletes the widget ids, bindings and list files that no widget owns. It spares what changed meanwhile: it only drops bindings that already existed before the file was read, and never deletes an id that an add or pin flow has not saved yet (`UnsavedWidgetIds`). `:reload` also rereads the widget data and names the line of an error.

### Adding a widget from another app

`AddWidgetFlow` goes through these steps: get an id from Android, bind it to the provider, run the provider's setup screen if it requires one, then save. The flow only publishes the current step. When the step needs the system bind dialog or the setup screen, `AddWidgetStepHandler` opens it, on the display last used, and the answer goes back through `WidgetEditorViewModel`. Saving adds a `[[widget]]` entry to `sheltty.toml` and stores `key → id` in DataStore. Any other way out deletes the id. A pin request runs a flow of its own. All flows record their unsaved id in one `UnsavedWidgetIds`, so that a config reload leaves it alone.

After an import or a restore on another phone, the entry exists but has no valid id there, so the frame offers `bind`.

### Drawing another app's widget

`ui/` sees only the `HostedWidgetViews` interface. `HostedWidgetViewsAdapter` implements it, one per activity, on the shared `AndroidWidgetHost`. The widget's frame creates the view, gives it the theme's colours and reports its size. A view can only be on one display at a time: when an activity starts and another one has taken over one of its views, `generation` rises and the views are created again.

---

## 8. Repository directories

| Path | Contents |
| --- | --- |
| `app/` | The Android app: `src/main`, `src/test`, build script and R8 rules |
| `buildSrc/` | The Gradle task classes that run `cargo` |
| `rust/sheltty-core/` | The Rust core and its tests |
| `rust/uniffi-bindgen/` | A three-line program that runs UniFFI's Kotlin generator |
| `config/` | The default `sheltty.toml` (bundled) |
| `themes/` | Six themes: gruvbox, everforest, kanagawa-dragon, espresso, matte-black, rose-pine (bundled) |
| `sprites/crab/` | The crab as text files, one character per pixel: shells, moods and barnacles (bundled) |
| `legal/` | Privacy policy and license notices (bundled) |
| `gradle/` | The Gradle wrapper and `libs.versions.toml`, the list of library versions |
| `docs/` | This document, the configuration reference and the design rules |
| `fastlane/metadata/` | Store texts |
| `fdroid/` | Draft F-Droid recipe, not tested yet |

"Bundled" folders are added as asset folders in `app/build.gradle.kts`, so their files end up at the top of the APK's assets.

---

## 9. Build and tests

| Command | What it does |
| --- | --- |
| `make setup` | Installs the Rust tools (once) |
| `make build` | Runs all checks and tests, then builds the debug APK |
| `make format` | Formats Rust and Kotlin |
| `make run` | Runs the checks and tests, then installs and starts the app on the connected device |
| `make buildRelease` | Builds the release APK, with license, permission and dependency checks |
| `make checkReproducible` | Builds twice in different folders and compares the APKs |

The release APK is signed only when `keystore.properties` exists. That file and all keystores are ignored by git.

**Rust tests** are in `rust/sheltty-core/tests/`, in folders that mirror `src/`. `lib.rs` includes them through `tests/mod.rs`, only when testing. `bundled_themes_test.rs` checks that the bundled themes are easy on the eyes.

**Kotlin tests** are in `app/src/test/` and run on the computer, without a device. They load the **real Rust library**, built for the host, so the bridge is tested too. Android is replaced by hand-written fakes in `testutil/`.

**Coverage must be 100% of lines** for the whole Rust core and for Kotlin's `data/`, `domain/`, `state/` and `theme/`. `ui/`, `platform/`, `MainActivity` and generated code are not measured; they are checked on a phone.
