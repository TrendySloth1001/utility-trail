# Contributing

Bug reports, ideas and pull requests are welcome. For a bug, include your phone model and Android version, since floating
windows differ between phones.

Before you open a pull request, run:

```bash
./gradlew spotlessApply lintGithubDebug testGithubDebugUnitTest
```

Two things the project won't take: internet access for anything but the app's own updates, and features that promise what Android doesn't allow, such as
freeing memory or raising FPS.

## Setup

1. Install JDK 17 and the Android SDK.
2. Point the build at the SDK, either with `ANDROID_HOME` or with `sdk.dir=/path/to/sdk` in `local.properties`.
3. Run `./gradlew installGithubDebug` with a device connected.

## Commands

| Command | What it does |
| --- | --- |
| `./gradlew assembleGithubDebug` | Build the debug APK |
| `./gradlew testGithubDebugUnitTest` | Run all tests, including UI tests, on the JVM |
| `./gradlew lintGithubDebug` | Run Android lint; warnings fail the build |
| `./gradlew spotlessApply` | Format Kotlin and Gradle files |

CI runs the format check, lint, tests, and debug and release builds on every pull request.

## Structure

```
app/src/main/java/com/utilitytrail/app/
├── core/
│   ├── data/          Repositories (interface + implementation)
│   ├── designsystem/  Theme and shared UI
│   ├── di/            Hilt modules
│   └── model/         Plain data types
├── feature/           One package per screen or tool
└── navigation/        Routes and the nav host
```

Data flows one way: repository → `StateFlow` in a `ViewModel` → stateless composable, with events passed back up as
callbacks. `feature/settings` is the reference example.

### Sidebar

`feature/sidebar` puts a handle at the screen edge, in games or everywhere. It opens a panel with app shortcuts that open
in floating windows, live stats, quick controls and a clipboard shelf.

- `SidebarService` runs while the sidebar is on. In games-only mode, `VisibleAppsMonitor` reads usage events once a
  second to tell when a game is on screen.
- `overlay/` holds the handle, the panel and the stats HUD. They are overlay windows that don't take focus from the app
  below, except for the moment it takes to read the clipboard when the user saves a clip.
- The handle docks at an edge or floats as a round button; `HandleGeometry` holds the math. While it is dragged it follows
  the finger, and it is only stored once it has settled.
- The arc layout is in `overlay/panel/ArcPanel.kt`, with its geometry in `ArcGeometry`. The preview in Appearance draws
  the same composables at a smaller scale.
- `stats/` reads heat, CPU speed, memory and more through public APIs, without permissions. It only measures while the
  stats tab or the HUD is on screen.
- `fps/` reads the real frame rate of the app on screen, which Android keeps from apps by default. It is optional; without
  it the reading is null and nothing else changes. There are two ways in, and `FrameRateAccess` prefers the first:
  - **Direct:** the user runs `adb shell pm grant com.utilitytrail.app android.permission.DUMP` once (add `.debug` to the
    ID for debug builds). The display service remembers its first answer per app until the phone restarts, so never call
    it before checking that the permission is granted.
  - **[Shizuku](https://shizuku.rikka.app/):** `FrameRateService` runs in Shizuku's process with ADB-level access, so it
    only offers that one reading and takes no input.

  Both parse `dumpsys SurfaceFlinger`, whose output can change between Android versions.
- `controls/` changes volume, mute, Do Not Disturb and the flashlight, and sends media keys. Brightness, keep-awake and
  rotation lock are applied by the overlay window and end with it.
- `FloatingAppLauncher` asks the system for a floating window through the `android.activity.windowingMode` launch option.
  This is not a public API: mode 102 is Nothing OS pop-up view and 5 is Android freeform. Other phones open the app full
  screen. Recheck it after major OS updates.

There are two editions. `github` is the default and can update itself through `core/update`, the only code that goes
online. `play` has neither that nor the internet permission, because the Play Store doesn't allow apps to update
themselves. A release needs one APK as an asset; the app reads its version from the tag and its checksum from GitHub.

See the [privacy policy](docs/privacy-policy.md) and the
[Play Store checklist](docs/play-store.md).

### Design system

Material 3 components with a calm monochrome look and dot-matrix accents. Everything visual comes from tokens in
`core/designsystem/theme`:

| Token | Use it through | Notes |
| --- | --- | --- |
| Color | `MaterialTheme.colorScheme` | Black and white, with red as `tertiary`. `Palette.kt` holds the raw values |
| Type | `MaterialTheme.typography` | Space Grotesk for everything people read. `display*`: Doto, for one large live number. `numeric*`: Space Mono, for changing values. `wordmark`: the app name only |
| Shape | `MaterialTheme.shapes` | Tiles use `large` |
| Spacing, sizes | `Spacing`, `Sizes` | 4dp grid |

Don't use raw colors, `sp` or padding values in feature code. Red marks the newest live value and nothing else; switches and buttons use `primary`. Shared
components (`AppScaffold`, `Tile`, `ChoiceRow`, `LevelSlider`, `ToggleChip`, `Sparkline`) are in `core/designsystem/component`. The fonts are under the SIL Open
Font License; the license texts ship in `app/src/main/assets/licenses`.

### Adding a feature

1. Create `feature/<name>/` with a screen and, if it holds state, a `@HiltViewModel`.
2. Add a `@Serializable` route and a `composable<Route>` entry in `navigation/UtilityTrailNavHost.kt`.
3. Put user-facing text in `strings.xml` and test the view model.

Dependency versions live in `gradle/libs.versions.toml`. Release builds are
signed if there is a `keystore.properties`; see the [Play Store checklist](docs/play-store.md).
