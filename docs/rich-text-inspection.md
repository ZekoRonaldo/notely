# Rich-text toolkit. Section 0 inspection report

Written before any code changed, against commit 55ff15c (0.13, eleven styles).

## 1. Framework

Kotlin, Jetpack Compose with Material 3, one Activity (`MainActivity`) and Navigation Compose. Hilt
for dependency injection, Room for storage, DataStore for settings, WorkManager for the background
sync, kotlinx.serialization for every JSON payload. Minimum SDK 26, target 35, compiled against 37.2.

## 2. The text input the editor uses today

The editor screen (`ui/screens/EditorScreen.kt`) is a Compose screen inside `EditorShell`, which
supplies the style's backdrop, header and furniture. The writing surface is a Material 3 `TextField`
bound to a `TextFieldValue` for the body (`var bodyValue by remember(state.id) { mutableStateOf(
TextFieldValue(state.body)) }`), so the selection and the IME composing region are already available
to the app. The title is a second `TextField`. Checklist rows are their own fields. The editor's
ink, type family and sizes come from `EditorSkin` and the style tokens.

## 3. How the body is stored

Room table `notes`. The text is one `TEXT` column, `body: String`, with `title: String` beside it.
There is no length cap in code. The note also carries `checklistJson`, `labels` (JSON), `color`,
`style`, `cardStyle`, `styleMeta` and the sync bookkeeping (`syncState`, `remoteFileId`,
`remoteVersion`, timestamps).

## 4. How checklists are stored

Separately, not inline. `checklistJson` holds a serialized list of checklist items (id, text,
checked). The editor edits them as rows; the list cards compute `checklistDone` and `checklistTotal`
by counting that list, and `glass_dawn`, `aurora_dark` and `aurora_ring` read those same counts. So
there is already a single source of truth, and the spec's Checklist button has to insert or focus
that existing list rather than create a second one.

## 5. How search, sync, list previews, share and export read the body

- Search: `NoteDao` runs a SQL `LIKE` over `title`, `body` and `labels`. It reads `body`, so it keeps
  working untouched.
- Sync: one JSON file per note in the Drive app data folder, `RemoteNote`, carrying id, title, body,
  checklist, colour, style, cardStyle, styleMeta, labels, flags and timestamps. The shared `Json` is
  configured with `ignoreUnknownKeys = true`, so adding a nullable field is safe in both directions:
  new builds read old files (field absent, default null) and old builds ignore the new field.
- List cards: `NoteCardData.preview` is built from `body`; cards never touch the database. Rich spans
  will not be rendered there, per the spec.
- Share, export, backup, import: none of these exist in the app today. There is no `ACTION_SEND`
  share, no export to file, no backup/restore. The spec's requirements for them therefore have
  nothing to preserve, and I will not add new formats for them.
- Lock and encryption: the app has no lock feature. Cards have a `locked` slot and render it, but
  nothing sets it and nothing is encrypted. So the spec's locked-note requirement has nothing to
  extend yet; when a lock lands it must cover the new field the same way it covers `body`.

## 6. How undo and redo work

`EditorViewModel` keeps two `ArrayDeque`s of `Pair<String, String>` — the title and the body at each
step, 100 deep — plus `canUndo`/`canRedo` in the UI state. Undo restores a whole snapshot, so
extending it to formatting means adding the spans to that snapshot, not a second stack.

## 7. Approach chosen, and why

Own span layer, no third-party library. The body stays exactly what it is today, a plain string, and
formatting lives in one new nullable column beside it. Rendering builds an `AnnotatedString` from the
body plus the spans and hands it to the existing `TextField` through a `VisualTransformation` with an
offset mapping, so the text the user edits is still the plain body and the stored text is never
rewritten with markers. That keeps search, sync, previews and the plain-text guarantee intact, and it
avoids a rich-text library whose own model would have to be kept in step with `body`.

List markers ("•", "1.") are the one place where the drawn text differs from the stored text; the
offset mapping handles the shift, which is the main piece of care in this design.

## 8. Files I expect to touch

- New: `domain/RichText.kt` (span model, normalisation), `domain/RichSpansJson.kt` (codec, schema v1),
  `ui/editor/RichTextStyle.kt` (span to `AnnotatedString`), `ui/editor/FormattingToolbar.kt`,
  `ui/editor/FormattingActions.kt`, `ui/editor/FindReplace.kt`, `ui/editor/MarkdownShortcuts.kt`,
  `ui/editor/Palette.kt` (per-style semantic colours), plus tests.
- Changed: `NoteEntity`, `Note`, `NotelyDatabase` (schema 7 and a migration), `RemoteNote`,
  `NotesRepository`, `EditorViewModel` (snapshots carry spans), `EditorScreen` (toolbar, panel, find),
  `EditorSkin`/`StyleTokens` (heading sizes, palette hooks), `SettingsRepository`/`AppSettings`
  (section 4.7 only), `NotesListScreen` (unchanged preview behaviour), README and the final report.

## 9. Conflicts with the spec, and how they are resolved

1. The spec lists thirteen styles including `boarding_pass` and `dream_journal`. Both were removed at
   his request (0.12 and 0.13). Building against the eleven that remain, with those spec lines
   dropped. Settled by him.
2. The spec makes `terminal` and `logcat` plain-text styles. He overrode that: the full toolkit goes
   on all eleven, keeping logcat's I/W/E/D quick-insert row and the live syntax colouring as style
   features. Settled by him.
3. The spec assumes checklists may be inline text; they are separate rows. The Checklist button will
   insert or focus the existing list.
4. The spec asks that locked notes encrypt formatting; there is no lock in the app. Nothing to do,
   recorded here.
5. The spec asks that backup, export, import and share carry the new field; none of them exist. Not
   adding them.

## 10. Risks I will report on rather than hide

- List markers and IME composition: the offset mapping must stay correct while a composing region is
  open (Arabic, predictive text). If a case cannot be made exact, I will say which.
- A selection mini-bar over the system selection handles is the likeliest thing to be skipped; the
  spec allows skipping it if it cannot be placed cleanly.
- Performance with 50,000 characters and 500 spans: I will measure typing latency and report the
  number rather than assert it.
