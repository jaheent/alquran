#!/usr/bin/env python3
"""
Compile Markdown ponder entries into entries.json for the Al-Quran Android app.

Layout:
  External/journal/topics.json
  External/journal/entries/<topic>/<id>.md

Outputs:
  External/journal/entries.json
  android/app/src/main/assets/entries.json

Usage:
  python3 External/journal/build_entries.py
"""
from __future__ import annotations

import json
import re
from pathlib import Path

JOURNAL_DIR = Path(__file__).resolve().parent
REPO_ROOT = JOURNAL_DIR.parent.parent
TOPICS_PATH = JOURNAL_DIR / "topics.json"
ENTRIES_DIR = JOURNAL_DIR / "entries"
OUT_JOURNAL = JOURNAL_DIR / "entries.json"
OUT_ANDROID = REPO_ROOT / "android" / "app" / "src" / "main" / "assets" / "entries.json"


def parse_list(raw: str) -> list[str]:
    s = raw.strip()
    if s.startswith("[") and s.endswith("]"):
        s = s[1:-1]
    if not s.strip():
        return []
    return [item.strip().strip("\"'") for item in s.split(",") if item.strip()]


def parse_frontmatter(text: str, path: Path) -> tuple[dict[str, object], str]:
    m = re.match(r"^---\s*\n(.*?)\n---\s*\n?(.*)$", text, re.S)
    if not m:
        raise ValueError(f"{path}: missing YAML frontmatter (--- ... ---)")
    meta: dict[str, object] = {}
    for line in m.group(1).splitlines():
        line = line.strip()
        if not line or line.startswith("#") or ":" not in line:
            continue
        k, v = line.split(":", 1)
        k, v = k.strip(), v.strip()
        if k in ("tags", "ayahs"):
            meta[k] = parse_list(v)
        elif k == "strip_bismillah_first":
            meta[k] = v.lower() == "true"
        else:
            meta[k] = v.strip("\"'") if len(v) >= 2 and v[0] == v[-1] and v[0] in ("'", '"') else v
    return meta, m.group(2).strip()


def parse_sections(body: str) -> list[dict[str, str]]:
    if not body:
        return []
    parts = re.split(r"^##\s+(.+?)\s*$", body, flags=re.M)
    sections: list[dict[str, str]] = []
    if parts[0].strip():
        sections.append({"label": "Reflection", "body": parts[0].strip()})
    for i in range(1, len(parts), 2):
        label = parts[i].strip()
        sec_body = parts[i + 1].strip() if i + 1 < len(parts) else ""
        if sec_body:
            sections.append({"label": label, "body": sec_body})
    return sections


def derive_strip_bismillah(ayahs: list[str]) -> bool:
    if not ayahs:
        return False
    first = ayahs[0]
    if ":" not in first:
        return False
    s_str, a_str = first.split(":", 1)
    try:
        s, a = int(s_str), int(a_str)
    except ValueError:
        return False
    return a == 1 and s not in (1, 9)


def main() -> None:
    if not TOPICS_PATH.exists():
        raise SystemExit(f"Missing {TOPICS_PATH}")
    topics_data = json.loads(TOPICS_PATH.read_text(encoding="utf-8"))
    topic_ids = {t["id"] for t in topics_data["topics"]}

    entries: list[dict[str, object]] = []
    md_files = sorted(ENTRIES_DIR.rglob("*.md"))
    for path in md_files:
        meta, body = parse_frontmatter(path.read_text(encoding="utf-8"), path)
        entry_id = str(meta.get("id") or path.stem)
        topic = str(meta.get("topic") or path.parent.name)
        title = str(meta.get("title") or "").strip()
        if not title:
            raise ValueError(f"{path}: missing required 'title'")
        if topic not in topic_ids:
            raise ValueError(f"{path}: unknown topic '{topic}' (valid: {sorted(topic_ids)})")

        ayahs = list(meta.get("ayahs") or [])  # type: ignore[arg-type]
        strip_bis = (
            bool(meta["strip_bismillah_first"])
            if "strip_bismillah_first" in meta
            else derive_strip_bismillah(ayahs)
        )

        entries.append(
            {
                "id": entry_id,
                "topic": topic,
                "date": str(meta.get("date", "")),
                "ref": str(meta.get("ref", "")),
                "title": title,
                "subtitle": str(meta.get("subtitle", "")),
                "tags": list(meta.get("tags") or []),  # type: ignore[arg-type]
                "ayahs": ayahs,
                "strip_bismillah_first": strip_bis,
                "sections": parse_sections(body),
            }
        )

    # Sort newest date first, then id for deterministic output
    entries.sort(key=lambda e: (str(e["date"]), str(e["id"])), reverse=True)

    payload = {
        "title": topics_data.get("title", "Quran Tadabbur Journal"),
        "subtitle": topics_data.get("subtitle", ""),
        "topics": topics_data["topics"],
        "entries": entries,
    }
    text = json.dumps(payload, ensure_ascii=False, indent=2) + "\n"
    OUT_JOURNAL.write_text(text, encoding="utf-8")
    OUT_ANDROID.parent.mkdir(parents=True, exist_ok=True)
    OUT_ANDROID.write_text(text, encoding="utf-8")
    print(f"Built {len(entries)} entries across {len(topic_ids)} topics ->")
    print(f"  {OUT_JOURNAL}")
    print(f"  {OUT_ANDROID}")


if __name__ == "__main__":
    main()
