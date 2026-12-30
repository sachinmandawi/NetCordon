<div align="center">

  <img src="public/logo.png" alt="NetCordon" width="96" height="96" style="border-radius: 22px;" />

  # 🛡️ NetCordon
  **Intelligent, Rootless Android Firewall & Privacy Shield**

  <p align="center">
    <a href="https://github.com/sachinmandawi/NetCordon/releases/latest"><img src="https://img.shields.io/github/v/release/sachinmandawi/NetCordon?style=flat-square&color=FF6060&logo=github" alt="Latest Release" /></a>
    <a href="https://github.com/sachinmandawi/NetCordon/actions/workflows/android-debug.yml"><img src="https://github.com/sachinmandawi/NetCordon/actions/workflows/android-debug.yml/badge.svg" alt="Build & Test" /></a>
    <img src="https://img.shields.io/badge/Platform-Android_8.0+-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android" />
    <img src="https://img.shields.io/badge/Engine-Shizuku_ADB-9C27B0?style=flat-square" alt="Shizuku" />
    <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/UI-Jetpack_Compose-4285F4?style=flat-square" alt="Compose" />
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-00E676?style=flat-square" alt="GPL-3.0" /></a>
  </p>

</div>

---

### ✨ Highlights

* **Zero Root, Zero VPN & Zero Ads** — Direct OS network control via Shizuku ADB binder. Free, open-source, no battery drain, and works alongside your real VPN.
* **Smart Shield & Strict Push Block** — Auto-cuts background traffic on close and resumes on open; optional per-app Chain-3 strict mode blocks even FCM push wake-ups while closed.
* **Total Blackout, Quotas & Bulk Controls** — 100% offline blocking, Wi-Fi/Mobile controls, custom MB/GB daily limits with 80% warning alerts, and long-press bulk multi-select.
* **Scheduled Firewall** — Custom timers for bedtime, study, work, or gaming with repeat days and instant rule restore.
* **Quick Settings Tile & Chain-3 Watchdog** — 1-tap Pause/Resume tile from notification shade, automatic Chain-3 health check/re-enable, and optional new-app install shield alerts.
* **Analytics, Leak Radar & Persistent Logs** — Per-app Wi-Fi/Mobile usage, smart sort/filters (`50MB+`, `Data`, `Leaks`), compact today's MB tags, and disk-persisted rotating logs (500 entries).
* **Speedometer Pro & Frosted Biometric Lock** — Edge-snapping live speed bubble with saved position, compact mode, auto-hide in landscape, plus a Frosted Bottom Sheet Fingerprint/PIN app lock with a smooth Trace-Draw fingerprint animation (auto-locks on screen off).
* **46 Themes & 18 Illustrated Wallpapers** — Default NetCordon Light/Dark plus all 44 themes from [antigem-themes](https://github.com/sachinmandawi/antigem-themes) in a single unified **Themes** screen (18 code-drawn Canvas wallpapers, Auto/Light/Dark/Material You modes, and Pure `#000000` AMOLED toggle).
* **Minimal Settings, Swipe Navigation & Seasonal Overlays** — Clean single-column Settings with live **Permissions `x/6`** badge subpage, **Tools & Security** (with Firewall & Diagnostic Logs), **Backup**, **More apps**, **HorizontalPager** swipe tabs, polished Back flow, and auto-seasonal header overlays (Christmas Dec 20–27, New Year Dec 28–Jan 5, Republic Day Jan 24–27 — `0% CPU` when inactive).
* **Auto-Backup, Signed Updates & 12h Alerts** — Local JSON export/import & auto-backup snapshots, ultra-compact update dialogs (spinner runs smoothly even at `0x` animation scale), current version pill on **Check for Updates**, optional silent **12-hour direct update notifications**, Android 13+ monochrome themed icon, and R8-minified release APK (`77` unit tests passing in CI).

---

### 📸 Screenshots

<div align="center">
  <table style="table-layout:fixed;width:100%;">
    <tr>
      <td align="center" width="33%"><img src="screenshots/01_NetCordon_Rootless_Firewall.png" alt="Rootless Firewall" width="210" /><br /><sub><b>Rootless Firewall</b></sub></td>
      <td align="center" width="33%"><img src="screenshots/02_NetCordon_App_Policy_Sheet.png" alt="Per-App Controls" width="210" /><br /><sub><b>Per-App Controls</b></sub></td>
      <td align="center" width="33%"><img src="screenshots/03_NetCordon_Bulk_Controls.png" alt="Bulk Multi-Select" width="210" /><br /><sub><b>Bulk Multi-Select</b></sub></td>
    </tr>
    <tr>
      <td align="center" width="33%"><img src="screenshots/04_NetCordon_Scheduled_Firewall.png" alt="Scheduled Firewall" width="210" /><br /><sub><b>Scheduled Firewall</b></sub></td>
      <td align="center" width="33%"><img src="screenshots/05_NetCordon_New_Schedule.png" alt="Custom Timers" width="210" /><br /><sub><b>Custom Timers</b></sub></td>
      <td align="center" width="33%"><img src="screenshots/06_NetCordon_Schedule_Apps.png" alt="Target App Picker" width="210" /><br /><sub><b>Target App Picker</b></sub></td>
    </tr>
    <tr>
      <td align="center" width="33%"><img src="screenshots/07_NetCordon_Network_Analytics.png" alt="Network Analytics" width="210" /><br /><sub><b>Network Analytics</b></sub></td>
      <td align="center" width="33%"><img src="screenshots/08_NetCordon_Settings.png" alt="Clean Settings" width="210" /><br /><sub><b>Clean Settings</b></sub></td>
      <td align="center" width="33%"><img src="screenshots/09_NetCordon_Color_Themes.png" alt="46 Color Themes" width="210" /><br /><sub><b>46 Color Themes</b></sub></td>
    </tr>
  </table>
</div>

---

### 🆕 What's New in v1.6.3

* **Direct First-Launch Permissions (No Guide / Setup Page):** Removed `OnboardingWalkthroughScreen` and blocking `CompactSetupScreen` so NetCordon opens straight into the main app. Triggers sequential native popups (`Notifications` → `Shizuku` if running → `Battery Optimization`) while preserving `AppShieldService` auto-start.
* **Inline Usage Access Banner:** Added a clean inline banner on Home with an `Open` button (since Android requires Settings for `Usage Access`).
* **Compact Shizuku Retry Card:** Replaced the 3-step install checklist and `Get Shizuku` button with a minimal live status card (`Shizuku permission needed` / `Shizuku not running`). Tapping **Retry** refreshes live status and triggers the Shizuku permission popup directly when the service is running.
* **Settings Cleanup:** Removed `Test Shizuku Connection` and `Keep-Alive Guide` from Settings (`Engine`).

#### Recent Releases (`v1.6.0 – v1.6.2`)
* **v1.6.2:** Security & update hardening (HTTPS redirect checks, atomic `.part` downloads, ZIP/size APK checks, `goAsync()` & lifecycle guards, strict package validation) and App Lock / `AppShieldService` reliability fixes.
* **v1.6.1:** Removed `AnimatedSplashScreen` for instant launch.

* **CleanBar UI & Dialog Sync:** Ultra-compact dialogs & popups (`240dp`/`248dp`/`268dp`, `18dp` radius, `32dp` buttons) and download spinner fix when system animations are off (`0x`).
* **Minimal Settings Redesign:** Single-column grouped cards, **Permissions `x/6`** toggle subpage, unified **Themes** screen (Pure AMOLED toggle inside dark mode), **Diagnostic Logs** moved into **Tools & Security**, **Schedules** removed from Settings (kept as main tab), **Restore All Defaults**, **More apps** (`CleanBar` & `Notispool`), and version pill on **Check for Updates**.
* **Clean Header & Swipe Navigation:** Wordmark-only header (removed icon & status badge), `HorizontalPager` swipe across all 4 bottom tabs, and improved Back navigation.
* **Frosted App Lock & Trace-Draw Animation:** Upgraded biometric lock to a floating bottom sheet with a `withFrameNanos` Trace-Draw fingerprint animation.
* **12-Hour Update Notifications:** Silent `App Updates` channel with `Update Now` / `Later` → download progress → `Install` (no release notes clutter) and Settings toggle.
* **Seasonal Overlays & Monochrome Icon:** Auto-seasonal header overlays (Christmas / New Year / Republic Day) and Android 13+ `<monochrome>` adaptive icon layer.

---

### ⬇️ Download

Grab the latest signed, ad-free release APK (`NetCordon-v1.6.3.apk`, ~2.27 MB) from [GitHub Releases](https://github.com/sachinmandawi/NetCordon/releases/latest).

---

### 📋 Requirements

* Android 8.0 (Oreo) or higher (Android 8 – 15+)
* [Shizuku](https://shizuku.rikka.app/) running via Wireless Debugging or ADB

---

### 🛠️ Build from Source

```bash
git clone https://github.com/sachinmandawi/NetCordon.git
cd NetCordon/android_project
./gradlew assembleDebug
```

---

### ❤️ Support

NetCordon is free, open-source, and ad-free. If it helps you, optional tips help keep development going:

* **UPI (India):** `darkcaptain@ybl`
* **Binance Pay ID (Global):** `1138545342`

---

### 📱 More Apps by Sachin Mandawi

* **[CleanBar](https://github.com/sachinmandawi/CleanBar)** — 1-tap status bar hider via Shizuku.
* **[Notispool](https://github.com/sachinmandawi/Notispool)** — Notification history & recovery.

---

<div align="center">
  <sub>Developed with ❤️ by <a href="https://github.com/sachinmandawi">Sachin Mandawi</a> · Licensed under <a href="LICENSE">GPL-3.0</a> · Theme pack & Canvas wallpapers adapted from <a href="https://github.com/sachinmandawi/antigem-themes">antigem-themes</a> (<a href="https://github.com/antigem/antigem">antigem/antigem</a>)</sub>
</div>

---

## 👤 Author

**Sachin Mandawi** — *Software & Android Developer*
- 🌐 **Official Website & Portfolio:** [https://sachinmandawi.com](https://sachinmandawi.com)
- 💻 **GitHub:** [@sachinmandawi](https://github.com/sachinmandawi)
- 📷 **Instagram:** [@sachinmandawi](https://www.instagram.com/sachinmandawi)
- 📌 **Pinterest:** [in.pinterest.com/sachinmandawi](https://in.pinterest.com/sachinmandawi/)

---

### ☕ Support My Work

NetCordon is free and open source. If it helped you, consider supporting my work — every coffee helps me keep building and updating it. Thank you!

<div align="center">
  <a href="https://buymeacoffee.com/smandavi202">
    <img src="https://cdn.buymeacoffee.com/buttons/v2/default-yellow.png" alt="Buy Me A Coffee" width="260" />
  </a>
  <br />
  <a href="https://buymeacoffee.com/smandavi202"><img src="https://img.shields.io/badge/Buy_Me_A_Coffee-Support_My_Work-FFDD00?style=for-the-badge&logo=buymeacoffee&logoColor=black" alt="Support on Buy Me a Coffee" /></a>
</div>
