#!/usr/bin/env python3
"""Load Pickthall EN translation and additional English tafsirs (Maarif-ul-Quran,
Al-Jalalayn, Asbab al-Nuzul by Al-Wahidi) into data/quran.db and sync DuckDB.
"""

import json
import sqlite3
from pathlib import Path

import duckdb

BASE_DIR = Path(__file__).resolve().parent
DATA_DIR = BASE_DIR / "data"
SQLITE_PATH = DATA_DIR / "quran.db"
DUCKDB_PATH = DATA_DIR / "quran_analytics.duckdb"
PICKTHALL_PATH = DATA_DIR / "quran_en_pickthall.json"

TAFSIR_DIRS = {
    "maarif_en": DATA_DIR / "tafsir_maarif_en",
    "jalalayn_en": DATA_DIR / "tafsir_jalalayn_en",
    "asbab_en": DATA_DIR / "tafsir_asbab_en",
    "saadi_ar": DATA_DIR / "tafsir_saadi_ar",
}


def load_into_sqlite() -> None:
    conn = sqlite3.connect(SQLITE_PATH)
    conn.execute("PRAGMA journal_mode = WAL")
    cur = conn.cursor()

    existing_cols = {r[1] for r in cur.execute("PRAGMA table_info(ayahs)").fetchall()}
    if "english_pickthall" not in existing_cols:
        cur.execute("ALTER TABLE ayahs ADD COLUMN english_pickthall TEXT")

    pick_data = json.loads(PICKTHALL_PATH.read_text(encoding="utf-8"))
    pick_updates = []
    for s in pick_data["data"]["surahs"]:
        s_num = s["number"]
        for a in s["ayahs"]:
            key = f"{s_num}:{a['numberInSurah']}"
            text = (a.get("text") or "").replace("\ufeff", "").strip()
            pick_updates.append((text, key))

    cur.executemany("UPDATE ayahs SET english_pickthall = ? WHERE key = ?", pick_updates)
    print(f"Updated english_pickthall for {len(pick_updates):,} ayahs")

    for source, folder in TAFSIR_DIRS.items():
        if not folder.exists():
            print(f"Skipping missing {folder}")
            continue
        # Remove any old rows for this source before re-inserting cleanly
        cur.execute("DELETE FROM tafsir WHERE source = ?", (source,))
        cur.execute("DELETE FROM tafsir_fts WHERE source = ?", (source,))

        rows = []
        for s_num in range(1, 115):
            p = folder / f"{s_num}.json"
            if not p.exists():
                continue
            try:
                raw = json.loads(p.read_text(encoding="utf-8"))
            except Exception:
                continue
            items = raw.get("ayahs", []) if isinstance(raw, dict) else raw
            if not isinstance(items, list):
                continue
            for item in items:
                a_num = item.get("ayah")
                text = (item.get("text") or "").strip()
                if not a_num or not text:
                    continue
                rows.append((f"{s_num}:{a_num}", source, text))

        cur.executemany(
            "INSERT OR REPLACE INTO tafsir (ayah_key, source, text) VALUES (?, ?, ?)",
            rows,
        )
        cur.executemany(
            "INSERT INTO tafsir_fts (ayah_key, source, text) VALUES (?, ?, ?)",
            rows,
        )
        print(f"Loaded tafsir '{source}': {len(rows):,} entries")

    conn.commit()
    conn.close()


def sync_duckdb() -> None:
    con = duckdb.connect(str(DUCKDB_PATH))
    con.execute("INSTALL sqlite; LOAD sqlite;")
    con.execute(f"ATTACH '{SQLITE_PATH}' AS sq (TYPE sqlite, READ_ONLY);")

    # Recreate only the updated tables in DuckDB (preserving views & co-occurrence)
    con.execute("DROP TABLE IF EXISTS ayahs;")
    con.execute("CREATE TABLE ayahs AS SELECT * FROM sq.ayahs;")
    con.execute("DROP TABLE IF EXISTS tafsir;")
    con.execute("CREATE TABLE tafsir AS SELECT * FROM sq.tafsir;")

    counts = con.execute(
        "SELECT source, COUNT(*) FROM tafsir GROUP BY source ORDER BY source"
    ).fetchall()
    con.close()
    print("DuckDB tafsir counts:", counts)


def main() -> None:
    load_into_sqlite()
    sync_duckdb()


if __name__ == "__main__":
    main()
