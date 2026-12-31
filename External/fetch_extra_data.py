#!/usr/bin/env python3
"""Fetch Quran morphology (roots), chapter revelation metadata, and Ibn Kathir tafsir."""

from concurrent.futures import ThreadPoolExecutor, as_completed
import json
from pathlib import Path
import urllib.request

BASE_DIR = Path(__file__).resolve().parent
DATA_DIR = BASE_DIR / "data"
TAFSIR_DIR = DATA_DIR / "tafsir_ibn_kathir"

MORPH_URL = "https://raw.githubusercontent.com/mustafa0x/quran-morphology/master/quran-morphology.txt"
CHAPTERS_URL = "https://api.quran.com/api/v4/chapters"
TAFSIR_URL_TMPL = "https://raw.githubusercontent.com/spa5k/tafsir_api/main/tafsir/en-tafisr-ibn-kathir/{surah}.json"


def download(url: str, dest: Path) -> int:
    req = urllib.request.Request(url, headers={"User-Agent": "Quran_Analysis/1.0"})
    with urllib.request.urlopen(req, timeout=30) as resp:
        data = resp.read()
    dest.write_bytes(data)
    return len(data)


def fetch_tafsir_surah(surah: int) -> tuple[int, int]:
    dest = TAFSIR_DIR / f"{surah}.json"
    if dest.exists() and dest.stat().st_size > 10:
        return surah, dest.stat().st_size
    size = download(TAFSIR_URL_TMPL.format(surah=surah), dest)
    return surah, size


def main() -> None:
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    TAFSIR_DIR.mkdir(parents=True, exist_ok=True)

    morph_dest = DATA_DIR / "quran-morphology.txt"
    if not morph_dest.exists():
        n = download(MORPH_URL, morph_dest)
        print(f"Downloaded {morph_dest.name}: {n:,} bytes")
    else:
        print(f"Exists {morph_dest.name}: {morph_dest.stat().st_size:,} bytes")

    chapters_dest = DATA_DIR / "chapters_meta.json"
    if not chapters_dest.exists():
        n = download(CHAPTERS_URL, chapters_dest)
        print(f"Downloaded {chapters_dest.name}: {n:,} bytes")
    else:
        print(f"Exists {chapters_dest.name}: {chapters_dest.stat().st_size:,} bytes")

    done = 0
    total_bytes = 0
    failed = []
    with ThreadPoolExecutor(max_workers=12) as pool:
        futs = {pool.submit(fetch_tafsir_surah, s): s for s in range(1, 115)}
        for fut in as_completed(futs):
            s = futs[fut]
            try:
                _, size = fut.result()
                done += 1
                total_bytes += size
            except Exception as exc:
                failed.append((s, str(exc)))

    print(f"Tafsir Ibn Kathir: {done}/114 surahs ({total_bytes / 1_048_576:.1f} MB)")
    if failed:
        print("Failed:", failed[:10])


if __name__ == "__main__":
    main()
