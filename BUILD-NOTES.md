# Build notes (internal, for the next run)

## Toolchain that works, verified by a successful build on 2026-12-18
- JDK 17: /home/sandbox/jdk17
- SDK: /home/sandbox/android-sdk — platforms 35, 36, 37.0, **37.2**; build-tools 34/35/36
- Gradle 9.9.4: /home/sandbox/gradle-9.9.4 (wrapper committed in the project)
- GRADLE_USER_HOME=/home/sandbox/.gradle

## Versions (all resolved and compiled together)
- AGP 9.5.3 (needs Gradle 9.1+, build-tools 36)
- Gradle 9.9.4
- Kotlin plugins 2.3.21 for compose + serialization only. **AGP 9 has built-in Kotlin: do NOT apply
  org.jetbrains.kotlin.android** — it fails with "no longer required for Kotlin support since AGP 9.0".
- KSP 2.3.16, Hilt 2.61 (Hilt 2.61 requires AGP 9.0+, so the project cannot go back to AGP 8.x)
- Compose BOM 2026.12.00, Room 2.8.5, WorkManager 2.12.0, Navigation 2.10.2, activity-compose 1.13.1,
  lifecycle 2.11.1, datastore 1.3.0, credentials 1.6.0, hilt-navigation-compose 1.4.0,
  security-crypto 1.1.0, Retrofit 3.0.0, OkHttp 5.5.1, kotlinx-serialization-json 1.13.0, coroutines 1.11.0
- **compileSdk = 37 + compileSdkMinor = 2** (platform android-37.2), targetSdk 35, minSdk 26.
  Reason: current AndroidX AAR metadata demands it — compose 1.13.1 requires 37.1,
  hilt-navigation-compose 1.4.0 requires 37. compileSdk 35 or 36 is impossible with this library set.
  Document this in the README as a deliberate deviation.

## Memory settings that survive this 2 GB box (no swap)
```
org.gradle.jvmargs=-Xmx896m -XX:MaxMetaspaceSize=384m
kotlin.daemon.jvmargs=-Xmx512m
org.gradle.parallel=false
org.gradle.workers.max=1
```
At -Xmx1536m and -Xmx1024m the daemon was OOM-killed during dexing and hiltJavaCompile.
Expect `assembleRelease` (R8) to be killed here; if it is, say so, do not claim it.

## Build commands
```
export JAVA_HOME=/home/sandbox/jdk17 ANDROID_HOME=/home/sandbox/android-sdk GRADLE_USER_HOME=/home/sandbox/.gradle
cd /downloads/notely && ./gradlew assembleDebug          # ~70s once cached
```
Restore the debug keystore first so its certificate never changes:
```
cp /downloads/notely/keystore/debug.keystore /home/sandbox/.android/debug.keystore
```

## Keystores
- release: /downloads/notely/keystore/notely-release.jks, alias notely,
  SHA-1 02:FE:38:19:94:11:3A:16:8D:65:22:E0:4D:66:9F:80:61:60:92:AD, password in /home/sandbox/.notely_ks_pw
- debug: /downloads/notely/keystore/debug.keystore,
  SHA-1 06:38:62:5A:4C:38:58:F8:CD:52:74:6D:95:29:B6:D1:93:5B:77:0E

## State
- Skeleton builds to an APK. No features implemented yet: MainActivity shows a placeholder.
- Next: Room entity/DAO/database + repository, notes list screen, then editor/colours/themes,
  then AI (must degrade to "needs a key"), then the sync screen (must show "not configured" when
  BuildConfig.WEB_CLIENT_ID is empty), then tests, lint, README.

## State after 22:07 run
Compiles: `./gradlew assembleDebug` BUILD SUCCESSFUL, app-debug.apk 26,028,098 bytes.
Implemented and compiling:
- domain: Note, ChecklistItem, NoteColor (12), NoteSort, SyncState, AppSettings, ThemeMode, ThemePreset (6)
- data/local: NoteEntity, NoteDao (active/archived/trash/search/pending sync), NotelyDatabase v1 (schema exported)
- data/repository: NotesRepository (Room source of truth, DIRTY marking, trash tombstones, 30-day purge)
- data/settings: SettingsRepository (DataStore)
- util/SecureKeyStore: EncryptedSharedPreferences for the Gemini key
- di/AppModule: Json, Room, DAO, DataStore
- ui/theme: Poppins (bundled TTFs), NotelyTypography, NotelyTheme with 6 presets + AMOLED + dynamic colour
- ui/screens: NotesListScreen (staggered grid + list, search, sort, pin/archive/trash menus),
  EditorScreen (title/body, 500ms debounced autosave, undo/redo, word+char count, 12-colour sheet, pin, trash),
  SettingsScreen (mode, palette, dynamic colour, text scale, grid, sort, Gemini key, sync "not set up yet")
- vm: NotesViewModel, EditorViewModel, SettingsViewModel
- MainActivity: Navigation Compose routes notes / editor/{noteId} / settings

Not written yet (next runs):
1. Checklists in the editor UI (model + storage already support them), labels UI, archive screen, trash screen with restore/purge
2. AI: PromptTemplates, Gemini streaming client, diff preview sheet, consent dialog, error states; must degrade when no key
3. Sync: Credential Manager sign-in, Drive REST (appDataFolder), SyncEngine, SyncWorker, conflict copies; screen must stay "not set up" when BuildConfig.WEB_CLIENT_ID is empty
4. Tests: sync conflict logic, AI response parsing, one Room DAO test (Robolectric)
5. lint, README, signed release APK (R8 may not fit in 2 GB here)

## State after the delivery run (22:50 on 2026-12-18)
- assembleDebug BUILD SUCCESSFUL: app-debug.apk 16,228,111 bytes, sha256 f18d7b6852f57b9454afb549b0a648bccf905f9bdb43ba8a417757c490eca1f9. Delivered to main as an attachment.
- testDebugUnitTest: 13 tests, 0 failures (NoteDaoTest with Robolectric, NoteModelTest, PromptTemplatesTest).
  Robolectric needed `unitTests.all { it.maxHeapSize = "640m"; it.maxParallelForks = 1 }` or the test worker OOM-kills the daemon on this box.
- lintDebug: 0 errors, 11 warnings (UseKtx x3, NewerVersionAvailable x3, MonochromeLauncherIcon x2, RedundantLabel, OldTargetApi, ObsoleteSdkInt). None blocking.
- Size work done: removed material-icons-extended (was ~30 MB of dex), removed WorkManager + hilt-work + hilt-compiler until sync exists, removed the WorkManager provider from the manifest. Native libs were never the issue (0.06 MB); fonts are 0.8 MB and stay.
- Build recipe that works: pkill daemons, then `./gradlew --console=plain --offline -Dorg.gradle.jvmargs=-Xmx1100m -XX:MaxMetaspaceSize=384m assembleDebug`. A dependency change forces a full re-dex that needs one uninterrupted ~60-90s run; a timed-out call loses that task's work.
- Next milestones: Google sign-in + Drive sync (needs the OAuth Web client ID), then polish (monochrome icon, redundant label), then a signed release built somewhere with more RAM.
