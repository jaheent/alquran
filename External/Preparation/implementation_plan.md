# Implementation Plan: Small APK + Dynamic Ponder via `jaheent/alqurandata`

## Goal

1. **Smaller APK & faster rebuilds:** Move `hadith_core.db` (`50 MB` raw) out of `android/app/src/main/assets/` and download `hadith_core.db.gz` (`13.6 MB`) once on demand from `jaheent/alqurandata` (`data-v1`).
2. **Dynamic Ponder (no APK rebuilds):** Serve `entries.json` from `jaheent/alqurandata` (`main`), cache locally in `noBackupFilesDir`, and keep the bundled `assets/entries.json` as an offline fallback.
3. **Clear data-source boundary:** All text, vector, translation, hadith DB, and ponder data come strictly from `jaheent/alqurandata`. Audio MP3 recitations stay on existing public audio CDNs (non-goal to mirror).

## Current State (Already Live)

- Public repo: `https://github.com/jaheent/alqurandata` (`main`)
- Release `data-v1` (142 assets, `183.3 MB`, verified HTTP `200`):
  - `madani_1441h.zip` (`103.4 MB` — 604 `svg.gz` + 604 `json`)
  - `hadith_core.db.gz` (`13.6 MB` — compressed from `50 MB`)
  - `quran_translations_catalog.json` + 123 `quran-tr_<id>.json.gz` editions (`en.sahih` built in)
  - `hadith_translations_catalog.json` + 14 `hadith-tr_<id>.json.gz` editions
  - `manifest.json` (URLs, sizes, SHA-256)
- Already repointed in Android:
  - [HttpCache.kt](file:///home/jaheen/Projects/Quran/android/app/src/main/java/com/quran/space/data/HttpCache.kt) (`downloadGzipToFile` + `instanceFollowRedirects = true`)
  - [MadaniPackManager.kt](file:///home/jaheen/Projects/Quran/android/app/src/main/java/com/quran/space/data/MadaniPackManager.kt) (single zip download + safe unzip)
  - [TranslationManager.kt](file:///home/jaheen/Projects/Quran/android/app/src/main/java/com/quran/space/data/TranslationManager.kt) (`data-v1` catalog + gzipped flat JSON)
  - [HadithTranslationManager.kt](file:///home/jaheen/Projects/Quran/android/app/src/main/java/com/quran/space/data/HadithTranslationManager.kt) (`data-v1` catalog + gzipped flat JSON)
- Auto Backup fix applied in [AndroidManifest.xml](file:///home/jaheen/Projects/Quran/android/app/src/main/AndroidManifest.xml#L7) (`android:allowBackup="false"`).

---

## Phase 1: Move `hadith_core.db` Out of APK Assets (~50 MB saved)

### 1. Extend `HttpCache` + add pack status/download helper
**Files:**
- [HttpCache.kt](file:///home/jaheen/Projects/Quran/android/app/src/main/java/com/quran/space/data/HttpCache.kt)
  - Extend `downloadGzipToFile(...)` with optional `onProgress: ((downloaded: Long, total: Long) -> Unit)? = null` and `expectedSha256: String? = null` (stream via `DigestInputStream` in one pass — no extra `.gz.tmp` file; only rename `tmp` to `dest` if SHA-256 matches, otherwise delete `tmp` and return `false`). Handle `total <= 0L` gracefully with an indeterminate progress bar. Do not add a duplicate downloader.
- [HadithRepository.kt](file:///home/jaheen/Projects/Quran/android/app/src/main/java/com/quran/space/data/HadithRepository.kt)
  - `dbFile` already lives at `File(appContext.noBackupFilesDir, "hadith_core.db")`.
  - Remove `copyAssetDb()` fallback when asset is removed; guard `openDbLocked()` to return `null` if `!dbFile.exists()`.
  - Guard `downloadPack` and `deletePack` with a `Mutex` (matching `MadaniPackManager.kt`) so deleting mid-download cannot leave a corrupt DB.
  - Existing v0.5 users already have `noBackupFilesDir/hadith_core.db` (`isInstalled() == true`) and keep working with zero re-download; if `candidate.version < DB_VERSION` later, close DB and prompt to re-download.
  - Expose:
    - `fun isInstalled(): Boolean = dbFile.exists() && dbFile.length() > 1_000_000L`
    - `suspend fun downloadPack(onProgress: (downloaded: Long, total: Long) -> Unit): Boolean`
      - Calls `HttpCache.downloadGzipToFile` for pinned `data-v1/hadith_core.db.gz` with pinned `expectedSha256`
      - Closes any previous DB handle before atomic rename into `hadith_core.db`
    - `suspend fun deletePack()` — holds `Mutex`, closes DB, deletes `dbFile` (lets users reclaim ~50 MB in Settings).
  - Keep all read/search methods safe when `!isInstalled()` (return empty lists instead of crashing).

### 2. Wire Settings + Hadith Screen UX
**Files:**
- [HadithScreens.kt](file:///home/jaheen/Projects/Quran/android/app/src/main/java/com/quran/space/ui/HadithScreens.kt)
  - When `!hadithRepository.isInstalled()`, show a clean empty state card with size label (`13.6 MB download · ~50 MB unpacked`), **Download Hadith Library** button, progress bar, and retry on error.
- [SettingsSheet.kt](file:///home/jaheen/Projects/Quran/android/app/src/main/java/com/quran/space/ui/SettingsSheet.kt)
  - Add a **Hadith Core Library (Bukhari & Muslim)** row under Downloads: Download / Progress / Installed + Delete.
- [QuranSpaceApp.kt](file:///home/jaheen/Projects/Quran/android/app/src/main/java/com/quran/space/ui/QuranSpaceApp.kt) & [SearchSheet.kt](file:///home/jaheen/Projects/Quran/android/app/src/main/java/com/quran/space/ui/SearchSheet.kt)
  - Hold `hadithInstalled` state, refresh after download/delete, and **reload `hadithCollections = hadithRepository.getCollections()`** after `downloadPack()` succeeds (clear it on `deletePack()`, and navigate back to `Route.HadithCollections` if inside a book/reader).
  - Skip both Hadith FTS search **and** `translatedHadithHits` search when `!hadithInstalled` (prevents dead search taps when a translation pack exists without the core DB).
  - When `!hadithInstalled` and the user searches Hadith (or enters a shortcut like `bukhari 1`), show a short `"Download Hadith Library first"` prompt/action instead of `"No matches"`.
- **Note on Onboarding:** Do **not** force `hadith_core.db.gz` download during onboarding (only Madani Mushaf is required on first launch; Hadith stays strictly on-demand).

### 3. Remove bundled asset & update references
- Delete `android/app/src/main/assets/hadith_core.db` (stays safely in `External/` and `jaheent/alqurandata` `data-v1`).
- Repoint [build_hadith_db.py](file:///home/jaheen/Projects/Quran/External/build_hadith_db.py#L9) `OUT_DB` to `External/data/hadith_core.db` so re-running it never re-bundles the 50 MB DB into the APK.
- Update [.agents/skills/builder/SKILL.md](file:///home/jaheen/Projects/Quran/.agents/skills/builder/SKILL.md#L56) schema check to inspect `External/data/hadith_core.db` (or skip when absent).
- Keep `android/app/src/main/assets/quran_core.db` (`9.1 MB`) bundled so the app opens immediately usable offline.

### Expected Impact
- APK drops by ~**50 MB uncompressed** (~**14–16 MB** compressed inside APK/AAB).
- Gradle asset packaging and incremental debug installs become noticeably faster.

---

## Phase 2: Dynamic Ponder (`entries.json`) from `jaheent/alqurandata`

### 1. Publish `entries.json` to `jaheent/alqurandata`
- Copy current `android/app/src/main/assets/entries.json` into `jaheent/alqurandata` repo at `main/ponder/entries.json` (and commit/push).
- Endpoint (updates within minutes of push, zero release needed):
  - `https://raw.githubusercontent.com/jaheent/alqurandata/main/ponder/entries.json`
- Optional workflow for you: keep authoring ponders locally, push `entries.json` to `jaheent/alqurandata` `main` whenever you add a new ponder.

### 2. Fetch, cache, and validate in `JournalRepository`
**File:** [JournalRepository.kt](file:///home/jaheen/Projects/Quran/android/app/src/main/java/com/quran/space/data/JournalRepository.kt)
- Cache path: `File(appContext.noBackupFilesDir, "ponder/entries.json")`.
- Load order in `loadJournal()`:
  1. Cached `noBackupFilesDir/ponder/entries.json` (if exists and valid JSON)
  2. Bundled `assets/entries.json` (offline fallback on brand-new install)
- Add `suspend fun syncRemoteJournal(): Result<JournalData>`:
  - Fetches `PONDER_URL` via `HttpCache.get()`
  - Parses the fetched string using the existing JSON parser (`topics`, `entries`, every entry's required fields, and at least 1 entry) **before** writing to disk — a typo inside any entry never overwrites a working cache.
  - Writes atomically to `entries.json.tmp` -> renames to `entries.json`
  - Returns parsed `JournalData` (on network or parse failure, keeps existing cache untouched).
- Guard `PonderVisualCard` against missing or unsafe remote asset paths: require `assetPath.startsWith("visuals/") && !assetPath.contains("..")` and verify `context.assets.open(assetPath).use {}` before rendering `WebView` — otherwise hide the card cleanly instead of showing `ERR_FILE_NOT_FOUND`.
- Preserve all existing read/bookmark state in `SharedPreferences` (keyed by entry `id`, unaffected by remote updates).

### 3. Trigger refresh in UI
**File:** [QuranSpaceApp.kt](file:///home/jaheen/Projects/Quran/android/app/src/main/java/com/quran/space/ui/QuranSpaceApp.kt) (and Ponder list screen)
- Run `syncRemoteJournal()` silently once on app startup (non-blocking, after `isReady = true`).
- Add a subtle refresh action on the Ponder screen so you can pull new ponders immediately after pushing to GitHub.

---

## Phase 3: Verification & Release Checklist

- [ ] Verify no external text/vector URLs remain in `android/` via `trail grep "https://" --in android/` (only `jaheent/alqurandata`, audio CDNs in `RecitationRepository.kt`, and Telegram link).
- [ ] Confirm `hadith_core.db.gz` SHA-256 matches `manifest.json` in `data-v1`.
- [ ] Add JVM unit test in `android/app/src/test/` for `JournalRepository` remote JSON parsing/validation (valid JSON, empty `entries`, and an entry missing `"topic"`).
- [ ] Test offline launch (fresh install, airplane mode): Quran opens from bundled `quran_core.db`, Ponder opens from bundled `assets/entries.json`, Hadith shows clean download prompt.
- [ ] Test online flow: download Madani zip -> download `hadith_core.db.gz` -> search Bukhari/Muslim -> push a test ponder to `jaheent/alqurandata/main/ponder/entries.json` -> verify it appears in app without rebuilding APK.
- [ ] Compare APK size before vs after removing `hadith_core.db` (only after explicit permission to run `./gradlew assembleDebug` / `assembleRelease`).

## Non-Goals / Kept As-Is

- Audio recitations (`RecitationRepository.kt`) remain on `mp3quran.net`, `download.quranicaudio.com`, `api.quran.com`, and `cdn.islamic.network` (full audio library is too large for GitHub).
- `quran_core.db` (`9.1 MB`) stays bundled in APK for instant offline first open.
- **No APK build or install** will be run until you explicitly approve.

## Decisions

1. **Versioning (`data-v1`):** Pin `data-v1` and `hadith_core.db.gz` SHA-256 for now (matches `MadaniPackManager`, `TranslationManager`, and `HadithTranslationManager`). Bump all four together when `data-v2` ships.
2. **Proceed order:** Confirm Phase 1 + Phase 2 together, or Phase 2 (Dynamic Ponder) first?
