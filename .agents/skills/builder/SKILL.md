---
name: builder
description: >
  Android wiring audit, verification, build, and install workflow for
  com.alquran.space (android/). Use when asked to check wiring, test, build,
  package, or install the Android app. Always clarifies debug vs release when
  the prompt does not specify one.
---

# Builder

Strict build and verification companion for `android/` (`com.alquran.space`).
Stay terse in chat (caveman/direct). Report exact paths, sizes, errors, and
what was skipped.

## 1. Gate: Clarify Build Type & Scope First

Before running any Gradle APK task (`assembleDebug`, `assembleRelease`,
`bundleDebug`, `bundleRelease`):

1. **Permission:** Never build an APK without explicit user permission
   (`AGENTS.md`).
2. **Debug vs Release:**
   - Prompt specifies `debug` → run `assembleDebug` only.
   - Prompt specifies `release` → run `assembleRelease` only.
   - Prompt is ambiguous (e.g. `build`, `build + install`, `rebuild`) →
     **stop and ask:** "Debug or release build?" Never guess and never build
     both unprompted.
3. **Install:** After a successful build, check `adb devices`:
   - One device connected (`device` state) → install with `adb -s <serial> install -r`, launch via `monkey`, and run the smoke `logcat` check.
   - No device connected → notify user (e.g. "No adb device connected; skipped install.").
   - Multiple devices connected → notify and ask which serial to install to.
   - Skip install only if the user explicitly says `build only` / `no install`.

## 2. Wiring Audit (Before Building)

Use `trail` first (`trail map`, `trail skeleton`, `trail grep`) before opening
large files. Check every affected seam:

- **DI & manifest:** `MainActivity.kt` constructs and passes every repository
  and manager into `QuranSpaceApp`. `AndroidManifest.xml` has required
  permissions (e.g. `INTERNET` for CDN downloads) and `Theme.QuranSpace`.
- **Routes & back nav:** Every `Route` subtype has a `depth()` branch, a
  `when (current)` renderer in `QuranSpaceApp.kt`, and a `navigateBack()` case.
  `BackHandler` closes `activeSheet` before popping `route`.
- **Sheets & bottom bar:** Every `ActiveSheet` value has an `AnimatedVisibility`
  block, close callback, and matching `BottomMainBar` trigger. Confirm no
  sheet traps taps or stays open across incompatible route changes.
- **Search & callbacks:** `SearchSheet` renders every result list, filter chip
  toggles the right `exclude*` flag, and item clicks navigate to the target
  route with `activeSheet = ActiveSheet.NONE`.
- **Assets & SQLite schemas:** Run a Python read-only check verifying tables,
  columns, FTS5 joins, row counts, and `PRAGMA user_version` against repository
  `DB_VERSION` constants:
  - `android/app/src/main/assets/quran_core.db` ↔ `QuranRepository.DB_VERSION`
  - `android/app/src/main/assets/hadith_core.db` ↔ `HadithRepository.DB_VERSION`
- **State & edge cases:** Flag non-persisted UI state (e.g. `remember` instead
  of `JournalRepository`), concurrent-action guards (e.g. double download),
  and out-of-scope variable references inside Compose `LazyColumn` items.
- **ProGuard / R8 (release only):** Confirm `proguard-rules.pro` covers any
  reflection/JNI/SVG library used (`androidsvg-aar`, `backdrop`).

Report blockers separately from minor non-blocking notes. Do not silently edit
unrelated code; fix only build-breaking issues or items the user asked to fix.

## 3. Build Commands

Run from `android/`:

- **Debug:**
  ```bash
  cd android && ./gradlew assembleDebug && ls -lh app/build/outputs/apk/debug/app-debug.apk
  ```
- **Release:**
  AGP 8.7.1 lint crashes against Kotlin 2.2.21 (`IncompatibleClassChangeError`
  on `KaCallableMemberCall` in `lintVitalAnalyzeRelease`). Skip `lintVital*`
  until AGP is upgraded:
  ```bash
  cd android && ./gradlew assembleRelease -x lintVitalRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease && ls -lh app/build/outputs/apk/release/app-release.apk
  ```

Wait for background Gradle tasks to finish; never poll. If a build fails,
read the exact compiler error, fix the minimal root cause, and re-run only
the requested variant.

## 4. Testing & Smoke Verification

No `android/app/src/test` or `androidTest` suites exist yet.

1. **Always (when checking wiring):** SQLite schema + FTS5 query check via
   `python3`.
2. **After build (auto-install if single device available):**
   - Check `adb devices`.
   - If 0 devices: notify and skip install.
   - If >1 devices: list serials and ask which device.
   - If 1 device:
     ```bash
     adb -s <serial> install -r <apk-path> && \
     adb -s <serial> shell monkey -p com.alquran.space -c android.intent.category.LAUNCHER 1
     ```
   - Smoke log check: inspect recent `logcat` after launch for
     `FATAL EXCEPTION` / `AndroidRuntime` crashes (e.g.
     `adb -s <serial> logcat -d -t 80 | grep -E "FATAL EXCEPTION|AndroidRuntime|com.alquran.space" || true`).
3. **Never claim unrun checks passed:** Explicitly list what was not checked
   (e.g. R8 runtime behavior, live CDN downloads, specific screens not tapped).

## 5. Response Format

- First line: outcome (`PASS`/`FAIL`), variant, APK path & size, duration, install status (`installed on <serial>` / `no device` / `skipped`).
- Wiring bullets: blockers (if any), verified seams, minor notes (untouched).
- Last line: skipped checks + risks.

## 6. Changelog & Versioning

- Root `CHANGELOG.md`: plain caveman style, no code names or jargon, only `Add` and `Fix`.
- Keep `## Unreleased` on top for debug/WIP work.
- On `release` build: tag `## vX.Y — YYYY-MM-DD`, bump `versionName` (start `0.1`, increment `.1`, `0.9` → `1.0` unless user says otherwise) and increment `versionCode`.
