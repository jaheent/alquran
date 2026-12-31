# Changelog

## Unreleased

## v0.2 — 2026-12-31

### Add
- Quran audio playback with background play, lock-screen controls, featured reciters, full reciter search, full-surah and ayah-by-ayah modes, and offline surah downloads.
- Notification permission prompt on newer Android phones so playback controls show up.

### Fix
- Kept active audio playback state when reopening the app.
- Fixed wrong surah starting if a reciter is missing an earlier surah file.
- Early play taps now wait until player finishes connecting instead of doing nothing.
- Stopped progress timer from running while audio is paused.
- Cleaned up failed audio downloads so broken temp files do not stay behind.
- Properly closed audio controller timer when leaving screen.
- Mini player now keeps showing the surah name after reopening the app while audio plays.
- Dragging the audio progress bar now jumps once on release instead of stuttering mid-drag.
- Stopped tapping two offline audio downloads at once.
- Hid offline full-surah save button while in ayah-by-ayah mode.

## v0.1 — 2026-12-31

### Add
- New first-time welcome setup. Pick theme, paper look, Arabic font, text sizes, color rules, and extra translations before download starts.
- New app icon and calm opening splash animation.
- Light and dark mode switch icon and clean close button icon.
- Offline Sahih al-Bukhari and Sahih Muslim reader with search and extra language downloads.
- Bundled visual study page inside Ponder entries.
- App remembers last picked Hadith language after closing and reopening.
- Saved setup step when screen rotates.
- Back button now moves back one setup step instead of closing app.

### Fix
- Stopped setup from replacing chosen Arabic font or color rules after download finishes.
- Setup now warns and lets you retry when an extra translation fails to download.
- Stopped tapping two Hadith language downloads at once from messing up progress text.
- Cleaned up failed offline page downloads so broken temp files do not stay behind.
- Stopped deleting offline pages from clashing with an active download.
- Made translation lookup safe when searching and downloading at the same time.
- Caught failed database copy instead of continuing with broken data.
- Fixed build crash caused by stray highlight block above Bismillah.
