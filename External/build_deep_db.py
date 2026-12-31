#!/usr/bin/env python3
"""Enrich data/quran.db with morphology/roots, Ibn Kathir tafsir, revelation order,
and personal reflections, then build data/quran_analytics.duckdb for analytical queries.
"""

import json
import sqlite3
from collections import Counter, defaultdict
from pathlib import Path

import duckdb

BASE_DIR = Path(__file__).resolve().parent
DATA_DIR = BASE_DIR / "data"
SQLITE_PATH = DATA_DIR / "quran.db"
DUCKDB_PATH = DATA_DIR / "quran_analytics.duckdb"
MORPH_PATH = DATA_DIR / "quran-morphology.txt"
CHAPTERS_PATH = DATA_DIR / "chapters_meta.json"
TAFSIR_DIR = DATA_DIR / "tafsir_ibn_kathir"


def enrich_sqlite() -> None:
    if not SQLITE_PATH.exists():
        raise FileNotFoundError(f"Run build_db.py first ({SQLITE_PATH} missing).")

    conn = sqlite3.connect(SQLITE_PATH)
    conn.execute("PRAGMA journal_mode = WAL")
    conn.execute("PRAGMA foreign_keys = ON")
    cur = conn.cursor()

    # Add revelation_order & bismillah_pre columns to surahs if missing
    existing_cols = {r[1] for r in cur.execute("PRAGMA table_info(surahs)").fetchall()}
    if "revelation_order" not in existing_cols:
        cur.execute("ALTER TABLE surahs ADD COLUMN revelation_order INTEGER")
    if "bismillah_pre" not in existing_cols:
        cur.execute("ALTER TABLE surahs ADD COLUMN bismillah_pre INTEGER DEFAULT 1")

    chapters = json.loads(CHAPTERS_PATH.read_text(encoding="utf-8"))["chapters"]
    rev_map: dict[int, str] = {}
    for ch in chapters:
        s_num = ch["id"]
        cur.execute(
            "UPDATE surahs SET revelation_order = ?, bismillah_pre = ? WHERE number = ?",
            (ch.get("revelation_order"), 1 if ch.get("bismillah_pre", True) else 0, s_num),
        )
        rev_map[s_num] = "Meccan" if ch.get("revelation_place") == "makkah" else "Medinan"

    # Drop & recreate derived enrichment tables (never drop notes/cross_refs/reflections!)
    cur.executescript(
        """
        DROP TABLE IF EXISTS morphology;
        DROP TABLE IF EXISTS roots;
        DROP TABLE IF EXISTS tafsir;
        DROP TABLE IF EXISTS tafsir_fts;

        CREATE TABLE morphology (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            surah INTEGER NOT NULL,
            ayah INTEGER NOT NULL,
            ayah_key TEXT NOT NULL,
            word_num INTEGER NOT NULL,
            seg_num INTEGER NOT NULL,
            form TEXT NOT NULL,
            pos TEXT NOT NULL,
            root TEXT,
            lemma TEXT,
            features TEXT NOT NULL
        );
        CREATE INDEX idx_morph_key ON morphology(ayah_key);
        CREATE INDEX idx_morph_root ON morphology(root);
        CREATE INDEX idx_morph_lemma ON morphology(lemma);

        CREATE TABLE roots (
            root TEXT PRIMARY KEY,
            total_occurrences INTEGER NOT NULL,
            ayah_count INTEGER NOT NULL,
            surah_count INTEGER NOT NULL,
            meccan_count INTEGER NOT NULL,
            medinan_count INTEGER NOT NULL,
            sample_lemmas TEXT NOT NULL
        );

        CREATE TABLE tafsir (
            ayah_key TEXT NOT NULL,
            source TEXT NOT NULL,
            text TEXT NOT NULL,
            PRIMARY KEY (ayah_key, source)
        );

        CREATE VIRTUAL TABLE tafsir_fts USING fts5(
            ayah_key UNINDEXED,
            source UNINDEXED,
            text,
            tokenize = 'unicode61 remove_diacritics 2'
        );

        CREATE TABLE IF NOT EXISTS reflections (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            ayah_key TEXT,
            title TEXT NOT NULL DEFAULT '',
            body TEXT NOT NULL,
            theme TEXT NOT NULL DEFAULT '',
            action_item TEXT NOT NULL DEFAULT '',
            created_at TEXT NOT NULL DEFAULT (datetime('now')),
            updated_at TEXT NOT NULL DEFAULT (datetime('now'))
        );
        """
    )

    # Parse quran-morphology.txt
    morph_rows = []
    root_total: Counter[str] = Counter()
    root_ayahs: dict[str, set[str]] = defaultdict(set)
    root_surahs: dict[str, set[int]] = defaultdict(set)
    root_meccan: Counter[str] = Counter()
    root_medinan: Counter[str] = Counter()
    root_lemmas: dict[str, Counter[str]] = defaultdict(Counter)

    with MORPH_PATH.open("r", encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if not line:
                continue
            parts = line.split("\t")
            if len(parts) < 4:
                continue
            loc, form, pos, feat = parts[0], parts[1], parts[2], parts[3]
            loc_parts = loc.split(":")
            if len(loc_parts) != 4:
                continue
            s_num, a_num, w_num, seg_num = (int(x) for x in loc_parts)
            ayah_key = f"{s_num}:{a_num}"
            root = None
            lemma = None
            for tok in feat.split("|"):
                if tok.startswith("ROOT:"):
                    root = tok[5:]
                elif tok.startswith("LEM:"):
                    lemma = tok[4:]

            morph_rows.append((s_num, a_num, ayah_key, w_num, seg_num, form, pos, root, lemma, feat))
            if root:
                root_total[root] += 1
                root_ayahs[root].add(ayah_key)
                root_surahs[root].add(s_num)
                if rev_map.get(s_num) == "Meccan":
                    root_meccan[root] += 1
                else:
                    root_medinan[root] += 1
                if lemma:
                    root_lemmas[root][lemma] += 1

    cur.executemany(
        """
        INSERT INTO morphology (surah, ayah, ayah_key, word_num, seg_num, form, pos, root, lemma, features)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """,
        morph_rows,
    )

    root_rows = []
    for root, total in root_total.most_common():
        lemmas = ", ".join(l for l, _ in root_lemmas[root].most_common(6))
        root_rows.append(
            (
                root,
                total,
                len(root_ayahs[root]),
                len(root_surahs[root]),
                root_meccan[root],
                root_medinan[root],
                lemmas,
            )
        )
    cur.executemany(
        """
        INSERT INTO roots (root, total_occurrences, ayah_count, surah_count, meccan_count, medinan_count, sample_lemmas)
        VALUES (?, ?, ?, ?, ?, ?, ?)
        """,
        root_rows,
    )

    # Load Ibn Kathir English tafsir
    tafsir_rows = []
    fts_rows = []
    for s_num in range(1, 115):
        p = TAFSIR_DIR / f"{s_num}.json"
        if not p.exists():
            continue
        items = json.loads(p.read_text(encoding="utf-8"))
        for item in items:
            a_num = item.get("ayah")
            text = (item.get("text") or "").strip()
            if not a_num or not text:
                continue
            key = f"{s_num}:{a_num}"
            tafsir_rows.append((key, "ibn_kathir_en", text))
            fts_rows.append((key, "ibn_kathir_en", text))

    cur.executemany(
        "INSERT OR REPLACE INTO tafsir (ayah_key, source, text) VALUES (?, ?, ?)",
        tafsir_rows,
    )
    cur.executemany(
        "INSERT INTO tafsir_fts (ayah_key, source, text) VALUES (?, ?, ?)",
        fts_rows,
    )

    conn.commit()
    conn.close()
    print(
        f"SQLite enriched: {len(morph_rows):,} morphology segments, "
        f"{len(root_rows):,} unique roots, {len(tafsir_rows):,} Ibn Kathir tafsir entries."
    )


def build_duckdb() -> None:
    if DUCKDB_PATH.exists():
        DUCKDB_PATH.unlink()

    con = duckdb.connect(str(DUCKDB_PATH))
    con.execute("INSTALL sqlite; LOAD sqlite;")
    con.execute(f"ATTACH '{SQLITE_PATH}' AS sq (TYPE sqlite, READ_ONLY);")

    for tbl in ["surahs", "ayahs", "morphology", "roots", "tafsir", "topics", "topic_ayahs", "notes", "reflections", "cross_refs"]:
        con.execute(f"CREATE TABLE {tbl} AS SELECT * FROM sq.{tbl};")

    con.execute(
        """
        CREATE VIEW v_surah_profile AS
        SELECT
            s.number,
            s.revelation_order,
            s.name_en,
            s.name_ar,
            s.revelation_type,
            s.ayah_count,
            COUNT(DISTINCT (m.ayah_key || ':' || m.word_num)) AS word_count,
            COUNT(DISTINCT m.root) AS unique_roots,
            ROUND(COUNT(DISTINCT m.root) * 1.0 / NULLIF(COUNT(DISTINCT (m.ayah_key || ':' || m.word_num)), 0), 3) AS root_richness,
            ROUND(COUNT(DISTINCT (m.ayah_key || ':' || m.word_num)) * 1.0 / NULLIF(s.ayah_count, 0), 1) AS avg_words_per_ayah
        FROM surahs s
        LEFT JOIN morphology m ON m.surah = s.number
        GROUP BY s.number, s.revelation_order, s.name_en, s.name_ar, s.revelation_type, s.ayah_count
        ORDER BY s.number;

        CREATE VIEW v_root_revelation_stats AS
        WITH totals AS (
            SELECT
                SUM(CASE WHEN s.revelation_type = 'Meccan' THEN 1 ELSE 0 END) AS total_meccan,
                SUM(CASE WHEN s.revelation_type = 'Medinan' THEN 1 ELSE 0 END) AS total_medinan
            FROM morphology m
            JOIN surahs s ON s.number = m.surah
            WHERE m.root IS NOT NULL
        )
        SELECT
            r.root,
            r.total_occurrences,
            r.ayah_count,
            r.surah_count,
            r.meccan_count,
            r.medinan_count,
            ROUND((r.meccan_count + 1.0) / (t.total_meccan + 1.0) / ((r.medinan_count + 1.0) / (t.total_medinan + 1.0)), 2) AS meccan_odds_ratio,
            r.sample_lemmas
        FROM roots r
        CROSS JOIN totals t;

        CREATE TABLE root_cooccurrence AS
        WITH ayah_roots AS (
            SELECT DISTINCT ayah_key, root
            FROM morphology
            WHERE root IS NOT NULL
        )
        SELECT
            a.root AS root_a,
            b.root AS root_b,
            COUNT(*) AS shared_ayahs
        FROM ayah_roots a
        JOIN ayah_roots b ON a.ayah_key = b.ayah_key AND a.root < b.root
        GROUP BY a.root, b.root
        HAVING COUNT(*) >= 10
        ORDER BY shared_ayahs DESC;
        """
    )

    stats = con.execute(
        """
        SELECT
            (SELECT COUNT(*) FROM roots) AS roots,
            (SELECT COUNT(*) FROM morphology) AS segments,
            (SELECT COUNT(*) FROM tafsir) AS tafsir_entries,
            (SELECT COUNT(*) FROM root_cooccurrence) AS cooc_pairs
        """
    ).fetchone()
    con.close()
    print(
        f"DuckDB built ({DUCKDB_PATH.name}): {stats[0]:,} roots, {stats[1]:,} segments, "
        f"{stats[2]:,} tafsir entries, {stats[3]:,} co-occurrence pairs (>=10 shared ayahs)."
    )


def main() -> None:
    enrich_sqlite()
    build_duckdb()


if __name__ == "__main__":
    main()
