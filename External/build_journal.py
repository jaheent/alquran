#!/usr/bin/env python3
"""Build topic-grouped Tadabbur Journal HTML (Quran_Analysis.html) from journal/entries.json and data/quran.db."""

import json
import sqlite3
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent
DB_PATH = BASE_DIR / "data" / "quran.db"
ENTRIES_PATH = BASE_DIR / "journal" / "entries.json"
INDEX_OUT = BASE_DIR / "Quran_Analysis.html"
BISMILLAH_PREFIX = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ "

TEMPLATE = r"""<!DOCTYPE html>
<html lang="en" data-theme="dark">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>__TITLE__</title>
<style>
  :root {
    --bg: #0b0f0e;
    --bg-elev: #111816;
    --card: #131b18;
    --surface: #18231f;
    --border: #23332d;
    --border-strong: #2e453c;
    --text: #e9f1ed;
    --muted: #8fa39a;
    --accent: #22c55e;
    --accent-bright: #4ade80;
    --accent-soft: #102a1d;
    --accent-border: #1e5638;
    --radius: 14px;
  }
  * { box-sizing: border-box; }
  html, body { margin: 0; padding: 0; }
  body {
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Inter, Roboto, sans-serif;
    background: var(--bg);
    color: var(--text);
    line-height: 1.62;
    -webkit-font-smoothing: antialiased;
  }
  header {
    position: sticky;
    top: 0;
    z-index: 20;
    background: rgba(11, 15, 14, 0.92);
    backdrop-filter: blur(12px);
    border-bottom: 1px solid var(--border);
    padding: 14px 16px;
  }
  .header-inner {
    max-width: 920px;
    margin: 0 auto;
    display: flex;
    flex-direction: column;
    gap: 10px;
  }
  .brand-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
  }
  .brand h1 {
    margin: 0;
    font-size: 1.25rem;
    font-weight: 700;
    letter-spacing: -0.01em;
    color: var(--text);
  }
  .brand h1 span { color: var(--accent); }
  .brand p {
    margin: 2px 0 0;
    font-size: 0.82rem;
    color: var(--muted);
  }
  .stats-pill {
    font-size: 0.76rem;
    font-weight: 600;
    color: var(--accent-bright);
    background: var(--accent-soft);
    border: 1px solid var(--accent-border);
    padding: 4px 10px;
    border-radius: 999px;
    white-space: nowrap;
  }
  .toolbar {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    align-items: center;
  }
  input[type="search"] {
    flex: 1 1 220px;
    min-height: 38px;
    background: var(--bg-elev);
    color: var(--text);
    border: 1px solid var(--border);
    border-radius: 10px;
    padding: 8px 12px;
    font: inherit;
    font-size: 0.9rem;
    outline: none;
  }
  input[type="search"]:focus {
    border-color: var(--accent);
    box-shadow: 0 0 0 2px rgba(34, 197, 94, 0.18);
  }
  .btn {
    font: inherit;
    font-size: 0.8rem;
    font-weight: 600;
    color: var(--text);
    background: var(--bg-elev);
    border: 1px solid var(--border);
    border-radius: 10px;
    padding: 7px 11px;
    cursor: pointer;
    white-space: nowrap;
  }
  .btn:hover { border-color: var(--border-strong); background: var(--surface); }
  .btn.active {
    background: var(--accent-soft);
    border-color: var(--accent);
    color: var(--accent-bright);
  }
  .chips {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
  }
  .chip {
    font: inherit;
    font-size: 0.78rem;
    font-weight: 600;
    padding: 4px 10px;
    border-radius: 999px;
    border: 1px solid var(--border);
    background: var(--bg-elev);
    color: var(--muted);
    cursor: pointer;
  }
  .chip:hover { color: var(--text); border-color: var(--border-strong); }
  .chip.active {
    background: var(--accent);
    border-color: var(--accent);
    color: #062111;
  }
  main {
    max-width: 920px;
    margin: 0 auto;
    padding: 18px 16px 48px;
  }
  .topic-group {
    margin-bottom: 18px;
    background: var(--bg-elev);
    border: 1px solid var(--border);
    border-radius: var(--radius);
    overflow: hidden;
  }
  .topic-header {
    width: 100%;
    text-align: left;
    background: var(--card);
    border: none;
    border-bottom: 1px solid transparent;
    padding: 15px 16px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 12px;
    cursor: pointer;
    color: var(--text);
  }
  .topic-group.open .topic-header { border-bottom-color: var(--border); }
  .topic-header:hover { background: var(--surface); }
  .topic-title-wrap h2 {
    margin: 0;
    font-size: 1.04rem;
    font-weight: 700;
    color: var(--accent-bright);
  }
  .topic-title-wrap p {
    margin: 3px 0 0;
    font-size: 0.82rem;
    color: var(--muted);
  }
  .topic-right {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;
  }
  .count-badge {
    font-size: 0.74rem;
    font-weight: 700;
    color: var(--muted);
    background: var(--surface);
    border: 1px solid var(--border);
    padding: 2px 8px;
    border-radius: 999px;
  }
  .chevron {
    font-size: 0.85rem;
    color: var(--accent);
    transition: transform 0.18s ease;
  }
  .topic-group.open > .topic-header .chevron,
  .entry-card.open > .entry-toggle .chevron { transform: rotate(90deg); }
  .topic-body {
    display: none;
    padding: 12px;
    background: var(--bg);
  }
  .topic-group.open .topic-body { display: block; }
  .entry-card {
    background: var(--card);
    border: 1px solid var(--border);
    border-radius: 12px;
    margin-bottom: 10px;
    overflow: hidden;
  }
  .entry-card:last-child { margin-bottom: 0; }
  .entry-toggle {
    width: 100%;
    text-align: left;
    background: transparent;
    border: none;
    padding: 14px 16px;
    cursor: pointer;
    color: var(--text);
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 12px;
  }
  .entry-toggle:hover { background: rgba(255, 255, 255, 0.02); }
  .entry-meta {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 6px;
    margin-bottom: 5px;
  }
  .ref-badge {
    font-size: 0.75rem;
    font-weight: 700;
    color: var(--accent-bright);
    background: var(--accent-soft);
    border: 1px solid var(--accent-border);
    padding: 2px 8px;
    border-radius: 6px;
  }
  .date-badge {
    font-size: 0.73rem;
    color: var(--muted);
  }
  .entry-title {
    margin: 0;
    font-size: 1rem;
    font-weight: 700;
    color: var(--text);
  }
  .entry-subtitle {
    margin: 3px 0 0;
    font-size: 0.84rem;
    color: var(--muted);
  }
  .entry-content {
    display: none;
    padding: 0 16px 16px;
    border-top: 1px solid var(--border);
  }
  .entry-card.open .entry-content { display: block; }
  .ayah-block {
    margin: 14px 0;
    padding: 14px 15px;
    background: var(--bg-elev);
    border: 1px solid var(--border);
    border-right: 3px solid var(--accent);
    border-radius: 10px;
  }
  .ayah-key {
    font-size: 0.74rem;
    font-weight: 700;
    color: var(--accent-bright);
    margin-bottom: 6px;
  }
  .arabic {
    direction: rtl;
    text-align: right;
    font-family: "Amiri", "Scheherazade New", "Traditional Arabic", "Noto Naskh Arabic", serif;
    font-size: 1.85rem;
    line-height: 2.25;
    color: #f3f7f4;
    margin: 4px 0 12px;
  }
  .english {
    font-size: 0.96rem;
    color: var(--text);
    margin: 0;
  }
  .pickthall {
    margin: 8px 0 0;
    padding-top: 8px;
    border-top: 1px dashed var(--border);
    font-size: 0.86rem;
    color: var(--muted);
    display: none;
  }
  body.show-pickthall .pickthall { display: block; }
  .section-box {
    margin-top: 12px;
    padding: 12px 14px;
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 10px;
  }
  .section-label {
    font-size: 0.76rem;
    font-weight: 700;
    text-transform: uppercase;
    letter-spacing: 0.04em;
    color: var(--accent-bright);
    margin-bottom: 5px;
  }
  .section-body {
    margin: 0;
    font-size: 0.92rem;
    color: var(--text);
    white-space: pre-line;
  }
  .tags-row {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    margin-top: 12px;
  }
  .tag {
    font-size: 0.72rem;
    color: var(--muted);
    background: var(--bg-elev);
    border: 1px solid var(--border);
    padding: 2px 8px;
    border-radius: 999px;
  }
  .empty {
    text-align: center;
    padding: 36px 16px;
    color: var(--muted);
    background: var(--card);
    border: 1px solid var(--border);
    border-radius: var(--radius);
  }
  footer {
    max-width: 920px;
    margin: 0 auto;
    padding: 0 16px 36px;
    font-size: 0.78rem;
    color: var(--muted);
    text-align: center;
  }
  @media (max-width: 600px) {
    .arabic { font-size: 1.65rem; line-height: 2.15; }
  }
</style>
</head>
<body>
<header>
  <div class="header-inner">
    <div class="brand-row">
      <div class="brand">
        <h1>Quran <span>Tadabbur</span> Journal</h1>
        <p>__SUBTITLE__</p>
      </div>
      <span class="stats-pill" id="statsPill"></span>
    </div>
    <div class="toolbar">
      <input type="search" id="searchInput" placeholder="Search titles, ayahs, roots, or notes..." oninput="render()">
      <button class="btn" id="pickthallBtn" onclick="togglePickthall()">Pickthall</button>
      <button class="btn" onclick="setAll(true)">Expand all</button>
      <button class="btn" onclick="setAll(false)">Collapse all</button>
    </div>
    <div class="chips" id="topicChips"></div>
  </div>
</header>

<main id="app"></main>

<footer>
  Source: <code>journal/entries.json</code> &bull; Verbatim Arabic &amp; translations from <code>data/quran.db</code> (Uthmani Hafs, Sahih International, Pickthall)
</footer>

<script>
const DATA = __PAYLOAD__;
let activeTopic = 'all';
const openTopics = new Set();
const openEntries = new Set();

function esc(s) {
  return String(s).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
}

function togglePickthall() {
  const on = document.body.classList.toggle('show-pickthall');
  document.getElementById('pickthallBtn').classList.toggle('active', on);
}

function setTopicFilter(id) {
  activeTopic = id;
  renderChips();
  render();
}

function toggleTopic(id) {
  if (openTopics.has(id)) openTopics.delete(id);
  else openTopics.add(id);
  render();
}

function toggleEntry(id) {
  if (openEntries.has(id)) openEntries.delete(id);
  else openEntries.add(id);
  render();
}

function setAll(expand) {
  openTopics.clear();
  openEntries.clear();
  if (expand) {
    DATA.topics.forEach(t => openTopics.add(t.id));
    DATA.entries.forEach(e => openEntries.add(e.id));
  }
  render();
}

function renderChips() {
  const chips = [{ id: 'all', name: 'All Topics' }, ...DATA.topics];
  document.getElementById('topicChips').innerHTML = chips.map(c =>
    `<button class="chip${activeTopic === c.id ? ' active' : ''}" onclick="setTopicFilter('${c.id}')">${esc(c.name)}</button>`
  ).join('');
}

function entryMatches(e, q) {
  if (!q) return true;
  const hay = [
    e.title, e.subtitle, e.ref, e.date,
    ...(e.tags || []),
    ...(e.ayahs || []).map(a => a.key + ' ' + a.ar + ' ' + a.en + ' ' + (a.pick || '')),
    ...(e.sections || []).map(s => s.label + ' ' + s.body),
  ].join(' ').toLowerCase();
  return hay.includes(q);
}

function renderEntry(e) {
  const isOpen = openEntries.has(e.id);
  const ayahsHtml = (e.ayahs || []).map(a => `
    <div class="ayah-block">
      <div class="ayah-key">${esc(a.key)}</div>
      <div class="arabic">${esc(a.ar)}</div>
      <p class="english">${esc(a.en)}</p>
      ${a.pick ? `<p class="pickthall"><b>Pickthall:</b> ${esc(a.pick)}</p>` : ''}
    </div>
  `).join('');

  const sectionsHtml = (e.sections || []).map(s => `
    <div class="section-box">
      <div class="section-label">${esc(s.label)}</div>
      <p class="section-body">${esc(s.body)}</p>
    </div>
  `).join('');

  const tagsHtml = (e.tags || []).length
    ? `<div class="tags-row">${e.tags.map(t => `<span class="tag">#${esc(t)}</span>`).join('')}</div>`
    : '';

  return `
    <article class="entry-card${isOpen ? ' open' : ''}">
      <button class="entry-toggle" onclick="toggleEntry('${e.id}')">
        <div>
          <div class="entry-meta">
            <span class="ref-badge">${esc(e.ref)}</span>
            <span class="date-badge">${esc(e.date)}</span>
          </div>
          <h3 class="entry-title">${esc(e.title)}</h3>
          <p class="entry-subtitle">${esc(e.subtitle)}</p>
        </div>
        <span class="chevron">&#9654;</span>
      </button>
      <div class="entry-content">
        ${ayahsHtml}
        ${sectionsHtml}
        ${tagsHtml}
      </div>
    </article>`;
}

function render() {
  const q = document.getElementById('searchInput').value.trim().toLowerCase();
  const visibleTopics = DATA.topics.filter(t => activeTopic === 'all' || t.id === activeTopic);
  let shownEntries = 0;
  let html = '';

  for (const t of visibleTopics) {
    const entries = DATA.entries.filter(e => e.topic === t.id && entryMatches(e, q));
    if (!entries.length) continue;
    shownEntries += entries.length;
    const isOpen = q ? true : openTopics.has(t.id);
    html += `
      <section class="topic-group${isOpen ? ' open' : ''}">
        <button class="topic-header" onclick="toggleTopic('${t.id}')">
          <div class="topic-title-wrap">
            <h2>${esc(t.name)}</h2>
            <p>${esc(t.description)}</p>
          </div>
          <div class="topic-right">
            <span class="count-badge">${entries.length} ${entries.length === 1 ? 'entry' : 'entries'}</span>
            <span class="chevron">&#9654;</span>
          </div>
        </button>
        <div class="topic-body">
          ${entries.map(renderEntry).join('')}
        </div>
      </section>`;
  }

  document.getElementById('app').innerHTML = html || '<div class="empty">No matching entries found.</div>';
  document.getElementById('statsPill').textContent = `${DATA.topics.length} topics · ${shownEntries}/${DATA.entries.length} entries`;
}

renderChips();
render();
</script>
</body>
</html>
"""


def build_journal() -> None:
    src = json.loads(ENTRIES_PATH.read_text(encoding="utf-8"))
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row

    enriched_entries = []
    for entry in src["entries"]:
        ayah_objs = []
        strip_bis = entry.get("strip_bismillah_first", False)
        for idx, key in enumerate(entry.get("ayahs", [])):
            row = conn.execute(
                "SELECT key, arabic_uthmani, english_sahih, english_pickthall FROM ayahs WHERE key = ?",
                (key,),
            ).fetchone()
            if not row:
                raise ValueError(f"Ayah not found in DB: {key}")
            ar = row["arabic_uthmani"]
            if strip_bis and idx == 0 and ar.startswith(BISMILLAH_PREFIX):
                ar = ar[len(BISMILLAH_PREFIX):].strip()
            ayah_objs.append(
                {
                    "key": row["key"],
                    "ar": ar,
                    "en": row["english_sahih"],
                    "pick": row["english_pickthall"] or "",
                }
            )
        new_entry = dict(entry)
        new_entry["ayahs"] = ayah_objs
        enriched_entries.append(new_entry)

    conn.close()

    payload = json.dumps(
        {
            "title": src["title"],
            "subtitle": src["subtitle"],
            "topics": src["topics"],
            "entries": enriched_entries,
        },
        ensure_ascii=False,
        separators=(",", ":"),
    ).replace("</", "<\\/")

    html = (
        TEMPLATE.replace("__TITLE__", src["title"])
        .replace("__SUBTITLE__", src["subtitle"])
        .replace("__PAYLOAD__", payload)
    )

    INDEX_OUT.write_text(html, encoding="utf-8")
    print(f"Wrote {INDEX_OUT} ({len(html):,} bytes, {len(enriched_entries)} entries)")


if __name__ == "__main__":
    build_journal()
