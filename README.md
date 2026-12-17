# QuestBlock

**Screen time you earn.** Finish quests, collect coins, and spend them to open the apps you locked.

QuestBlock is an Android app (Kotlin, Jetpack Compose, Hilt, Room) that turns self-discipline into a small RPG. An accessibility service watches for locked apps and shows a lock screen until you pay coins or finish a quest. It works with **any** launcher, and also includes a full **Termux-style terminal theme** plus an optional built-in plugin module (**SmarterPhone** minimal launcher and **Walkman** YT Music & audiobook player).

![QuestBlock screens](docs/screenshots/app-core.png)

<p align="center">
  <img src="docs/screenshots/questblock-board.png" width="220" alt="QuestBlock Board">
</p>

## What it does

| Area | Highlights |
| --- | --- |
| **Quests and rewards** | Six quest types: Daily, Weekly, One-time, Challenge, Routine (with steps), and Focus (a timed session). Each has its own form, category (Study, Work, Health, Personal, or Custom), difficulty, priority, optional notes, due dates, and repeat days. Finishing a quest gives XP and coins with one-tap undo. |
| **Locking and coins** | Lock any app, website, or Shorts/Reels. Hold to unlock, paid in coins per 5 minutes. Free opens for study apps, Focus quests, daily-limit apps, and hours outside lock schedules. Loosening fun rules waits until midnight. Coin log names the reason for every earn and spend, plus a Usage page and unlock-timers view. |
| **YouTube gate** | Study videos pass, fun videos cost coins, with a Shorts counter and a study-first page for chapters you have not studied yet. |
| **Focus** | Ring timer, per-session allowed app list, and background sound (Off, Rain, Brown, Pink, or White noise). Strict focus locks every app except the Focus tab and shows upcoming homework due soon. |
| **School** | Attendance for school (once a day) and coaching (two classes a day) with coins; Homework tracker with subject chips, per-subject board, due-soon list, estimates, and weekly report; Chapters progress with one-time coin rewards; Marks feeder (MT 1, Quarterly, MT 2, Half-yearly, MT 3); Weekly review and Mood check-in. |
| **Player and Shop** | Level, XP, rank, hero profile, line-style avatars, badges, achievements, Stats with a daily leaderboard, Hub (goals, rules, experiments, sites), and Shop/Inventory with power-ups, prizes, frames, badges, and 30+ themes bought with coins (plus Gift for me). |
| **Reliability** | Keep-alive service and watchdog, per-brand autostart shortcuts, battery exemption guide, Self test, and Debug log. |
| **Tools** | Encrypted backup and safe restore, home-screen widget, Ideas page (write the next update and copy it into a chat), Flags page, Version info, and About me. |

The full in-app feature list is in `data/AppFeatures.kt` (About me > Why I built QuestBlock).

## Themes

Themes recolour the whole app. The nine style themes also change shapes, fonts, borders, the Focus ring, the XP bar, level-up, the lock screen, and the quest-done pop. Each theme has a switch and a try-it page under Flags.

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

Also in the shop: Sky Paper, Lilac Paper, Mono, and Ninja Scroll. Two app shells are free: **Quest Phone** (standard pages) and **Termux** (the whole app as one terminal). Plus claymorphism, grayscale mode, SVG icons, and custom gallery backgrounds.

## Optional Plugin: SmarterPhone Launcher & Walkman

You can use QuestBlock with any Android launcher. If you want an all-in-one distraction-free setup, QuestBlock also bundles an optional **SmarterPhone** minimal launcher and **Walkman** (a built-in YT Music & local audiobook player).

| SmarterPhone Home | Walkman Player | Walkman Home | Up Next Queue |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/smarter-home.png" width="180"> | <img src="docs/screenshots/walkman-player.png" width="180"> | <img src="docs/screenshots/walkman-home.png" width="180"> | <img src="docs/screenshots/walkman-queue.png" width="180"> |
| Clock, coins, daily quests & live Walkman widget | Adaptive player with seekbar & transport controls | Mood pills, Jump back in & trending picks | Radio & mixed queue with live indicator |

| Library | Sleep Timer | Options Menu | Notification Shade |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/walkman-library.png" width="180"> | <img src="docs/screenshots/walkman-sleep-timer.png" width="180"> | <img src="docs/screenshots/walkman-options.png" width="180"> | <img src="docs/screenshots/walkman-notif.png" width="180"> |
| Liked songs & custom playlists | `5m`–`2h` presets, End of Track & 10s fade-out | Lock as Home, speed, cover mode & settings | Foreground `MediaSession` controller |

- **SmarterPhone Home**: Paper/OLED-adaptive launcher with live clock, coin balance, longest break counter, daily quests, and a live `WALKMAN · NOW PLAYING` widget with `[PREV] [PAUSE] [NEXT]` controls (Walkman pinned first).
- **Walkman Streaming & Radio**: Custom 256 KB chunked `MediaDataSource` with RAM `LruCache`, InnerTube `/youtubei/v1/next` YT Music Radio queue (`Radio +` and `autoRadioEnabled`), cookie auth support, 512 KB ranged offline downloads, and persistent feed/art caches with `onTrimMemory()` cleanup.
- **Background Playback & Gestures**: `WalkmanPlaybackService` foreground media controller with `AudioFocusRequest`, persistent pause notification, embedded art extraction, double-tap `±10s` seek on the album cover, swipe-down collapse to Browse, and adaptive `AUTO` / `OLED` / `PAPER` palettes.
- **Audiobook & Sleep Timer Support**: Persistent per-track resume across app updates/restarts, `d:hh:mm:ss` timestamps, dark-fantasy novel cover for audiobooks and `"novel"` playlists, and Sleep Timer lock (`pausedBySleepTimer`) so playback only resumes when restarted inside Walkman.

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

Commits, pushes, waits for the GitHub Actions build, and downloads the signed APK. If the build fails, the compile errors are printed and saved to `~/build_errors.txt` so you can paste them back.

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
  data/                   Room DB, repositories, Prefs, shop catalog, flags, YouTube gate, YtMusicEngine.kt
  engine/                 Progression, XP and coin rules, insights, auto-verifier
  service/                Accessibility blocker, keep-alive service, widget, reminders, WalkmanMediaController.kt
  ui/                     QuestBlock Compose screens, themes (Theme*.kt, ThemeFx*.kt), Termux UI
                          Optional plugin: LauncherActivity.kt, Walkman{Theme,PlayerScreen,SettingsView,YtMusicScreen}.kt
  util/                   Backup, haptics, sounds, autostart, debug log
  di/                     Hilt module
app/src/main/res/drawable-nodpi/
  walkman_cover_*.jpg     Fallback covers for Walkman (novel, cassette, vinyl, rain, headphones)
termux/                   setup.sh and release.sh
docs/                     README images (screenshots, themes) and the early changelog
```

Database version 9 (migrates without wiping data). `minSdk 26`, `targetSdk 35`, `compileSdk 35`. Zero extra Gradle dependencies added for the SmarterPhone/Walkman plugin.

## Notes

- Back up `~/.questblock/`. The same keystore is needed for every future update of the installed app.
- Without the keystore secrets CI falls back to debug signing, so builds never fail for that reason.
- No Gradle wrapper is committed. CI installs Gradle 8.10.2. Run `gradle wrapper` once if you want a local one.
- Release notes for every version are in the app (Profile > Version info) and in `data/VersionLog.kt`. Versions 7 to 18 are in [docs/CHANGELOG-early.md](docs/CHANGELOG-early.md).
- It is a self-discipline tool: safe mode or ADB can still get around it.
