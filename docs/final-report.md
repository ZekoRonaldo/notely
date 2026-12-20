# Notely: the thirteen card styles. Final report

## 1. What existed before, and what was deleted

Before this change Notely had twelve card styles (Bold pastel, Dark luxe, Neo-brutalist, Paper note,
Ticket, Terminal, Frosted glass, Editorial, Aurora dark, Swiss minimal, Cover card, Jewel tones), a
five-swatch palette (Classic, Paper, Mint, Coral, Ink), a style picker sheet with five colours and
twelve styles, a full style screen, a six-preset theme (including AMOLED and dynamic colour) and a
`style` integer on every note.

Deleted, all of it with its code:

- Files: `domain/NoteStyle.kt`, `domain/CardStyle.kt`, `ui/cards/NoteCard.kt`,
  `ui/cards/NoteCardContract.kt`, `ui/cards/CardStyle.kt` and the whole `ui/cards/styles/` tree
  (twelve style objects), `ui/screens/StyleGallery.kt`.
- Tests: `NoteStyleContrastTest`, `CardStyleResolverTest`, `CardStyleMigrationTest`,
  `StylePreviewTest`, `CardGalleryUiTest`, `EditorStyleRenderTest`, `EditorPaletteUiTest`,
  `NoteStyleMigrationTest`.
- Settings entries: the theme presets, AMOLED and dynamic colour are gone from `Theme.kt` and the
  settings screen; the colour palette and the old style grid are gone from the editor sheet.
- Database: no column was dropped. `style` stays, unread. The twelve old style ids are gone from the
  code, and `MIGRATION_3_4` nulls any `cardStyle` that is not one of the thirteen.

## 2. What was added, and how

| File | What it holds |
| --- | --- |
| `ui/styles/StyleTokens.kt` | `StyleFamily`, `Blob`, `Star`, `Decoration`, `StyleTokens`, `Ink` contrast helpers, `BackdropScale` |
| `ui/styles/StyleCatalog.kt` | The thirteen token sets, with the spec's exact colours and sizes; `all`, `byId`, `require`, `fallback` |
| `ui/styles/StyleBackdrop.kt` | The one backdrop renderer: blobs, glows, moon, stars, spine, top rule, notches, barcode, clipped to the card's rounded rect |
| `ui/styles/CardContract.kt` | `NoteCardData`, `StyleMeta`, `StyleCard`, date formatters, `readingMinutes`, `cardSemantics`, `cardClick` |
| `ui/styles/cards/GlassCards.kt` | frosted_glass, glass_dawn, glass_voice |
| `ui/styles/cards/EditorialCards.kt` | editorial_magazine, book_review |
| `ui/styles/cards/AuroraCards.kt` | aurora_dark, aurora_ring, dream_journal, habit_streak |
| `ui/styles/cards/TerminalCards.kt` | terminal, logcat |
| `ui/styles/cards/TicketCards.kt` | ticket, boarding_pass |
| `ui/styles/StyleCardHost.kt` | `StyleCards.all` registry, `NoteCard`, badge placement |
| `ui/styles/LogParser.kt` | Logcat level/timestamp parsing |
| `ui/editor/EditorShell.kt` | The one editor frame: backdrop, ticket stub and punched divider, boarding pass header and route, header row |
| `ui/editor/EditorSkin.kt` | Tokens to page and ink |
| `ui/editor/EditorHeader.kt` | Per-style header, plus `EditorPreview`, which the debug gallery uses so a picture and the real screen come from the same shell |
| `ui/screens/StyleGalleryPair.kt` | Debug-only gallery: card and editor side by side, all thirteen, light and dark |
| `domain/NoteStyleId.kt` | The thirteen ids, `StyleMode`, `ListLayout` |
| `domain/StyleMapping.kt` | Category rules (English and Arabic), audio to glass_voice, stable hash fallback |
| `domain/StyleMetaJson.kt` | Encoding for the style meta (airport codes and cities, gate, date, time, sleep duration, rating, streak dates) |

**One token set per style.** A style's colours, radii, padding, type sizes, panel and chip fills, hint
and caret colours and its decoration are declared once in `StyleCatalog.kt`. The card reads them; the
editor reads the same values through `EditorSkin` and `EditorShell`. There is no second palette for
the editor anywhere.

**Adding a fourteenth style** is: one `tokens(...)` entry in `StyleCatalog.kt`, one object in the
matching family file implementing `StyleCard`, one line in `StyleCards.all`, and, if the style needs
furniture the editor does not already draw, one branch in `EditorShell`/`EditorHeader`. No other file
changes, and the gallery picks it up automatically.

## 3. Migration and tests

`NotelyDatabase` is version 4. `MIGRATION_3_4` adds the nullable `styleMeta` column and sets
`cardStyle` to null wherever it holds an id that is not one of the thirteen. Nothing else is touched:
no note is deleted, no field is rewritten, `style` is left as it was.

`StyleMigrationTest` opens a real schema-3 database holding three notes (one with an unknown style
id, one archived, one trashed with a checklist), runs the shipped migration, and checks that every
field survived, that the unknown style came back null, and that the note still opens, edits and
saves a style with its meta.

Test suite on the thirteen-style code: **61 tests, 0 failures** (`./gradlew testDebugUnitTest`). That
is the DAO, model, template, sync and merge tests plus the UI tests, among them `StylePairGalleryTest`
(26 screenshots, card and editor for all thirteen in light and dark), `EditorScreenRenderTest` (the
real editor screen in five styles), `StyleMappingTest` (9 tests) and `StyleMigrationTest`.

## 4. Deviations from the spec, and why

1. **No audio support in `glass_voice`.** The style draws a player, a waveform and a duration from the
   note's style meta. There is no recorder or player behind it, so the play button is a static shape
   and the timeline is a sample. Adding playback is a feature, not a restyle.
2. **Hint text is below 4.5:1 in the three glass styles.** The spec sets hints at white 55%; on the
   glass panels that measures 2.86 (frosted), 3.00 (dawn) and 3.47 (voice) against the worst point of
   the panel. Titles measure 5.50, 5.98 and 7.35, bodies 4.85, 5.21 and 6.34, eyebrows 4.49, 4.86 and
   5.87 (the frosted eyebrow was raised from 85% to 88% white, which takes it to 4.66). Rather than
   lift the hint opacity, the decoration behind the text was moved out of the text block.
3. **The gallery is debug-only.** `CardStyleScreen` is reachable from Settings in debug builds only,
   so the shipped app has one place to pick a style, the editor sheet.
4. **Logcat truncates on the card.** The card shows the tag row and up to two lines of the message
   with an ellipsis; the editor shows the whole message wrapped. The card has a fixed height in the
   list, so it cannot show an unbounded log.
5. **The old-style mapping is not built.** A note carrying one of the removed twelve styles comes
   back with no style, and the app chooses one for it. Mapping each old id to its nearest new style
   was deliberately left out of this change.
6. **The debug APK for the thirteen is built by CI.** R8 and full lint do not finish on this 2 GB
   machine; `.github/workflows/build-debug.yml` builds the APK, runs the tests and publishes the
   release.

## 5. Screenshots

`app/build/ui-screenshots/pair-<theme>-<style>.png`, twenty-six files: every style as card and editor
side by side, in light and dark. `editor13-*.png` holds five captures of the real editor screen. They
are produced by `StylePairGalleryTest` and `EditorScreenRenderTest`, from the same composables the app
draws.
