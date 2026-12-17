# QuestBlock

**Screen time you earn.** Finish quests, collect coins, and spend them to open the apps you locked — now paired with the optional **SmarterPhone** minimal launcher and the built-in **Walkman YT Music** player.

QuestBlock is an Android app (Kotlin, Jetpack Compose, Hilt, Room) that turns self-discipline into a small RPG. An accessibility service watches for locked apps and shows a lock screen until you pay coins or finish a quest. It works with any launcher, and also ships its own minimal launcher (**SmarterPhone** / Quest Home), an integrated **Walkman YT Music & audiobook player**, and a full Termux-style terminal theme.

## Showcase

### Core App, Launcher & Now Playing

| QuestBlock Board | SmarterPhone Home | Walkman Player | Notification Controller |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/questblock-board.png" width="190"> | <img src="docs/screenshots/smarter-home.png" width="190"> | <img src="docs/screenshots/walkman-player.png" width="190"> | <img src="docs/screenshots/walkman-notif.png" width="190"> |
| RPG Board, XP bar, daily quests & suggested study tasks | Minimalist Paper theme launcher with live Walkman widget & app grid | Adaptive Expressive player with novel art, seekbar & transport controls | Foreground `MediaSession` shade controller with embedded art & seekbar |

### Walkman YT Music & Audiobook Player

| Home & Quick Picks | Library | Up Next Queue | Sleep Timer | Options Menu |
| :---: | :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/walkman-home.png" width="155"> | <img src="docs/screenshots/walkman-library.png" width="155"> | <img src="docs/screenshots/walkman-queue.png" width="155"> | <img src="docs/screenshots/walkman-sleep-timer.png" width="155"> | <img src="docs/screenshots/walkman-options.png" width="155"> |
| Mood pills, Jump back in & trending picks | Liked songs, queue access & custom playlists | Radio & mixed queue with live active indicator | `5m`–`2h` presets, End of Track & 10s fade-out | Lock as Home, speed, cover mode & settings |

![QuestBlock screens](docs/screenshots/app-core.png)

## What it does

### QuestBlock RPG & Focus

| Area | Highlights |
| --- | --- |
| **Quests and rewards** | Six quest types (Daily, Weekly, One-time, Challenge, Routine with steps, Focus timer). Category, difficulty, priority, due dates, repeat on chosen days. XP and coins per quest, one-tap undo. |
| **Locking and coins** | Lock apps, websites, Shorts and Reels. Hold to unlock, paid in coins per 5 minutes. Free opens for study apps, Focus quests, daily-limit apps and hours outside the lock schedule. Coin log names the reason for every earn and spend. |
| **YouTube gate** | Study videos pass, fun videos cost coins, Shorts counter, study-first page for chapters you have not studied. |
| **Focus** | Ring timer, per-session app list, background sound (Rain, Brown, Pink, White). Strict focus locks every app except the Focus tab. |
| **School** | Attendance (school and coaching), homework tracker, chapter progress, marks feeder (MT 1 to MT 3), weekly review, mood check-in. |
| **Player** | Level, XP, rank, hero profile, avatars, badges, Stats with a daily leaderboard, Hub with goals, rules and experiments. |
| **Shop and inventory** | Power-ups, prizes, badges, frames and 30+ themes bought with coins. Make your own rewards with Gift for me. |
| **Reliability** | Keep-alive service and watchdog, per-brand autostart shortcuts, battery exemption guide, Self test, Debug log. |
| **Tools** | Encrypted backup and safe restore, home-screen widget, SmarterPhone / Quest Home launcher, Ideas page (write the next update and copy it into a chat), Flags page, Version info. |

### SmarterPhone Launcher & Walkman YT Music

| Feature | Details |
| --- | --- |
| **SmarterPhone Home** | Minimalist Paper/OLED-adaptive launcher with live Calcutta clock, coin balance, longest break counter, daily quest checklist, and **Walkman** pinned as the first app tile. |
| **Live Now Playing Widget** | Replaces the home Quote widget while audio is playing with live track title, `d/h/m` progress, and `[PREV] [PAUSE] [NEXT]` controls. |
| **Chunked Streaming Engine** | Custom `ChunkedHttpMediaDataSource` fetching 256 KB ranged chunks with RAM `LruCache`, background prefetch, redirect-safe User-Agent forwarding, 20s watchdog, and automatic direct-URL fallback. |
| **YT Music Radio Queue** | Pulls real InnerTube `/youtubei/v1/next` recommendations (`RDAMVM$videoId`), plus `Radio +` expansion, source labels in **Up Next**, and an `autoRadioEnabled` toggle in Settings. |
| **Background Media Controller** | `WalkmanPlaybackService` (`mediaPlayback` foreground service) with `AudioFocusRequest`, persistent notification when paused, embedded local art extraction, and stale-artwork protection. |
| **Adaptive Themes** | Supports `AUTO`, `OLED`, and `PAPER` modes across Browse, Library, Queue, Mini-Player, and the Expressive Player sheet (`LocalWalkmanPalette`). |
| **Gestures & Controls** | Double-tap left/right on the album banner for `-10s` / `+10s` seeking with fading pill indicator, swipe down on the top pill bar to collapse to Browse, and tap-leak protection on the floating bottom dock. |
| **Audiobook & Novel Support** | Persistent per-track playback resume across app updates/restarts, `d:hh:mm:ss` timestamps, and universal dark-fantasy AI novel cover (`walkman_cover_novel.jpg`) for audiobooks and playlists containing `"novel"`. |
| **Sleep Timer Lock** | Dedicated Sleep Timer sheet (`5m`–`2h`, Stop at End of Track, 10s Gentle Fade Out) with `pausedBySleepTimer` lock so playback only resumes when explicitly restarted inside Walkman. |
| **Offline & Caching** | Ranged 512 KB offline audio downloads, persistent feed/mood/local library caches, disk artwork cache (`cacheDir/ytm_art_cache/`), and automatic `onTrimMemory()` cleanup. |

The full in-app feature list is in `data/AppFeatures.kt` (About me > Why I built QuestBlock).

## Themes

Themes recolour the whole app. The newer style themes also change shapes, fonts, borders, the Focus ring, the XP bar, level-up, the lock screen and the quest-done pop. Each theme has a switch and a try-it page under Flags.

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

Also in the shop: Sky Paper, Lilac Paper, Mono and Ninja Scroll. Two app themes are free: **Quest Phone** (the normal pages) and **Termux** (the whole app as one terminal).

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

Commits, pushes, waits for the GitHub Actions build and downloads the signed APK. If the build fails, the compile errors are printed and saved to `~/build_errors.txt` so you can paste them back.

Full-zip update (the command the Ideas page generates):

```bash
cd ~ && unzip -oq ~/storage/downloads/QuestBlock_vN.zip -d ~/qbN && cp -r ~/qbN/QuestBlock_vN/. ~/QuestBlock/ && rm -rf ~/qbN && cd ~/QuestBlock && bash termux/release.sh "vN: short summary"
```

## On the phone

1. Install the APK, open QuestBlock and follow onboarding.
2. Enable the accessibility service. If it is greyed out (Android 13+ sideload): App info > More > **Allow restricted settings**.
3. Grant overlay, usage access, notifications, audio storage (for local Walkman files) and the battery exemption. Device Admin is optional.
4. In the Vault, toggle the apps to lock. Tap the tune icon to set a per-app price, daily limit or lock hours.
5. Turn on Strict mode to get bounced out of Settings pages that show QuestBlock.
6. Open Settings > Reliability and follow the autostart shortcuts for your phone brand.

### Permissions

| Permission | Used for |
| --- | --- |
| Accessibility service | Detecting a locked app coming to the foreground and showing the lock screen |
| Draw over other apps | Lock screen and unlock timer overlay |
| Usage access | Screen-time numbers, daily limits and the Usage page |
| Notification access | Detecting which music app is playing (Music log and focus sound) |
| Notifications, foreground service | Unlock countdown, quest reminders, keep-alive |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Background Walkman audio playback and persistent notification controls |
| `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` | Scanning local music and audiobook files inside Walkman |
| Battery optimisation exemption, boot completed | Keeping the blocker alive after a restart |
| Device Admin (optional) | Harder to uninstall during Strict mode |
| Internet | YouTube gate metadata and Walkman YT Music streaming/radio |

## Project layout

```
app/
  build.gradle.kts        SDK 26-35, Compose, Hilt, Room, R8 minify enabled
  proguard-rules.pro      Keep rules for Room, Walkman services, MediaSession & models
app/src/main/java/com/krishna/questblock/
  data/
    YtMusicEngine.kt      InnerTube search/radio, chunked DataSource, cache & persistence
    ...                   Room database, repositories, Prefs, shop catalog, flags, YouTube gate
  engine/                 Progression, XP and coin rules, insights, auto-verifier
  service/
    WalkmanMediaController.kt  Foreground MediaSession service, audio focus & notifications
    ...                        Accessibility blocker, keep-alive service, widget, reminders
  ui/
    LauncherActivity.kt        SmarterPhone minimal launcher & Walkman home widget
    WalkmanTheme.kt            Adaptive Walkman palette (AUTO / OLED / PAPER) & shared UI
    WalkmanPlayerScreen.kt     Expressive player, Sleep Timer, Options & Tape modals
    WalkmanSettingsView.kt     Cookie auth, radio toggle, cache controls & preferences
    WalkmanYtMusicScreen.kt    Home, Search, Library, Local, Queue & floating tab dock
    ...                        Compose screens, themes (Theme*.kt, ThemeFx*.kt), Termux UI
  util/                   Backup, haptics, sounds, autostart, debug log
  di/                     Hilt module
app/src/main/res/drawable-nodpi/
  walkman_cover_*.jpg     Bundled fallback covers (novel, cassette, vinyl, rain, headphones)
termux/                   setup.sh and release.sh
docs/                     README images (screenshots, themes) and the early changelog
```

Database version 9 (migrates without wiping data). `minSdk 26`, `targetSdk 35`, `compileSdk 35`. Zero extra Gradle dependencies added for SmarterPhone or Walkman.

## Notes

- Back up `~/.questblock/`. The same keystore is needed for every future update of the installed app.
- Without the keystore secrets CI falls back to debug signing, so builds never fail for that reason.
- No Gradle wrapper is committed. CI installs Gradle 8.10.2. Run `gradle wrapper` once if you want a local one.
- Release notes for every version are in the app (Profile > Version info) and in `data/VersionLog.kt`. Versions 7 to 18 are in [docs/CHANGELOG-early.md](docs/CHANGELOG-early.md).
- It is a self-discipline tool: safe mode or ADB can still get around it.
