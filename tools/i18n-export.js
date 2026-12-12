// Ekspor kamus Inggris dari js/i18n.js ke android/app/src/main/assets/i18n_en.json
// Teks berbentuk fungsi (jamak/tunggal) disimpan sebagai { other: "...", one: { "<indeks arg>": "..." } }.
const fs = require('fs'), vm = require('vm'), path = require('path');
const src = fs.readFileSync(path.join(__dirname, '../js/i18n.js'), 'utf8');
const win = {};
const ctx = { window: win, localStorage: { getItem: () => 'en', setItem() {} }, document: { documentElement: {}, body: {} },
  NodeFilter: {}, MutationObserver: function () { this.observe = () => {}; }, console };
ctx.window = ctx; vm.createContext(ctx);
vm.runInContext(src.replace("if (L === 'en') startObserver();", ''), ctx);
const EN = ctx.I18N_EN, out = {};
for (const [k, v] of Object.entries(EN)) {
  if (typeof v === 'string') { out[k] = v; continue; }
  if (typeof v !== 'function') continue;
  const n = Math.max(v.length, (k.match(/\{\d\}/g) || []).length);
  const ph = Array.from({ length: n }, (_, i) => '{' + i + '}');
  let other; try { other = v(...ph); } catch (e) { continue; }
  const one = {};
  for (let p = 0; p < n; p++) {
    try { const s = v(...ph.map((x, i) => i === p ? 1 : x)); if (s !== other.replace('{' + p + '}', '1')) one[p] = s; } catch (e) {}
  }
  out[k] = Object.keys(one).length ? { other, one } : other;
}
const dst = path.join(__dirname, '../android/app/src/main/assets/i18n_en.json');
fs.mkdirSync(path.dirname(dst), { recursive: true });
fs.writeFileSync(dst, JSON.stringify(out));
console.log(Object.keys(out).length, 'entries →', dst);
