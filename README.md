# TKE Lift Tracker — Android

Offline-first Android app that replaces the Excel lift-installation project
tracker. Designed for **one user on one tablet** (optionally a phone), updated
manually via sideloaded APK, with **no cloud, no logins, no background sync**.

All data lives in a local Room (SQLite) database. Backups are exported as
encrypted `.ltbak` files the user moves around via Bluetooth, email, Files, or
USB — the same share sheet the PDF / Excel exports use.

---

## Tech stack

| Concern            | Choice                                        |
|--------------------|-----------------------------------------------|
| Language           | Kotlin 1.9.24                                 |
| UI                 | Jetpack Compose + Material 3                  |
| Architecture       | Clean / MVVM (UI → VM → Repository → DAO)     |
| Local DB           | Room 2.6.1 with WAL + cascade FKs             |
| DI                 | Hand-rolled `ServiceLocator` + VM factory     |
| Coroutines / Flow  | kotlinx.coroutines 1.8.1                      |
| PDF export         | `android.graphics.pdf.PdfDocument` (built-in) |
| Excel export       | Apache POI 5.2.5 (`poi-ooxml`)                |
| Backup format      | Proprietary `.ltbak`: AES-256-GCM + PBKDF2    |
| Min / target SDK   | 26 / 34                                       |

No third-party analytics, crash reporting, or network calls. The app requests
**zero runtime permissions** — storage access goes through the Storage Access
Framework and FileProvider, so nothing needs approval.

---

## Project layout

```
LiftTracker/
├── build.gradle.kts              # Root Gradle
├── settings.gradle.kts
├── app/
│   ├── build.gradle.kts          # App module — dependencies, signing, Compose
│   ├── proguard-rules.pro
│   ├── schemas/                  # Auto-generated Room schema JSONs (commit these!)
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/tke/lifttracker/
│       │   ├── LiftTrackerApp.kt            # Application — init DI + seed
│       │   ├── MainActivity.kt              # Compose host
│       │   ├── data/
│       │   │   ├── entity/                  # Room @Entity classes
│       │   │   ├── dao/                     # DAOs
│       │   │   ├── database/                # AppDatabase, Seeder, Converters
│       │   │   └── repository/              # Thin wrappers over DAOs
│       │   ├── domain/
│       │   │   ├── logic/LiftCalculations   # Option-B rules — LOCKED
│       │   │   └── model/                   # UI-facing data classes
│       │   ├── ui/
│       │   │   ├── theme/                   # Palette + typography (TKE brand)
│       │   │   ├── navigation/              # Routes + NavHost
│       │   │   ├── components/              # BrandHeader, formatters
│       │   │   ├── home/                    # Home (job list)
│       │   │   ├── newjob/                  # 3-step Add Site wizard
│       │   │   ├── lift/                    # Tabs: Tasks/Weekly/Summary/Exports
│       │   │   └── settings/                # Backup & Restore
│       │   ├── export/                      # PdfExporter, ExcelExporter
│       │   ├── backup/                      # BackupManager, BackupCodec (.ltbak)
│       │   └── di/                          # ServiceLocator, ViewModelFactory
│       └── res/                             # colors, strings, themes, drawables
└── app/src/test/                            # Unit tests for business logic
```

---

## Assumptions (stated upfront)

1. **One user, one device.** No accounts, no sync, no conflict handling.
2. **Manual APK updates.** Data persists between APK upgrades because Android
   keeps the DB unless the app is uninstalled. The user is prompted to export a
   `.ltbak` backup before a major update.
3. **Time zone.** Job start dates are stored as `LocalDate` epoch-day integers.
   Week math uses `ceiling((today − startDate) / 7)`. No DST sensitivity.
4. **Baseline tasks.** 25 realistic placeholder tasks are seeded on first
   launch (see `DatabaseSeeder.kt`). Adjust the list before release if the
   team has a canonical catalog — bumping the DB version is only required if
   you change the *schema*, not the seed data.
5. **Week numbers run 1..durationWeeks.** The DB column allows 1..52 so
   unforeseen overruns aren't blocked, but the Weekly tab only renders up to
   the declared duration.
6. **Option-B calculations are locked.** See `domain/logic/LiftCalculations.kt`.
   Unit tests in `app/src/test/` guard the rules — do not relax them without
   updating both tests and the spec.
7. **TKE brand asset.** The repo ships a **placeholder vector** at
   `res/drawable/ic_tke_logo.xml`. To use the real gradient lockup, drop the
   supplied PNG at `res/drawable-xxhdpi/ic_tke_logo.png` (or equivalent density
   buckets) and delete the placeholder XML — Android resolves the PNG first.
   Do **not** recolor, stretch or crop the supplied artwork.

---

## Build

### One-time tooling

Install any recent Android Studio **Hedgehog (2023.1.1+)** or the command-line
tools. You'll need:

- JDK 17 (bundled with Android Studio)
- Android SDK platform 34
- Build tools ≥ 34.0.0

### Regenerate the Gradle wrapper (first checkout only)

This repo ships `gradlew`, `gradle/wrapper/gradle-wrapper.properties`, and a
`.gitignore` — but **not** the binary `gradle-wrapper.jar`. Generate it once:

```bash
cd LiftTracker
gradle wrapper --gradle-version 8.9
```

If you don't have a system `gradle`, open the project in Android Studio and let
it regenerate the wrapper for you.

### Build the APK

```bash
./gradlew :app:assembleRelease    # signed release APK (see signing below)
./gradlew :app:assembleDebug      # unsigned debug APK for local testing
```

Output paths:

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

### Run unit tests

```bash
./gradlew :app:testDebugUnitTest
```

These cover the Option-B calculations in `LiftCalculations`.

---

## Signing the APK for sideload

You cannot install release APKs that are unsigned. Create a keystore once and
keep it somewhere safe (backed up — losing the key means future updates have
to be installed as a fresh app, wiping data).

```bash
keytool -genkeypair -v \
  -keystore lifttracker.jks \
  -alias lifttracker \
  -keyalg RSA -keysize 4096 \
  -validity 9125 \
  -storetype PKCS12
```

Then drop the following into `LiftTracker/local.properties` (the file is
git-ignored):

```
LIFTTRACKER_KEYSTORE=/Users/you/keystores/lifttracker.jks
LIFTTRACKER_KEYSTORE_PASSWORD=...
LIFTTRACKER_KEY_ALIAS=lifttracker
LIFTTRACKER_KEY_PASSWORD=...
```

`./gradlew :app:assembleRelease` will now produce a signed APK at
`app/build/outputs/apk/release/app-release.apk`.

---

## Sideload onto the tablet

1. On the device: **Settings → Security → Install unknown apps** — allow your
   file manager (or the share target you use) to install APKs.
2. Transfer the APK via USB, Bluetooth, email, or any share target.
3. Tap the APK in the file manager and confirm the install prompt.

### Updating an existing install

- Keep the **same keystore** for every release. If the signing key changes,
  Android refuses the update and the user must uninstall first (destroying
  data).
- Before tapping "Install" on the new APK, the in-app **Backup & Restore**
  screen prominently suggests exporting a `.ltbak` first. The app itself does
  not need a backup to survive an update (Room + the sqlite file are preserved),
  but the `.ltbak` is the disaster-recovery path if the install fails or the
  tablet dies.

---

## Screens & flows

### Home (`/home`)

- Grid of site cards (two columns on tablet, one on phone).
- Each card: site name, lift count, weeks elapsed / total, remaining hours.
- Remaining < 0 → outlined & labelled in `TkeRed`.
- FAB: **Add New Site**.
- Long-press a card → archive / complete / delete menu.
- Header gear icon → **Backup & Restore**.

### Add New Site (`/new_job`)

Three linear steps, progress bar across the top:

1. Name, start date (date picker), duration in weeks.
2. Number of lifts (auto-named Lift 1..N, renameable later).
3. Inclusion + optional hour overrides for each baseline task.

Creation runs in one Room transaction — partial state cannot appear if the
app is killed mid-write.

### Lift (`/lift/{jobId}/{liftId}`)

Header: site title, back, and a lift switcher chip. Four tabs:

- **Tasks** — include toggle, name, baseline, override (editable), actual
  (calc), remaining (red when negative), completed checkbox.
- **Weekly Entry** — task × week matrix. Tap a cell → focused dialog to enter
  hours. Current week column highlighted in dark steel.
- **Summary** — four large tiles: baseline, actual, remaining, % elapsed.
- **Exports** — buttons for A3 PDF / summary PDF / flat XLSX, each firing the
  Android share sheet.

### Backup & Restore (`/backup`)

- Export: enter + confirm a passphrase, pick a location via SAF, receive a
  `.ltbak` file at that URI **and** under `files/backups/`.
- Import: pick a `.ltbak`, re-enter the passphrase, confirm the replace-all
  warning. Restore runs inside one DB transaction so a failure rolls back.

---

## The `.ltbak` format

Binary, versioned, encrypted.

```
  0  1  2  3        4     5..8         9..24      25..36        37..40   41..
  L  T  B  K   | fmt=1 | iter (BE u32) | salt[16] | iv[12]  | ctLen u32 | ciphertext
```

- PBKDF2-HmacSHA256, 310 000 iterations (OWASP 2023 guidance for SHA-256).
- Salt is 16 bytes random per file; IV is 12 bytes random per file.
- AES-256-GCM with a 128-bit auth tag (appended to ciphertext by JCE).
- Plaintext is the JSON-serialized `BackupPayload` (kotlinx.serialization).
- Empty passphrase is allowed; the file is still encrypted, just with low
  effective entropy — the UI warns users to pick a real passphrase.

Parsing errors surface as typed exceptions so the UI distinguishes "wrong
passphrase" from "not a .ltbak file".

---

## Out of scope (reinforced)

- No cloud, no auth, no multi-device.
- No SharePoint / M365 / Power Apps.
- No push / local notifications.
- No role / permission management.
- No live dashboards or scheduled jobs.

If someone asks for any of the above later, they need a server — not this app.

---

## Handoff checklist for a human developer

- [ ] Replace `res/drawable/ic_tke_logo.xml` with the supplied gradient PNG.
- [ ] Confirm `BASELINE_TASKS` in `DatabaseSeeder.kt` matches the canonical
      task list TKE wants shipped.
- [ ] Generate a release keystore, store it in a password manager, and set
      `local.properties` accordingly.
- [ ] Run `./gradlew :app:testDebugUnitTest` — all green before first install.
- [ ] Build `:app:assembleRelease`, verify the APK installs cleanly on the
      target tablet.
- [ ] Perform a manual smoke test:
      create a site → log a few weekly entries → export each PDF + Excel →
      export a `.ltbak`, uninstall, reinstall, restore, verify data matches.

---

## License

Internal TKE tooling. No open-source release intended. All bundled
dependencies retain their upstream licenses (Apache POI → Apache 2.0,
AndroidX / Jetpack → Apache 2.0, kotlinx.serialization → Apache 2.0).
