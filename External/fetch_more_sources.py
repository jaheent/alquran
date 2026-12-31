#!/usr/bin/env python3
"""Fetch Maarif-ul-Quran, Al-Jalalayn, Asbab al-Nuzul (Al-Wahidi), and Pickthall EN translation."""

from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path
import urllib.request

BASE_DIR = Path(__file__).resolve().parent
DATA_DIR = BASE_DIR / "data"

TAFSIR_EDITIONS = {
    "maarif_en": "en-tafsir-maarif-ul-quran",
    "jalalayn_en": "en-al-jalalayn",
    "asbab_en": "en-asbab-al-nuzul-by-al-wahidi",
    "saadi_ar": "ar-tafsir-as-saadi",
}
URL_TMPL = "https://raw.githubusercontent.com/spa5k/tafsir_api/main/tafsir/{slug}/{surah}.json"
PICKTHALL_URL = "https://api.alquran.cloud/v1/quran/en.pickthall"


def download(url: str, dest: Path) -> int:
    req = urllib.request.Request(url, headers={"User-Agent": "Quran_Analysis/1.0"})
    with urllib.request.urlopen(req, timeout=30) as resp:
        data = resp.read()
    dest.write_bytes(data)
    return len(data)


def fetch_one(slug: str, dest: Path, surah: int) -> tuple[int, int]:
    if dest.exists() and dest.stat().st_size > 10:
        return surah, dest.stat().st_size
    return surah, download(URL_TMPL.format(slug=slug, surah=surah), dest)


def main() -> None:
    DATA_DIR.mkdir(parents=True, exist_ok=True)

    pick_dest = DATA_DIR / "quran_en_pickthall.json"
    if not pick_dest.exists():
        n = download(PICKTHALL_URL, pick_dest)
        print(f"Downloaded {pick_dest.name}: {n:,} bytes")
    else:
        print(f"Exists {pick_dest.name}: {pick_dest.stat().st_size:,} bytes")

    for short, slug in TAFSIR_EDITIONS.items():
        out_dir = DATA_DIR / f"tafsir_{short}"
        out_dir.mkdir(parents=True, exist_ok=True)
        done = 0
        total_bytes = 0
        failed = 0
        with ThreadPoolExecutor(max_workers=12) as pool:
            futs = [pool.submit(fetch_one, slug, out_dir / f"{s}.json", s) for s in range(1, 115)]
            for fut in as_completed(futs):
                try:
                    _, sz = fut.result()
                    done += 1
                    total_bytes += sz
                except Exception:
                    failed += 1
        print(f"{short} ({slug}): {done}/114 surahs ({total_bytes / 1_048_576:.1f} MB, {failed} missing/404)")


if __name__ == "__main__":
    main()
