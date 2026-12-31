#!/usr/bin/env python3
"""Load Sahih al-Bukhari and Sahih Muslim (Arabic + English) into data/quran.db and sync DuckDB."""

import json
import sqlite3
from pathlib import Path

import duckdb

from build_db import normalize_arabic

BASE_DIR = Path(__file__).resolve().parent
DATA_DIR = BASE_DIR / "data"
HADITH_DIR = DATA_DIR / "hadith"
SQLITE_PATH = DATA_DIR / "quran.db"
DUCKDB_PATH = DATA_DIR / "quran_analytics.duckdb"

COLLECTIONS = [
    ("bukhari", HADITH_DIR / "eng-bukhari.json", HADITH_DIR / "ara-bukhari.json"),
    ("muslim", HADITH_DIR / "eng-muslim.json", HADITH_DIR / "ara-muslim.json"),
]


def load_into_sqlite() -> None:
    conn = sqlite3.connect(SQLITE_PATH)
    conn.execute("PRAGMA journal_mode = WAL")
    cur = conn.cursor()

    cur.executescript(
        """
        DROP TABLE IF EXISTS hadiths;
        DROP TABLE IF EXISTS hadiths_fts;

        CREATE TABLE hadiths (
            collection TEXT NOT NULL,
            hadith_number REAL NOT NULL,
            book_number INTEGER,
            book_name_en TEXT,
            hadith_in_book INTEGER,
            text_en TEXT NOT NULL,
            text_ar TEXT NOT NULL,
            text_ar_clean TEXT NOT NULL,
            PRIMARY KEY (collection, hadith_number)
        );

        CREATE INDEX idx_hadiths_book ON hadiths(collection, book_number);

        CREATE VIRTUAL TABLE hadiths_fts USING fts5(
            collection UNINDEXED,
            hadith_number UNINDEXED,
            text_ar_clean,
            text_en,
            tokenize = 'unicode61 remove_diacritics 2'
        );
        """
    )

    total = 0
    for name, eng_path, ara_path in COLLECTIONS:
        eng_data = json.loads(eng_path.read_text(encoding="utf-8"))
        ara_data = json.loads(ara_path.read_text(encoding="utf-8"))

        sections = eng_data.get("metadata", {}).get("sections", {})
        ara_map = {h["hadithnumber"]: (h.get("text") or "").strip() for h in ara_data["hadiths"]}

        rows = []
        fts_rows = []
        for h in eng_data["hadiths"]:
            num = h["hadithnumber"]
            en_text = (h.get("text") or "").strip()
            ar_text = ara_map.get(num, "")
            if not en_text and not ar_text:
                continue
            ref = h.get("reference") or {}
            book_num = ref.get("book")
            book_name = sections.get(str(book_num), "") if book_num is not None else ""
            h_in_book = ref.get("hadith")
            ar_clean = normalize_arabic(ar_text) if ar_text else ""

            rows.append((name, num, book_num, book_name, h_in_book, en_text, ar_text, ar_clean))
            fts_rows.append((name, str(num), ar_clean, en_text))

        cur.executemany(
            """
            INSERT OR REPLACE INTO hadiths
            (collection, hadith_number, book_number, book_name_en, hadith_in_book, text_en, text_ar, text_ar_clean)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """,
            rows,
        )
        cur.executemany(
            "INSERT INTO hadiths_fts (collection, hadith_number, text_ar_clean, text_en) VALUES (?, ?, ?, ?)",
            fts_rows,
        )
        print(f"Loaded {name}: {len(rows):,} hadiths")
        total += len(rows)

    conn.commit()
    conn.close()
    print(f"Total hadiths in SQLite: {total:,}")


def sync_duckdb() -> None:
    con = duckdb.connect(str(DUCKDB_PATH))
    con.execute("INSTALL sqlite; LOAD sqlite;")
    con.execute(f"ATTACH '{SQLITE_PATH}' AS sq (TYPE sqlite, READ_ONLY);")
    con.execute("DROP TABLE IF EXISTS hadiths;")
    con.execute("CREATE TABLE hadiths AS SELECT * FROM sq.hadiths;")
    counts = con.execute(
        "SELECT collection, COUNT(*) FROM hadiths GROUP BY collection ORDER BY collection"
    ).fetchall()
    con.close()
    print("DuckDB hadith counts:", counts)


def main() -> None:
    load_into_sqlite()
    sync_duckdb()


if __name__ == "__main__":
    main()
