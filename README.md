<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/emblem-dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="docs/emblem-light.svg">
  <img src="docs/emblem-light.svg" alt="Al-Quran emblem" width="120">
</picture>

# Al-Quran

<p align="center">
  <img src="docs/screenshots/home-dark.png" alt="Home (Dark)" width="23%">
  <img src="docs/screenshots/surahs-dark.png" alt="Surahs (Dark)" width="23%">
  <img src="docs/screenshots/home-light.png" alt="Home (Light)" width="23%">
  <img src="docs/screenshots/surahs-light.png" alt="Surahs (Light)" width="23%">
</p>

Calm, offline-first Quran reader, recitation player, Sahihayn Hadith reader, and Ponder notes app for Android.

<p>
  <a href="https://github.com/jaheent/alquran/releases/latest">
    <img src="https://img.shields.io/github/v/release/jaheent/alquran?color=2F6B55&label=latest" alt="Latest release">
  </a>
  <img src="https://img.shields.io/badge/APK-5.9%20MB-2A5244" alt="APK size">
  <img src="https://img.shields.io/badge/Android-8.0%2B-4F615A" alt="Android 8.0+">
</p>

<p>
  <a href="https://rookieenough.github.io/Orion-Data/app/?id=alquran">
    <img src="https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png" alt="Get it on Orion Store" height="54">
  </a>
</p>

---

## Get App

Grab latest APK from [Releases](https://github.com/jaheent/alquran/releases/latest).

**Tiny install:** 5.9 MB universal APK (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`).<br>
**Offline first:** Arabic Quran + Sahih International built in. Rest downloads only when you want it.

</div>

---

## What Inside

- **Quran Reader** — Madani 1441H page pack (optional), Uthmani text, Tajweed colors, multiple Arabic fonts, extra translations, bookmarks, and Madani page pins.
- **Recitation** — Background playback, lock-screen controls, featured + searchable reciters, ayah timing follow-along, repeat modes, offline surah/reciter downloads, and compact **Switch** pill when swiping surahs.
- **Hadith** — Sahih al-Bukhari & Sahih Muslim (one-time 13.6 MB download), Arabic toggle, extra languages, search, and long-press card bookmarks.
- **Ponder** — Quiet reading studies.
- **Design** — Sundus & Fiddah palette (Light & Dark), floating glass bottom bar, landscape side rail, tactile jelly press feel.

---

## Build App

```bash
cd android
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Release builds use GitHub release track (debug keystore for sideloading). See [CHANGELOG.md](CHANGELOG.md) for version notes.

---

## Study Workspace

Local Python tools in `External/` for tadabbur, tafsir, root/morphology lookups, and DuckDB analytics.

```bash
python3 External/quran_tool.py ayah 2:255
python3 External/quran_tool.py root "رحم" --limit 5
python3 External/quran_tool.py tafsir 94:5 --source ibn_kathir --chars 0
python3 External/quran_tool.py hadith-search "Fatiha" --book all --limit 5
python3 External/analyze.py links 2:255 --limit 8
```

---

## Data Sources

- **Quran text & translations:** `api.alquran.cloud` (`quran-uthmani`, `en.sahih`, `en.pickthall`)
- **Morphology & roots:** `mustafa0x/quran-morphology`
- **Metadata:** `api.quran.com/api/v4/chapters`
- **Classical tafsir:** `spa5k/tafsir_api` (Ibn Kathir, Maarif-ul-Quran, Al-Jalalayn, Asbab al-Nuzul, As-Sa'di)
- **Hadith:** `fawazahmed0/hadith-api` (Sahih al-Bukhari & Sahih Muslim)
- **On-demand app packs:** [jaheent/alqurandata](https://github.com/jaheent/alqurandata)

---

<div align="center">

*Made for calm study and reflection.*

Licensed under the [GNU GPL v3.0](LICENSE).

</div>
