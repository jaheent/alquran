# Changelog

## Unreleased

## v1.0 — 2027-01-01

### Add
- Signed release build ready for both GitHub and Play Store.
- Debug app now installs side by side as Al-Quran Debug.
- Hadith card footer now shows both global and book numbers.
- Smoother rounded ayah highlight on Madani pages.

### Fix
- Surah list remembers scroll position when coming back from reading.
- Updated feedback email address in Settings.

## v0.9 — 2027-01-01

### Add
- Bookmarks drawer with saved Quran ayah bookmarks, Madani page pins, and Hadith bookmarks (long-press any hadith card to save or remove).
- Compact Switch pill beside the playing bar, sliding left-to-right above Read Mode and Settings with a jelly bounce.
- Pull-down minimize gesture on the recitation player screen and landscape side-rail controls.
- More tactile rubbery squash-and-rebound feedback on button presses.

### Fix
- Tapping Play inside a surah now opens Qari selection on first use and downloads missing surah audio automatically.
- Bottom bar stays visible while audio is playing, downloading, or showing an audio prompt.
- Selecting a Qari now uses the updated playback mode before deciding whether to download audio.
- Toggling repeat mode no longer glitches playing audio.
- Fixed rotation resetting the screen or active playback.
- Kept Tajweed diacritic marks attached to their base letters.
- Fixed Madani page bookmark jumps and jumps to bookmarks on the same or another surah.
- Fixed Hadith reader scrolling and bookmark row remove button getting pushed off-screen.
- Removed buggy floating pins from Ponder entries.

## v0.8 — 2027-01-01

### Fix
- New Ponder badge and popup now show entries fetched during app startup.
- Switching reciters keeps a supported playback mode instead of forcing full-surah mode.
- Following along with audio keeps full-surah playback when timings are used.
- Replaced confusing play icon on downloaded Hadith languages with a clear Use label.

## v0.7 — 2027-01-01

### Add
- Ponder visual study pages now sync and cache silently from online alongside new entries.

### Fix
- Recentered app icon inside the icon safe area.
- Updated Ayatul Kursi visual study page.

## v0.6 — 2027-01-01

### Add
- Much smaller app size by moving the Bukhari and Muslim library to a one-time download (13.6 MB).
- Download and delete options for the Hadith library on the Hadith screen and in Settings.
- New Ponder entries now sync automatically from online without needing an app update.

### Fix
- Search shows a clear download prompt when searching Hadith before the library is downloaded.
- Ponder hides missing visual cards instead of showing a broken web page.
- Fixed taps sometimes getting dropped while scrolling or during active audio playback.
- Verified Madani page pack download integrity and cleaned up partial files if unzip fails.
- Cleaned up technical wording across screens and downloads for a simpler, clearer interface.

## v0.5 — 2027-01-01

### Add
- Ayah timing sync for following along during full-surah audio playback.
- Shows estimated and downloaded storage sizes for offline reciter audio packs.
- Delete button to remove offline audio packs and free storage space.

## v0.4 — 2027-01-01

### Add
- Audio recitation controls and offline download section added inside Settings.

## v0.3 — 2027-01-01

### Add
- Full offline audio downloads for reciters (all surahs or all ayahs) so playback works with zero buffering.
- Bottom bar now switches into compact audio controls while playing.
- Floating surah playlist drawer with a new playlist icon.
- Ayah position areas loaded on Madani pages for following recitation.

### Fix
- Turning off repeat now stops playback cleanly at the end of the current surah.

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
