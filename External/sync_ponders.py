#!/usr/bin/env python3
"""Sync ponders/*.md into Android assets (entries.json + offline WebView visuals)."""

from __future__ import annotations

import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PONDERS_DIR = ROOT / "ponders"
ASSETS_DIR = ROOT / "android" / "app" / "src" / "main" / "assets"
ENTRIES_OUT = ASSETS_DIR / "entries.json"
VISUALS_OUT = ASSETS_DIR / "visuals"
FONTS_OUT = ASSETS_DIR / "fonts"
FONT_SRC = ROOT / "android" / "app" / "src" / "main" / "res" / "font" / "scheherazade_new.ttf"
ARTIDECK_ROOT = Path.home() / ".local" / "share" / "artideck" / "projects" / "-home-jaheen-Projects-Quran" / "artifacts"

LOCAL_FONT_CSS = """<style id="offline-font-style">
  @font-face {
    font-family: 'Scheherazade New';
    src: url('file:///android_asset/fonts/scheherazade_new.ttf') format('truetype');
    font-weight: 400 700;
    font-display: swap;
  }
</style>"""

# Standalone offline shim for ryugi-* web components inside Android WebView.
RYUGI_SHIM = """
<style id="ryugi-offline-shim-style">
  ryugi-segmented {
    display: inline-flex;
    align-items: center;
    padding: 2px;
    border-radius: 9px;
    background: #14191e;
    border: 1px solid #283038;
    gap: 2px;
  }
  ryugi-segment {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    padding: 4px 10px;
    border-radius: 7px;
    font-size: 11.5px;
    font-weight: 500;
    color: #98a2ad;
    cursor: pointer;
    user-select: none;
    transition: background 180ms ease, color 180ms ease;
  }
  ryugi-segment[data-active="true"] {
    background: #222a32;
    color: #edf1f5;
  }
  ryugi-action-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    border-radius: 8px;
    background: #14191e;
    border: 1px solid #283038;
    color: #dce2e8;
    cursor: pointer;
    user-select: none;
  }
  ryugi-action-icon:active {
    background: #222a32;
  }
</style>
<script id="ryugi-offline-shim-script">
  (function () {
    const ICONS = {
      pause: '<svg width="13" height="13" viewBox="0 0 24 24" fill="currentColor"><rect x="6" y="4" width="4" height="16" rx="1"/><rect x="14" y="4" width="4" height="16" rx="1"/></svg>',
      play: '<svg width="13" height="13" viewBox="0 0 24 24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>',
      'rotate-ccw': '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 12a9 9 0 1 0 3-6.7L3 8"/><path d="M3 3v5h5"/></svg>',
    };
    function syncSegmented(seg) {
      const val = seg.getAttribute('value') || '';
      seg.querySelectorAll('ryugi-segment').forEach((item) => {
        item.dataset.active = String(item.getAttribute('value') === val);
      });
    }
    function syncIcon(btn) {
      const name = btn.getAttribute('icon') || 'play';
      btn.innerHTML = ICONS[name] || ICONS.play;
    }
    function boot() {
      document.querySelectorAll('ryugi-segmented').forEach((seg) => {
        syncSegmented(seg);
        seg.addEventListener('click', (e) => {
          const item = e.target.closest('ryugi-segment');
          if (!item) return;
          const next = item.getAttribute('value');
          seg.setAttribute('value', next);
          seg.value = next;
          syncSegmented(seg);
          seg.dispatchEvent(new CustomEvent('ryugi-change', { bubbles: true, detail: { value: next } }));
        });
      });
      document.querySelectorAll('ryugi-action-icon').forEach((btn) => {
        syncIcon(btn);
        new MutationObserver(() => syncIcon(btn)).observe(btn, { attributes: true, attributeFilter: ['icon'] });
      });
      document.dispatchEvent(new CustomEvent('ryugi-ui:ready'));
    }
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', boot);
    else boot();
  })();
</script>
"""


def parse_frontmatter(text: str) -> tuple[dict, str]:
    m = re.match(r"^---\s*\n(.*?)\n---\s*\n(.*)", text, re.S)
    if not m:
        return {}, text
    meta: dict = {}
    for line in m.group(1).splitlines():
        line = line.strip()
        if not line or ":" not in line:
            continue
        k, v = line.split(":", 1)
        k, v = k.strip(), v.strip()
        if v.startswith("[") and v.endswith("]"):
            meta[k] = [x.strip().strip('"').strip("'") for x in v[1:-1].split(",") if x.strip()]
        else:
            meta[k] = v.strip('"').strip("'")
    return meta, m.group(2)


def clean_inline(text: str) -> str:
    # Convert markdown links [label](url) -> label, strip emphasis/backticks
    text = re.sub(r"\[([^\]]+)\]\([^)]+\)", r"\1", text)
    text = re.sub(r"\*\*([^*]+)\*\*", r"\1", text)
    text = re.sub(r"\*([^*]+)\*", r"\1", text)
    text = text.replace("`", "")
    return text.strip()


def parse_excerpts(body: str, ayah_keys: list[str]) -> list[dict]:
    """Extract Arabic + > blockquote translation pairs between '# Title' and first '## '."""
    head = re.split(r"^##\s+", body, maxsplit=1, flags=re.M)[0]
    excerpts: list[dict] = []
    cur_ar: list[str] = []
    idx = 0
    for raw in head.splitlines():
        s = raw.strip()
        if not s or s.startswith("# "):
            continue
        if s.startswith(">"):
            en = clean_inline(s[1:].strip())
            ar = " ".join(cur_ar).strip()
            if ar or en:
                ref = ayah_keys[idx] if idx < len(ayah_keys) else ""
                m_ref = re.search(r"\(([^)]*\d+:\d+)\)\s*$", en)
                if m_ref:
                    en = en[: m_ref.start()].strip()
                    ref = ref or m_ref.group(1).strip()
                excerpts.append({"ref": ref, "ar": ar, "en": en})
                idx += 1
                cur_ar = []
        elif re.search(r"[\u0600-\u06FF]", s):
            cur_ar.append(s)
    return excerpts


def parse_table_and_body(content: str) -> tuple[str, dict | None]:
    prose_lines: list[str] = []
    table_lines: list[str] = []
    for raw in content.splitlines():
        s = raw.strip()
        if s.startswith("|") and s.endswith("|"):
            table_lines.append(s)
        else:
            prose_lines.append(clean_inline(s) if s else "")

    table_obj: dict | None = None
    if len(table_lines) >= 2:
        headers: list[str] = []
        rows: list[list[str]] = []
        for idx, tline in enumerate(table_lines):
            if re.match(r"^\|[\s\-:|]+\|$", tline):
                continue
            cells = [clean_inline(c) for c in tline.strip("|").split("|")]
            if not headers:
                headers = cells
            else:
                rows.append(cells)
        if headers and rows:
            table_obj = {"headers": headers, "rows": rows}

    body_text = re.sub(r"\n{3,}", "\n\n", "\n".join(prose_lines)).strip()
    return body_text, table_obj


def parse_sections(body: str) -> tuple[list[dict], list[str]]:
    parts = re.split(r"^##\s+(.+)$", body, flags=re.M)
    sections: list[dict] = []
    footnotes: list[str] = []
    for i in range(1, len(parts), 2):
        heading = parts[i].strip()
        content = parts[i + 1].strip()
        low = heading.lower()
        if low == "visual":
            continue
        if low == "footnotes":
            for line in content.splitlines():
                line = line.strip()
                if line.startswith("- "):
                    footnotes.append(clean_inline(line[2:]))
                elif line:
                    footnotes.append(clean_inline(line))
            continue
        body_text, table_obj = parse_table_and_body(content)
        if body_text or table_obj:
            sec: dict = {"label": heading, "body": body_text}
            if table_obj is not None:
                sec["table"] = table_obj
            sections.append(sec)
    return sections, footnotes


def copy_visual(visual_ref: str) -> str:
    if not visual_ref:
        return ""
    src = ARTIDECK_ROOT / visual_ref / "index.html"
    if not src.exists():
        print(f"WARN: visual not found at {src}")
        return ""
    slug = Path(visual_ref).name
    VISUALS_OUT.mkdir(parents=True, exist_ok=True)
    html = src.read_text(encoding="utf-8")
    if FONT_SRC.exists():
        FONTS_OUT.mkdir(parents=True, exist_ok=True)
        (FONTS_OUT / "scheherazade_new.ttf").write_bytes(FONT_SRC.read_bytes())
        html = re.sub(r'<link[^>]+fonts\.g(?:oogleapis|static)\.com[^>]*>\s*', "", html)
        if "offline-font-style" not in html:
            html = html.replace("</head>", LOCAL_FONT_CSS + "\n</head>", 1)
    if "ryugi-" in html and "ryugi-offline-shim-script" not in html:
        html = html.replace("</body>", RYUGI_SHIM + "\n</body>")
    dst = VISUALS_OUT / f"{slug}.html"
    dst.write_text(html, encoding="utf-8")
    return f"visuals/{slug}.html"


def sync() -> None:
    files = sorted(PONDERS_DIR.glob("*.md"))
    entries: list[dict] = []
    for path in files:
        meta, body = parse_frontmatter(path.read_text(encoding="utf-8"))
        sections, footnotes = parse_sections(body)
        ref = str(meta.get("ref", "")).strip()
        ayah_keys = [k.strip() for k in re.split(r"[,&]", ref) if re.match(r"^\d+:\d+$", k.strip())]
        excerpts = parse_excerpts(body, ayah_keys)
        visual_asset = copy_visual(str(meta.get("visual", "")).strip())
        entry_id = re.sub(r"^\d+-\d+-", "", path.stem)
        entries.append(
            {
                "id": entry_id,
                "topic": "",
                "date": str(meta.get("updated") or meta.get("date") or ""),
                "ref": ref,
                "title": str(meta.get("title", path.stem)),
                "subtitle": str(meta.get("subtitle", "")),
                "tags": meta.get("tags", []),
                "ayahs": ayah_keys,
                "excerpts": excerpts,
                "strip_bismillah_first": False,
                "visual": visual_asset,
                "sections": sections,
                "footnotes": footnotes,
            }
        )

    payload = {
        "title": "Quran Tadabbur Journal",
        "subtitle": "Bahith — Synced from ponders/*.md",
        "topics": [],
        "entries": entries,
    }
    ASSETS_DIR.mkdir(parents=True, exist_ok=True)
    ENTRIES_OUT.write_text(json.dumps(payload, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"Synced {len(entries)} ponder(s) -> {ENTRIES_OUT.relative_to(ROOT)}")


if __name__ == "__main__":
    sync()
