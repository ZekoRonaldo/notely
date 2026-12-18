# Notely

Offline-first notes for Android, with Google Drive sync planned and Gemini actions built in.

Kotlin, Jetpack Compose, Material 3, single activity, Navigation Compose, MVVM with Hilt, Room as the source of truth, DataStore for settings, WorkManager for the future sync. Package `com.example.notely`, minSdk 26, targetSdk 35.

## Build

```bash
# JDK 17, Android SDK with platform 37.2 and build-tools 36
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease      # needs keystore.properties, see below
./gradlew lint
./gradlew testDebugUnitTest
```

**compileSdk is 37 with compileSdkMinor 2, not 35.** Current AndroidX AAR metadata requires it: hilt-navigation-compose 1.4.0 needs compileSdk 37 and Compose 1.13.1 needs 37.1. minSdk stays 26 and targetSdk stays 35 as specified.

## Signing a release build

A keystore is already generated and ships in `keystore/notely-release.jks` (alias `notely`, RSA 2048, valid until 2054). Its password is in the vault, not in this repository.

```bash
cat > keystore.properties <<'PROPS'
storeFile=/absolute/path/to/keystore/notely-release.jks
storePassword=YOUR_PASSWORD
keyAlias=notely
keyPassword=YOUR_PASSWORD
PROPS

./gradlew assembleRelease
$ANDROID_HOME/build-tools/36.0.0/apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

`keystore.properties`, `*.jks` and `*.keystore` are gitignored. Keep the keystore safe: without it you cannot update the app later without uninstalling it first.

Two certificate fingerprints, both verified with keytool:

| Build | SHA-1 |
| --- | --- |
| debug (`keystore/debug.keystore`, alias `androiddebugkey`, storepass `android`) | `06:38:62:5A:4C:38:58:F8:CD:52:74:6D:95:29:B6:D1:93:5B:77:0E` |
| release (`keystore/notely-release.jks`, alias `notely`) | `02:FE:38:19:94:11:3A:16:8D:65:22:E0:4D:66:9F:80:61:60:92:AD` |

## Gemini API key

Get a key from aistudio.google.com, then paste it into Settings inside the app. It is encrypted with an AES-256-GCM key held by the Android Keystore; only ciphertext is written to the app's preferences. It is never in source, never in git and never logged. With no key saved, every AI action explains that it needs one and offers to open Settings; nothing is sent.

The model defaults to `gemini-4-neon`, checked against Google's model list on 18 December 2026, and is editable in Settings so a rename does not need a rebuild.

## Google Drive sync (not in this build)

Sync is not implemented yet and the Settings screen says so plainly. When it lands it needs an OAuth client from the Google Cloud Console with this package name and the two SHA-1s above, plus a Web client ID placed in `local.properties`:

```
notely.webClientId=1234-abc.apps.googleusercontent.com
```

The build reads that into `BuildConfig.WEB_CLIENT_ID`. While it is empty the app treats sync as "not configured" and never shows a sign-in button that would fail.

## Per-note styles

A note's style is separate from its colour, so two notes with the same colour can still look
different. All five are chosen in the same bottom sheet as the colour, and the default for new notes
lives in Settings.

| Style | What it draws |
| --- | --- |
| Classic | Rounded card filled with the note colour, soft shadow. |
| Paper | A softer, slightly muted fill on a tighter corner with a faint dot grain drawn in code, so it costs nothing in the APK. |
| Outline | No fill at all: the colour becomes a 1.5 dp border and the text sits on the page. |
| Filled | The colour takes the whole card and the text flips to whichever of the two inks contrasts better. |
| Minimal | No card, no border: just the text on the page background. |

Text colour is never left to the theme. `domain/NoteStyle.kt` resolves the ink for every style and
colour with WCAG relative luminance, and `NoteStyleContrastTest` walks all five styles against all
twelve colours in both light and dark and fails the build if any combination drops below 4.5:1. The
lowest ratio in the current palette is 7.99:1.

The style is stored as a new column, so the database moved to schema 2 with a real migration
(`NotelyDatabase.MIGRATION_1_2`) that adds the column with a default of 0, which is Classic.
`NoteStyleMigrationTest` builds a database with the schema-1 DDL and its four indices, upgrades it
through the shipped migration, and checks that a note written before styles existed comes back
intact and reads as Classic.

## What is in the app today

- Notes list: staggered grid or single list, search across title/body/labels, sort by updated/created/title, per-note menu for pin, archive and trash, large FAB.
- Templates: the + button offers a blank note or one of three starters (checklist, meeting note, journal entry), each filled with real headings rather than placeholder text.
- Editor: title and body, autosave 500 ms after you stop typing plus a save on leaving, undo and redo, word and character counts, pin, move to trash.
- Per-note look: five styles (Classic, Paper, Outline, Filled, Minimal) beside the 12-colour palette in one sheet, with a default style in Settings for new notes. Each note keeps its own style and colour.
- Checklists and labels inside the editor.
- Archive and trash screens with restore, delete forever, and a 30-day purge that runs when the trash is opened.
- Themes: six presets (Ocean, Sunset, Forest, Grape, Candy, Mono), light/dark/system/AMOLED, dynamic colour on Android 12+, applied instantly and persisted.
- Poppins typography, bundled as five TTF files, nothing downloaded at runtime.
- AI actions on the selection (or the whole note): enhance, proofread, professional, casual, shorten, expand, summarize, fix formatting, translate into 13 languages, continue writing, generate title, extract action items. Streaming answer, original-versus-result preview, Replace, Insert below, Copy, Discard, Retry, one-time consent, and explicit errors for a missing key, a rejected key, quota, offline and empty answers. Every prompt lives in `ai/PromptTemplates.kt`.
- Only INTERNET and ACCESS_NETWORK_STATE are requested by this app's own code. WorkManager adds WAKE_LOCK, RECEIVE_BOOT_COMPLETED and FOREGROUND_SERVICE, which its background work requires; USE_BIOMETRIC and USE_FINGERPRINT are explicitly removed at manifest merge because the app never asks for biometrics.

## What was run, and what it said

| Check | Result |
| --- | --- |
| `./gradlew assembleDebug` | **passed**. `app/build/outputs/apk/debug/app-debug.apk`, 16,267,243 bytes (15.5 MB), sha256 `221d1282f405ee3bc217c55c45d8a70017c84181437bd75401c6b9613d1f5e8b` |
| `aapt2 dump badging` on that APK | package `com.example.notely`, label "Notely", versionName 1.0, minSdk 26, targetSdk 35 |
| `aapt2 dump permissions` on that APK | INTERNET, ACCESS_NETWORK_STATE, plus AndroidX's own DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION. Nothing else. |
| `./gradlew testDebugUnitTest` | **passed**, 26 tests, 0 failures: Room DAO (active/archived/trash filtering, pinned ordering, search across title/body/labels, pending-sync query, purge cutoff, checklist and label round trip), the note model, every AI prompt template, the style contrast matrix (5 styles x 12 colours x light and dark), the schema 1 to 2 migration against a real schema-1 database, and the template content |
| `./gradlew lintDebug` | **passed**, 0 errors, 11 warnings. The warnings are cosmetic: 3 UseKtx suggestions, 3 NewerVersionAvailable (alpha versions lint suggests but that would not build here), 2 missing monochrome launcher icons, a redundant activity label, targetSdk 35 while the latest is higher, and one obsolete SDK check. |
| `./gradlew assembleRelease` (R8) | **not run here**. R8 needs more memory than this 2 GB build machine has; the signing procedure above is the documented path. |

Not run on a phone: nothing in this project has been installed or launched on a device.

## Not done yet

- Google sign-in and Drive sync (milestone 4). Needs the OAuth client.
- Unit tests for the sync conflict logic and AI response parsing (milestone 5).
- A signed release APK: R8 needs more memory than the 2 GB build machine has, so the release path is documented above rather than produced here.

## Layout

```
app/src/main/assets/                     (nothing yet)
app/src/main/java/com/example/notely/
  NotelyApp.kt        Hilt application, WorkManager configuration
  MainActivity.kt     single activity, navigation
  domain/             Note, ChecklistItem, NoteColor, NoteStyle and NoteAppearance (colours and
                      contrast), NoteTemplates, NoteSort, AppSettings, ThemePreset
  data/local/         Room entity, DAO, database
  data/repository/    NotesRepository, the only writer to Room
  data/settings/      DataStore settings
  ai/                 PromptTemplates, GeminiClient (streaming)
  util/               SecureKeyStore (Android Keystore)
  di/                 Hilt module
  ui/theme/           Poppins typography, six presets, AMOLED, dynamic colour
  ui/screens/         NotesList, Editor, Library (archive/trash), Settings
  vm/                 NotesViewModel, EditorViewModel, SettingsViewModel
```
