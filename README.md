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

Sync is written and compiles. It cannot run until you create an OAuth client in your own Google
Cloud project and put its Web client ID in `local.properties`; until then the Settings screen says
"not set up" and nothing is sent anywhere. That is a configuration value, not a stub: with a client
ID the whole path below is live.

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
- **Sign-in has never been run.** There is no client ID in this build and no Google account attached
  to this machine, so the Credential Manager and consent screens are written against the current
  Google APIs but not exercised. Everything behind them (merge, conflict, tombstone, page token,
  push/pull) is covered by tests against a fake Drive.
- **One device.** Nothing here has synced against a real second phone.

## Card styles

A note's card is one of twelve, and they differ in shape, layout and typography, not in colour. Each
style is its own component in `ui/cards/styles/`, behind the `NoteCardStyle` interface in
`ui/cards/NoteCardContract.kt`; `AllCardStyles` in `ui/cards/NoteCard.kt` is the registry. Adding a
thirteenth style is a new object plus one line in that list.

| Style | What it draws |
| --- | --- |
| Bold pastel | Rounded pastel block, an icon coin, a category chip, date and checklist progress. Five pastel sets. |
| Dark luxe | Near-black card, thin gold rule under an uppercase eyebrow, serif title, gold footer. |
| Neo-brutalist | Hard black border, a solid offset block behind it, boxy tags. No blur anywhere. |
| Paper note | A ruled sheet with a strip of tape over the top edge, tilted 1.6 degrees, alternating by position. |
| Ticket | A stub with month, day and weekday, a perforated divider with notches cut out of it, and the note on the tear-off side. |
| Terminal | Title bar with three dots and a filename, monospace body, a blinking block cursor. |
| Frosted glass | Flat coloured circles under a translucent panel. No blur in the list: the translucent fill is the fallback. |
| Editorial | Magazine page: masthead rule, serif headline, hairline, a real drop cap spanning two lines, reading time. |
| Aurora dark | Deep navy with flat coloured glows, an outline chip, a checklist progress bar. |
| Swiss minimal | White card, a large number, one hairline rule, a strict text column. |
| Cover card | A decorated header band with a ring, a circle and an icon tile, and a plain body underneath. |
| Jewel tones | Small dense tiles in emerald, sapphire, amethyst or ruby. A note's own colour picks the jewel. |

Every card is presentation only. `NoteCardData` in `ui/cards/NoteCardContract.kt` is the whole of
what a card can see: title, preview, category, tags, date, pinned, locked, checklist progress,
attachment hint, word count, day of month, position, selection, and the note's colour. The cards
never touch the database, a repository or a view model.

**How a note gets its style.** `ui/cards/CardStyle.kt` holds the rules. In automatic mode the first
label is read as the category (Ideas, Work, Travel, Code, Journal and so on), a note carrying its
own palette colour gets a Jewel tone, and anything else gets a style chosen from a hash of the note
id, so the same note always looks the same. A style picked by hand always wins. Settings can also
put every note on one style.

**Notely has no lock and no attachments.** The card contract has both slots and every card renders
them, but nothing sets them today, so no card shows a lock or hides its body. Adding a real lock is a
feature, not a restyle.

**The old five styles are dormant.** The `style` column stays in the database untouched; no row is
rewritten. Cards ignore it. A note written before this build therefore looks the way the app chooses
for it, not the way its old Classic or Paper said.

**Schema.** The card style is a nullable `cardStyle` column added in schema 3 with
`NotelyDatabase.MIGRATION_2_3`. Existing rows keep every field and get null, which means "the app
decides". `CardStyleMigrationTest` opens a real schema-2 database with three notes in it (one
carrying an old style value, one archived, one trashed with a checklist), upgrades it through the
shipped migration, and checks that every field survived, that no note was given a style behind his
back, and that a note with an old style still opens, edits and saves a new card style.

**Accessibility.** Each card exposes one content description: title, category, date, and pinned,
locked or selected. Titles clamp at two lines and bodies at three, except Swiss and Jewel at two.
Selection draws an outline and a check badge at the leading corner on top of whatever the style drew.

## The editor wears the card style

Opening a note does not drop the style at the list. `ui/editor/EditorSkin.kt` maps every card style to
the paper and ink the editor writes on: the surface colour, the title and body ink, the typeface
(sans, serif or mono), the title and body sizes, and the frame the style asks for.

| Style | Editor |
| --- | --- |
| Bold pastel | The pastel surface with its own dark ink; a note on the default colour gets a pastel set. |
| Dark luxe | Near-black page, serif title, gold accents, thin gold border. |
| Neo-brutalist | The pastel fill with a hard black border. No offset block: it would fight the layout. |
| Paper note | Ruled paper, serif type, rules behind the writing only. |
| Ticket | The white ticket body with its green ink and dark green top bar. The stub stays on the card. |
| Terminal | Dark green page, monospace throughout, green headings and field borders. |
| Frosted glass | The coloured backdrop with its circles at the corners and a glass panel over the writing. |
| Editorial | Cream page, serif type, the accent rule at the top. The drop cap stays on the card. |
| Aurora dark | Navy page with the glow circles and a translucent panel. |
| Swiss minimal | White page, black ink, the red accent. The big number stays on the card. |
| Cover card | White page with the variant's ink and its header colour as the top bar. The header band stays on the card. |
| Jewel tones | The jewel's fill, border and ink. |

Three rules hold for every one of them. The ink is chosen with the same contrast function the cards
use, so text never falls below the ratio the spec sets. The toolbar does not move and nothing is
pinned over the writing area, so it stays reachable with the keyboard up. And the editor only changes
what it draws: autosave, undo and redo, checklists, labels, the AI action, pin and archive behave
exactly as before.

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
| `EditorPaletteUiTest` | The pencil opens the sheet; a swatch tap moves the ring and reaches the note; Done commits and the colour survives reopening through a new view model; every style can be picked and sticks. |
| `ArchiveTrashUiTest` | An archived row from an older build appears and unarchives; a trashed row appears and restores; delete forever waits for the button; a note trashed forty days ago is still there when the trash is opened; Empty trash asks first and Cancel keeps everything. |
| `StylePreviewTest` | Renders all five old palette styles together in light and dark. |
| `CardGalleryUiTest` | Renders all twelve card styles in light and dark, one screenshot per style, and drives the card style picker and the full style screen. |
| `EditorStyleRenderTest` | Renders the editor in six card styles, light and dark, so the page, the ink, the placeholders and the footer can be checked by eye against the card. |

## What was run, and what it said

| Check | Result |
| --- | --- |
| `./gradlew assembleDebug` | **passed**. `app/build/outputs/apk/debug/app-debug.apk`, 18,681,238 bytes (17.8 MB), sha256 `3f4dd45e083855ab2a020114daa29a13f3edc3f1b4ca4b5a6db3fe24cc96cf34`, built from commit `dda7008`. |
| `aapt2 dump badging` on that APK | package `com.example.notely`, label "Notely", versionCode 6, versionName 0.6, minSdk 26, targetSdk 35 |
| `aapt2 dump permissions` on that APK | INTERNET and ACCESS_NETWORK_STATE from this app, plus WAKE_LOCK, RECEIVE_BOOT_COMPLETED and FOREGROUND_SERVICE, which WorkManager adds for the 15 minute sync, and AndroidX's own DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION. Nothing else, and still no biometrics. |
| `./gradlew testDebugUnitTest` | **passed**, 79 tests, 0 failures: 62 unit tests plus 17 UI tests that render and drive the real screens (see above). The unit tests cover Room DAO (active/archived/trash filtering, pinned ordering, search across title/body/labels, pending-sync query, purge cutoff, checklist and label round trip), the note model, every AI prompt template, the style contrast matrix (5 styles x 12 colours x light and dark), the schema 1 to 2 migration against a real schema-1 database, the template content, the merge rules on their own, and the sync engine end to end against a real Room database and a fake Drive (first sync both ways, no duplicates, both conflict directions, tombstones in both directions, delete-push, the change feed on the second run, one note failing without stopping the rest, a rate-limited run, and an unconfigured build doing nothing) |
| `./gradlew lintDebug` | **passed**, 0 errors, 13 warnings, none of them suppressed: 5 UseKtx suggestions, 3 NewerVersionAvailable (alpha versions lint suggests but would not build here), 2 missing monochrome launcher icons, a redundant activity label, targetSdk 35 while the latest is higher, and one obsolete SDK check. |
| `./gradlew assembleRelease -Pnotely.skipShrink=true` | **passed**, signed with the release key. `app/build/outputs/apk/release/app-release.apk`, 13,626,452 bytes, sha256 `f0dee2443a246d957807049468e9086a58721aae8b6afb464db3a853a57b306a`, certificate SHA-1 `02:FE:38:19:94:11:3A:16:8D:65:22:E0:4D:66:9F:80:61:60:92:AD`. Not minified: R8 does not finish on this 2 GB machine, so this APK is built with shrinking off. The committed config keeps shrinking on. |

Installed on a phone: 0.5 was installed and tested by hand, which is where the missing Archive and Trash screens came from. 0.6 has not been run on a device yet.

## Not done yet

- Unit tests for the sync conflict logic and AI response parsing (milestone 5).
- A minified release APK: R8 needs more memory than the 2 GB build machine has. The release APK built here is signed but unshrunk; CI produces the shrunk one.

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
  sync/               sync engine, merge rules, failures, state store, worker and scheduler
  sync/drive/         Drive REST client, models, token interceptor
  sync/auth/          Credential Manager sign-in and the Drive scope
  util/               SecureKeyStore (Android Keystore)
  di/                 Hilt module
  ui/theme/           Poppins typography, six presets, AMOLED, dynamic colour
  ui/screens/         NotesList, Editor, Library (archive/trash), Settings
  vm/                 NotesViewModel, EditorViewModel, SettingsViewModel
```
