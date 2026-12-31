#!/usr/bin/env python3
"""DuckDB-powered analytical queries over the Quran corpus."""

import argparse
import os
from pathlib import Path
import sys

try:
    import duckdb
except ModuleNotFoundError:
    venv_py = Path(__file__).resolve().parent / ".venv" / "bin" / "python3"
    if venv_py.exists() and Path(sys.executable) != venv_py:
        os.execv(str(venv_py), [str(venv_py), *sys.argv])
    raise

BASE_DIR = Path(__file__).resolve().parent
DUCKDB_PATH = BASE_DIR / "data" / "quran_analytics.duckdb"


def get_con() -> duckdb.DuckDBPyConnection:
    if not DUCKDB_PATH.exists():
        raise SystemExit(f"DuckDB not found at {DUCKDB_PATH}. Run build_deep_db.py first.")
    return duckdb.connect(str(DUCKDB_PATH), read_only=True)


def cmd_overview(_args: argparse.Namespace) -> None:
    con = get_con()
    print("=== Corpus Overview (DuckDB) ===")
    row = con.execute(
        """
        SELECT
            (SELECT COUNT(*) FROM surahs),
            (SELECT COUNT(*) FROM ayahs),
            (SELECT COUNT(DISTINCT (ayah_key || ':' || word_num)) FROM morphology),
            (SELECT COUNT(*) FROM roots),
            (SELECT COUNT(*) FROM tafsir),
            (SELECT COUNT(*) FROM root_cooccurrence)
        """
    ).fetchone()
    print(
        f"Surahs: {row[0]} | Ayahs: {row[1]} | Words: {row[2]:,} | "
        f"Roots: {row[3]:,} | Tafsir: {row[4]:,} | Co-oc pairs (>=10): {row[5]:,}"
    )

    print("\n=== Revelation Split ===")
    for r in con.execute(
        """
        SELECT
            revelation_type,
            COUNT(*) AS surahs,
            SUM(ayah_count) AS ayahs,
            SUM(word_count) AS words,
            ROUND(AVG(avg_words_per_ayah), 1) AS avg_w_per_ayah,
            ROUND(AVG(root_richness), 3) AS avg_richness
        FROM v_surah_profile
        GROUP BY revelation_type
        ORDER BY revelation_type
        """
    ).fetchall():
        print(
            f"  {r[0]:7s}: {r[1]:2d} surahs, {r[2]:4d} ayahs, {r[3]:6,} words, "
            f"avg {r[4]} words/ayah, avg root richness {r[5]}"
        )


def cmd_contrast(args: argparse.Namespace) -> None:
    con = get_con()
    min_occ = args.min_count
    print(f"=== Most Distinctive Meccan Roots (min {min_occ} occurrences) ===")
    for r in con.execute(
        """
        SELECT root, total_occurrences, meccan_count, medinan_count, meccan_odds_ratio, sample_lemmas
        FROM v_root_revelation_stats
        WHERE total_occurrences >= ?
        ORDER BY meccan_odds_ratio DESC
        LIMIT ?
        """,
        [min_occ, args.limit],
    ).fetchall():
        print(f"  {r[0]:6s}  total={r[1]:4d}  M={r[2]:3d}  D={r[3]:3d}  odds={r[4]:5.2f}x  ({r[5]})")

    print(f"\n=== Most Distinctive Medinan Roots (min {min_occ} occurrences) ===")
    for r in con.execute(
        """
        SELECT root, total_occurrences, meccan_count, medinan_count, ROUND(1.0 / meccan_odds_ratio, 2) AS med_odds, sample_lemmas
        FROM v_root_revelation_stats
        WHERE total_occurrences >= ?
        ORDER BY meccan_odds_ratio ASC
        LIMIT ?
        """,
        [min_occ, args.limit],
    ).fetchall():
        print(f"  {r[0]:6s}  total={r[1]:4d}  M={r[2]:3d}  D={r[3]:3d}  odds={r[4]:5.2f}x  ({r[5]})")


def cmd_cooccur(args: argparse.Namespace) -> None:
    con = get_con()
    if args.root:
        rows = con.execute(
            """
            SELECT
                CASE WHEN root_a = ? THEN root_b ELSE root_a END AS other,
                shared_ayahs
            FROM root_cooccurrence
            WHERE root_a = ? OR root_b = ?
            ORDER BY shared_ayahs DESC
            LIMIT ?
            """,
            [args.root, args.root, args.root, args.limit],
        ).fetchall()
        print(f"=== Roots Co-occurring with '{args.root}' ===")
        for other, cnt in rows:
            print(f"  {other:6s}  {cnt:4d} shared ayahs")
    else:
        rows = con.execute(
            "SELECT root_a, root_b, shared_ayahs FROM root_cooccurrence ORDER BY shared_ayahs DESC LIMIT ?",
            [args.limit],
        ).fetchall()
        print("=== Top Root Pairs Across the Quran ===")
        for a, b, cnt in rows:
            print(f"  {a} + {b} : {cnt:4d} shared ayahs")


def cmd_timeline(args: argparse.Namespace) -> None:
    con = get_con()
    print("=== Chronological Revelation Order Profile ===")
    rows = con.execute(
        """
        SELECT revelation_order, number, name_en, revelation_type, ayah_count, word_count, unique_roots, avg_words_per_ayah
        FROM v_surah_profile
        ORDER BY revelation_order ASC
        LIMIT ?
        """,
        [args.limit],
    ).fetchall()
    for r in rows:
        print(
            f"  #{r[0]:3d}  S{r[1]:3d} {r[2]:15s} {r[3]:7s}  ayahs={r[4]:3d}  "
            f"words={r[5]:4d}  roots={r[6]:3d}  w/ayah={r[7]:4.1f}"
        )


def cmd_sql(args: argparse.Namespace) -> None:
    con = get_con()
    res = con.execute(args.query)
    cols = [d[0] for d in res.description]
    print(" | ".join(cols))
    for row in res.fetchall():
        print(" | ".join(str(v) for v in row))


def cmd_rare(args: argparse.Namespace) -> None:
    con = get_con()
    if args.target and ":" in args.target:
        where_sql = "m.ayah_key = ?"
        param = args.target.strip()
        label = f"ayah {param}"
    elif args.target:
        where_sql = "m.surah = ?"
        param = int(args.target)
        label = f"surah {param}"
    else:
        rows = con.execute(
            """
            SELECT root, total_occurrences, ayah_count, surah_count, sample_lemmas
            FROM roots
            WHERE total_occurrences <= ?
            ORDER BY total_occurrences ASC, root
            LIMIT ?
            """,
            [args.max_occ, args.limit],
        ).fetchall()
        print(f"=== Rare Roots Across Quran (<= {args.max_occ} occurrences) ===")
        for r in rows:
            print(f"  {r[0]:6s}  total={r[1]}  ayahs={r[2]}  surahs={r[3]}  ({r[4]})")
        return

    rows = con.execute(
        f"""
        SELECT DISTINCT m.root, r.total_occurrences, r.ayah_count, r.surah_count, r.sample_lemmas
        FROM morphology m
        JOIN roots r ON r.root = m.root
        WHERE {where_sql} AND r.total_occurrences <= ?
        ORDER BY r.total_occurrences ASC, m.root
        LIMIT ?
        """,
        [param, args.max_occ, args.limit],
    ).fetchall()
    print(f"=== Rare Roots in {label} (<= {args.max_occ} Quran-wide occurrences) ===")
    if not rows:
        print("  (none found under this threshold)")
        return
    for r in rows:
        tag = " [HAPAX]" if r[1] == 1 else ""
        print(f"  {r[0]:6s}  total={r[1]:2d}  ayahs={r[2]:2d}  surahs={r[3]:2d}{tag}  ({r[4]})")


def cmd_echo(args: argparse.Namespace) -> None:
    con = get_con()
    s_num = args.surah
    row = con.execute("SELECT name_en, ayah_count FROM surahs WHERE number = ?", [s_num]).fetchone()
    if not row:
        raise SystemExit(f"Surah not found: {s_num}")
    name_en, ayah_count = row
    w = args.window
    open_end = min(w, ayah_count)
    close_start = max(1, ayah_count - w + 1)

    rows = con.execute(
        """
        WITH open_r AS (
            SELECT root, COUNT(*) AS cnt, STRING_AGG(DISTINCT ayah_key, ', ') AS ayahs
            FROM morphology
            WHERE surah = ? AND ayah <= ? AND root IS NOT NULL
            GROUP BY root
        ),
        close_r AS (
            SELECT root, COUNT(*) AS cnt, STRING_AGG(DISTINCT ayah_key, ', ') AS ayahs
            FROM morphology
            WHERE surah = ? AND ayah >= ? AND root IS NOT NULL
            GROUP BY root
        )
        SELECT o.root, o.cnt, o.ayahs, c.cnt, c.ayahs, r.total_occurrences, r.sample_lemmas
        FROM open_r o
        JOIN close_r c ON c.root = o.root
        JOIN roots r ON r.root = o.root
        ORDER BY r.total_occurrences ASC, (o.cnt + c.cnt) DESC
        """,
        [s_num, open_end, s_num, close_start],
    ).fetchall()

    print(f"=== Framing Echoes (Inclusio) — Surah {s_num}: {name_en} ===")
    print(f"Opening ayahs 1–{open_end} vs Closing ayahs {close_start}–{ayah_count}")
    if not rows:
        print("  (no shared roots in these windows)")
        return
    for r in rows[: args.limit]:
        print(
            f"  {r[0]:6s}  open={r[1]} ({r[2]})  close={r[3]} ({r[4]})  "
            f"[corpus={r[5]}]  ({r[6]})"
        )


def cmd_links(args: argparse.Namespace) -> None:
    con = get_con()
    key = args.key.strip()
    exists = con.execute("SELECT arabic_uthmani, english_sahih FROM ayahs WHERE key = ?", [key]).fetchone()
    if not exists:
        raise SystemExit(f"Ayah not found: {key}")

    rows = con.execute(
        """
        WITH src AS (
            SELECT DISTINCT m.root, r.total_occurrences
            FROM morphology m
            JOIN roots r ON r.root = m.root
            WHERE m.ayah_key = ? AND m.root IS NOT NULL AND r.total_occurrences <= 500
        ),
        scored AS (
            SELECT
                m.ayah_key,
                COUNT(DISTINCT m.root) AS shared_roots,
                SUM(1.0 / LN(2.0 + s.total_occurrences)) AS score,
                STRING_AGG(DISTINCT m.root, ', ') AS roots_list
            FROM morphology m
            JOIN src s ON s.root = m.root
            WHERE m.ayah_key != ?
            GROUP BY m.ayah_key
        )
        SELECT sc.ayah_key, sc.shared_roots, ROUND(sc.score, 2) AS score, sc.roots_list, a.english_sahih
        FROM scored sc
        JOIN ayahs a ON a.key = sc.ayah_key
        ORDER BY sc.score DESC, sc.shared_roots DESC
        LIMIT ?
        """,
        [key, key, args.limit],
    ).fetchall()

    print(f"=== Quran bil-Quran Links for {key} ===")
    print(f"Source: {exists[1]}")
    for r in rows:
        snippet = r[4][:140] + ("..." if len(r[4]) > 140 else "")
        print(f"\n  [{r[0]}]  shared={r[1]}  score={r[2]}  roots=[{r[3]}]")
        print(f"    {snippet}")


def cmd_grammar(args: argparse.Namespace) -> None:
    con = get_con()
    key = args.key.strip()
    ayah = con.execute("SELECT arabic_uthmani, english_sahih FROM ayahs WHERE key = ?", [key]).fetchone()
    if not ayah:
        raise SystemExit(f"Ayah not found: {key}")
    print(f"=== Word-by-Word Grammar — {key} ===")
    print(ayah[0])
    print(ayah[1])
    print("")
    rows = con.execute(
        """
        SELECT word_num, seg_num, form, pos, root, lemma, features
        FROM morphology
        WHERE ayah_key = ?
        ORDER BY word_num, seg_num
        """,
        [key],
    ).fetchall()
    cur_word = None
    for w_num, seg_num, form, pos, root, lemma, features in rows:
        if w_num != cur_word:
            cur_word = w_num
            print(f"Word {w_num}:")
        r_str = f"root={root}" if root else "root=-"
        l_str = f"lem={lemma}" if lemma else "lem=-"
        print(f"  [{seg_num}] {form:14s}  {pos}  {r_str:10s}  {l_str:14s}  {features}")


def main() -> None:
    p = argparse.ArgumentParser(description="DuckDB Quran analytics")
    sub = p.add_subparsers(dest="cmd", required=True)

    po = sub.add_parser("overview", help="Corpus stats and Meccan vs Medinan split")
    po.set_defaults(func=cmd_overview)

    pc = sub.add_parser("contrast", help="Distinctive Meccan vs Medinan roots")
    pc.add_argument("--min-count", type=int, default=25)
    pc.add_argument("--limit", type=int, default=12)
    pc.set_defaults(func=cmd_contrast)

    px = sub.add_parser("cooccur", help="Root co-occurrence network")
    px.add_argument("root", nargs="?", default="")
    px.add_argument("--limit", type=int, default=15)
    px.set_defaults(func=cmd_cooccur)

    pt = sub.add_parser("timeline", help="Surahs in chronological revelation order")
    pt.add_argument("--limit", type=int, default=20)
    pt.set_defaults(func=cmd_timeline)

    pr = sub.add_parser("rare", help="Find hapax legomena and rare roots")
    pr.add_argument("target", nargs="?", default="", help="Optional surah number or surah:ayah")
    pr.add_argument("--max-occ", dest="max_occ", type=int, default=5)
    pr.add_argument("--limit", type=int, default=20)
    pr.set_defaults(func=cmd_rare)

    pe = sub.add_parser("echo", help="Detect framing/inclusio roots between surah start and end")
    pe.add_argument("surah", type=int)
    pe.add_argument("--window", type=int, default=3)
    pe.add_argument("--limit", type=int, default=15)
    pe.set_defaults(func=cmd_echo)

    pl = sub.add_parser("links", help="Find related ayahs sharing rare/content roots (Quran bil-Quran)")
    pl.add_argument("key", help="surah:ayah e.g. 112:2")
    pl.add_argument("--limit", type=int, default=10)
    pl.set_defaults(func=cmd_links)

    pg = sub.add_parser("grammar", help="Word-by-word Arabic morphology and grammar tags")
    pg.add_argument("key", help="surah:ayah e.g. 1:5")
    pg.set_defaults(func=cmd_grammar)

    ps = sub.add_parser("sql", help="Run arbitrary read-only DuckDB SQL")
    ps.add_argument("query")
    ps.set_defaults(func=cmd_sql)

    args = p.parse_args()
    args.func(args)


if __name__ == "__main__":
    main()
