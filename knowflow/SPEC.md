# KnowFlow — Build Spec (v1)

Offline-first personal knowledge base: markdown notes, tags, `[[wiki-link]]` backlinks, Room FTS4 full-text search, favorites, zip export/import, WorkManager periodic backup, dark mode.

**Min SDK 26, compile/target SDK 35.** Package root: `dev.anish.knowflow`. The Gradle spine, Hilt application class, WorkManager Hilt wiring, theme, and `MainActivity` already exist and compile — do not modify build files except to add nothing; all needed dependencies are already declared.

## Out of v1 (do NOT build)
Cloud sync, collaboration, rich media embeds, graph visualization, settings screen beyond dark-mode-follows-system.

## Architecture (strict layering)

```
dev.anish.knowflow
├── data/
│   ├── db/        Room: entities, DAOs, database, FTS
│   ├── repo/      NoteRepository (single source of truth)
│   └── backup/    Zip export/import + BackupWorker (WorkManager)
├── domain/        PURE KOTLIN (no Android imports) — unit-testable
│   ├── WikiLinkParser.kt      [[link]] extraction
│   ├── BacklinkResolver.kt    title→note matching, case-insensitive
│   └── MarkdownExport.kt      note ↔ markdown file round-trip (frontmatter)
└── ui/
    ├── notelist/  list + search + tag filter + favorites toggle
    ├── editor/    edit screen (markdown source + preview toggle)
    ├── detail/    rendered view + backlinks panel
    └── theme/     (exists)
```

## Room schema (v1, `room.schemaLocation` already configured)

- `notes`: id (PK autogen Long), title (unique-ish, not enforced), body, createdAt, updatedAt (epoch millis), isFavorite (Boolean, default false)
- `tags`: id PK, name (unique, lowercase, indexed)
- `note_tag_cross_ref`: noteId + tagId composite PK, FKs with CASCADE delete
- `note_links`: sourceNoteId, targetTitle (TEXT — links stored by title so they survive target deletion), composite PK (sourceNoteId, targetTitle), FK source CASCADE
- `notes_fts`: FTS4 entity with `contentEntity = NoteEntity`, columns title + body

DAO requirements:
- `NoteDao`: CRUD, observe all (Flow), observe by id, favorites, search via `JOIN notes_fts ON notes.id = notes_fts.rowid WHERE notes_fts MATCH :query`, notes-by-tag
- `TagDao`: upsert-by-name (lowercase), tags-for-note, all tags with note counts
- `NoteLinkDao`: replace links for a note (transaction: delete then insert), backlinks query = `SELECT notes.* FROM notes JOIN note_links ON note_links.sourceNoteId = notes.id WHERE note_links.targetTitle = :title COLLATE NOCASE`

Repository: on every note save → parse wiki links from body (domain), replace `note_links` rows, upsert tags. Tags are entered in the editor as a comma-separated chip field.

## Domain contracts (write JUnit tests FIRST for these — fixtures below)

`WikiLinkParser.extractLinks(body: String): List<String>`
- `[[Title]]` → "Title"; `[[Title|alias]]` → "Title"; trims inner whitespace
- Ignores: empty `[[]]`, unclosed `[[foo`, links inside fenced code blocks (``` … ```) and inline code spans (`` ` ``)
- Dedupes case-insensitively, preserves first-seen casing, preserves order

`BacklinkResolver.resolve(allNotes: List<NoteRef>, target: NoteRef): List<NoteRef>`
- NoteRef(id, title, outgoingLinkTitles). Returns notes whose outgoing links contain target.title case-insensitively, excluding target itself. (DB query mirrors this; domain version exists to be exhaustively tested.)

`MarkdownExport`
- `toMarkdown(note, tags)`: YAML frontmatter (title, tags, createdAt, updatedAt, favorite) + body
- `fromMarkdown(text)`: inverse. Round-trip MUST be lossless for title/body/tags/favorite/timestamps — assert `fromMarkdown(toMarkdown(n)) == n` in tests, including bodies that themselves contain `---` lines and frontmatter-like text.

## Export / Import (data/backup)
- Export: all notes → `knowflow-export-<timestamp>.zip` of `<sanitized-title>-<id>.md` files written via `Context.filesDir` then shared with `ACTION_SEND` (FileProvider). Add the FileProvider manifest entry + `res/xml/file_paths.xml`.
- Import: SAF `ACTION_OPEN_DOCUMENT` (zip) → parse each .md via `MarkdownExport.fromMarkdown` → insert (new ids, re-parse links/tags).
- `BackupWorker` (`@HiltWorker`): periodic (24h, requires storage none — internal dir), writes the same zip to `filesDir/backups/`, keeps last 3. Schedule with `enqueueUniquePeriodicWork(KEEP)` so it is idempotent.

## UI (Material 3, dark mode follows system — theme exists)
- NavHost routes: `notes` (list), `editor/{noteId}` (-1 = new), `detail/{noteId}`
- List screen: LazyColumn of cards (title, body snippet, tag chips, favorite star), top search bar (FTS-backed, debounced 300ms), tag filter row, FAB → new note
- Editor: title field, tags field (comma separated), body TextField; toggle to preview rendered markdown (commonmark → AnnotatedString: headings, bold, italic, inline code, code block, bullet list, links incl. wiki-links highlighted)
- Detail: rendered markdown, tag chips, favorite toggle, edit button, **Backlinks** section listing linking notes (tap → navigate), wiki-links tappable (navigate by title; if missing, offer "Create note 'X'")
- Every screen gets a `@Preview` composable
- ViewModels: `@HiltViewModel`, expose `StateFlow<UiState>`, collect with `collectAsStateWithLifecycle`

## Seed data (first run only, DataStore-free: check `notes` count == 0 in repository init path or RoomDatabase.Callback)
Seed 4 notes that link to each other (e.g. "Welcome to KnowFlow" links to [[Markdown Tips]] and [[Project Ideas]]; "Project Ideas" links to [[Markdown Tips]]), with tags (`guide`, `ideas`), one favorite. This makes backlinks/search demoable immediately.

## Verification gates (the loop terminators)
1. `./gradlew test` green — JUnit covers: WikiLinkParser (≥10 cases incl. code-block exclusion, alias, dedupe), BacklinkResolver (≥4 cases), MarkdownExport round-trip (≥5 cases incl. adversarial bodies)
2. `./gradlew assembleDebug` clean
3. `./gradlew lintDebug` no errors (warnings OK)
4. DAO instrumentation tests written (FTS search returns expected hits; backlink query; cascade delete) — run on emulator
5. SMOKE.md walkthrough documented: create linked notes → search → see backlinks → export

## Conventions
- Pure Kotlin in `domain/` — zero `android.*` imports (enforced by JVM unit tests compiling against it)
- No wildcard imports. Immutable data classes for UI state. One ViewModel per screen.
- KDoc only where intent is non-obvious.
