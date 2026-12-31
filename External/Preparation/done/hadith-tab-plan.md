# Hadith Home Pill — Implementation Plan

Add **Hadith** as the second pill on the Home screen covering **Sahih al-Bukhari** and **Sahih Muslim**, with **Arabic + English** bundled offline and on-demand multi-language translations (including **Tamil**) via `fawazahmed0/hadith-api`.

## Settled Decisions

- **Home pill order:** `Quran` → `Hadith` → `Ponder`
- **Hadith home pill:** `title = "Hadith"`, `arabicLabel = "الحديث"`, `meta = ""` (no meta/count line)
- **Data delivery:** Bundle `hadith_core.db` in `android/app/src/main/assets/` (offline immediately)
- **Bukhari `book_number = 0` (306 rows, empty `book_name_en`):** Label as `"Uncategorized"` for now; revisit after live review
- **Reader default:** Translation (English built-in, or Tamil / any downloaded language) shown by default; **Arabic collapsed by default** with tap-to-expand inside each hadith card
- **Multi-language delivery:** Mirror `TranslationManager.kt` using `fawazahmed0/hadith-api` on jsDelivr CDN

## Data Snapshot (`External/data/quran.db`)

| Collection | Total | Books | Notes |
| --- | ---: | ---: | --- |
| `bukhari` | 7,580 | 97 named (`1–97`) + `0` (306 rows) | Zero missing `text_ar`/`text_en` |
| `muslim` | 7,360 | 57 (`0` = `Introduction`, 148 rows) | Zero missing `text_ar`/`text_en` |

- 26 rows across the dataset have fractional `hadith_number` values; keep `REAL` as part of the primary key and format integers without `.0` when `number % 1.0 == 0.0`.
- Existing source JSON files in `External/data/hadith/` (`ara-bukhari.json`, `eng-bukhari.json`, `ara-muslim.json`, `eng-muslim.json`) already use the `fawazahmed0/hadith-api` schema (`hadithnumber`, `text`, `metadata.sections`).

## 1. Data Packaging (`External/build_hadith_db.py`)

Create a standalone export script that reads `External/data/quran.db` and writes `android/app/src/main/assets/hadith_core.db` without touching `quran_core.db`:

- Tables:
  - `hadiths(collection TEXT NOT NULL, hadith_number REAL NOT NULL, book_number INTEGER, book_name_en TEXT, hadith_in_book INTEGER, text_en TEXT NOT NULL, text_ar TEXT NOT NULL, text_ar_clean TEXT NOT NULL, PRIMARY KEY (collection, hadith_number))`
  - `idx_hadiths_book ON hadiths(collection, book_number)`
  - `hadiths_fts` (FTS5 virtual table on `text_ar_clean`, `text_en` with `unicode61 remove_diacritics 2`)
- Normalize empty `book_name_en` for `bukhari` `book_number = 0` to `"Uncategorized"`.
- Run `VACUUM` and `PRAGMA optimize` before closing.

## 2. Data Layer (`android/app/src/main/java/com/quran/space/data/`)

### `HadithRepository.kt`

Mirror `QuranRepository.kt` (asset copy on first launch into app DB path, cached read-only `SQLiteDatabase`, `Dispatchers.IO` queries):

- Models:
  - `HadithCollection(id: String, nameEn: String, nameAr: String, hadithCount: Int, bookCount: Int)`
  - `HadithBook(collection: String, bookNumber: Int, nameEn: String, hadithCount: Int)`
  - `Hadith(collection: String, hadithNumber: Double, bookNumber: Int, bookNameEn: String, hadithInBook: Int?, textEn: String, textAr: String)`
- Helper `formatHadithNumber(n: Double): String` (`1.0` → `"1"`, `123.5` → `"123.5"`).
- Queries:
  - `getCollections(): List<HadithCollection>` (`bukhari` → `Sahih al-Bukhari` / `صحيح البخاري`, `muslim` → `Sahih Muslim` / `صحيح مسلم`)
  - `getBooks(collection: String): List<HadithBook>`
  - `getHadithsByBook(collection: String, bookNumber: Int): List<Hadith>`
  - `getHadith(collection: String, hadithNumber: Double): Hadith?`
  - `search(query: String, collection: String? = null, limit: Int = 20): List<Hadith>` via `hadiths_fts` with `bm25(hadiths_fts)`

### `HadithTranslationManager.kt`

Mirror `TranslationManager.kt` using `noBackupFilesDir/hadith_translations/`:

- **Catalog URL:** `https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions.min.json`
  - Filter to `bukhari` and `muslim` collections, excluding built-in `ara-*` and `eng-*`.
- **Download URL:** `https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/{editionId}.min.json`
  - Examples: `tam-bukhari`, `tam-muslim` (Tamil).
- **On-disk format:** Flatten each downloaded edition to `{ "<hadithnumber>": "<text>" }` JSON using atomic `.tmp` rename, tracked by `downloaded_meta.json`.
- **Built-in fallback:** `en` always resolves to `hadith.textEn` from `hadith_core.db`. For any downloaded language, if a specific `hadithnumber` is missing, fall back to built-in English rather than showing blank text.
- **Language coupling:** Match the active Quran translation language code where available (e.g., `ta` → `tam-bukhari` / `tam-muslim`, `en` → built-in English). If a language pack is not yet downloaded, show a 1-tap download action in the Hadith translation picker / Settings.
- **Tamil rendering:** Rely on Android system Tamil font fallback first; verify line height and glyph clipping on device during live review.

## 3. Navigation & UI (`MainActivity.kt`, `QuranSpaceApp.kt`)

### Wiring
- Instantiate `HadithRepository` and `HadithTranslationManager` in `MainActivity.kt` and pass them to `QuranSpaceApp`.

### Home Screen
- Insert second `HomePill` between `Quran` and `Ponder`:
  - `title = "Hadith"`
  - `arabicLabel = "الحديث"`
  - `meta = ""`

### Routes
Extend `Route`, `Route.depth()`, and `navigateBack()`:
- `HadithCollections` (depth 1) — two vellum cards for Sahih al-Bukhari and Sahih Muslim.
- `HadithBooks(collection: String)` (depth 2) — scrollable list of books with number, title, and hadith count.
- `HadithReader(collection: String, bookNumber: Int, initialHadith: Double? = null)` (depth 3) — vertical reader of hadith cards styled with existing `vellumSurface`, `SpacePalette`, `arabicFontFamily`, `arabicSize`, and `translationSize`.

### Hadith Card Design
- Top metadata row: collection + book name on left, subtle tabular `#number` badge on right.
- Collapsible Arabic pill above translation: compact `"Show Arabic / عرض العربية"` tap target (collapsed by default). Tapping expands the RTL Arabic block (`arabicFontFamily`, `arabicInk`, generous line-height) above a subtle hairline divider.
- Active translation text block shown by default below the Arabic pill (`englishInk`, `translationSize`, LTR for English/Tamil).
- Subtle footer tag for active translation language (e.g. `EN` / `தமிழ்` or `Fallback: EN` when missing in a downloaded pack).
- Bottom bar translation toggle / long-press picker supports switching between built-in English and downloaded languages (plus 1-tap download for Tamil and other editions).

### Search
- Add `Hadith` filter chip (`excludeHadith`) and results section in `SearchSheet` backed by `HadithRepository.search(...)`.
- Tapping a search hit opens `HadithReader(hit.collection, hit.bookNumber, hit.hadithNumber)`.

## 4. Verification Checklist (When Implementing)

- [ ] Run `External/build_hadith_db.py` and verify row counts (`7,580` Bukhari, `7,360` Muslim) and APK asset size.
- [ ] Verify `bukhari` `book_number = 0` appears as `"Uncategorized"` and confirm whether to keep, rename, or hide after live review.
- [ ] Verify fractional `hadith_number` formatting (`123.5` stays `123.5`, `1.0` renders `1`).
- [ ] Test Tamil download (`tam-bukhari`, `tam-muslim`), offline read, and English fallback for any missing numbers.
- [ ] Verify Light, Dark, and Black theme modes + `arabicSize` / `translationSize` sliders.
- [ ] Run `trail build` after code changes.
- [ ] Ask explicit user permission before running any Android APK build or `adb` install.
