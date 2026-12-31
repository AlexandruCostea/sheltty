# Sheltty

A terminal-style home screen for Android: type to launch apps, with widgets and themes.

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="32%" alt="Home screen with system info, an app folder and a list">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="32%" alt="Searching apps and commands from the prompt">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="32%" alt="Theme picker with the six themes">
</p>
<p>
  <img src="fastlane/metadata/android/en-US/images/tenInchScreenshots/1.png" width="97%" alt="Home screen on a tablet, with widgets in three columns">
</p>

## Features

- **Type to launch.** A few letters find an app, an app shortcut or a command. Results take into account what you open.
- **Only the widgets you want.** System stats, lists, app folders and screen time.
- **Other apps' widgets too**, inside a matching frame.
- **Six dark, warm themes:** gruvbox, everforest, kanagawa-dragon, espresso, matte-black and rose-pine.
- **One text file.** `sheltty.toml` describes the home screen. You can view, export and import it.
- **Phones and tablets.** One column on phones, more on wider screens.
- **A hermit crab** whose mood follows the phone.
- **Private.** No internet permission, ads, analytics or account.

## Install

Sheltty needs Android 12 or later. Download the APK from [GitHub Releases](https://github.com/AlexandruCostea/sheltty/releases) and open it on your device.

## Quick start

1. Set Sheltty as the default home app in Android's settings.
2. Type a few letters in the prompt and press enter to open the first result.
3. Hold an app in the results for its shortcuts, app info, uninstall and hide.
4. Type a command to change things:

| Command | What it does |
| --- | --- |
| `:widgets` | Adds, removes, orders and changes the widgets on home |
| `:theme` | Opens the theme picker |
| `:shortcuts` | Turns app shortcuts on or off. All are off at first |
| `:settings` | System bar, hidden apps and links to Android's settings |

The [configuration reference](docs/CONFIGURATION.md) lists every command.

## Privacy

Sheltty collects no data, shares none and does not ask for the internet permission. The full policy is in [`legal/PRIVACY.md`](legal/PRIVACY.md).

## Build from source

Prerequisites:
- JDK 17 or later (25 is used).
- The Android SDK with platform android-37.2, build-tools 37.0.0 and NDK 28.2.13676358, with `ANDROID_HOME` set.
- rustup, make and adb. `make setup` installs the pinned Rust toolchain (with the Android targets from `rust/rust-toolchain.toml`) and `cargo-ndk`, and checks the rest.

Then, from the repo root:
```bash
make setup   # once
make build   # analyze, test and build the debug APK
make run     # install and start it on the connected device
make help    # list every target
```

## Documentation

Sheltty is written in Kotlin and Jetpack Compose, with a Rust core for search, themes and configuration.

| Page | What it covers |
| --- | --- |
| [Configuration](docs/CONFIGURATION.md) | Every command, `sheltty.toml`, list items, theme files and the crab |
| [Architecture](docs/ARCHITECTURE.md) | How the app works inside: Android, Kotlin, the Rust core and the build |
| [Design](docs/DESIGN.md) | Colors, type, spacing and components |

## License

Sheltty is licensed under the [Apache License 2.0](LICENSE). Copyright 2026 Alexandru Costea.

Third-party notices:
- Rust crates: [`legal/licenses/rust.txt`](legal/licenses/rust.txt), written by `make licenses`.
- Android, Kotlin and Java libraries: [`legal/licenses/android.txt`](legal/licenses/android.txt).
- Theme palettes: [`themes/NOTICE.md`](themes/NOTICE.md).
- The JetBrains Mono Nerd Font and its icon sets: [`app/src/main/assets/licenses/`](app/src/main/assets/licenses/).
