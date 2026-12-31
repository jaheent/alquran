#!/usr/bin/env python3
"""Build SQLite database with FTS5 search for Quran_Analysis."""

import json
import re
import sqlite3
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent
DATA_DIR = BASE_DIR / "data"
UTHMANI_PATH = DATA_DIR / "quran_uthmani.json"
SAHIH_PATH = DATA_DIR / "quran_en_sahih.json"
DB_PATH = DATA_DIR / "quran.db"

# Arabic diacritics, tatweel, Quranic annotation signs, and BOM
DIACRITICS_RE = re.compile(
    r"[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06DC\u06DF-\u06E8\u06EA-\u06ED\u0640\ufeff]"
)
ALEF_RE = re.compile(r"[إأآٱ]")
TOKEN_RE = re.compile(r"[\u0621-\u064A]+")

SEED_TOPICS = {
    "Tawhid (Oneness of God)": (
        "Verses affirming the absolute oneness, sovereignty, and attributes of Allah.",
        ["1:1", "1:2", "2:163", "2:255", "3:2", "3:18", "6:102", "16:22", "20:14", "59:22", "59:23", "59:24", "112:1", "112:2", "112:3", "112:4"],
    ),
    "Mercy (Rahmah)": (
        "Allah's all-encompassing mercy, compassion, and gentleness toward creation.",
        ["1:3", "2:143", "6:12", "6:54", "7:156", "11:90", "17:82", "19:96", "21:107", "39:53", "40:7", "55:1", "55:2"],
    ),
    "Patience (Sabr)": (
        "Perseverance, steadfastness, and trust during hardship and trials.",
        ["2:45", "2:153", "2:155", "2:156", "2:177", "3:146", "3:200", "8:46", "16:127", "39:10", "94:5", "94:6", "103:3"],
    ),
    "Guidance (Hidayah)": (
        "Seeking the straight path and clarity from revelation.",
        ["1:6", "1:7", "2:2", "2:185", "6:125", "10:57", "17:9", "18:10", "24:35", "39:23", "42:52"],
    ),
    "Prayer & Remembrance (Salah & Dhikr)": (
        "Establishing prayer, humility, and remembrance of Allah.",
        ["2:3", "2:45", "2:152", "13:28", "20:14", "23:1", "23:2", "29:45", "33:41", "62:9", "62:10"],
    ),
    "Justice & Integrity": (
        "Fairness, truthfulness, and upholding equity even against oneself.",
        ["4:58", "4:135", "5:8", "6:152", "7:29", "16:90", "49:9", "57:25"],
    ),
    "Gratitude (Shukr)": (
        "Thankfulness for blessings and recognizing the Creator.",
        ["2:152", "14:7", "16:78", "27:40", "31:12", "31:14", "34:13", "39:7", "55:13"],
    ),
    "Repentance & Forgiveness (Tawbah)": (
        "Returning to Allah, seeking forgiveness, and hope after mistakes.",
        ["2:222", "3:135", "4:110", "6:54", "11:3", "25:70", "39:53", "66:8", "71:10"],
    ),
    "Charity & Spending (Sadaqah & Zakah)": (
        "Generosity, helping the needy, and purifying wealth.",
        ["2:177", "2:261", "2:267", "2:274", "3:92", "9:60", "57:18", "63:10", "92:5"],
    ),
    "Knowledge & Reflection (Ilm & Tadabbur)": (
        "Learning, pondering creation, and reflecting on the Quran.",
        ["2:269", "3:190", "3:191", "4:82", "20:114", "38:29", "39:9", "47:24", "58:11", "96:1", "96:4", "96:5"],
    ),
}

SEED_XREFS = [
    ("2:153", "2:45", "parallel", "Patience and prayer paired as means of seeking help."),
    ("2:255", "59:22", "theme", "Names and attributes of Allah: sovereignty and knowledge."),
    ("1:6", "2:2", "answer", "Al-Fatihah asks for guidance; Al-Baqarah opens by identifying the Quran as that guidance."),
    ("39:53", "6:54", "theme", "Both emphasize Allah's expansive mercy and forgiveness."),
    ("94:5", "94:6", "emphasis", "Hardship accompanied by ease repeated for assurance."),
]


def normalize_arabic(text: str) -> str:
    """Strip diacritics and normalize letter variants for reliable search."""
    text = text.replace("\ufeff", "")
    text = DIACRITICS_RE.sub("", text)
    text = ALEF_RE.sub("ا", text)
    text = text.replace("ى", "ي").replace("ؤ", "و").replace("ئ", "ي").replace("ة", "ه")
    text = re.sub(r"\s+", " ", text).strip()
    return text


def build_database() -> None:
    uthmani_data = json.loads(UTHMANI_PATH.read_text(encoding="utf-8"))
    sahih_data = json.loads(SAHIH_PATH.read_text(encoding="utf-8"))

    ar_surahs = uthmani_data["data"]["surahs"]
    en_surahs = sahih_data["data"]["surahs"]

    if len(ar_surahs) != len(en_surahs):
        raise ValueError(f"Surah count mismatch: {len(ar_surahs)} vs {len(en_surahs)}")

    if DB_PATH.exists():
        DB_PATH.unlink()

    conn = sqlite3.connect(DB_PATH)
    cur = conn.cursor()

    cur.executescript(
        """
        PRAGMA journal_mode = WAL;
        PRAGMA foreign_keys = ON;

        CREATE TABLE surahs (
            number INTEGER PRIMARY KEY,
            name_ar TEXT NOT NULL,
            name_en TEXT NOT NULL,
            name_translation TEXT NOT NULL,
            revelation_type TEXT NOT NULL,
            ayah_count INTEGER NOT NULL
        );

        CREATE TABLE ayahs (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            surah INTEGER NOT NULL,
            ayah INTEGER NOT NULL,
            key TEXT NOT NULL UNIQUE,
            arabic_uthmani TEXT NOT NULL,
            arabic_clean TEXT NOT NULL,
            english_sahih TEXT NOT NULL,
            juz INTEGER,
            manzil INTEGER,
            page INTEGER,
            ruku INTEGER,
            hizb_quarter INTEGER,
            sajda INTEGER DEFAULT 0,
            FOREIGN KEY (surah) REFERENCES surahs(number)
        );

        CREATE INDEX idx_ayahs_surah ON ayahs(surah);
        CREATE INDEX idx_ayahs_key ON ayahs(key);

        CREATE VIRTUAL TABLE ayahs_fts USING fts5(
            key UNINDEXED,
            arabic_clean,
            english_sahih,
            tokenize = 'unicode61 remove_diacritics 2'
        );

        CREATE TABLE topics (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL UNIQUE,
            description TEXT NOT NULL DEFAULT ''
        );

        CREATE TABLE topic_ayahs (
            topic_id INTEGER NOT NULL,
            ayah_key TEXT NOT NULL,
            PRIMARY KEY (topic_id, ayah_key),
            FOREIGN KEY (topic_id) REFERENCES topics(id) ON DELETE CASCADE,
            FOREIGN KEY (ayah_key) REFERENCES ayahs(key) ON DELETE CASCADE
        );

        CREATE TABLE notes (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            ayah_key TEXT NOT NULL,
            title TEXT NOT NULL DEFAULT '',
            body TEXT NOT NULL,
            tags TEXT NOT NULL DEFAULT '',
            created_at TEXT NOT NULL DEFAULT (datetime('now')),
            updated_at TEXT NOT NULL DEFAULT (datetime('now')),
            FOREIGN KEY (ayah_key) REFERENCES ayahs(key) ON DELETE CASCADE
        );

        CREATE TABLE cross_refs (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            source_key TEXT NOT NULL,
            target_key TEXT NOT NULL,
            relation TEXT NOT NULL DEFAULT 'related',
            note TEXT NOT NULL DEFAULT '',
            created_at TEXT NOT NULL DEFAULT (datetime('now')),
            FOREIGN KEY (source_key) REFERENCES ayahs(key) ON DELETE CASCADE,
            FOREIGN KEY (target_key) REFERENCES ayahs(key) ON DELETE CASCADE
        );

        CREATE TABLE word_counts (
            token TEXT PRIMARY KEY,
            count INTEGER NOT NULL,
            ayah_count INTEGER NOT NULL
        );

        CREATE TABLE word_ayahs (
            token TEXT NOT NULL,
            ayah_key TEXT NOT NULL,
            PRIMARY KEY (token, ayah_key),
            FOREIGN KEY (ayah_key) REFERENCES ayahs(key) ON DELETE CASCADE
        );
        CREATE INDEX idx_word_ayahs_token ON word_ayahs(token);
        """
    )

    total_ayahs = 0
    token_total_counts: dict[str, int] = {}
    token_ayah_sets: dict[str, set[str]] = {}

    for ar_s, en_s in zip(ar_surahs, en_surahs):
        s_num = ar_s["number"]
        ar_ayahs = ar_s["ayahs"]
        en_ayahs = en_s["ayahs"]
        if len(ar_ayahs) != len(en_ayahs):
            raise ValueError(f"Ayah count mismatch in surah {s_num}")

        cur.execute(
            """
            INSERT INTO surahs (number, name_ar, name_en, name_translation, revelation_type, ayah_count)
            VALUES (?, ?, ?, ?, ?, ?)
            """,
            (
                s_num,
                ar_s["name"].replace("\ufeff", ""),
                ar_s["englishName"],
                ar_s["englishNameTranslation"],
                ar_s["revelationType"],
                len(ar_ayahs),
            ),
        )

        for ar_a, en_a in zip(ar_ayahs, en_ayahs):
            a_num = ar_a["numberInSurah"]
            key = f"{s_num}:{a_num}"
            ar_text = ar_a["text"].replace("\ufeff", "").strip()
            ar_clean = normalize_arabic(ar_text)
            en_text = en_a["text"].replace("\ufeff", "").strip()
            sajda = 1 if ar_a.get("sajda") else 0

            cur.execute(
                """
                INSERT INTO ayahs
                (surah, ayah, key, arabic_uthmani, arabic_clean, english_sahih, juz, manzil, page, ruku, hizb_quarter, sajda)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    s_num,
                    a_num,
                    key,
                    ar_text,
                    ar_clean,
                    en_text,
                    ar_a.get("juz"),
                    ar_a.get("manzil"),
                    ar_a.get("page"),
                    ar_a.get("ruku"),
                    ar_a.get("hizbQuarter"),
                    sajda,
                ),
            )
            cur.execute(
                "INSERT INTO ayahs_fts (key, arabic_clean, english_sahih) VALUES (?, ?, ?)",
                (key, ar_clean, en_text),
            )

            for tok in TOKEN_RE.findall(ar_clean):
                token_total_counts[tok] = token_total_counts.get(tok, 0) + 1
                token_ayah_sets.setdefault(tok, set()).add(key)

            total_ayahs += 1

    # Populate Arabic word index
    word_count_rows = [
        (tok, cnt, len(token_ayah_sets[tok])) for tok, cnt in token_total_counts.items()
    ]
    cur.executemany(
        "INSERT INTO word_counts (token, count, ayah_count) VALUES (?, ?, ?)",
        word_count_rows,
    )
    word_ayah_rows = [
        (tok, key) for tok, keys in token_ayah_sets.items() for key in keys
    ]
    cur.executemany(
        "INSERT INTO word_ayahs (token, ayah_key) VALUES (?, ?)",
        word_ayah_rows,
    )

    # Seed topics
    for name, (desc, keys) in SEED_TOPICS.items():
        cur.execute("INSERT INTO topics (name, description) VALUES (?, ?)", (name, desc))
        topic_id = cur.lastrowid
        for k in keys:
            cur.execute(
                "INSERT OR IGNORE INTO topic_ayahs (topic_id, ayah_key) VALUES (?, ?)",
                (topic_id, k),
            )

    # Seed starter cross-references
    cur.executemany(
        "INSERT INTO cross_refs (source_key, target_key, relation, note) VALUES (?, ?, ?, ?)",
        SEED_XREFS,
    )

    conn.commit()
    conn.close()

    print(
        f"Built {DB_PATH.name}: {len(ar_surahs)} surahs, {total_ayahs} ayahs, "
        f"{len(token_total_counts)} unique Arabic tokens, {len(SEED_TOPICS)} topics."
    )


if __name__ == "__main__":
    build_database()
