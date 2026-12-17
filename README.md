# QuestBlock

**Screen time you earn.** Finish quests, earn XP and coins, and spend them to unlock the apps you blocked — all inside a 176-file, 49,000+ LOC Kotlin + Jetpack Compose Android ecosystem built for serious self-discipline and study.

QuestBlock combines a full **RPG productivity engine**, an **accessibility-backed app, website & Shorts/Reels blocker**, a **smart YouTube study gate**, **School & JEE study tools**, **30+ themes with custom FX & Termux terminal mode**, **Power Suite & Lock Screen Studio**, **encrypted backups**, and an **optional built-in plugin** (**SmarterPhone** minimal launcher + **Walkman** YT Music & audiobook player).

![QuestBlock core screens](docs/screenshots/app-core.png)

<p align="center">
  <img src="docs/screenshots/questblock-board.png" width="220" alt="QuestBlock Board">
</p>

## At a Glance

| Metric | Value |
| --- | --- |
| **Codebase** | 176 Kotlin files · 49,381 LOC |
| **Architecture** | Kotlin, Jetpack Compose, Material 3, Hilt, Room (DB v9), R8 minified |
| **UI Modules** | 109 Compose screens, theme engines, Termux shell & launcher views |
| **Data & Engines** | 35 data modules + 8 progression/AI/insights engines + 10 services |
| **Compatibility** | `minSdk 26` (Android 8.0) · `targetSdk 35` · `compileSdk 35` |
| **External Deps** | Zero extra dependencies added for SmarterPhone or Walkman |

## Feature Breakdown

### 1. RPG Quest Engine & Progression

- **Six quest types**: Daily, Weekly, One-time, Challenge (multi-day), Routine (step-by-step checklists), and Focus (timed sessions), each with its own dedicated creator form (`QuestCreatorScreen`, `QuestTypesScreen`).
- **Rich metadata**: Category (Study, Work, Health, Personal, or Custom), difficulty tiers, priority sorting, due dates/times, repeat schedules, notes, and suggested daily quests (`SuggestedQuests`).
- **XP, coins & ranks**: One-tap completion and undo, daily streak calendar (`StreakCalendar`, `StreakPage`), badges and achievements (`BadgesScreen`), Cultivation progression (`Cultivation.kt`), and an inline **Companion AI** (`CompanionAi.kt`, `CompanionStore.kt`).
- **Player Hub & Stats**: Hero profile, line-style SVG avatars (`Avatars.kt`), Stats with daily leaderboard (`LeaderboardCard`), Player Hub with goals, rules, experiments, and blocked sites (`PlayerHubScreen`, `ExperimentsScreen`, `SitesScreen`).

### 2. App Locking, Coin Economy & YouTube Gate

- **System-wide blocker**: `BlockerAccessibilityService` watches for locked apps, websites, and Shorts/Reels and displays a lock overlay (`BlockActivity`) that works with **any** Android launcher.
- **Earned screen time**: Hold-to-unlock powered by coins per 5 minutes, with per-app pricing, lock schedules, daily limits, and free opens for study apps or active Focus quests.
- **Anti-tamper & Strict mode**: Loosening fun rules waits until midnight (`RulesAdvisor.kt`, `FunLimitPage`). Strict mode bounces you out of Settings pages showing QuestBlock; optional Device Admin makes uninstalling harder.
- **Full transparency**: Coin log records the reason for every earn and spend (`CoinLogScreen`), paired with an **Unlock Timers** page (`UnlockTimersScreen`) and detailed screen-time **Usage** breakdown (`UsageScreen`).
- **Smart YouTube gate**: Distinguishes study videos (free pass) from fun videos (costs coins), tracks Shorts counts (`ShortsStats.kt`), handles YouTube split rules (`YtSplit.kt`), and presents a study-first prompt (`StudyFirstPage`) for chapters you haven't finished.

### 3. Focus Mode & Study / School Suite

- **Focus Timer**: Custom ring timer (`DailyRing.kt`), per-session allowed app list, background noise generator (Off, Rain, Brown, Pink, White), and **Strict Focus** (locks every app outside the Focus tab).
- **Homework Tracker**: Subject chips, per-subject board, due-soon list on the Focus tab, time estimates, and weekly reports (`HomeworkScreen`, `HomeworkService`).
- **Attendance & Marks**: School (daily) and coaching (two classes/day) attendance with coin rewards (`AttendanceScreen`), chapter-by-chapter study tracker with one-time coin payouts (`ChaptersScreen`), and marks feeder for MT 1, Quarterly, MT 2, Half-yearly, and MT 3 (`MarksScreen`).
- **Reflection**: Weekly review of the last 7 days with an actionable suggestion (`WeeklyReviewScreen`) and Mood check-in.

### 4. Shop, Inventory & Visual Customisation

- **In-app Shop**: Spend earned coins on themes, power-ups, prizes, avatar frames, badges, and custom self-rewards (**Gift for me**).
- **Lock Screen Studio**: Visual customisation of lock screen graphics and bitmaps (`LockScreenStudioScreen`, `LockScreenBitmaps.kt`).
- **Icons & Styling**: Dynamic app icon switcher (`AppIconManager`, `AppIconPage`), claymorphism mode (`ClayStyle.kt`), grayscale mode, custom SVG icon set (`SvgIconsPage`), pixel sprites (`PixelSprites.kt`), custom gallery wallpapers, and theme-matched sounds (`ThemeSounds.kt`).
- **Termux Shell Mode**: A free full-app alternative UI that turns QuestBlock, its lock screen, homework tracker, and Quest Home launcher into a working terminal (`TermuxShell`, `TermuxTerminal`, `TermuxBlock`, `TermuxHomework`, `TermuxQuestHome`).

### 5. Power Suite, Sync Hub & Reliability

- **Power Suite & Feature Flags**: `PowerSuiteScreen`, `FlagsScreen` (per-theme try-it pages and experimental switches), `IdeasScreen` (write the next update prompt and copy it straight into chat), and `OfflineFeatureStore` / `FeatureAdderScreen`.
- **Sync Hub & QuestPhone Bridge**: Cross-mode state mirroring (`SyncHubScreen`, `AutoMirrorEngine`, `QuestPhoneBridge`, `QuestPhoneSyncReceiver`).
- **Built to stay alive**: `KeepAliveService` with watchdog, per-brand autostart shortcuts (`Autostart.kt`), battery optimisation guides, **Self Test** (`SelfTestScreen`), **Debug Log** (`DebugLogScreen`), and encrypted backup with safe restore (`Backup.kt`).
- **Home-screen Widget**: Live `QuestWidget` powered by `WidgetFeed` for quick quest tracking.

## Themes

Themes recolour the entire app. The **9 style themes** also transform shapes, fonts, borders, the Focus ring, XP bar, level-up animations, lock screens, and quest-done popups (`ThemeFx.kt`, `ThemeFx2.kt`, `ThemeFonts.kt`, `ThemeCopy.kt`).

![Featured themes](docs/screenshots/themes-hero.png)

Left to right: System Window, Shadow Monarch, Guild Board, Pixel Arcade, Terminal, Vaporwave Arcade.

### Style themes

| System Window | Shadow Monarch | Hashira Mist | Gothic Halo |
| :---: | :---: | :---: | :---: |
| <img src="docs/themes/system.png" width="180"> | <img src="docs/themes/shadow-monarch.png" width="180"> | <img src="docs/themes/hashira-mist.png" width="180"> | <img src="docs/themes/gothic-halo.png" width="180"> |
| Blue RPG system windows, HUD grid | Black and violet, rising shadow motes | Frosted teal glass, drifting mist | Black and white, one red accent |

| Guild Board | Pixel Arcade | Handheld | Blueprint |
| :---: | :---: | :---: | :---: |
| <img src="docs/themes/guild-board.png" width="180"> | <img src="docs/themes/pixel-arcade.png" width="180"> | <img src="docs/themes/handheld.png" width="180"> | <img src="docs/themes/blueprint.png" width="180"> |
| Parchment, brass studs, serif titles | Chunky corners, INSERT COIN strip | Green LCD, dot matrix | White lines on blueprint blue |

Ninja Scroll (washi paper, red hanko seals) is the ninth style theme.

### Minimal and maximal themes

| Zen | Whitespace | Carnival | Baroque | Vaporwave Arcade |
| :---: | :---: | :---: | :---: | :---: |
| <img src="docs/themes/zen.png" width="140"> | <img src="docs/themes/whitespace.png" width="140"> | <img src="docs/themes/carnival.png" width="140"> | <img src="docs/themes/baroque.png" width="140"> | <img src="docs/themes/vaporwave-arcade.png" width="140"> |
| Enso brush circle, no sounds | Huge margins, no card borders | Neon stripes, fireworks | Gold-leaf frames, wax seal | Sun grid, chrome text, glitchy XP |

Mono is the third minimal theme.

### Colour themes

![All themes](docs/screenshots/themes-all.png)

Also in the shop: Sky Paper, Lilac Paper, Mono, and Ninja Scroll. Free app shells: **Quest Phone** (standard pages) and **Termux** (full terminal).

## Optional Plugin: SmarterPhone Launcher & Walkman

QuestBlock works with any Android launcher. For an optional all-in-one minimal phone experience, it also ships **SmarterPhone** (a calm Paper/OLED home launcher with built-in mini-games and focus pager) and **Walkman** (an integrated YT Music & local audiobook player).

| SmarterPhone Home | Walkman Player | Walkman Home | Up Next Queue |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/smarter-home.png" width="180"> | <img src="docs/screenshots/walkman-player.png" width="180"> | <img src="docs/screenshots/walkman-home.png" width="180"> | <img src="docs/screenshots/walkman-queue.png" width="180"> |
| Clock, coins, daily quests & live Walkman widget | Adaptive player with seekbar & transport controls | Mood pills, Jump back in & trending picks | Radio & mixed queue with live indicator |

| Library | Sleep Timer | Options Menu | Notification Shade |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/walkman-library.png" width="180"> | <img src="docs/screenshots/walkman-sleep-timer.png" width="180"> | <img src="docs/screenshots/walkman-options.png" width="180"> | <img src="docs/screenshots/walkman-notif.png" width="180"> |
| Liked songs & custom playlists | `5m`–`2h` presets, End of Track & 10s fade-out | Lock as Home, speed, cover mode & settings | Foreground `MediaSession` controller |

- **SmarterPhone Home**: Paper/OLED-adaptive launcher with live clock, coin balance, longest break counter, daily quest checklist, focus pager (`SmarterFocusPagerScreen`), mini-games (`SmarterGamesScreen`), and live `WALKMAN · NOW PLAYING` controls (Walkman pinned first).
- **Walkman Streaming & Radio**: Custom 256 KB chunked `MediaDataSource` with RAM `LruCache`, InnerTube `/youtubei/v1/next` YT Music Radio queue (`Radio +` and `autoRadioEnabled`), cookie auth support, 512 KB ranged offline downloads, and persistent feed/art caches with `onTrimMemory()` cleanup.
- **Background Media & Gestures**: `WalkmanPlaybackService` foreground controller with `AudioFocusRequest`, persistent pause notification, embedded art extraction, double-tap `±10s` seeking on the album banner, swipe-down collapse to Browse, and adaptive `AUTO` / `OLED` / `PAPER` palettes.
- **Audiobook & Sleep Timer Support**: Persistent per-track resume across app updates/restarts, `d:hh:mm:ss` timestamps, dark-fantasy novel cover for audiobooks and `"novel"` playlists, and Sleep Timer lock (`pausedBySleepTimer`) so playback only resumes when explicitly restarted inside Walkman.

## First-time setup from Termux

```bash
pkg install -y unzip
unzip QuestBlock.zip -d ~ && cd ~/QuestBlock
bash termux/setup.sh            # optional arg: repo name (default: questblock)
```

`setup.sh` installs git and gh (plus a JDK only if `keytool` is missing), generates a keystore in `~/.questblock/`, creates the private GitHub repo, uploads the keystore as Actions secrets, pushes, waits for CI, then downloads and opens the signed APK.

## Every change after that

```bash
bash termux/release.sh "message"
```

Commits, pushes, waits for the GitHub Actions build, and downloads the signed APK. If the build fails, compile errors are printed and saved to `~/build_errors.txt` so you can paste them back.

Full-zip update (the command the Ideas page generates):

```bash
cd ~ && unzip -oq ~/storage/downloads/QuestBlock_vN.zip -d ~/qbN && cp -r ~/qbN/QuestBlock_vN/. ~/QuestBlock/ && rm -rf ~/qbN && cd ~/QuestBlock && bash termux/release.sh "vN: short summary"
```

## On the phone

1. Install the APK, open QuestBlock, and follow onboarding.
2. Enable the accessibility service. If it is greyed out (Android 13+ sideload): App info > More > **Allow restricted settings**.
3. Grant overlay, usage access, notifications, and the battery exemption. Grant audio storage only if you use local files in Walkman. Device Admin is optional.
4. In the Vault, toggle the apps to lock. Tap the tune icon to set a per-app price, daily limit, or lock hours.
5. Turn on Strict mode to get bounced out of Settings pages that show QuestBlock.
6. Open Settings > Reliability and follow the autostart shortcuts for your phone brand.

### Permissions

| Permission | Used for |
| --- | --- |
| Accessibility service | Detecting a locked app coming to the foreground and showing the lock screen |
| Draw over other apps | Lock screen and unlock timer overlay |
| Usage access | Screen-time numbers, daily limits, and the Usage page |
| Notification access | Detecting which music app is playing (Music log and focus sound) |
| Notifications, foreground service | Unlock countdown, quest reminders, keep-alive |
| Battery optimisation exemption, boot completed | Keeping the blocker alive after a restart |
| Device Admin (optional) | Harder to uninstall during Strict mode |
| Internet | Fetching YouTube video info for the YouTube gate (and optional Walkman streaming) |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` (plugin) | Background Walkman audio playback and media notification |
| `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` (plugin) | Scanning local music and audiobook files inside Walkman |

## Project layout

```
app/
  build.gradle.kts        SDK 26-35, Compose, Hilt, Room, R8 minify enabled
  proguard-rules.pro      Keep rules for Room, services, MediaSession & models
app/src/main/java/com/krishna/questblock/
  data/ (35 files)        Room DB, DAOs, Entities, Prefs, ShopCatalog, Flags, VersionLog,
                          HomeworkStore, StudyTracker, YtGate, YtSplit, ShortsStats, YtMusicEngine
  engine/ (8 files)       Progression, Cultivation, CompanionAi, InsightsBuilder, AutoVerifier, RulesAdvisor
  service/ (10 files)     BlockerAccessibilityService, KeepAliveService, MediaListenerService,
                          QuestWidget, Reminders, QuestAdminReceiver, WalkmanMediaController
  ui/ (109 files)         Core RPG screens, Focus, School, Shop, LockScreenStudio, PowerSuite,
                          SyncHub, Termux shell, ThemeFx, Quest Home launcher, and optional
                          SmarterPhone & Walkman (Walkman{Theme,PlayerScreen,SettingsView,YtMusicScreen})
  util/ (12 files)        Autostart, Backup, DebugLog, Haptics, Health, MusicLog, Perms, Sounds, ThemeSounds
  di/ (1 file)            Hilt AppModule
app/src/main/res/drawable-nodpi/
  walkman_cover_*.jpg     Fallback covers for Walkman (novel, cassette, vinyl, rain, headphones)
termux/                   setup.sh and release.sh
docs/                     README images (screenshots, themes) and the early changelog
```

## Notes

- Back up `~/.questblock/`. The same keystore is needed for every future update of the installed app.
- Without the keystore secrets CI falls back to debug signing, so builds never fail for that reason.
- No Gradle wrapper is committed. CI installs Gradle 8.10.2. Run `gradle wrapper` once if you want a local one.
- Full version history is in the app (Profile > Version info) and in `data/VersionLog.kt` (1,495 lines). Versions 7 to 18 are in [docs/CHANGELOG-early.md](docs/CHANGELOG-early.md).
- It is a self-discipline tool: safe mode or ADB can still get around it.
