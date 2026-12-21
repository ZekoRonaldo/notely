# Notely

Offline-first notes for Android, with Google Drive sync and Gemini actions built in.

Kotlin, Jetpack Compose, Material 3, single activity, Navigation Compose, MVVM with Hilt, Room as the source of truth, DataStore for settings, WorkManager for the future sync. Package `com.example.notely`, minSdk 26, targetSdk 35.

## Build

```bash
# JDK 17, Android SDK with platform 37.2 and build-tools 36
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease      # needs keystore.properties, see below
./gradlew lint
./gradlew testDebugUnitTest          # unit tests and the UI tests, 62 in all
```

The release build shrinks with R8 by default. On a machine where R8 cannot finish, the local build
takes `-Pnotely.skipShrink=true`, which turns minification and resource shrinking off for that build
only. It is a deliberate, visible switch rather than a change to the committed release config, so a
CI build still produces the shrunk release.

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

## Google Drive sync

Sync is written, and the build carries the OAuth Web client ID, so the Settings screen offers a real
Google sign-in. The ID is committed in `app/build.gradle.kts` as the default and is not a secret: it
has to be inside every APK to work at all, it is readable in the dex of any build that can sign in,
and it is useless without the matching Android client and signing certificate. `local.properties`,
which is gitignored, can override it for a local experiment. `SyncClientIdTest` fails the build if the
ID is ever empty again, and the release build refuses to start without it. The Android OAuth client must be registered for the package `com.example.notely` and the
SHA-1 of the certificate the APK is signed with; a sign-in that fails on that shows a message naming
the SHA-1 rather than a generic refusal.

```
# local.properties (never committed)
notely.webClientId=1234-abc.apps.googleusercontent.com
```

### What to click in the Google Cloud Console

1. Create a project (or pick one), then **APIs & Services, Library**, and enable **Google Drive API**.
2. **APIs & Services, OAuth consent screen**: choose External, fill in the app name and your email,
   and add the scope `https://www.googleapis.com/auth/drive.appdata`. While the app is in "Testing"
   add your own Google account under **Test users**, otherwise sign-in is refused.
3. **APIs & Services, Credentials, Create credentials, OAuth client ID, Web application**. Copy the
   client ID into `local.properties` as above. This is the one Credential Manager uses.
4. **Create credentials, OAuth client ID, Android**. Set package name `com.example.notely` and the
   SHA-1 of the key that signed the build you are running:
   - debug builds: `06:38:62:5A:4C:38:58:F8:CD:52:74:6D:95:29:B6:D1:93:5B:77:0E`
   - a release build: `02:FE:38:19:94:11:3A:16:8D:65:22:E0:4D:66:9F:80:61:60:92:AD`
   You need both if you install both. This client is what lets the app ask for the Drive scope.
5. Rebuild. Settings then offers "Sign in with Google", shows the account, and gets a "Sync now"
   button.

The scope is `drive.appdata` only: a hidden folder that belongs to this app. The app cannot list,
read or write anything else in Drive, and the files do not appear in the Drive UI.

### How the sync works

- Room stays the source of truth. A note is written locally first and marked dirty; sync is what
  clears the mark, never the other way round.
- One JSON file per note in `appDataFolder`, carrying the note's own id, so a note is matched across
  devices by identity rather than by file name. That is what keeps the first sync from duplicating
  everything.
- Pull first, then push. The first run lists the folder and starts a change feed; every run after
  that asks `changes.list` from the stored page token, so a run costs one request per changed note.
- Conflicts are last-write-wins on `updatedAt`. The loser is not discarded: it is stored as a new
  note titled "<title> (Conflict copy)" and pushed, so both versions exist on both devices.
- Deletes are tombstones: the note is marked `PENDING_DELETE`, a tombstone JSON is written, and only
  then is the local row removed. A tombstone loses to an edit made after the delete, so a note can
  come back rather than vanish.
- WorkManager runs a periodic sync every 15 minutes (network required, exponential backoff), plus one
  immediate job after an edit and one when the app comes to the foreground. All of it is unique work,
  so a burst of edits leaves one job behind rather than a queue.
- Failures are named and handled: not signed in, revoked access, no network, rate limit (403/429 with
  `Retry-After`), server errors, and partial failure where some notes move and the rest stay dirty for
  the next run. Nothing is dropped on a failure.

### Known limitations of sync

- **No refresh token.** A client-side Google sign-in does not get one. The access token lasts about an
  hour; the background job uses it while it is valid, and once it expires the periodic sync stops
  doing anything until the app is opened again, which asks Google for a fresh token silently. Fixing
  that properly means a server holding an offline refresh token, which this app deliberately does not
  have.
- **Sign-in has not been run on a device.** The client ID is in the build and the screens are wired
  to the current Google APIs, but no Google account has completed the flow on this machine, so the
  first real sign-in will be his. Everything behind it (merge, conflict, tombstone, page token,
  push/pull) is covered by tests against a fake Drive.
- **The sign-in expires every seven days.** While the Google project is in Testing, Google ends the
  grant after seven days. The app treats that as a re-sign-in, not an error: Settings keeps the
  account name and asks for a fresh sign-in in as many words.
- **One device.** Nothing here has synced against a real second phone.

## Card styles

A note's card is one of eleven, and each style is a whole look: the card in the list and the page
the editor writes on are drawn from one token set, so they cannot drift apart.

Every style is a `StyleTokens` value in `ui/styles/StyleCatalog.kt`: base colour, ink, accents, radii,
padding, title/body/eyebrow sizes, chip and panel fills, the hint and caret colours, and the
decoration (blobs, glows, moon and stars, spine, top rule, notches) with its positions. The card
component for each family lives in `ui/styles/cards/`, behind the `StyleCard` interface in
`ui/styles/CardContract.kt`; `StyleCards.all` in `ui/styles/StyleCardHost.kt` is the registry. The
backdrop is drawn once, in `ui/styles/StyleBackdrop.kt`, clipped to the card's own rounded rect, and
scaled by `BackdropScale` so the editor gets the same shapes at its larger size.

| Style | Card | Editor |
| --- | --- | --- |
| Frosted glass | Flat coloured circles under a translucent panel, category and icon on top, checklist rows under the title. | The same backdrop with one large glass panel holding title and body. |
| Glass dawn | Big time header, an evening/morning chip, checklist inside the glass panel. | Full-size backdrop, tappable time header, checklist as the primary surface, free text below it. |
| Glass voice | Glass panel with a play circle, a twelve-bar waveform, elapsed and total time. | Player at the top, then title and transcript in the same panel. |
| Editorial magazine | Masthead rule, serif headline, drop cap spanning two lines, reading time. | Cream page, serif type, the accent rule at the top. The drop cap stays on the card. |
| Book review | Paper page, serif title, star rating, a short review body, a byline rule. | The same paper and serif ink, rating row above the text. |
| Aurora dark | Deep navy with flat coloured glows, outline chip, checklist progress bar. | Navy page, the same glows, translucent panel. |
| Aurora ring | A progress ring beside the title and a goal label. | The ring scaled up beside the header, body under it. |
| Habit streak | A week of single letters, today filled, with a streak count. | The same week row above the writing area. |
| Terminal | Title bar with three dots and a filename, monospace body, block cursor. | Dark green page, monospace throughout, green headings and field borders. |
| Logcat | Level tags, timestamps and a monospace message column. | The same tag row and monospace body. |
| Ticket | Month, day and weekday on a green stub, a perforated divider with notches, the note on the tear-off side. | The stub and the punched divider are drawn by the editor too. |

Every card is presentation only. `NoteCardData` in `ui/styles/CardContract.kt` is the whole of what a
card can see: title, preview, category, tags, date, pinned, locked, checklist progress, attachment
hint, word count, day of month, position in its category, selection, the style's meta (airport codes
and cities, gate, date, time, sleep duration, rating, streak) and the note's own colour. Cards never
touch the database, a repository or a view model.

**How a note gets its style.** `cardStyle` is a nullable id on the note. When it is null,
`domain/StyleMapping.kt` reads the note's first label as a category (Travel, Daily plan, Essays,
Reading, Work, Goals, Habits, Code, Debug, Reminders, plus Arabic equivalents) and
picks the matching style; a note with an audio attachment becomes Glass voice; anything else gets a
style chosen from a hash of the note id, so the same note always looks the same. A style picked by
hand always wins. Settings can put every note on one style, and the list can run one or two columns.

**Nothing else was removed.** The old five palette colours and the twelve old card styles are gone,
with their components, their gallery screen and their tests. No other feature was touched: notes,
checklists, labels, search, pin, archive, trash, templates, the AI action and sync behave exactly as
before. `styleMeta` is an added nullable column; `style` stays in the database untouched.

**Schema.** `NotelyDatabase` is version 5. `MIGRATION_3_4` adds `styleMeta` and nulls any `cardStyle` that is
not one of the ids that existed then; `MIGRATION_4_5` clears `cardStyle` where it still says
`boarding_pass` and `MIGRATION_5_6` where it says `dream_journal`, both removed at his request, so
those notes resolve through the automatic mapping. `StyleMigrationTest` opens a real schema-3 database with three
notes in it (one carrying an unknown style id, one archived, one trashed with a checklist), upgrades
it through the shipped migration and checks that every field survived, that the unknown style came
back null, and that the note still opens, edits and saves a style and its meta.

**Accessibility.** Each card exposes one content description: title, category, date, and pinned,
locked or selected. Selection draws an outline and a check badge at the top end of full-bleed
headers, so it never covers the header text.

## The editor wears the card style

Opening a note does not drop the style at the list. `ui/editor/EditorShell.kt` is the one frame the
editor draws: the style's backdrop, its furniture (the ticket stub and punched divider, the boarding
pass header and route), and its header row. `ui/editor/EditorSkin.kt` turns the tokens into the page
and ink the fields use. The debug gallery renders the same shell, so a picture of a style and the
screen a reader sees come from one composable.

Three rules hold for every one of them. The ink is chosen from the style's tokens and checked with
the same contrast helpers the cards use. The toolbar does not move and nothing is pinned over the
writing area, so it stays reachable with the keyboard up. And the editor only changes what it draws:
autosave, undo and redo, checklists, labels, the AI action, pin and archive behave exactly as before.

## UI tests

The screens are tested by driving them, not by inspecting their view models. `app/src/test/java/com/example/notely/ui/`
holds Robolectric tests that render the real composables with a real Room database and the real view
models; only Drive and Google sign-in are faked, because neither exists on a build machine.

`UiHarness.kt` writes what the test actually rendered to `app/build/ui-screenshots/` as a PNG, so a
claim about the UI comes with a picture of it. The tests assert on rendered output: text on screen, a
swatch marked selected, a count in the drawer.

```bash
./gradlew testDebugUnitTest --tests "com.example.notely.ui.*"
```

On a small machine run one class at a time; the Robolectric JVM is the largest thing the build starts.

| Test | What it proves |
| --- | --- |
| `ScreenRenderTest` | The notes list renders a note that exists in the database. |
| `NavigationUiTest` | The drawer opens from the notes screen and every destination exists on a fresh install with counts at zero; after an upgrade the counts are right and Archive and Trash hold the notes an older build put there. |
| `ArchiveTrashUiTest` | An archived row from an older build appears and unarchives; a trashed row appears and restores; delete forever waits for the button; a note trashed forty days ago is still there when the trash is opened; Empty trash asks first and Cancel keeps everything. |
| `StylePairGalleryTest` | Renders all eleven styles as card and editor side by side in light and dark: 22 screenshots. |
| `EditorScreenRenderTest` | Drives the real editor screen in five styles and writes a screenshot of each. |
| `SyncClientIdTest` | The build carries the OAuth Web client ID, so a build cannot ship with sync silently switched off. |
| `StyleMappingTest` | The category rules, the Arabic labels, audio to Glass voice, a hand-picked style winning, every stored id resolving to itself, and the hash fallback being stable. |
| `StyleMigrationTest` | A real schema-3 database upgrades to 4 with every field intact and an unknown style nulled; a schema-4 database drops a boarding pass style and a schema-5 database drops a dream journal style, each keeping the rest. |
| `StylePickerUiTest` | The style sheet opens from a card's long-press menu, lists one block per style, and writes a screenshot of the sheet. |

## What was run, and what it said

| Check | Result |
| --- | --- |
| `./gradlew assembleDebug` | **passed** for 0.13, the eleven-style build with sync switched on: 18,894,293 bytes from this machine, sha256 `519d2b8eadc783785a9e77cc38f4ed1350296fd4e810452b7d5d843f00c3b411`; `aapt2 dump badging` reads package `com.example.notely`, versionCode 13, versionName 0.13, minSdk 26, targetSdk 35. CI rebuilds the same version and publishes it as `notely-debug-0.11.apk` with a `.sha256` file beside it; check the APK you download against that sidecar, because a build made on another machine is not byte-identical to this one. |
| `./gradlew testDebugUnitTest` | **passed**, 65 tests, 0 failures, on the eleven-style code. The unit tests cover Room DAO behaviour, the note model, every AI prompt template, the style mapping rules, the schema 3 to 4 migration against a real database, the merge rules, and the sync engine end to end against a real Room database and a fake Drive. The UI tests render and drive the real screens. |
| `./gradlew lintDebug` | Last full result before the eleven: **passed**, 0 errors, 13 warnings, none suppressed. Lint is run by CI on every push; it does not finish on this 2 GB machine. |
| `./gradlew assembleRelease` | Not run for the eleven. R8 needs more memory than this 2 GB machine has; the release workflow runs it. |

Installed on a phone: 0.5 was installed and tested by hand, which is where the missing Archive and
Trash screens came from. Nothing since has been run on a device.

## Not done yet

- A minified release APK built locally: R8 needs more memory than the 2 GB build machine has. CI
  produces the shrunk build.
- The old-style to new-style mapping: notes carrying one of the removed twelve styles come back with
  no style and the app chooses for them. Mapping each old id to its nearest new style is a small job
  and it is not built.

## Layout

```
app/src/main/java/com/example/notely/
  NotelyApp.kt        Hilt application, WorkManager configuration
  MainActivity.kt     single activity, navigation
  domain/             Note, ChecklistItem, NoteStyleId, StyleMapping, StyleMetaJson, NoteTemplates,
                      NoteSort, AppSettings
  data/local/         Room entity, DAO, database (schema 4)
  data/repository/    NotesRepository, the only writer to Room
  data/settings/      DataStore settings
  ai/                 PromptTemplates, GeminiClient (streaming)
  sync/               sync engine, merge rules, failures, state store, worker and scheduler
  sync/drive/         Drive REST client, models, token interceptor
  sync/auth/          Credential Manager sign-in and the Drive scope
  util/               SecureKeyStore (Android Keystore)
  di/                 Hilt module
  ui/theme/           Poppins typography, one accent, light and dark backgrounds
  ui/styles/          StyleTokens, StyleCatalog (the eleven), StyleBackdrop, CardContract,
                      LogParser, StyleCardHost, cards/ (the five card families)
  ui/editor/          EditorShell (the one frame), EditorSkin, EditorHeader, EditorPreview
  ui/screens/         NotesList, Editor, Library (archive/trash), Settings, StyleGalleryPair,
                      CardStylePickerSheet
  vm/                 NotesViewModel, EditorViewModel, SettingsViewModel
```
