#!/usr/bin/env python3
"""CLI tool for Quran study: search, word/root analysis, topics, notes, cross-refs."""

import argparse
import json
import re
import sqlite3
import sys
from collections import Counter
from pathlib import Path

from build_db import DB_PATH, normalize_arabic


def get_conn() -> sqlite3.Connection:
    if not DB_PATH.exists():
        sys.exit(f"Database not found at {DB_PATH}. Run build_db.py first.")
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON")
    return conn


def print_ayah(row: sqlite3.Row, show_meta: bool = True) -> None:
    meta = f"  [Juz {row['juz']} | Page {row['page']}]" if show_meta else ""
    print(f"\n[{row['key']}]{meta}")
    print(row["arabic_uthmani"])
    print(row["english_sahih"])


def cmd_ayah(args: argparse.Namespace) -> None:
    conn = get_conn()
    row = conn.execute(
        """
        SELECT a.*, s.name_en, s.name_ar, s.revelation_type
        FROM ayahs a JOIN surahs s ON s.number = a.surah
        WHERE a.key = ?
        """,
        (args.key.strip(),),
    ).fetchone()
    if not row:
        sys.exit(f"Ayah not found: {args.key}")
    print(f"Surah {row['surah']} ({row['name_en']} - {row['name_ar']}) | {row['revelation_type']}")
    print_ayah(row)

    notes = conn.execute("SELECT * FROM notes WHERE ayah_key = ? ORDER BY id DESC", (row["key"],)).fetchall()
    if notes:
        print("\nNotes:")
        for n in notes:
            title = f"{n['title']} — " if n["title"] else ""
            tags = f" [tags: {n['tags']}]" if n["tags"] else ""
            print(f"  #{n['id']}: {title}{n['body']}{tags}")

    xrefs = conn.execute(
        "SELECT * FROM cross_refs WHERE source_key = ? OR target_key = ? ORDER BY id",
        (row["key"], row["key"]),
    ).fetchall()
    if xrefs:
        print("\nCross-references:")
        for x in xrefs:
            other = x["target_key"] if x["source_key"] == row["key"] else x["source_key"]
            note = f" — {x['note']}" if x["note"] else ""
            print(f"  #{x['id']}: {row['key']} <-> {other} ({x['relation']}){note}")


def cmd_surah(args: argparse.Namespace) -> None:
    conn = get_conn()
    s = conn.execute("SELECT * FROM surahs WHERE number = ?", (args.number,)).fetchone()
    if not s:
        sys.exit(f"Surah not found: {args.number}")
    print(f"Surah {s['number']}: {s['name_en']} ({s['name_translation']}) — {s['name_ar']}")
    print(f"{s['revelation_type']} | {s['ayah_count']} ayahs")
    sql = "SELECT * FROM ayahs WHERE surah = ? ORDER BY ayah"
    params: list = [args.number]
    if args.limit:
        sql += " LIMIT ?"
        params.append(args.limit)
    for row in conn.execute(sql, params):
        print_ayah(row, show_meta=False)


def cmd_search(args: argparse.Namespace) -> None:
    conn = get_conn()
    q = args.query.strip()
    is_arabic = any("\u0600" <= ch <= "\u06FF" for ch in q)
    if is_arabic:
        norm = normalize_arabic(q)
        rows = conn.execute(
            """
            SELECT a.*, s.name_en, s.revelation_type
            FROM ayahs a
            JOIN surahs s ON s.number = a.surah
            WHERE a.arabic_clean LIKE ?
            ORDER BY a.id
            LIMIT ?
            """,
            (f"%{norm}%", args.limit),
        ).fetchall()
    else:
        safe = '"' + q.replace('"', '""') + '"'
        rows = conn.execute(
            """
            SELECT a.*, s.name_en, s.revelation_type
            FROM ayahs_fts f
            JOIN ayahs a ON a.key = f.key
            JOIN surahs s ON s.number = a.surah
            WHERE ayahs_fts MATCH ?
            ORDER BY bm25(ayahs_fts)
            LIMIT ?
            """,
            (safe, args.limit),
        ).fetchall()

    print(f"Matches for '{q}': {len(rows)} shown (limit {args.limit})")
    for row in rows:
        print_ayah(row, show_meta=False)


def cmd_word(args: argparse.Namespace) -> None:
    conn = get_conn()
    norm = normalize_arabic(args.term)
    if not norm:
        sys.exit("Provide an Arabic word or root pattern.")
    rows = conn.execute(
        """
        SELECT token, count, ayah_count
        FROM word_counts
        WHERE token LIKE ?
        ORDER BY count DESC
        """,
        (f"%{norm}%",),
    ).fetchall()
    if not rows:
        print(f"No Arabic tokens matching '{norm}'.")
        return

    total_occ = sum(r["count"] for r in rows)
    print(f"Pattern '{norm}': {len(rows)} unique forms, {total_occ} total occurrences")
    print("Top forms:")
    for r in rows[:15]:
        print(f"  {r['token']}  ({r['count']}x in {r['ayah_count']} ayahs)")

    matched_ayahs = conn.execute(
        """
        SELECT DISTINCT a.key, a.surah, a.arabic_uthmani, a.english_sahih, a.juz, a.page
        FROM word_ayahs w
        JOIN ayahs a ON a.key = w.ayah_key
        WHERE w.token LIKE ?
        ORDER BY a.id
        """,
        (f"%{norm}%",),
    ).fetchall()

    surah_dist = Counter(r["surah"] for r in matched_ayahs)
    print(f"\nUnique ayahs: {len(matched_ayahs)}")
    print("Top surahs:", ", ".join(f"S{s}:{c}" for s, c in surah_dist.most_common(10)))
    for row in matched_ayahs[: args.limit]:
        print_ayah(row, show_meta=False)


def cmd_topic(args: argparse.Namespace) -> None:
    conn = get_conn()
    if not args.name:
        rows = conn.execute(
            """
            SELECT t.name, t.description, COUNT(ta.ayah_key) AS cnt
            FROM topics t LEFT JOIN topic_ayahs ta ON ta.topic_id = t.id
            GROUP BY t.id ORDER BY t.name
            """
        ).fetchall()
        for r in rows:
            print(f"- {r['name']} ({r['cnt']} ayahs): {r['description']}")
        return

    topic = conn.execute(
        "SELECT * FROM topics WHERE lower(name) LIKE ?",
        (f"%{args.name.lower()}%",),
    ).fetchone()
    if not topic:
        sys.exit(f"Topic not found: {args.name}")
    print(f"Topic: {topic['name']}\n{topic['description']}")
    rows = conn.execute(
        """
        SELECT a.* FROM topic_ayahs ta
        JOIN ayahs a ON a.key = ta.ayah_key
        WHERE ta.topic_id = ?
        ORDER BY a.id
        """,
        (topic["id"],),
    ).fetchall()
    for row in rows:
        print_ayah(row, show_meta=False)


def cmd_note(args: argparse.Namespace) -> None:
    conn = get_conn()
    if args.action == "add":
        if not args.key or not args.body:
            sys.exit("Usage: note add <surah:ayah> <body> [--title T] [--tags t1,t2]")
        cur = conn.execute(
            "INSERT INTO notes (ayah_key, title, body, tags) VALUES (?, ?, ?, ?)",
            (args.key.strip(), args.title or "", args.body.strip(), args.tags or ""),
        )
        conn.commit()
        print(f"Added note #{cur.lastrowid} on {args.key}")
    elif args.action == "list":
        if args.key:
            rows = conn.execute(
                "SELECT * FROM notes WHERE ayah_key = ? ORDER BY id DESC", (args.key.strip(),)
            ).fetchall()
        else:
            rows = conn.execute("SELECT * FROM notes ORDER BY id DESC").fetchall()
        if not rows:
            print("No notes found.")
            return
        for r in rows:
            title = f"{r['title']} — " if r["title"] else ""
            tags = f" [{r['tags']}]" if r["tags"] else ""
            print(f"#{r['id']} ({r['ayah_key']}) {title}{r['body']}{tags}")
    elif args.action == "delete":
        if not args.key:
            sys.exit("Usage: note delete <id>")
        cur = conn.execute("DELETE FROM notes WHERE id = ?", (int(args.key),))
        conn.commit()
        print(f"Deleted {cur.rowcount} note(s).")


def cmd_xref(args: argparse.Namespace) -> None:
    conn = get_conn()
    if args.action == "add":
        if not args.source or not args.target:
            sys.exit("Usage: xref add <from> <to> [--rel R] [--note N]")
        cur = conn.execute(
            "INSERT INTO cross_refs (source_key, target_key, relation, note) VALUES (?, ?, ?, ?)",
            (args.source.strip(), args.target.strip(), args.rel or "related", args.note or ""),
        )
        conn.commit()
        print(f"Added cross-ref #{cur.lastrowid}: {args.source} <-> {args.target}")
    elif args.action == "list":
        if args.source:
            k = args.source.strip()
            rows = conn.execute(
                "SELECT * FROM cross_refs WHERE source_key = ? OR target_key = ? ORDER BY id",
                (k, k),
            ).fetchall()
        else:
            rows = conn.execute("SELECT * FROM cross_refs ORDER BY id").fetchall()
        if not rows:
            print("No cross-references found.")
            return
        for r in rows:
            note = f" — {r['note']}" if r["note"] else ""
            print(f"#{r['id']} {r['source_key']} <-> {r['target_key']} ({r['relation']}){note}")
    elif args.action == "delete":
        if not args.source:
            sys.exit("Usage: xref delete <id>")
        cur = conn.execute("DELETE FROM cross_refs WHERE id = ?", (int(args.source),))
        conn.commit()
        print(f"Deleted {cur.rowcount} cross-reference(s).")


def cmd_root(args: argparse.Namespace) -> None:
    conn = get_conn()
    r_name = args.root.strip()
    meta = conn.execute("SELECT * FROM roots WHERE root = ?", (r_name,)).fetchone()
    if not meta:
        rows = conn.execute("SELECT root, total_occurrences FROM roots WHERE root LIKE ? ORDER BY total_occurrences DESC LIMIT 10", (f"%{r_name}%",)).fetchall()
        if rows:
            print("Exact root not found. Similar:", ", ".join(f"{x['root']} ({x['total_occurrences']})" for x in rows))
        else:
            print(f"Root not found: {r_name}")
        return
    print(f"Root: {meta['root']} | {meta['total_occurrences']} occurrences | {meta['ayah_count']} ayahs | {meta['surah_count']} surahs")
    print(f"Meccan: {meta['meccan_count']} | Medinan: {meta['medinan_count']}")
    print(f"Sample lemmas: {meta['sample_lemmas']}")

    pos_rows = conn.execute(
        "SELECT pos, COUNT(*) AS cnt FROM morphology WHERE root = ? GROUP BY pos ORDER BY cnt DESC LIMIT 8",
        (r_name,),
    ).fetchall()
    print("POS:", ", ".join(f"{p['pos']}:{p['cnt']}" for p in pos_rows))

    ayahs = conn.execute(
        """
        SELECT DISTINCT a.* FROM morphology m
        JOIN ayahs a ON a.key = m.ayah_key
        WHERE m.root = ?
        ORDER BY a.id
        LIMIT ?
        """,
        (r_name, args.limit),
    ).fetchall()
    for row in ayahs:
        print_ayah(row, show_meta=False)


def cmd_tafsir(args: argparse.Namespace) -> None:
    conn = get_conn()
    key = args.key.strip()
    src_map = {
        "ibn_kathir": "ibn_kathir_en",
        "maarif": "maarif_en",
        "jalalayn": "jalalayn_en",
        "asbab": "asbab_en",
        "saadi": "saadi_ar",
        "saadi_ar": "saadi_ar",
    }
    source = src_map.get(args.source, args.source)
    row = conn.execute(
        "SELECT text FROM tafsir WHERE ayah_key = ? AND source = ?",
        (key, source),
    ).fetchone()
    if not row:
        avail = [
            r["source"]
            for r in conn.execute("SELECT source FROM tafsir WHERE ayah_key = ?", (key,)).fetchall()
        ]
        sys.exit(f"Tafsir '{source}' not found for {key}. Available: {', '.join(avail) or 'none'}")
    text = row["text"]
    print(f"=== Tafsir ({source}) — {key} === ({len(text):,} chars)")
    if args.chars and len(text) > args.chars:
        print(text[: args.chars] + "\n... [truncated; pass --chars 0 for full]")
    else:
        print(text)


def cmd_compare(args: argparse.Namespace) -> None:
    conn = get_conn()
    key = args.key.strip()
    row = conn.execute(
        "SELECT key, arabic_uthmani, english_sahih, english_pickthall FROM ayahs WHERE key = ?",
        (key,),
    ).fetchone()
    if not row:
        sys.exit(f"Ayah not found: {key}")
    print(f"[{row['key']}]")
    print(row["arabic_uthmani"])
    print(f"\nSahih International:\n{row['english_sahih']}")
    if row["english_pickthall"]:
        print(f"\nPickthall:\n{row['english_pickthall']}")


def cmd_tafsir_search(args: argparse.Namespace) -> None:
    conn = get_conn()
    safe = '"' + args.query.strip().replace('"', '""') + '"'
    rows = conn.execute(
        """
        SELECT ayah_key, snippet(tafsir_fts, 2, '[', ']', '...', 24) AS snip
        FROM tafsir_fts
        WHERE tafsir_fts MATCH ?
        ORDER BY bm25(tafsir_fts)
        LIMIT ?
        """,
        (safe, args.limit),
    ).fetchall()
    print(f"Tafsir matches for '{args.query}': {len(rows)} shown")
    for r in rows:
        print(f"\n[{r['ayah_key']}] {r['snip']}")


def cmd_hadith(args: argparse.Namespace) -> None:
    conn = get_conn()
    col = args.collection.lower().strip()
    num = float(args.number)
    row = conn.execute(
        "SELECT * FROM hadiths WHERE collection = ? AND hadith_number = ?",
        (col, num),
    ).fetchone()
    if not row:
        sys.exit(f"Hadith not found: {col} #{args.number}")
    num_str = str(int(row["hadith_number"])) if row["hadith_number"].is_integer() else str(row["hadith_number"])
    book_info = f" | Book {row['book_number']}: {row['book_name_en']}" if row["book_name_en"] else ""
    print(f"=== {col.title()} #{num_str}{book_info} ===")
    if row["text_ar"]:
        print(row["text_ar"])
        print("")
    print(row["text_en"])


def cmd_hadith_search(args: argparse.Namespace) -> None:
    conn = get_conn()
    q = args.query.strip()
    is_arabic = any("\u0600" <= ch <= "\u06FF" for ch in q)
    book_filter = ""
    params: list = []
    if args.book != "all":
        book_filter = " AND h.collection = ?"
        params.append(args.book)

    if is_arabic:
        norm = normalize_arabic(q)
        rows = conn.execute(
            f"""
            SELECT h.collection, h.hadith_number, h.book_name_en, h.text_en, h.text_ar
            FROM hadiths h
            WHERE h.text_ar_clean LIKE ?{book_filter}
            LIMIT ?
            """,
            [f"%{norm}%", *params, args.limit],
        ).fetchall()
    else:
        safe = '"' + q.replace('"', '""') + '"'
        sql = f"""
            SELECT h.collection, h.hadith_number, h.book_name_en, h.text_en, h.text_ar
            FROM hadiths_fts f
            JOIN hadiths h ON h.collection = f.collection AND h.hadith_number = CAST(f.hadith_number AS REAL)
            WHERE hadiths_fts MATCH ?{book_filter}
            ORDER BY bm25(hadiths_fts)
            LIMIT ?
        """
        rows = conn.execute(sql, [safe, *params, args.limit]).fetchall()
        # Fall back to token-AND FTS when exact phrase misses paraphrased narrations
        tokens = [t for t in re.findall(r"[A-Za-z0-9']+", q) if t]
        if not rows and len(tokens) > 1:
            and_q = " AND ".join('"' + t.replace('"', '""') + '"' for t in tokens)
            rows = conn.execute(sql, [and_q, *params, args.limit]).fetchall()

    print(f"Hadith matches for '{q}' ({args.book}): {len(rows)} shown")
    for r in rows:
        num_str = str(int(r["hadith_number"])) if r["hadith_number"].is_integer() else str(r["hadith_number"])
        snip = r["text_en"][:300] + ("..." if len(r["text_en"]) > 300 else "")
        book = f" [{r['book_name_en']}]" if r["book_name_en"] else ""
        print(f"\n[{r['collection'].title()} #{num_str}]{book}\n{snip}")


def cmd_reflect(args: argparse.Namespace) -> None:
    conn = get_conn()
    if args.action == "add":
        if not args.body:
            sys.exit("Usage: reflect add <body> [--ayah 2:255] [--title T] [--theme TH] [--action ACT]")
        cur = conn.execute(
            """
            INSERT INTO reflections (ayah_key, title, body, theme, action_item)
            VALUES (?, ?, ?, ?, ?)
            """,
            (args.ayah or None, args.title or "", args.body.strip(), args.theme or "", args.action_item or ""),
        )
        conn.commit()
        print(f"Saved reflection #{cur.lastrowid}" + (f" ({args.ayah})" if args.ayah else ""))
    elif args.action == "list":
        rows = conn.execute("SELECT * FROM reflections ORDER BY id DESC").fetchall()
        if not rows:
            print("No reflections saved yet.")
            return
        for r in rows:
            ref = f" [{r['ayah_key']}]" if r["ayah_key"] else ""
            title = f"{r['title']} — " if r["title"] else ""
            theme = f" (theme: {r['theme']})" if r["theme"] else ""
            act = f"\n    action: {r['action_item']}" if r["action_item"] else ""
            print(f"#{r['id']}{ref} {title}{r['body']}{theme}{act}")
    elif args.action == "delete":
        if not args.body:
            sys.exit("Usage: reflect delete <id>")
        cur = conn.execute("DELETE FROM reflections WHERE id = ?", (int(args.body),))
        conn.commit()
        print(f"Deleted {cur.rowcount} reflection(s).")


def cmd_export(args: argparse.Namespace) -> None:
    conn = get_conn()
    notes = [dict(r) for r in conn.execute("SELECT * FROM notes ORDER BY id").fetchall()]
    reflections = [dict(r) for r in conn.execute("SELECT * FROM reflections ORDER BY id").fetchall()]
    xrefs = [dict(r) for r in conn.execute("SELECT * FROM cross_refs ORDER BY id").fetchall()]
    if args.format == "json":
        print(json.dumps({"notes": notes, "reflections": reflections, "cross_refs": xrefs}, ensure_ascii=False, indent=2))
    else:
        print("# Personal Reflections\n")
        for r in reflections:
            hdr = f"## #{r['id']}" + (f" [{r['ayah_key']}]" if r["ayah_key"] else "") + (f" — {r['title']}" if r["title"] else "")
            print(hdr)
            print(r["body"])
            if r["theme"]:
                print(f"\n*Theme:* {r['theme']}")
            if r["action_item"]:
                print(f"*Action:* {r['action_item']}")
            print()
        print("# Quran Study Notes\n")
        for n in notes:
            print(f"## {n['ayah_key']}" + (f" — {n['title']}" if n["title"] else ""))
            print(n["body"])
            if n["tags"]:
                print(f"\n*Tags:* {n['tags']}")
            print()
        print("# Cross-References\n")
        for x in xrefs:
            print(f"- **{x['source_key']} <-> {x['target_key']}** ({x['relation']}): {x['note']}")


def main() -> None:
    p = argparse.ArgumentParser(description="Quran_Analysis study & search CLI")
    sub = p.add_subparsers(dest="cmd", required=True)

    pa = sub.add_parser("ayah", help="Show a single ayah with notes and cross-refs")
    pa.add_argument("key", help="surah:ayah (e.g. 2:255)")
    pa.set_defaults(func=cmd_ayah)

    ps = sub.add_parser("surah", help="Read a surah")
    ps.add_argument("number", type=int, help="Surah number (1-114)")
    ps.add_argument("--limit", type=int, default=0)
    ps.set_defaults(func=cmd_surah)

    pq = sub.add_parser("search", help="Full-text search (English or Arabic)")
    pq.add_argument("query")
    pq.add_argument("--limit", type=int, default=15)
    pq.set_defaults(func=cmd_search)

    pw = sub.add_parser("word", help="Arabic word/root-pattern frequency & concordance")
    pw.add_argument("term")
    pw.add_argument("--limit", type=int, default=10)
    pw.set_defaults(func=cmd_word)

    pr = sub.add_parser("root", help="Exact Quranic Arabic Corpus root lookup")
    pr.add_argument("root")
    pr.add_argument("--limit", type=int, default=10)
    pr.set_defaults(func=cmd_root)

    ptf = sub.add_parser("tafsir", help="Read tafsir for an ayah (ibn_kathir, maarif, jalalayn, asbab)")
    ptf.add_argument("key")
    ptf.add_argument("--source", default="ibn_kathir")
    ptf.add_argument("--chars", type=int, default=1800)
    ptf.set_defaults(func=cmd_tafsir)

    pcmp = sub.add_parser("compare", help="Compare Arabic with Sahih International and Pickthall")
    pcmp.add_argument("key")
    pcmp.set_defaults(func=cmd_compare)

    ptfs = sub.add_parser("tafsir-search", help="Full-text search tafsir")
    ptfs.add_argument("query")
    ptfs.add_argument("--limit", type=int, default=10)
    ptfs.set_defaults(func=cmd_tafsir_search)

    ph = sub.add_parser("hadith", help="Look up a hadith by collection and number (bukhari|muslim)")
    ph.add_argument("collection", choices=["bukhari", "muslim"])
    ph.add_argument("number")
    ph.set_defaults(func=cmd_hadith)

    phs = sub.add_parser("hadith-search", help="Search Sahih al-Bukhari and Sahih Muslim (AR or EN)")
    phs.add_argument("query")
    phs.add_argument("--book", choices=["all", "bukhari", "muslim"], default="all")
    phs.add_argument("--limit", type=int, default=10)
    phs.set_defaults(func=cmd_hadith_search)

    pt = sub.add_parser("topic", help="List or view topics")
    pt.add_argument("name", nargs="?", default="")
    pt.set_defaults(func=cmd_topic)

    pn = sub.add_parser("note", help="Manage study notes")
    pn.add_argument("action", choices=["add", "list", "delete"])
    pn.add_argument("key", nargs="?", default="")
    pn.add_argument("body", nargs="?", default="")
    pn.add_argument("--title", default="")
    pn.add_argument("--tags", default="")
    pn.set_defaults(func=cmd_note)

    prf = sub.add_parser("reflect", help="Track personal tadabbur reflections")
    prf.add_argument("action", choices=["add", "list", "delete"])
    prf.add_argument("body", nargs="?", default="")
    prf.add_argument("--ayah", default="")
    prf.add_argument("--title", default="")
    prf.add_argument("--theme", default="")
    prf.add_argument("--action-item", dest="action_item", default="")
    prf.set_defaults(func=cmd_reflect)

    px = sub.add_parser("xref", help="Manage ayah cross-references")
    px.add_argument("action", choices=["add", "list", "delete"])
    px.add_argument("source", nargs="?", default="")
    px.add_argument("target", nargs="?", default="")
    px.add_argument("--rel", default="related")
    px.add_argument("--note", default="")
    px.set_defaults(func=cmd_xref)

    pe = sub.add_parser("export", help="Export notes, reflections, and cross-references")
    pe.add_argument("format", choices=["json", "md"], default="md", nargs="?")
    pe.set_defaults(func=cmd_export)

    args = p.parse_args()
    args.func(args)


if __name__ == "__main__":
    main()
