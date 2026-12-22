'use strict';
document.documentElement.classList.add('js');
const root = document.documentElement;
const byId = id => document.getElementById(id);
const theme = byId('theme-toggle');
const preferred = matchMedia('(prefers-color-scheme: dark)');
function setTheme(next) {
  root.dataset.theme = next;
  theme.setAttribute('aria-pressed', String(next === 'dark'));
  theme.textContent = next === 'dark' ? '亮色' : '深色';
}
try {
  const stored = localStorage.getItem('atlantafx-plus-doc-theme');
  if (['dark', 'light'].includes(stored)) setTheme(stored);
} catch (_) {}
if (!root.dataset.theme && preferred.matches) {
  theme.setAttribute('aria-pressed', 'true');
  theme.textContent = '亮色';
}
theme.addEventListener('click', () => {
  const next = (root.dataset.theme || (preferred.matches ? 'dark' : 'light')) === 'dark' ? 'light' : 'dark';
  setTheme(next);
  try { localStorage.setItem('atlantafx-plus-doc-theme', next); } catch (_) {}
});

const side = byId('sidebar');
const menu = byId('menu-toggle');
menu.addEventListener('click', () => {
  menu.setAttribute('aria-expanded', String(side.toggleAttribute('data-open')));
});
const current = side.querySelector('[aria-current="page"]');
if (current && side.clientHeight > 0 && current.offsetTop > side.clientHeight * .72) {
  side.scrollTop = current.offsetTop - side.clientHeight * .35;
}

const dialog = byId('search');
const open = byId('search-open');
const close = byId('search-close');
const input = byId('search-input');
const results = byId('search-results');
const count = byId('search-count');
const index = window.ATLANTAFX_DOCS_SEARCH || [];
const normalize = text => text.normalize('NFKC').toLocaleLowerCase('zh-CN');
const searchable = index.map(row => ({...row, nTitle:normalize(row.title), nSummary:normalize(row.summary), nBody:normalize(row.body)}));
function fill() {
  const query = normalize(input.value).trim();
  results.replaceChildren();
  if (!query) {
    count.textContent = '可以组合关键词，例如“订单 图表”。';
    return;
  }
  const words = query.split(/\s+/).filter(Boolean);
  const found = searchable.flatMap(row => {
    if (!words.every(word => row.nTitle.includes(word) || row.nSummary.includes(word) || row.nBody.includes(word))) return [];
    const titleToken = row.nTitle.split(/[\s:：—–]/, 1)[0];
    const score = words.reduce((sum, word) => sum + (row.nTitle.includes(word) ? 9 : row.nSummary.includes(word) ? 4 : 1),
      row.nTitle === query ? 80 : titleToken === query ? 50 : 0);
    return [{row, score}];
  }).sort((a,b) => b.score - a.score);
  count.textContent = found.length ? `找到 ${found.length} 页${found.length > 18 ? '，显示前 18 页' : ''}` : '未找到文档；可换简称、类名或中文名。';
  for (const {row} of found.slice(0, 18)) {
    const li = document.createElement('li');
    const link = document.createElement('a');
    link.href = document.body.dataset.sitePrefix + row.url;
    const title = document.createElement('strong');
    title.textContent = row.title;
    const detail = document.createElement('small');
    detail.textContent = [row.group, row.summary].filter(Boolean).join(' · ');
    link.append(title, detail); li.append(link); results.append(li);
  }
}
function openSearch() { if (!dialog.open) dialog.showModal(); input.focus(); input.select(); fill(); }
open.addEventListener('click', openSearch);
close.addEventListener('click', () => dialog.close());
dialog.addEventListener('close', () => open.focus());
dialog.addEventListener('keydown', e => {
  if (e.key === 'Escape') { e.preventDefault(); e.stopPropagation(); dialog.close(); }
});
input.addEventListener('input', fill);
input.addEventListener('keydown', e => {
  if (!['ArrowDown','Enter'].includes(e.key)) return;
  const first = results.querySelector('a');
  if (!first) return;
  e.preventDefault();
  if (e.key === 'Enter') first.click(); else first.focus();
});
results.addEventListener('keydown', e => {
  if (!['ArrowUp','ArrowDown'].includes(e.key)) return;
  const links = [...results.querySelectorAll('a')];
  const at = links.indexOf(document.activeElement);
  if (at < 0) return;
  e.preventDefault();
  const next = at + (e.key === 'ArrowUp' ? -1 : 1);
  if (next < 0) input.focus(); else links[next]?.focus();
});
document.addEventListener('keydown', e => {
  if (e.key === '/' && !dialog.open && !e.ctrlKey && !e.metaKey && !e.altKey &&
      !e.target.matches?.('input, textarea, select, [contenteditable]')) {
    e.preventDefault(); openSearch();
  }
});
document.querySelectorAll('[data-copy]').forEach(button => button.addEventListener('click', async () => {
  const text = button.closest('.code-block').querySelector('pre').textContent;
  let copied = false;
  try { await navigator.clipboard.writeText(text); copied = true; }
  catch (_) {
    const area = document.createElement('textarea');
    area.value = text; area.setAttribute('readonly','');
    area.style.position = 'fixed'; area.style.left = '-9999px';
    document.body.append(area); area.select();
    try { copied = document.execCommand('copy'); } catch (_) {}
    area.remove(); button.focus();
  }
  button.textContent = copied ? '已复制' : '请手动复制';
  setTimeout(() => { button.textContent = '复制'; }, 1500);
}));
