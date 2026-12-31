#!/usr/bin/env python3
"""Generate quran_map.md: a complete, data-grounded Arabic study map of all 114 surahs."""

from pathlib import Path
import duckdb

BASE_DIR = Path(__file__).resolve().parent
DUCKDB_PATH = BASE_DIR / "data" / "quran_analytics.duckdb"
OUT_PATH = BASE_DIR.parent / "quran_map.md"

# High-frequency structural roots excluded only from "distinctive" surah fingerprints
STOP_ROOTS = {
    "قول", "كون", "أله", "ربب", "شيأ", "أمن", "علم", "أتي", "جعل", "رأي",
    "عمل", "أخذ", "بين", "عظم", "يوم", "قوم", "نفس", "أرض", "سمو", "كفر",
    "رسل", "هدي", "أمر", "حق", "حقق", "خير", "شرر", "كلل", "بعض", "غير",
    "فعل", "سمع", "بصر", "قلب", "يد", "يدي", "وجه", "أخر", "أول", "قبل", "بعد",
    "حكم", "رحم", "غفر", "عذب", "نزل", "دعو", "عبد", "شكر", "صبر", "ذكر",
}


def build_map() -> None:
    con = duckdb.connect(str(DUCKDB_PATH), read_only=True)

    # Corpus totals
    totals = con.execute(
        """
        SELECT
            (SELECT COUNT(*) FROM surahs),
            (SELECT COUNT(*) FROM ayahs),
            (SELECT COUNT(DISTINCT (ayah_key || ':' || word_num)) FROM morphology),
            (SELECT COUNT(*) FROM roots),
            (SELECT COUNT(*) FROM morphology)
        """
    ).fetchone()
    n_surahs, n_ayahs, n_words, n_roots, n_segs = totals

    rev_rows = con.execute(
        """
        SELECT
            revelation_type,
            COUNT(*),
            SUM(ayah_count),
            SUM(word_count),
            ROUND(AVG(avg_words_per_ayah), 1),
            ROUND(AVG(root_richness), 3)
        FROM v_surah_profile
        GROUP BY revelation_type
        ORDER BY revelation_type
        """
    ).fetchall()

    # Global top 40 roots
    top_roots = con.execute(
        """
        SELECT root, total_occurrences, ayah_count, surah_count, meccan_count, medinan_count, sample_lemmas
        FROM roots
        ORDER BY total_occurrences DESC
        LIMIT 40
        """
    ).fetchall()

    # Co-occurrence top 25
    cooc = con.execute(
        """
        SELECT root_a, root_b, shared_ayahs
        FROM root_cooccurrence
        ORDER BY shared_ayahs DESC
        LIMIT 25
        """
    ).fetchall()

    # Meccan vs Medinan distinctive roots
    meccan_dist = con.execute(
        """
        SELECT root, total_occurrences, meccan_count, medinan_count, meccan_odds_ratio, sample_lemmas
        FROM v_root_revelation_stats
        WHERE total_occurrences >= 30
        ORDER BY meccan_odds_ratio DESC
        LIMIT 12
        """
    ).fetchall()

    medinan_dist = con.execute(
        """
        SELECT root, total_occurrences, meccan_count, medinan_count, ROUND(1.0 / meccan_odds_ratio, 2), sample_lemmas
        FROM v_root_revelation_stats
        WHERE total_occurrences >= 30
        ORDER BY meccan_odds_ratio ASC
        LIMIT 12
        """
    ).fetchall()

    # Global root rates for TF-IDF / distinctiveness per surah
    global_rates = dict(
        con.execute(
            """
            SELECT root, total_occurrences * 1.0 / (SELECT COUNT(*) FROM morphology WHERE root IS NOT NULL)
            FROM roots
            """
        ).fetchall()
    )

    # All 114 surah profiles
    profiles = con.execute(
        """
        SELECT number, revelation_order, name_en, name_ar, revelation_type,
               ayah_count, word_count, unique_roots, root_richness, avg_words_per_ayah
        FROM v_surah_profile
        ORDER BY number
        """
    ).fetchall()

    # Root counts per surah
    surah_root_counts: dict[int, list[tuple[str, int]]] = {}
    for s_num, root, cnt in con.execute(
        """
        SELECT surah, root, COUNT(*) AS cnt
        FROM morphology
        WHERE root IS NOT NULL
        GROUP BY surah, root
        ORDER BY surah, cnt DESC
        """
    ).fetchall():
        surah_root_counts.setdefault(s_num, []).append((root, cnt))

    # Total rooted tokens per surah
    surah_root_totals = dict(
        con.execute(
            """
            SELECT surah, COUNT(*) FROM morphology WHERE root IS NOT NULL GROUP BY surah
            """
        ).fetchall()
    )

    # Revelation order list
    chron = con.execute(
        """
        SELECT revelation_order, number, name_en, revelation_type, ayah_count
        FROM v_surah_profile
        ORDER BY revelation_order
        """
    ).fetchall()

    lines: list[str] = []
    lines.append("# Quran Arabic Study Map")
    lines.append("")
    lines.append("Data-grounded structural and root-word map generated from `data/quran_analytics.duckdb`")
    lines.append("(Uthmani Hafs text + Quranic Arabic Corpus morphology + chronological revelation order).")
    lines.append("")

    # 1. Corpus Overview
    lines.append("## 1. Corpus Overview")
    lines.append("")
    lines.append(f"- **Surahs:** {n_surahs}")
    lines.append(f"- **Ayahs:** {n_ayahs:,}")
    lines.append(f"- **Words:** {n_words:,}")
    lines.append(f"- **Morphology segments:** {n_segs:,}")
    lines.append(f"- **Unique Arabic roots:** {n_roots:,}")
    lines.append("")
    lines.append("### Meccan vs Medinan Split")
    lines.append("")
    lines.append("| Period | Surahs | Ayahs | Words | Avg Words/Ayah | Avg Root Richness |")
    lines.append("|---|---:|---:|---:|---:|---:|")
    for r in rev_rows:
        lines.append(f"| {r[0]} | {r[1]} | {r[2]:,} | {r[3]:,} | {r[4]} | {r[5]} |")
    lines.append("")

    # 2. Top 40 Global Roots
    lines.append("## 2. Top 40 Arabic Roots")
    lines.append("")
    lines.append("| Rank | Root | Total | Ayahs | Surahs | Meccan | Medinan | Sample Lemmas |")
    lines.append("|---:|---|---:|---:|---:|---:|---:|---|")
    for i, r in enumerate(top_roots, 1):
        lines.append(f"| {i} | `{r[0]}` | {r[1]:,} | {r[2]:,} | {r[3]} | {r[4]} | {r[5]} | {r[6]} |")
    lines.append("")

    # 3. Co-occurrence
    lines.append("## 3. Top 25 Root Co-occurrence Pairs (Same Ayah)")
    lines.append("")
    lines.append("| Root A | Root B | Shared Ayahs |")
    lines.append("|---|---|---:|")
    for a, b, cnt in cooc:
        lines.append(f"| `{a}` | `{b}` | {cnt:,} |")
    lines.append("")

    # 4. Meccan vs Medinan Distinctive Roots
    lines.append("## 4. Distinctive Roots by Revelation Period (min 30 occurrences)")
    lines.append("")
    lines.append("### Most Distinctive Meccan Roots")
    lines.append("")
    lines.append("| Root | Total | Meccan | Medinan | Odds Ratio | Sample Lemmas |")
    lines.append("|---|---:|---:|---:|---:|---|")
    for r in meccan_dist:
        lines.append(f"| `{r[0]}` | {r[1]} | {r[2]} | {r[3]} | {r[4]:.2f}x | {r[5]} |")
    lines.append("")
    lines.append("### Most Distinctive Medinan Roots")
    lines.append("")
    lines.append("| Root | Total | Meccan | Medinan | Odds Ratio | Sample Lemmas |")
    lines.append("|---|---:|---:|---:|---:|---|")
    for r in medinan_dist:
        lines.append(f"| `{r[0]}` | {r[1]} | {r[2]} | {r[3]} | {r[4]:.2f}x | {r[5]} |")
    lines.append("")
    lines.append("*Note: `api.quran.com` metadata classifies Surah 55 (Ar-Rahman) as Medinan, which shifts roots like `ألو` (`آلاء`).*")
    lines.append("")

    # 5. All 114 Surahs
    lines.append("## 5. All 114 Surahs — Structure & Root Fingerprint")
    lines.append("")
    for p in profiles:
        s_num, rev_ord, name_en, name_ar, rev_type, ayah_cnt, word_cnt, uniq_roots, richness, avg_w = p
        rc = surah_root_counts.get(s_num, [])
        tot_r = surah_root_totals.get(s_num, 1)

        top_freq = ", ".join(f"`{r}` ({c})" for r, c in rc[:6])

        # Distinctive roots: high ratio vs corpus rate, non-stopword, >= 2 occurrences (or >=1 for very short surahs)
        min_c = 2 if word_cnt >= 60 else 1
        scored = []
        for r, c in rc:
            if r in STOP_ROOTS or c < min_c:
                continue
            rate = c / tot_r
            g_rate = global_rates.get(r, 1e-6)
            scored.append((rate / g_rate, r, c))
        scored.sort(reverse=True)
        top_dist = ", ".join(f"`{r}` ({c}, {sc:.1f}x)" for sc, r, c in scored[:5])

        lines.append(f"### {s_num}. {name_en} ({name_ar})")
        lines.append(
            f"- {rev_type} | Rev #{rev_ord} | {ayah_cnt} ayahs | {word_cnt:,} words | "
            f"{uniq_roots} unique roots (richness {richness}, avg {avg_w} w/ayah)"
        )
        lines.append(f"- Top roots: {top_freq}")
        if top_dist:
            lines.append(f"- Distinctive roots: {top_dist}")
        lines.append("")

    # 6. Chronological Revelation Order
    lines.append("## 6. Chronological Revelation Order (1–114)")
    lines.append("")
    lines.append("| Rev # | Surah | Name | Period | Ayahs |")
    lines.append("|---:|---:|---|---|---:|")
    for r in chron:
        lines.append(f"| {r[0]} | {r[1]} | {r[2]} | {r[3]} | {r[4]} |")
    lines.append("")

    OUT_PATH.write_text("\n".join(lines), encoding="utf-8")
    con.close()
    print(f"Wrote {OUT_PATH} ({OUT_PATH.stat().st_size:,} bytes, {len(lines)} lines)")


if __name__ == "__main__":
    build_map()
