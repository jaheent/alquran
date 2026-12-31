#!/usr/bin/env python3
"""Export Sahih al-Bukhari and Sahih Muslim into standalone android/app/src/main/assets/hadith_core.db."""

import sqlite3
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent
SRC_DB = BASE_DIR / "data" / "quran.db"
OUT_DB = BASE_DIR.parent / "android" / "app" / "src" / "main" / "assets" / "hadith_core.db"


def main() -> None:
    if not SRC_DB.exists():
        raise FileNotFoundError(f"Source database not found: {SRC_DB}")

    OUT_DB.parent.mkdir(parents=True, exist_ok=True)
    if OUT_DB.exists():
        OUT_DB.unlink()

    src = sqlite3.connect(SRC_DB)
    dst = sqlite3.connect(OUT_DB)
    src_cur = src.cursor()
    dst_cur = dst.cursor()

    dst_cur.executescript(
        """
        PRAGMA page_size = 4096;
        PRAGMA journal_mode = OFF;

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
            text_ar_clean,
            text_en,
            content = 'hadiths',
            content_rowid = 'rowid',
            tokenize = 'unicode61 remove_diacritics 2'
        );
        """
    )

    rows = []
    for (
        collection,
        hadith_number,
        book_number,
        book_name_en,
        hadith_in_book,
        text_en,
        text_ar,
        text_ar_clean,
    ) in src_cur.execute(
        """
        SELECT collection, hadith_number, book_number, book_name_en, hadith_in_book,
               text_en, text_ar, text_ar_clean
        FROM hadiths
        ORDER BY collection, hadith_number
        """
    ):
        clean_book_num = 0 if book_number is None else int(book_number)
        clean_book_name = (book_name_en or "").strip()
        if not clean_book_name and collection == "bukhari" and clean_book_num == 0:
            clean_book_name = "Uncategorized"
        elif not clean_book_name:
            clean_book_name = f"Book {clean_book_num}"

        rows.append(
            (
                collection,
                hadith_number,
                clean_book_num,
                clean_book_name,
                hadith_in_book,
                text_en,
                text_ar,
                text_ar_clean,
            )
        )

    dst_cur.executemany(
        """
        INSERT INTO hadiths
        (collection, hadith_number, book_number, book_name_en, hadith_in_book, text_en, text_ar, text_ar_clean)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """,
        rows,
    )
    dst_cur.execute("INSERT INTO hadiths_fts(hadiths_fts) VALUES('rebuild')")

    dst.commit()
    dst.execute("PRAGMA user_version = 1")
    dst.execute("VACUUM")
    dst.execute("PRAGMA optimize")
    dst.close()
    src.close()

    # Verify
    chk = sqlite3.connect(OUT_DB)
    counts = chk.execute(
        "SELECT collection, COUNT(*), COUNT(DISTINCT book_number) FROM hadiths GROUP BY collection ORDER BY collection"
    ).fetchall()
    uncat = chk.execute(
        "SELECT book_name_en, COUNT(*) FROM hadiths WHERE collection = 'bukhari' AND book_number = 0 GROUP BY book_name_en"
    ).fetchall()
    chk.close()

    size_mb = OUT_DB.stat().st_size / (1024 * 1024)
    print(f"Wrote {OUT_DB} ({size_mb:.2f} MB)")
    print("Counts (collection, hadiths, books):", counts)
    print("Bukhari book 0:", uncat)


if __name__ == "__main__":
    main()
