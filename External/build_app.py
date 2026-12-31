#!/usr/bin/env python3
"""Build a self-contained offline HTML Quran Explorer artifact from data/quran.db."""

import json
import sqlite3
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent
DB_PATH = BASE_DIR / "data" / "quran.db"
LOCAL_OUT = BASE_DIR / "index.html"


def build_html() -> str:
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row

    surahs = [
        [r["number"], r["name_ar"], r["name_en"], r["name_translation"], r["revelation_type"], r["ayah_count"]]
        for r in conn.execute("SELECT * FROM surahs ORDER BY number")
    ]
    # Compact tuple: [surah, ayah, arabic_uthmani, arabic_clean, english_sahih, juz, page]
    ayahs = [
        [r["surah"], r["ayah"], r["arabic_uthmani"], r["arabic_clean"], r["english_sahih"], r["juz"], r["page"]]
        for r in conn.execute("SELECT * FROM ayahs ORDER BY id")
    ]
    topics = []
    for t in conn.execute("SELECT * FROM topics ORDER BY id"):
        keys = [
            r["ayah_key"]
            for r in conn.execute(
                """
                SELECT ta.ayah_key FROM topic_ayahs ta
                JOIN ayahs a ON a.key = ta.ayah_key
                WHERE ta.topic_id = ?
                ORDER BY a.id
                """,
                (t["id"],),
            )
        ]
        topics.append({"name": t["name"], "desc": t["description"], "keys": keys})

    seed_xrefs = [
        {"id": r["id"], "source": r["source_key"], "target": r["target_key"], "rel": r["relation"], "note": r["note"]}
        for r in conn.execute("SELECT * FROM cross_refs ORDER BY id")
    ]
    conn.close()

    payload = json.dumps(
        {"surahs": surahs, "ayahs": ayahs, "topics": topics, "seedXrefs": seed_xrefs},
        ensure_ascii=False,
        separators=(",", ":"),
    ).replace("</", "<\\/")

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Quran Explorer — Uthmani &amp; Sahih International</title>
<style>
  :root {{
    --bg: #f8f6f1;
    --card: #ffffff;
    --surface: #efeae0;
    --text: #1c2220;
    --muted: #5b6560;
    --accent: #0f6e52;
    --accent-soft: #e3f2ec;
    --gold: #9a7428;
    --border: #ddd6c9;
    --danger: #b42318;
    --radius: 12px;
  }}
  [data-theme="dark"] {{
    --bg: #111615;
    --card: #19211f;
    --surface: #222c29;
    --text: #eef1ef;
    --muted: #98a49e;
    --accent: #3fb893;
    --accent-soft: #1a352c;
    --gold: #d6b25e;
    --border: #2a3632;
    --danger: #f0655d;
  }}
  * {{ box-sizing: border-box; }}
  body {{
    margin: 0;
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    background: var(--bg);
    color: var(--text);
    line-height: 1.55;
  }}
  header {{
    position: sticky;
    top: 0;
    z-index: 20;
    background: var(--card);
    border-bottom: 1px solid var(--border);
    padding: 12px 16px;
  }}
  .header-top {{
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    max-width: 960px;
    margin: 0 auto 10px;
  }}
  .brand {{
    display: flex;
    align-items: baseline;
    gap: 8px;
  }}
  .brand h1 {{
    margin: 0;
    font-size: 1.15rem;
    font-weight: 700;
    color: var(--accent);
  }}
  .brand span {{
    font-size: 0.78rem;
    color: var(--muted);
  }}
  nav {{
    display: flex;
    gap: 6px;
    overflow-x: auto;
    max-width: 960px;
    margin: 0 auto;
    padding-bottom: 2px;
  }}
  nav button {{
    border: 1px solid var(--border);
    background: var(--bg);
    color: var(--text);
    padding: 7px 12px;
    border-radius: 999px;
    font-size: 0.85rem;
    font-weight: 600;
    white-space: nowrap;
    cursor: pointer;
  }}
  nav button.active {{
    background: var(--accent);
    color: #fff;
    border-color: var(--accent);
  }}
  main {{
    max-width: 960px;
    margin: 0 auto;
    padding: 16px;
  }}
  .controls {{
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 14px;
  }}
  select, input[type="text"], input[type="search"], textarea {{
    font: inherit;
    color: var(--text);
    background: var(--card);
    border: 1px solid var(--border);
    border-radius: 10px;
    padding: 9px 12px;
  }}
  select, input[type="text"], input[type="search"] {{
    min-height: 40px;
  }}
  .grow {{ flex: 1 1 220px; }}
  .btn {{
    font: inherit;
    font-size: 0.85rem;
    font-weight: 600;
    padding: 8px 13px;
    border-radius: 10px;
    border: 1px solid var(--border);
    background: var(--card);
    color: var(--text);
    cursor: pointer;
  }}
  .btn-primary {{
    background: var(--accent);
    color: #fff;
    border-color: var(--accent);
  }}
  .btn-danger {{
    color: var(--danger);
    border-color: var(--border);
    padding: 4px 8px;
    font-size: 0.78rem;
  }}
  .btn-sm {{
    padding: 4px 9px;
    font-size: 0.78rem;
  }}
  .banner {{
    background: var(--accent-soft);
    border: 1px solid var(--border);
    border-radius: var(--radius);
    padding: 14px 16px;
    margin-bottom: 14px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 12px;
  }}
  .banner h2 {{ margin: 0 0 2px; font-size: 1.15rem; }}
  .banner .meta {{ font-size: 0.82rem; color: var(--muted); }}
  .banner .ar-title {{
    font-size: 1.65rem;
    font-family: "Amiri", "Traditional Arabic", "Noto Naskh Arabic", serif;
    color: var(--gold);
  }}
  .ayah-card {{
    background: var(--card);
    border: 1px solid var(--border);
    border-radius: var(--radius);
    padding: 15px 16px;
    margin-bottom: 12px;
  }}
  .ayah-head {{
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 8px;
    margin-bottom: 10px;
    flex-wrap: wrap;
  }}
  .badge {{
    display: inline-block;
    background: var(--surface);
    color: var(--text);
    font-size: 0.76rem;
    font-weight: 700;
    padding: 3px 9px;
    border-radius: 999px;
  }}
  .badge.accent {{
    background: var(--accent-soft);
    color: var(--accent);
  }}
  .meta-sm {{
    font-size: 0.76rem;
    color: var(--muted);
  }}
  .arabic {{
    direction: rtl;
    text-align: right;
    font-family: "Amiri", "Scheherazade New", "Traditional Arabic", "Noto Naskh Arabic", serif;
    font-size: 1.7rem;
    line-height: 2.15;
    margin: 6px 0 12px;
    color: var(--text);
  }}
  .english {{
    font-size: 0.98rem;
    color: var(--text);
    margin: 0 0 10px;
  }}
  .actions {{
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    align-items: center;
  }}
  .chip-row {{
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    margin-bottom: 12px;
  }}
  .chip {{
    border: 1px solid var(--border);
    background: var(--card);
    color: var(--text);
    padding: 5px 11px;
    border-radius: 999px;
    font-size: 0.85rem;
    cursor: pointer;
  }}
  .chip.active {{
    background: var(--accent-soft);
    border-color: var(--accent);
    color: var(--accent);
    font-weight: 600;
  }}
  .stat-grid {{
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
    gap: 10px;
    margin-bottom: 14px;
  }}
  .stat-box {{
    background: var(--card);
    border: 1px solid var(--border);
    border-radius: var(--radius);
    padding: 12px;
  }}
  .stat-box .num {{ font-size: 1.4rem; font-weight: 700; color: var(--accent); }}
  .stat-box .lbl {{ font-size: 0.78rem; color: var(--muted); }}
  .bar-row {{
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 0.82rem;
    margin: 5px 0;
  }}
  .bar-label {{ width: 125px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }}
  .bar-track {{ flex: 1; background: var(--surface); border-radius: 6px; height: 10px; overflow: hidden; }}
  .bar-fill {{ height: 100%; background: var(--accent); border-radius: 6px; }}
  .inline-panel {{
    margin-top: 10px;
    padding: 10px 12px;
    background: var(--surface);
    border-radius: 10px;
    font-size: 0.86rem;
  }}
  .inline-item {{
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 8px;
    padding: 5px 0;
    border-bottom: 1px solid var(--border);
  }}
  .inline-item:last-child {{ border-bottom: none; }}
  .link-ref {{
    color: var(--accent);
    font-weight: 700;
    cursor: pointer;
    text-decoration: underline;
  }}
  mark {{
    background: #f5d87e;
    color: #1c2220;
    border-radius: 3px;
    padding: 0 2px;
  }}
  .modal-bg {{
    position: fixed;
    inset: 0;
    background: rgba(0, 0, 0, 0.45);
    display: none;
    align-items: center;
    justify-content: center;
    padding: 16px;
    z-index: 50;
  }}
  .modal-bg.open {{ display: flex; }}
  .modal {{
    background: var(--card);
    border: 1px solid var(--border);
    border-radius: var(--radius);
    width: 100%;
    max-width: 480px;
    padding: 16px;
  }}
  .modal h3 {{ margin: 0 0 10px; font-size: 1.05rem; }}
  .field {{ display: flex; flex-direction: column; gap: 4px; margin-bottom: 10px; }}
  .field label {{ font-size: 0.8rem; color: var(--muted); font-weight: 600; }}
  .note-text {{ font-size: 0.84rem; color: var(--muted); margin-bottom: 12px; }}
  .hidden {{ display: none; }}
</style>
</head>
<body>
<header>
  <div class="header-top">
    <div class="brand">
      <h1>Quran Explorer</h1>
      <span>Uthmani &bull; Sahih International &bull; 114 Surahs</span>
    </div>
    <button class="btn btn-sm" id="themeBtn" onclick="toggleTheme()">Dark</button>
  </div>
  <nav id="tabs">
    <button class="active" data-tab="read" onclick="switchTab('read')">Read</button>
    <button data-tab="search" onclick="switchTab('search')">Search</button>
    <button data-tab="topics" onclick="switchTab('topics')">Topics</button>
    <button data-tab="words" onclick="switchTab('words')">Word / Root</button>
    <button data-tab="notes" onclick="switchTab('notes')">Notes &amp; Links</button>
  </nav>
</header>

<main>
  <section id="tab-read">
    <div class="controls">
      <select id="surahSelect" class="grow" onchange="renderSurah(Number(this.value))"></select>
      <input id="jumpInput" type="text" placeholder="Jump e.g. 2:255" style="width:140px" onkeydown="if(event.key==='Enter') jumpToAyah()">
      <button class="btn btn-primary" onclick="jumpToAyah()">Go</button>
    </div>
    <div id="surahBanner"></div>
    <div id="readList"></div>
  </section>

  <section id="tab-search" class="hidden">
    <div class="controls">
      <input id="searchInput" type="search" class="grow" placeholder="Search English or Arabic (no diacritics needed)..." oninput="debounceSearch()">
      <select id="revFilter" onchange="runSearch()">
        <option value="all">All revelations</option>
        <option value="Meccan">Meccan</option>
        <option value="Medinan">Medinan</option>
      </select>
    </div>
    <div class="note-text" id="searchInfo">Type a word or phrase such as <b>mercy</b>, <b>patience</b>, <b>light</b>, or Arabic like <b>رحمة</b> or <b>الصبر</b>.</div>
    <div id="searchResults"></div>
  </section>

  <section id="tab-topics" class="hidden">
    <div class="chip-row" id="topicChips"></div>
    <div id="topicBanner"></div>
    <div id="topicList"></div>
  </section>

  <section id="tab-words" class="hidden">
    <div class="controls">
      <input id="wordInput" type="search" class="grow" placeholder="Arabic word or root pattern e.g. رحم" dir="rtl" onkeydown="if(event.key==='Enter') analyzeWord()">
      <button class="btn btn-primary" onclick="analyzeWord()">Analyze</button>
    </div>
    <div class="chip-row" id="quickWords"></div>
    <div id="wordStats"></div>
    <div id="wordResults"></div>
  </section>

  <section id="tab-notes" class="hidden">
    <div class="controls">
      <button class="btn btn-primary" onclick="openNoteModal('1:1')">+ Add Note</button>
      <button class="btn" onclick="openXrefModal('1:1')">+ Add Cross-Ref</button>
      <button class="btn" onclick="exportData('md')">Export Markdown</button>
      <button class="btn" onclick="exportData('json')">Export JSON</button>
    </div>
    <div class="note-text">Notes and cross-references are saved locally in your browser storage. Use Export to back them up.</div>
    <h3>Study Notes</h3>
    <div id="allNotesList"></div>
    <h3 style="margin-top:20px;">Cross-References</h3>
    <div id="allXrefsList"></div>
  </section>
</main>

<div class="modal-bg" id="noteModal">
  <div class="modal">
    <h3 id="noteModalTitle">Add Study Note</h3>
    <div class="field"><label>Ayah (surah:ayah)</label><input id="noteKey" type="text" placeholder="2:255"></div>
    <div class="field"><label>Title (optional)</label><input id="noteTitle" type="text" placeholder="Key reflection"></div>
    <div class="field"><label>Note</label><textarea id="noteBody" rows="4" placeholder="Write your study note..."></textarea></div>
    <div class="field"><label>Tags (comma-separated)</label><input id="noteTags" type="text" placeholder="tawhid, reflection"></div>
    <div class="actions" style="justify-content:flex-end;">
      <button class="btn" onclick="closeModal('noteModal')">Cancel</button>
      <button class="btn btn-primary" onclick="saveNote()">Save</button>
    </div>
  </div>
</div>

<div class="modal-bg" id="xrefModal">
  <div class="modal">
    <h3>Add Cross-Reference</h3>
    <div class="field"><label>Source Ayah</label><input id="xrefSource" type="text" placeholder="2:153"></div>
    <div class="field"><label>Target Ayah</label><input id="xrefTarget" type="text" placeholder="2:45"></div>
    <div class="field"><label>Relation</label>
      <select id="xrefRel">
        <option value="related">related</option>
        <option value="parallel">parallel</option>
        <option value="theme">theme</option>
        <option value="contrast">contrast</option>
        <option value="answer">answer</option>
        <option value="emphasis">emphasis</option>
      </select>
    </div>
    <div class="field"><label>Explanation (optional)</label><textarea id="xrefNote" rows="3" placeholder="How these ayahs connect..."></textarea></div>
    <div class="actions" style="justify-content:flex-end;">
      <button class="btn" onclick="closeModal('xrefModal')">Cancel</button>
      <button class="btn btn-primary" onclick="saveXref()">Save</button>
    </div>
  </div>
</div>

<script>
const DATA = {payload};
const surahMap = Object.fromEntries(DATA.surahs.map(s => [s[0], s]));
const ayahMap = Object.fromEntries(DATA.ayahs.map(a => [a[0] + ':' + a[1], a]));

const NOTES_KEY = 'quran_explorer_notes_v1';
const XREFS_KEY = 'quran_explorer_xrefs_v1';
const THEME_KEY = 'quran_explorer_theme_v1';

let notes = JSON.parse(localStorage.getItem(NOTES_KEY) || '[]');
let xrefs = JSON.parse(localStorage.getItem(XREFS_KEY) || 'null');
if (!xrefs) {{
  xrefs = DATA.seedXrefs.slice();
  localStorage.setItem(XREFS_KEY, JSON.stringify(xrefs));
}}

function persist() {{
  localStorage.setItem(NOTES_KEY, JSON.stringify(notes));
  localStorage.setItem(XREFS_KEY, JSON.stringify(xrefs));
}}

function normArabic(s) {{
  return s
    .replace(/[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06DC\u06DF-\u06E8\u06EA-\u06ED\u0640\ufeff]/g, '')
    .replace(/[إأآٱ]/g, 'ا')
    .replace(/ى/g, 'ي').replace(/ؤ/g, 'و').replace(/ئ/g, 'ي').replace(/ة/g, 'ه')
    .trim();
}}

function esc(s) {{
  return String(s).replace(/[&<>"']/g, c => ({{'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}}[c]));
}}

function highlight(text, q) {{
  if (!q) return esc(text);
  const safe = q.replace(/[.*+?^${{}}()|[\\]\\\\]/g, '\\\\$&');
  return esc(text).replace(new RegExp(safe, 'gi'), m => `<mark>${{m}}</mark>`);
}}

function toggleTheme() {{
  const cur = document.documentElement.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
  document.documentElement.setAttribute('data-theme', cur);
  document.getElementById('themeBtn').textContent = cur === 'dark' ? 'Light' : 'Dark';
  localStorage.setItem(THEME_KEY, cur);
}}

(function initTheme() {{
  const saved = localStorage.getItem(THEME_KEY) || (window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light');
  document.documentElement.setAttribute('data-theme', saved);
  document.getElementById('themeBtn').textContent = saved === 'dark' ? 'Light' : 'Dark';
}})();

function switchTab(tab) {{
  document.querySelectorAll('nav button').forEach(b => b.classList.toggle('active', b.dataset.tab === tab));
  document.querySelectorAll('main > section').forEach(s => s.classList.toggle('hidden', s.id !== 'tab-' + tab));
  if (tab === 'notes') renderAllNotesAndXrefs();
}}

function ayahCardHTML(a, opts = {{}}) {{
  const key = a[0] + ':' + a[1];
  const s = surahMap[a[0]];
  const aNotes = notes.filter(n => n.key === key);
  const aXrefs = xrefs.filter(x => x.source === key || x.target === key);
  const enHtml = opts.highlightEn ? highlight(a[4], opts.highlightEn) : esc(a[4]);
  let extras = '';
  if (aNotes.length || aXrefs.length) {{
    extras = '<div class="inline-panel">';
    aNotes.forEach(n => {{
      extras += `<div class="inline-item"><div><b>Note${{n.title ? ' · ' + esc(n.title) : ''}}:</b> ${{esc(n.body)}}${{n.tags ? ` <span class="meta-sm">[${{esc(n.tags)}}]</span>` : ''}}</div><button class="btn btn-danger" onclick="deleteNote(${{n.id}})">Del</button></div>`;
    }});
    aXrefs.forEach(x => {{
      const other = x.source === key ? x.target : x.source;
      extras += `<div class="inline-item"><div><span class="badge accent">${{esc(x.rel)}}</span> <span class="link-ref" onclick="openAyah('${{other}}')">${{other}}</span>${{x.note ? ' — ' + esc(x.note) : ''}}</div><button class="btn btn-danger" onclick="deleteXref(${{x.id}})">Del</button></div>`;
    }});
    extras += '</div>';
  }}
  return `
    <article class="ayah-card" id="ayah-${{a[0]}}-${{a[1]}}">
      <div class="ayah-head">
        <div>
          <span class="badge accent">${{key}}</span>
          <span class="meta-sm"> ${{esc(s[2])}} &bull; ${{esc(s[4])}} &bull; Juz ${{a[5]}} &bull; Page ${{a[6]}}</span>
        </div>
        <div class="actions">
          <button class="btn btn-sm" onclick="openNoteModal('${{key}}')">+ Note</button>
          <button class="btn btn-sm" onclick="openXrefModal('${{key}}')">+ Link</button>
        </div>
      </div>
      <div class="arabic">${{esc(a[2])}}</div>
      <p class="english">${{enHtml}}</p>
      ${{extras}}
    </article>`;
}}

function renderSurah(num, scrollKey) {{
  const s = surahMap[num];
  document.getElementById('surahSelect').value = String(num);
  document.getElementById('surahBanner').innerHTML = `
    <div class="banner">
      <div>
        <h2>${{s[0]}}. ${{esc(s[2])}} (${{esc(s[3])}})</h2>
        <div class="meta">${{esc(s[4])}} &bull; ${{s[5]}} ayahs</div>
      </div>
      <div class="ar-title">${{esc(s[1])}}</div>
    </div>`;
  const rows = DATA.ayahs.filter(a => a[0] === num);
  document.getElementById('readList').innerHTML = rows.map(a => ayahCardHTML(a)).join('');
  if (scrollKey) {{
    const [sn, an] = scrollKey.split(':');
    const el = document.getElementById(`ayah-${{sn}}-${{an}}`);
    if (el) el.scrollIntoView({{ behavior: 'smooth', block: 'center' }});
  }}
}}

function openAyah(key) {{
  if (!ayahMap[key]) return;
  const s = Number(key.split(':')[0]);
  switchTab('read');
  renderSurah(s, key);
}}

function jumpToAyah() {{
  const val = document.getElementById('jumpInput').value.trim();
  if (/^\\d+$/.test(val) && surahMap[Number(val)]) {{
    renderSurah(Number(val));
  }} else if (ayahMap[val]) {{
    openAyah(val);
  }} else {{
    alert('Use surah number (1-114) or surah:ayah (e.g. 2:255).');
  }}
}}

let searchTimer;
function debounceSearch() {{
  clearTimeout(searchTimer);
  searchTimer = setTimeout(runSearch, 180);
}}

function runSearch() {{
  const raw = document.getElementById('searchInput').value.trim();
  const rev = document.getElementById('revFilter').value;
  if (!raw) {{
    document.getElementById('searchResults').innerHTML = '';
    document.getElementById('searchInfo').textContent = 'Type a word or phrase such as mercy, patience, light, or Arabic like رحمة.';
    return;
  }}
  const isAr = /[\u0600-\u06FF]/.test(raw);
  const qNorm = isAr ? normArabic(raw) : raw.toLowerCase();
  const hits = [];
  for (const a of DATA.ayahs) {{
    if (rev !== 'all' && surahMap[a[0]][4] !== rev) continue;
    const match = isAr ? a[3].includes(qNorm) : a[4].toLowerCase().includes(qNorm);
    if (match) hits.push(a);
  }}
  const shown = hits.slice(0, 60);
  document.getElementById('searchInfo').textContent = `${{hits.length}} matches found${{hits.length > 60 ? ' (showing first 60)' : ''}}.`;
  document.getElementById('searchResults').innerHTML = shown.map(a => ayahCardHTML(a, {{ highlightEn: isAr ? '' : raw }})).join('');
}}

function renderTopicChips() {{
  document.getElementById('topicChips').innerHTML = DATA.topics.map((t, i) =>
    `<button class="chip${{i === 0 ? ' active' : ''}}" onclick="selectTopic(${{i}})">${{esc(t.name)}}</button>`
  ).join('');
  selectTopic(0);
}}

function selectTopic(idx) {{
  document.querySelectorAll('#topicChips .chip').forEach((c, i) => c.classList.toggle('active', i === idx));
  const t = DATA.topics[idx];
  document.getElementById('topicBanner').innerHTML = `
    <div class="banner"><div><h2>${{esc(t.name)}}</h2><div class="meta">${{esc(t.desc)}} &bull; ${{t.keys.length}} ayahs</div></div></div>`;
  document.getElementById('topicList').innerHTML = t.keys.map(k => ayahMap[k] ? ayahCardHTML(ayahMap[k]) : '').join('');
}}

const QUICK_WORDS = ['رحم', 'صبر', 'علم', 'شكر', 'توب', 'هدي', 'عدل', 'قلب', 'نور', 'صدق'];
function renderQuickWords() {{
  document.getElementById('quickWords').innerHTML = QUICK_WORDS.map(w =>
    `<button class="chip" onclick="document.getElementById('wordInput').value='${{w}}'; analyzeWord()">${{w}}</button>`
  ).join('');
}}

function analyzeWord() {{
  const raw = document.getElementById('wordInput').value.trim();
  const pat = normArabic(raw);
  if (!pat) return;
  const formCounts = {{}};
  const surahCounts = {{}};
  const matches = [];
  let totalOcc = 0;

  for (const a of DATA.ayahs) {{
    const tokens = a[3].split(/\\s+/);
    let hit = false;
    for (const tok of tokens) {{
      if (tok.includes(pat)) {{
        formCounts[tok] = (formCounts[tok] || 0) + 1;
        totalOcc++;
        hit = true;
      }}
    }}
    if (hit) {{
      matches.push(a);
      surahCounts[a[0]] = (surahCounts[a[0]] || 0) + 1;
    }}
  }}

  const topForms = Object.entries(formCounts).sort((a, b) => b[1] - a[1]).slice(0, 12);
  const topSurahs = Object.entries(surahCounts).sort((a, b) => b[1] - a[1]).slice(0, 8);
  const maxS = topSurahs.length ? topSurahs[0][1] : 1;

  document.getElementById('wordStats').innerHTML = `
    <div class="stat-grid">
      <div class="stat-box"><div class="num">${{totalOcc}}</div><div class="lbl">Total occurrences</div></div>
      <div class="stat-box"><div class="num">${{matches.length}}</div><div class="lbl">Matching ayahs</div></div>
      <div class="stat-box"><div class="num">${{Object.keys(formCounts).length}}</div><div class="lbl">Unique forms</div></div>
    </div>
    <div class="ayah-card">
      <b>Top forms:</b>
      <div class="chip-row" style="margin-top:8px;">
        ${{topForms.map(([t, c]) => `<span class="badge">${{esc(t)}} (${{c}})</span>`).join('') || '<span class="meta-sm">None</span>'}}
      </div>
      <b>Top surahs:</b>
      <div style="margin-top:8px;">
        ${{topSurahs.map(([s, c]) => `
          <div class="bar-row">
            <span class="bar-label">${{s}}. ${{esc(surahMap[s][2])}}</span>
            <div class="bar-track"><div class="bar-fill" style="width:${{Math.round((c / maxS) * 100)}}%"></div></div>
            <span style="width:32px;text-align:right;">${{c}}</span>
          </div>`).join('')}}
      </div>
    </div>`;

  document.getElementById('wordResults').innerHTML = matches.slice(0, 40).map(a => ayahCardHTML(a)).join('');
}}

function openNoteModal(key) {{
  document.getElementById('noteKey').value = key;
  document.getElementById('noteTitle').value = '';
  document.getElementById('noteBody').value = '';
  document.getElementById('noteTags').value = '';
  document.getElementById('noteModal').classList.add('open');
}}

function saveNote() {{
  const key = document.getElementById('noteKey').value.trim();
  const body = document.getElementById('noteBody').value.trim();
  if (!ayahMap[key]) return alert('Invalid ayah key. Use surah:ayah e.g. 2:255');
  if (!body) return alert('Write a note first.');
  notes.unshift({{
    id: Date.now(),
    key,
    title: document.getElementById('noteTitle').value.trim(),
    body,
    tags: document.getElementById('noteTags').value.trim(),
    createdAt: new Date().toISOString()
  }});
  persist();
  closeModal('noteModal');
  refreshCurrentView();
}}

function deleteNote(id) {{
  notes = notes.filter(n => n.id !== id);
  persist();
  refreshCurrentView();
}}

function openXrefModal(key) {{
  document.getElementById('xrefSource').value = key;
  document.getElementById('xrefTarget').value = '';
  document.getElementById('xrefNote').value = '';
  document.getElementById('xrefModal').classList.add('open');
}}

function saveXref() {{
  const source = document.getElementById('xrefSource').value.trim();
  const target = document.getElementById('xrefTarget').value.trim();
  if (!ayahMap[source] || !ayahMap[target]) return alert('Both source and target must be valid surah:ayah keys.');
  xrefs.unshift({{
    id: Date.now(),
    source,
    target,
    rel: document.getElementById('xrefRel').value,
    note: document.getElementById('xrefNote').value.trim()
  }});
  persist();
  closeModal('xrefModal');
  refreshCurrentView();
}}

function deleteXref(id) {{
  xrefs = xrefs.filter(x => x.id !== id);
  persist();
  refreshCurrentView();
}}

function closeModal(id) {{
  document.getElementById(id).classList.remove('open');
}}

function refreshCurrentView() {{
  const active = document.querySelector('nav button.active').dataset.tab;
  if (active === 'read') renderSurah(Number(document.getElementById('surahSelect').value));
  else if (active === 'search') runSearch();
  else if (active === 'topics') {{
    const idx = [...document.querySelectorAll('#topicChips .chip')].findIndex(c => c.classList.contains('active'));
    selectTopic(idx >= 0 ? idx : 0);
  }} else if (active === 'words') analyzeWord();
  else if (active === 'notes') renderAllNotesAndXrefs();
}}

function renderAllNotesAndXrefs() {{
  document.getElementById('allNotesList').innerHTML = notes.length
    ? notes.map(n => `<div class="ayah-card"><div class="ayah-head"><div><span class="link-ref" onclick="openAyah('${{n.key}}')">${{n.key}}</span> ${{n.title ? '<b>' + esc(n.title) + '</b>' : ''}}</div><button class="btn btn-danger" onclick="deleteNote(${{n.id}})">Delete</button></div><p class="english">${{esc(n.body)}}</p>${{n.tags ? `<div class="meta-sm">Tags: ${{esc(n.tags)}}</div>` : ''}}</div>`).join('')
    : '<p class="note-text">No notes saved yet.</p>';

  document.getElementById('allXrefsList').innerHTML = xrefs.length
    ? xrefs.map(x => `<div class="ayah-card"><div class="ayah-head"><div><span class="link-ref" onclick="openAyah('${{x.source}}')">${{x.source}}</span> &harr; <span class="link-ref" onclick="openAyah('${{x.target}}')">${{x.target}}</span> <span class="badge accent">${{esc(x.rel)}}</span></div><button class="btn btn-danger" onclick="deleteXref(${{x.id}})">Delete</button></div>${{x.note ? `<p class="english">${{esc(x.note)}}</p>` : ''}}</div>`).join('')
    : '<p class="note-text">No cross-references saved yet.</p>';
}}

function exportData(fmt) {{
  let content, mime, ext;
  if (fmt === 'json') {{
    content = JSON.stringify({{ notes, xrefs }}, null, 2);
    mime = 'application/json';
    ext = 'json';
  }} else {{
    const lines = ['# Quran Study Notes', ''];
    notes.forEach(n => {{
      lines.push(`## ${{n.key}}${{n.title ? ' — ' + n.title : ''}}`);
      lines.push(n.body);
      if (n.tags) lines.push(`*Tags:* ${{n.tags}}`);
      lines.push('');
    }});
    lines.push('# Cross-References', '');
    xrefs.forEach(x => lines.push(`- **${{x.source}} <-> ${{x.target}}** (${{x.rel}}): ${{x.note}}`));
    content = lines.join('\\n');
    mime = 'text/markdown';
    ext = 'md';
  }}
  const blob = new Blob([content], {{ type: mime }});
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `quran_study_notes.${{ext}}`;
  a.click();
  URL.revokeObjectURL(url);
}}

// Initialize
document.getElementById('surahSelect').innerHTML = DATA.surahs.map(s =>
  `<option value="${{s[0]}}">${{s[0]}}. ${{esc(s[2])}} — ${{esc(s[1])}} (${{s[5]}})</option>`
).join('');
renderSurah(1);
renderTopicChips();
renderQuickWords();
</script>
</body>
</html>
"""


def main() -> None:
    html = build_html()
    LOCAL_OUT.write_text(html, encoding="utf-8")
    print(f"Wrote {LOCAL_OUT} ({len(html):,} bytes)")


if __name__ == "__main__":
    main()
