/* remind+ — aplikasi utama */
'use strict';

/* ================= Utilitas ================= */
const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => [...r.querySelectorAll(s)];
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const fmt = n => Math.round(Number(n) || 0).toLocaleString(LOC);
const rp = n => 'Rp' + Math.round(Number(n) || 0).toLocaleString(LOC);
const uid = () => Math.random().toString(36).slice(2, 10) + Date.now().toString(36);
const nowIso = () => new Date().toISOString();
const clone = o => JSON.parse(JSON.stringify(o));
const lsGet = (k, d = null) => { try { const v = localStorage.getItem(k); return v === null ? d : JSON.parse(v); } catch (e) { return d; } };
const lsSet = (k, v) => { try { localStorage.setItem(k, JSON.stringify(v)); } catch (e) {} };
const lsDel = k => { try { localStorage.removeItem(k); } catch (e) {} };
const DAY = 864e5;
const VERSION = '3.16.0';

/* ================= Aplikasi Android (WebView + jembatan native) ================= */
const NATIVE = window.RemindNative || null;
/* Aplikasi Android yang menjalankan file remind+ dari dalam APK (bukan dari internet) */
const BUNDLED = (() => { try { return !!(NATIVE && NATIVE.bundled && NATIVE.bundled()); } catch (e) { return false; } })();
const APK_BUILD = (() => { try { return NATIVE && NATIVE.build ? NATIVE.build() : 0; } catch (e) { return 0; } })();
let NAT_T = null, NAT_SCHED = '', NAT_WID = '';
if (NATIVE && !('Notification' in window)) {
  const N = function () {};
  Object.defineProperty(N, 'permission', { get: () => { try { return NATIVE.permission(); } catch (e) { return 'default'; } } });
  N.requestPermission = () => new Promise(res => { window.__permCb = v => { window.__permCb = null; res(v); }; NATIVE.requestPermission(); });
  window.Notification = N;
}
window.remindGo = v => { if (USER && typeof go === 'function') go(v); };

/* ================= Ikon ================= */
const P = {
  wallet: '<path d="M19 7V4a1 1 0 0 0-1-1H5a2 2 0 0 0 0 4h15a1 1 0 0 1 1 1v4h-3a2 2 0 0 0 0 4h3a1 1 0 0 0 1-1v-2a1 1 0 0 0-1-1"/><path d="M3 5v14a2 2 0 0 0 2 2h15a1 1 0 0 0 1-1v-4"/>',
  home: '<path d="m3 10 9-7 9 7v10a2 2 0 0 1-2 2h-4v-7H9v7H5a2 2 0 0 1-2-2z"/>',
  checks: '<path d="M9 11l3 3L22 4"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/>',
  cap: '<path d="M22 10 12 5 2 10l10 5 10-5z"/><path d="M6 12v5c3 2.7 9 2.7 12 0v-5"/><path d="M22 10v6"/>',
  timer: '<path d="M10 2h4"/><path d="M12 14l3-3"/><circle cx="12" cy="14" r="8"/>',
  gift: '<rect x="3" y="8" width="18" height="4" rx="1"/><path d="M12 8v13"/><path d="M19 12v7a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-7"/><path d="M7.5 8a2.5 2.5 0 0 1 0-5C11 3 12 8 12 8s1-5 4.5-5a2.5 2.5 0 0 1 0 5"/>',
  history: '<path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/><path d="M3 3v5h5"/><path d="M12 7v5l4 2"/>',
  sliders: '<path d="M4 21v-7M4 10V3M12 21v-9M12 8V3M20 21v-5M20 12V3M1 14h6M9 8h6M17 16h6"/>',
  sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41"/>',
  moon: '<path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  check: '<path d="M20 6 9 17l-5-5"/>',
  x: '<path d="M18 6 6 18M6 6l12 12"/>',
  trash: '<path d="M3 6h18M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>',
  bell: '<path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9"/><path d="M10.3 21a1.94 1.94 0 0 0 3.4 0"/>',
  alarm: '<circle cx="12" cy="13" r="8"/><path d="M12 9v4l2 2M5 3 2 6M22 6l-3-3"/>',
  cal: '<rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18"/>',
  calplus: '<rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18M12 14v4M10 16h4"/>',
  clock: '<circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/>',
  flame: '<path d="M8.5 14.5A2.5 2.5 0 0 0 11 12c0-1.38-.5-2-1-3-1.07-2.14-.22-4.05 2-6 .5 2.5 2 4.9 4 6.5 2 1.6 3 3.5 3 5.5a7 7 0 1 1-14 0c0-1.15.43-2.29 1-3a2.5 2.5 0 0 0 2.5 2.5z"/>',
  trophy: '<path d="M6 9H4.5a2.5 2.5 0 0 1 0-5H6M18 9h1.5a2.5 2.5 0 0 0 0-5H18M4 22h16M10 14.66V17c0 .55-.47.98-.97 1.21C7.85 18.75 7 20.24 7 22M14 14.66V17c0 .55.47.98.97 1.21C16.15 18.75 17 20.24 17 22M18 2H6v7a6 6 0 0 0 12 0V2Z"/>',
  play: '<path d="M7 4v16l13-8z"/>',
  pause: '<rect x="6" y="4" width="4" height="16" rx="1"/><rect x="14" y="4" width="4" height="16" rx="1"/>',
  reset: '<path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/><path d="M3 3v5h5"/>',
  pencil: '<path d="M12 20h9"/><path d="M16.5 3.5a2.12 2.12 0 0 1 3 3L7 19l-4 1 1-4Z"/>',
  mail: '<rect x="2" y="4" width="20" height="16" rx="2"/><path d="m22 7-10 5L2 7"/>',
  lock: '<rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>',
  user: '<path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>',
  eye: '<path d="M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z"/><circle cx="12" cy="12" r="3"/>',
  eyeoff: '<path d="M9.88 9.88a3 3 0 1 0 4.24 4.24M10.73 5.08A10.43 10.43 0 0 1 12 5c7 0 10 7 10 7a13.16 13.16 0 0 1-1.67 2.68M6.61 6.61A13.53 13.53 0 0 0 2 12s3 7 10 7a9.74 9.74 0 0 0 5.39-1.61M2 2l20 20"/>',
  logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5M21 12H9"/>',
  cloud: '<path d="M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z"/>',
  refresh: '<path d="M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8"/><path d="M21 3v5h-5M3 21v-5h5"/>',
  game: '<rect x="2" y="6" width="20" height="12" rx="4"/><path d="M6 12h4M8 10v4M15 13h.01M18 11h.01"/>',
  bag: '<path d="M6 2 3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4Z"/><path d="M3 6h18M16 10a4 4 0 0 1-8 0"/>',
  food: '<path d="M3 2v7c0 1.1.9 2 2 2h4a2 2 0 0 0 2-2V2M7 2v20M21 15V2a5 5 0 0 0-5 5v6c0 1.1.9 2 2 2h3Zm0 0v7"/>',
  film: '<rect x="2" y="2" width="20" height="20" rx="2.18"/><path d="M7 2v20M17 2v20M2 12h20M2 7h5M2 17h5M17 17h5M17 7h5"/>',
  spark: '<path d="M12 3l1.9 5.8L20 11l-6.1 2.2L12 19l-1.9-5.8L4 11l6.1-2.2z"/>',
  book: '<path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"/><path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"/>',
  up: '<path d="M7 17 17 7M7 7h10v10"/>',
  down: '<path d="M17 7 7 17M17 17H7V7"/>',
  wand: '<path d="m15 4-11 11 5 5 11-11zM14 5l5 5"/>',
  copy: '<rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/>',
  upload: '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M17 8l-5-5-5 5M12 3v12"/>',
  server: '<rect x="2" y="2" width="20" height="8" rx="2"/><rect x="2" y="14" width="20" height="8" rx="2"/><path d="M6 6h.01M6 18h.01"/>',
  info: '<circle cx="12" cy="12" r="10"/><path d="M12 16v-4M12 8h.01"/>',
  warn: '<path d="m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3Z"/><path d="M12 9v4M12 17h.01"/>',
  monitor: '<rect x="2" y="3" width="20" height="14" rx="2"/><path d="M8 21h8M12 17v4"/>',
  arrow: '<path d="M5 12h14M13 6l6 6-6 6"/>',
  chev: '<path d="m6 9 6 6 6-6"/>',
  backpack: '<path d="M4 10a4 4 0 0 1 4-4h8a4 4 0 0 1 4 4v10a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2Z"/><path d="M8 10h8M9 6V4a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2v2"/><path d="M8 22v-6a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v6"/>',
  heart: '<path d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z"/>',
  chevl: '<path d="m15 18-6-6 6-6"/>',
  chevr: '<path d="m9 18 6-6-6-6"/>',
  chevu: '<path d="m18 15-6-6-6 6"/>',
  flag: '<path d="M4 22V4"/><path d="M4 4h12l-2 4 2 4H4"/>',
  palm: '<path d="M12 22c0-6 .5-10 2-13"/><path d="M14 9c-1.5-3-5-4-8-3 2.5.5 4.5 2 5.5 4"/><path d="M14 9c1-3 4.5-4.5 7.5-3.5C19 6 17 7.5 16 9.5"/><path d="M14 9c3 0 6 2 6.5 5-2-1.5-4-2-6-2"/><path d="M14 9c-3-.5-6 1-7 4 2-1 4-1.5 6-1"/><path d="M5 22h14"/>',
  hourglass: '<path d="M6 2h12M6 22h12"/><path d="M7 2v3a5 5 0 0 0 10 0V2"/><path d="M7 22v-3a5 5 0 0 1 10 0v3"/>',
  qr: '<rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><path d="M14 14h3v3h-3zM20 14v.01M14 20h.01M17 20h4v-3"/>',
  share: '<circle cx="18" cy="5" r="2.6"/><circle cx="6" cy="12" r="2.6"/><circle cx="18" cy="19" r="2.6"/><path d="m8.3 10.8 7.4-4.3M8.3 13.2l7.4 4.3"/>',
  scan: '<path d="M3 8V5a2 2 0 0 1 2-2h3M16 3h3a2 2 0 0 1 2 2v3M21 16v3a2 2 0 0 1-2 2h-3M8 21H5a2 2 0 0 1-2-2v-3"/><path d="M7 12h10"/>',
  image: '<rect x="3" y="3" width="18" height="18" rx="3"/><circle cx="9" cy="9" r="2"/><path d="m21 15-4.5-4.5L6 21"/>',
  more: '<circle cx="5" cy="12" r="1.4"/><circle cx="12" cy="12" r="1.4"/><circle cx="19" cy="12" r="1.4"/>'
};
const I = (n, c = 'ic') => `<svg class="${c}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${P[n] || ''}</svg>`;

/* ================= Tema ================= */
const THEME_KEY = 'remindplus:theme';
const themePref = () => { try { return localStorage.getItem(THEME_KEY) || 'auto'; } catch (e) { return 'auto'; } };
const mq = matchMedia('(prefers-color-scheme: dark)');
function applyTheme() {
  const p = themePref();
  const dark = p === 'dark' || (p === 'auto' && mq.matches);
  document.documentElement.setAttribute('data-theme', dark ? 'dark' : 'light');
  const m = $('#themeColor'); if (m) m.setAttribute('content', dark ? '#090A0F' : '#F4F5FA');
}
/* Warna aksen: disimpan per perangkat seperti tema */
const ACCENT_KEY = 'remindplus:accent';
const ACCENTS = [['ungu', 'Ungu'], ['biru', 'Biru'], ['hijau', 'Hijau'], ['pink', 'Pink'], ['oranye', 'Oranye'], ['merah', 'Merah']];
const accentPref = () => { try { const a = localStorage.getItem(ACCENT_KEY); return ACCENTS.some(x => x[0] === a) ? a : 'ungu'; } catch (e) { return 'ungu'; } };
function setAccent(a) {
  try { localStorage.setItem(ACCENT_KEY, a); } catch (e) {}
  if (a === 'ungu') document.documentElement.removeAttribute('data-accent'); else document.documentElement.setAttribute('data-accent', a);
  $$('.acc-pick button').forEach(b => b.classList.toggle('on', b.dataset.acc === a));
}
function setTheme(p) { try { localStorage.setItem(THEME_KEY, p); } catch (e) {} applyTheme(); }
const isDark = () => document.documentElement.getAttribute('data-theme') === 'dark';
mq.addEventListener && mq.addEventListener('change', () => { if (themePref() === 'auto') { applyTheme(); refreshThemeButtons(); } });
function refreshThemeButtons() {
  $$('[data-theme-toggle]').forEach(b => { b.innerHTML = I(isDark() ? 'sun' : 'moon'); b.title = isDark() ? 'Mode terang' : 'Mode gelap'; });
  $$('.theme-pick button').forEach(b => b.classList.toggle('on', b.dataset.t === themePref()));
}
function quickToggleTheme(e) { themeTransition(() => setTheme(isDark() ? 'light' : 'dark'), e); }

/* ================= Gerak & efek kaca ================= */
const FX_KEY = 'remindplus:fx';
const IS_APP = /remindplus-android/.test(navigator.userAgent);
let FX = Object.assign({ glass: true, motion: true, lite: IS_APP }, lsGet(FX_KEY, {}) || {});
function setFx(patch) {
  FX = Object.assign(FX, patch); lsSet(FX_KEY, FX);
  document.documentElement.setAttribute('data-glass', FX.glass ? 'on' : 'off');
  document.documentElement.setAttribute('data-motion', FX.motion ? 'on' : 'off');
  document.documentElement.setAttribute('data-lite', FX.lite ? 'on' : 'off');
}
const rmq = matchMedia('(prefers-reduced-motion: reduce)');
const motionOn = () => FX.motion && !rmq.matches;

/* Kurva pegas fisik → fungsi easing linear() (Chrome 113+), dengan cadangan cubic-bezier */
function spring(stiffness, damping, mass = 1) {
  let x = 0, v = 0, t = 0;
  const dt = 1 / 120, pts = [0];
  for (let i = 0; i < 900; i++) {
    const f = -stiffness * (x - 1) - damping * v;
    v += (f / mass) * dt; x += v * dt; t += dt; pts.push(x);
    if (i > 40 && Math.abs(x - 1) < 0.0008 && Math.abs(v) < 0.008) break;
  }
  const step = Math.max(1, Math.ceil(pts.length / 64)), s = [];
  for (let i = 0; i < pts.length; i += step) s.push(+pts[i].toFixed(4));
  s.push(1);
  const ok = window.CSS && CSS.supports && CSS.supports('transition-timing-function', 'linear(0, 1)');
  return { e: ok ? 'linear(' + s.join(', ') + ')' : 'cubic-bezier(.34,1.56,.64,1)', d: Math.round(t * 1000) };
}
const SP = spring(210, 20);        // umum: sedikit memantul
const SP_SOFT = spring(150, 22);   // masuk halaman: lembut
const SP_NAV = spring(260, 22);    // indikator menu: cair & cepat

/* Indikator menu yang mengalir seperti cairan */
function moveBlobs(instant) {
  $$('.nav-blob').forEach(b => {
    const box = b.parentElement;
    placeBlob(b, $(box.classList.contains('side') ? '.nav-item.on' : 'button.on', box), instant);
  });
}
function placeBlob(blob, on, instant) {
  if (!on || !on.offsetParent) { blob.style.opacity = '0'; blob._r = null; return; }
  const r = { x: on.offsetLeft, y: on.offsetTop, w: on.offsetWidth, h: on.offsetHeight };
  const prev = blob._r; blob._r = r;
  blob.style.width = r.w + 'px'; blob.style.height = r.h + 'px';
  blob.style.transform = `translate(${r.x}px, ${r.y}px)`; blob.style.opacity = '1';
  if (instant || !prev || !motionOn() || (prev.x === r.x && prev.y === r.y && prev.w === r.w && prev.h === r.h)) return;
  const dx = r.x - prev.x, dy = r.y - prev.y, horiz = Math.abs(dx) > Math.abs(dy);
  const k = Math.min(.55, (horiz ? Math.abs(dx) / r.w : Math.abs(dy) / r.h) * .14);
  const sx = horiz ? 1 + k : 1 - k * .35, sy = horiz ? 1 - k * .35 : 1 + k;
  blob.animate([
    { transform: `translate(${prev.x}px, ${prev.y}px) scale(${prev.w / r.w}, ${prev.h / r.h})` },
    { transform: `translate(${prev.x + dx * .5}px, ${prev.y + dy * .5}px) scale(${sx}, ${sy})`, offset: .4 },
    { transform: `translate(${r.x}px, ${r.y}px) scale(1, 1)` }
  ], { duration: SP_NAV.d, easing: SP_NAV.e });
}
addEventListener('resize', () => moveBlobs(true));

/* Isi halaman muncul bertahap */
function enterAnim(root) {
  if (!motionOn() || !root) return;
  const els = [];
  $$(':scope > *', root).forEach(el => {
    if (el.matches('.grid')) els.push(...el.children);
    else if (el.matches('.list')) els.push(...[...el.children].slice(0, 8));
    else els.push(el);
  });
  els.slice(0, 22).forEach((el, i) => el.animate(
    [{ opacity: 0, transform: 'translateY(18px) scale(.98)' }, { opacity: 1, transform: 'none' }],
    { duration: SP_SOFT.d, delay: i * 45, easing: SP_SOFT.e, fill: 'backwards' }));
}

/* Riak cair saat disentuh */
document.addEventListener('pointerdown', e => {
  if (!motionOn()) return;
  const el = e.target.closest('.btn, .icon-btn, .nav-item, .bottom-nav button, .seg button, .theme-pick button, .check, .me, .cat-pick button, .tpl button, .dchips button');
  if (!el || el.disabled) return;
  const r = el.getBoundingClientRect(), d = Math.max(r.width, r.height) * 2.2;
  const s = document.createElement('span');
  s.className = 'ripple';
  s.style.cssText = `width:${d}px;height:${d}px;left:${e.clientX - r.left - d / 2}px;top:${e.clientY - r.top - d / 2}px`;
  el.appendChild(s);
  s.addEventListener('animationend', () => s.remove());
}, { passive: true });

/* Angka poin melayang */
function floatPoints(x, y, text) {
  if (!motionOn()) return;
  const f = document.createElement('div');
  f.className = 'floatpt'; f.textContent = text;
  f.style.left = x + 'px'; f.style.top = y + 'px';
  document.body.appendChild(f);
  f.animate([
    { opacity: 0, transform: 'translate(-50%, 0) scale(.6)' },
    { opacity: 1, transform: 'translate(-50%, -28px) scale(1.15)', offset: .3 },
    { opacity: 0, transform: 'translate(-50%, -80px) scale(1)' }
  ], { duration: 1100, easing: 'cubic-bezier(.2,.8,.2,1)' }).onfinish = () => f.remove();
}

/* Saldo menghitung naik/turun */
let LAST_BAL = null;
function countUp(el, to) {
  const from = LAST_BAL === null ? 0 : LAST_BAL;
  LAST_BAL = to;
  if (!el) return;
  if (!motionOn() || from === to) { el.textContent = fmt(to); return; }
  const t0 = performance.now(), d = 1000;
  const step = now => {
    const k = Math.min(1, (now - t0) / d), e = 1 - Math.pow(1 - k, 4);
    el.textContent = fmt(from + (to - from) * e);
    if (k < 1) requestAnimationFrame(step);
  };
  requestAnimationFrame(step);
}

/* Ganti tema dengan lingkaran yang meluas dari titik sentuh */
function themeTransition(fn, e) {
  const done = () => { fn(); refreshThemeButtons(); };
  if (!document.startViewTransition || !motionOn()) { done(); return; }
  const x = e && e.clientX ? e.clientX : innerWidth - 40, y = e && e.clientY ? e.clientY : 40;
  const R = Math.hypot(Math.max(x, innerWidth - x), Math.max(y, innerHeight - y));
  const t = document.startViewTransition(done);
  t.ready.then(() => {
    document.documentElement.animate(
      { clipPath: [`circle(0px at ${x}px ${y}px)`, `circle(${R}px at ${x}px ${y}px)`] },
      { duration: 700, easing: 'cubic-bezier(.2,.8,.2,1)', pseudoElement: '::view-transition-new(root)' });
  }).catch(() => {});
}

/* ================= Server akun ================= */
const SERVER_KEY = 'remindplus:server';
function serverCfg() {
  const c = window.REMIND_CONFIG || {};
  if (c.supabaseUrl && c.supabaseAnonKey) return { url: c.supabaseUrl, key: c.supabaseAnonKey, fromFile: true };
  const s = lsGet(SERVER_KEY);
  if (s && s.url && s.key) return { url: s.url, key: s.key, fromFile: false };
  return null;
}
const CFG = serverCfg();
const sb = CFG ? new Supa(CFG.url, CFG.key) : null;
const APP_URL = location.origin + location.pathname;
const LOCAL_MODE_KEY = 'remindplus:local-mode';

function tr(e) {
  const m = (e && e.message) || String(e || '');
  const map = [
    [/invalid login credentials|invalid_credentials/i, 'Email atau password salah.'],
    [/email not confirmed/i, 'Email belum dikonfirmasi. Buka email Anda dan ketuk tautan konfirmasi.'],
    [/already registered|already been registered|user_already_exists/i, 'Email ini sudah terdaftar. Silakan masuk.'],
    [/password should be|weak.?password|at least 6/i, 'Password terlalu lemah. Minimal 6 karakter.'],
    [/unable to validate email|invalid format|email.*invalid|invalid.*email/i, 'Format email tidak valid.'],
    [/rate limit|too many|over_.*rate/i, 'Terlalu banyak percobaan. Tunggu beberapa menit lalu coba lagi.'],
    [/same.?password|should be different/i, 'Password baru harus berbeda dari password lama.'],
    [/expired|otp_expired|invalid.*(link|token)/i, 'Tautan sudah kedaluwarsa atau tidak valid. Minta tautan baru.'],
    [/signups? not allowed|signup.*disabled/i, 'Pendaftaran akun sedang dinonaktifkan di server.'],
    [/no api key|invalid api key|apikey/i, 'Kunci server tidak valid. Periksa pengaturan server.']
  ];
  for (const [r, x] of map) if (r.test(m)) return tx(x);
  return tx(m || 'Terjadi kesalahan. Coba lagi.');
}

/* ================= Data & sinkronisasi ================= */
const DEF = {
  v: 2,
  diff: [{ n: 'Mudah', p: 10 }, { n: 'Sedang', p: 25 }, { n: 'Sulit', p: 50 }, { n: 'Ekstrem', p: 100 }],
  study: { p: 10, m: 25 },
  rate: 100,
  levels: [{ n: 'Pemula', min: 0 }, { n: 'Rajin', min: 500 }, { n: 'Tekun', min: 1500 }, { n: 'Disiplin', min: 4000 }, { n: 'Mandiri', min: 10000 }],
  rewards: [{ id: 'r1', n: 'Main game 1 jam', p: 60 }, { id: 'r2', n: 'Nonton 1 film', p: 120 }, { id: 'r3', n: 'Jajan favorit', p: 80 }],
  tasks: [], exams: [], kas: [], kasPay: [], rem: [], log: [], earned: 0, balance: 0,
  /* Jadwal pelajaran: mapel & guru Year 9 (DHIS Lodaya), diisi per tanggal */
  subj: [{ id: 's1', n: 'Mathematics', t: 'Rizky (RZ)', h: 15 }, { id: 's2', n: 'Bahasa Indonesia', t: 'Ahmad (AD)', h: 62 }, { id: 's3', n: 'Biology', t: 'Dzihni Andiasari (DZ)', h: 109 }, { id: 's4', n: 'Chemistry', t: 'Vinna Octaviana (VO)', h: 156 }, { id: 's5', n: 'Physics', t: 'Dyantie (DY)', h: 203 }, { id: 's6', n: 'English Vocabulary', t: 'Yuni (YA)', h: 250 }, { id: 's7', n: 'English Reading & Writing', t: 'Nurul (NR)', h: 297 }, { id: 's8', n: 'English Listening & Speaking', t: 'Keith Langham (KT) / David (DV)', h: 344 }, { id: 's9', n: 'Islamic Studies', t: 'Anugrah Nurhakim (AG)', h: 31 }, { id: 's10', n: 'Tahsin & Tahfidz', t: 'Ari Fauzi (AF) / Hasan (HA)', h: 78 }, { id: 's11', n: 'Social Studies', t: 'Ananda Amalia (AN)', h: 125 }, { id: 's12', n: 'ICT / Computing', t: 'Erizka Yolanda (EY)', h: 172 }, { id: 's13', n: 'Physical Education', t: 'Irfan Fadhil (IF)', h: 219 }, { id: 's14', n: 'Entrepreneurship', t: 'Nunung Setiani (NS)', h: 266 }, { id: 's15', n: 'Civics / Art / Basa Sunda', t: 'M. Reza (MR) / Prega Panji (PR) / Sunda Teacher (SU)', h: 313 }, { id: 's16', n: 'Research', t: 'Salma (SA) & Ahmad (AD)', h: 0 }, { id: 's17', n: 'TKA Prep: Bahasa Indonesia', t: 'Hilwan Faruq (HF)', h: 47 }, { id: 's18', n: 'TKA Prep: Matematika', t: 'Maulana Fajar (MF)', h: 94 }, { id: 's19', n: 'Cambridge Checkpoint Try Out', t: 'Maulana Fajar (MF) / Dyantie (DY) / Febi (FS)', h: 141 }, { id: 's20', n: 'HRT Session', t: 'Dyantie (DY)', h: 188 }, { id: 's21', n: 'Extracurricular', t: '', h: 235 }],
  tt: {}, ttMin: 35, ttStart: '07:00', grades: [], freeze: [], hwAsk: {}, wkSeen: '',
  vac: [], cd: [],
  remind: { exam: '19:00', taskH: 24, latePct: 0, examBonus: 20, siren: true, ttLead: 0, ttAt: 0 },
  profile: { name: '' },
  meta: { modifiedAt: 0, syncedAt: null, dirty: false }
};
let S = clone(DEF);
let USER = null;           // {id, email, name, local}
let V = (() => { try { const v = sessionStorage.getItem('remindplus:back'); sessionStorage.removeItem('remindplus:back'); return v || new URLSearchParams(location.search).get('go') || 'home'; } catch (e) { return 'home'; } })();
const stateKey = id => 'remindplus:state:' + id;
const LEGACY_KEY = 'poin-mandiri-v1';

function merge(d) {
  d = d || {};
  S = Object.assign(clone(DEF), d);
  S.remind = Object.assign({}, DEF.remind, d.remind || {});
  S.profile = Object.assign({}, DEF.profile, d.profile || {});
  S.meta = Object.assign({}, DEF.meta, d.meta || {});
  if (!S.tt || typeof S.tt !== 'object' || Array.isArray(S.tt)) S.tt = {};
  if (!S.hwAsk || typeof S.hwAsk !== 'object') S.hwAsk = {};
  ['tasks', 'exams', 'kas', 'kasPay', 'rem', 'log', 'rewards', 'diff', 'levels', 'subj', 'grades', 'freeze', 'vac', 'cd'].forEach(k => { if (!Array.isArray(S[k])) S[k] = clone(DEF[k]); });
}
function saveLocal() { if (USER) lsSet(stateKey(USER.id), S); }
const isFresh = s => !(s.log && s.log.length) && !(s.tasks && s.tasks.length) && !(s.exams && s.exams.length);

/* Status sinkron untuk ditampilkan */
let SYNC = { st: 'local', txt: 'Mode lokal · di perangkat ini' };
function setSync(st, txt) {
  SYNC = { st, txt };
  $$('.sync').forEach(el => { el.className = 'sync ' + st; el.innerHTML = '<i></i><span>' + esc(txt) + '</span>'; });
}
const timeShort = d => new Date(d).toLocaleTimeString(LOC, { hour: '2-digit', minute: '2-digit' });

let pushT = null, pushing = false, pushAgain = false;
function persist() {
  if (NATIVE) { clearTimeout(NAT_T); NAT_T = setTimeout(natSync, 600); }
  S.meta.modifiedAt = Date.now();
  if (!USER.local) S.meta.dirty = true;
  saveLocal();
  if (USER.local) return;
  clearTimeout(pushT);
  pushT = setTimeout(push, 1200);
  setSync('busy', 'Menyimpan…');
}
async function push() {
  if (!USER || USER.local || !sb) return;
  if (pushing) { pushAgain = true; return; }
  pushing = true;
  const startedMod = S.meta.modifiedAt;
  const at = nowIso();
  try {
    const snap = clone(S);
    snap.meta.dirty = false; snap.meta.syncedAt = at;
    await sb.putState(USER.id, snap, at);
    S.meta.syncedAt = at;
    if (S.meta.modifiedAt === startedMod) S.meta.dirty = false;
    saveLocal();
    setSync('ok', T`Tersinkron · ${timeShort(at)}`);
  } catch (e) {
    if (e.code === 'offline') setSync('warn', 'Offline · disimpan di perangkat');
    else if (e.code === 'no_session') return;
    else setSync('err', T`Gagal sinkron: ${tr(e)}`);
  } finally {
    pushing = false;
    if (pushAgain || (S.meta.dirty && S.meta.modifiedAt !== startedMod)) { pushAgain = false; clearTimeout(pushT); pushT = setTimeout(push, 400); }
  }
}
async function pushNow() { clearTimeout(pushT); await push(); }

let pulling = false;
async function pull(first) {
  if (!USER || USER.local || !sb || pulling) return;
  pulling = true;
  if (first) setSync('busy', 'Menyinkronkan…');
  try {
    const row = await sb.getState(USER.id);
    if (!row) {
      await offerMigration();
      S.meta.modifiedAt = S.meta.modifiedAt || Date.now();
      S.meta.dirty = true; saveLocal();
      await push();
      render();
      return;
    }
    const cloudAt = Date.parse(row.updated_at) || 0;
    const syncedAt = Date.parse(S.meta.syncedAt || 0) || 0;
    if (S.meta.dirty && S.meta.modifiedAt > cloudAt) {
      await push();
    } else if (cloudAt !== syncedAt || S.meta.dirty) {
      merge(row.data);
      S.meta.syncedAt = row.updated_at; S.meta.dirty = false;
      saveLocal();
      render();
      setSync('ok', T`Tersinkron · ${timeShort(Date.now())}`);
    } else {
      setSync('ok', T`Tersinkron · ${timeShort(Date.now())}`);
    }
  } catch (e) {
    if (e.code === 'offline') setSync('warn', 'Offline · disimpan di perangkat');
    else if (e.code !== 'no_session') setSync('err', T`Gagal sinkron: ${tr(e)}`);
  } finally { pulling = false; }
}

/* Data lama (Poin Mandiri / mode lokal) yang bisa dipindahkan ke akun */
function migrationCandidate() {
  const done = lsGet('remindplus:migrated', {});
  for (const key of [stateKey('local'), LEGACY_KEY]) {
    if (done[key]) continue;
    const d = lsGet(key);
    if (d && Array.isArray(d.log) && !isFresh(d)) return { key, data: d };
  }
  return null;
}
function markMigrated(key) { const d = lsGet('remindplus:migrated', {}); d[key] = USER ? USER.id : true; lsSet('remindplus:migrated', d); }
async function offerMigration() {
  const c = migrationCandidate();
  if (!c || !isFresh(S)) return;
  const label = c.key === LEGACY_KEY ? 'Poin Mandiri' : tx('mode tanpa akun');
  const ok = await ask('Pindahkan data lama?',
    T`Ditemukan data ${label} di perangkat ini: ${fmt(c.data.balance)} poin, ${(c.data.tasks || []).length} tugas, ${(c.data.log || []).length} catatan riwayat. Pindahkan ke akun ${USER.email}?`,
    'Pindahkan', 'grad', 'Lewati');
  markMigrated(c.key);
  if (ok) { merge(c.data); S.meta = clone(DEF.meta); toast('Data lama dipindahkan ke akun'); }
}

/* ================= Modal & toast ================= */
function modal({ title, html = '', actions = [], wide = false }) {
  return new Promise(res => {
    const m = $('#modal');
    m.innerHTML = `<div class="box${wide ? ' wide' : ''}" role="dialog" aria-modal="true"><h3></h3><div class="mb">${html}</div><div class="acts"></div></div>`;
    $('h3', m).textContent = title;
    enhance(m);
    let closing = false;
    const close = v => {
      if (closing) return; closing = true;
      const fin = () => { m.getAnimations().forEach(a => a.cancel()); m.hidden = true; m.innerHTML = ''; res(v); };
      if (!motionOn()) { fin(); return; }
      $('.box', m).animate([{ opacity: 1, transform: 'none' }, { opacity: 0, transform: 'translateY(6px) scale(.95)' }], { duration: 170, easing: 'cubic-bezier(.4,0,1,1)', fill: 'forwards' });
      m.animate([{ opacity: 1 }, { opacity: 0 }], { duration: 190, easing: 'ease-in', fill: 'forwards' }).onfinish = fin;
    };
    actions.forEach(a => {
      const b = document.createElement('button');
      b.className = 'btn ' + (a.cls || '');
      b.textContent = a.label;
      b.onclick = () => { if (a.validate && !a.validate(m)) return; close(a.get ? a.get(m) : a.value); };
      $('.acts', m).appendChild(b);
    });
    m.onclick = e => { if (e.target === m) close(null); };
    m.hidden = false;
    if (motionOn()) {
      m.animate([{ opacity: 0 }, { opacity: 1 }], { duration: 220, easing: 'ease-out' });
      $('.box', m).animate([{ opacity: 0, transform: 'translateY(18px) scale(.9)' }, { opacity: 1, transform: 'none' }], { duration: SP.d, easing: SP.e });
    }
    const f = $('input', m); if (f) setTimeout(() => f.focus(), 60);
  });
}
const ask = (title, msg, ok = 'Ya', cls = '', cancel = 'Batal') =>
  modal({ title, html: `<p>${esc(msg)}</p>`, actions: [{ label: cancel, cls: 'ghost', value: false }, { label: ok, cls, value: true }] }).then(v => !!v);

function toast(msg, action) {
  const t = $('#toast');
  t.innerHTML = '';
  const s = document.createElement('span'); s.textContent = msg; t.appendChild(s);
  if (action) {
    const b = document.createElement('button');
    b.className = 'linkish'; b.style.cssText = 'margin-left:14px;color:inherit;text-decoration:underline';
    b.textContent = action.label;
    b.onclick = () => { t._seq++; t.hidden = true; action.fn(); };
    t.appendChild(b);
  }
  t._seq = (t._seq || 0) + 1;
  const was = t.hidden;
  t.getAnimations().forEach(a => a.cancel());
  t.hidden = false;
  if (motionOn()) t.animate(was
    ? [{ opacity: 0, transform: 'translate(-50%, 22px) scale(.88)' }, { opacity: 1, transform: 'translate(-50%, 0) scale(1)' }]
    : [{ transform: 'translate(-50%, 0) scale(.96)' }, { transform: 'translate(-50%, 0) scale(1)' }], { duration: SP.d, easing: SP.e });
  clearTimeout(t._h);
  t._h = setTimeout(hideToast, action ? 5500 : 2400);
}
function hideToast() {
  const t = $('#toast'); if (t.hidden) return;
  const seq = t._seq;
  if (!motionOn()) { t.hidden = true; return; }
  t.animate([{ opacity: 1, transform: 'translate(-50%, 0) scale(1)' }, { opacity: 0, transform: 'translate(-50%, 14px) scale(.94)' }], { duration: 220, easing: 'ease-in', fill: 'forwards' })
    .onfinish = () => { if (t._seq === seq) { t.hidden = true; t.getAnimations().forEach(a => a.cancel()); } };
}

/* ================= Pemilih kustom: dropdown, tanggal, jam ================= */
const BULAN = LANG === 'en'
  ? ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December']
  : ['Januari', 'Februari', 'Maret', 'April', 'Mei', 'Juni', 'Juli', 'Agustus', 'September', 'Oktober', 'November', 'Desember'];
const pad2 = n => String(n).padStart(2, '0');
let POP = null;
function closePop(instant) {
  if (!POP) return;
  const p = POP; POP = null;
  p.anchor.setAttribute('aria-expanded', 'false'); p.anchor.classList.remove('open');
  if (instant || !motionOn()) { p.el.remove(); return; }
  p.el.animate([{ opacity: 1, transform: 'none' }, { opacity: 0, transform: `translateY(${p.up ? 6 : -6}px) scale(.96)` }], { duration: 150, easing: 'ease-in', fill: 'forwards' }).onfinish = () => p.el.remove();
}
function openPop(anchor, cls, minW) {
  closePop(true);
  const el = document.createElement('div');
  el.className = 'pop ' + (cls || '');
  document.body.appendChild(el);
  POP = { el, anchor, up: false };
  anchor.setAttribute('aria-expanded', 'true'); anchor.classList.add('open');
  POP.place = () => {
    const r = anchor.getBoundingClientRect(), vw = innerWidth, vh = innerHeight;
    el.style.maxHeight = ''; el.style.width = Math.min(Math.max(r.width, minW || 220), vw - 24) + 'px';
    const h = el.offsetHeight, below = vh - r.bottom - 12, above = r.top - 12;
    const up = h > below && above > below; POP.up = up;
    el.style.left = Math.min(Math.max(12, r.left), vw - 12 - el.offsetWidth) + 'px';
    el.style.top = (up ? Math.max(12, r.top - 8 - Math.min(h, above)) : r.bottom + 8) + 'px';
    el.style.maxHeight = Math.max(160, (up ? above : below) - 8) + 'px';
    el.style.transformOrigin = up ? 'bottom center' : 'top center';
  };
  return el;
}
function popIn(el) {
  POP.place();
  if (motionOn()) el.animate([{ opacity: 0, transform: `translateY(${POP.up ? 10 : -10}px) scale(.93)` }, { opacity: 1, transform: 'none' }], { duration: SP.d, easing: SP.e });
}
document.addEventListener('pointerdown', e => { if (POP && !POP.el.contains(e.target) && !POP.anchor.contains(e.target)) closePop(); }, true);
document.addEventListener('keydown', e => { if (e.key === 'Escape' && POP) { const a = POP.anchor; closePop(); a.focus(); } });
addEventListener('resize', () => closePop(true));
addEventListener('scroll', e => {
  if (!POP || POP.el.contains(e.target)) return;
  const r = POP.anchor.getBoundingClientRect();
  if (!POP.anchor.isConnected || r.bottom < 0 || r.top > innerHeight) closePop(true); else POP.place();
}, true);

function enhance(root) {
  if (!root) return;
  $$('select.input:not([data-enh])', root).forEach(enhSelect);
  $$('input.input[data-suggest]:not([data-enh])', root).forEach(enhSuggest);
  $$('input.input[type=date]:not([data-enh]), input.input[type=time]:not([data-enh]), input.input[type=datetime-local]:not([data-enh])', root).forEach(enhDate);
}
function pickBtn(native, icon, role) {
  native.dataset.enh = '1'; native.classList.add('native-hidden'); native.tabIndex = -1;
  const b = document.createElement('button');
  b.type = 'button'; b.className = 'input pick'; b.setAttribute('aria-haspopup', role); b.setAttribute('aria-expanded', 'false');
  b.innerHTML = `<span class="pv"></span>${I(icon, 'ic pick-ic')}`;
  native.after(b); native._btn = b;
  return b;
}
function setVal(inp, v) { inp.value = v; inp.dispatchEvent(new Event('input', { bubbles: true })); inp.dispatchEvent(new Event('change', { bubbles: true })); }

/* Saran mata pelajaran dalam popover kaca (pengganti datalist bawaan browser) */
function enhSuggest(inp) {
  inp.dataset.enh = '1';
  let items = [], idx = -1;
  const show = () => {
    const q = inp.value.trim().toLowerCase();
    const list = S.subj.map(s => s.n).filter(n => !q || n.toLowerCase().includes(q)).filter(n => n.toLowerCase() !== q).slice(0, 8);
    if (!list.length) { if (POP && POP.anchor === inp) closePop(); return; }
    const fresh = !(POP && POP.anchor === inp);
    const el = fresh ? openPop(inp, 'pop-list pop-sug', 220) : POP.el;
    el.setAttribute('role', 'listbox');
    el.innerHTML = list.map((n, i) => { const sj = S.subj.find(x => x.n === n); return `<button type="button" class="opt" data-i="${i}" role="option" tabindex="-1"><span class="sug-t"><i class="sug-dot" style="--h:${sj ? sj.h : 220}"></i>${esc(n)}</span>${sj && sj.t ? `<small class="faint">${esc(sj.t.split(' (')[0])}</small>` : ''}</button>`; }).join('');
    items = $$('.opt', el); idx = -1;
    items.forEach((o, i) => {
      o.onpointerdown = e => e.preventDefault(); // jangan tutup keyboard
      o.onclick = () => { inp.value = list[i]; inp.dispatchEvent(new Event('input', { bubbles: true })); closePop(); };
    });
    if (fresh) popIn(el); else POP.place();
    if (fresh && motionOn()) items.forEach((o, i) => o.animate([{ opacity: 0, transform: 'translateY(-6px)' }, { opacity: 1, transform: 'none' }], { duration: 280, delay: i * 22, easing: 'cubic-bezier(.2,.8,.2,1)', fill: 'backwards' }));
  };
  inp.addEventListener('focus', show);
  inp.addEventListener('input', e => { if (e.isTrusted) show(); });
  inp.addEventListener('blur', () => setTimeout(() => { if (POP && POP.anchor === inp && document.activeElement !== inp) closePop(); }, 120));
  inp.addEventListener('keydown', e => {
    if (!(POP && POP.anchor === inp) || !items.length) return;
    if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
      e.preventDefault(); idx = (idx + (e.key === 'ArrowDown' ? 1 : -1) + items.length) % items.length;
      items.forEach((o, i) => o.classList.toggle('on', i === idx)); items[idx].scrollIntoView({ block: 'nearest' });
    } else if (e.key === 'Enter' && idx >= 0) { e.preventDefault(); e.stopImmediatePropagation(); items[idx].click(); }
    else if (e.key === 'Escape') closePop();
  });
}

/* Dropdown */
function enhSelect(sel) {
  const b = pickBtn(sel, 'chev', 'listbox');
  const upd = () => { $('.pv', b).textContent = sel.selectedIndex >= 0 ? sel.options[sel.selectedIndex].textContent : '—'; };
  upd(); sel.addEventListener('change', upd);
  b.onclick = () => {
    if (POP && POP.anchor === b) { closePop(); return; }
    const el = openPop(b, 'pop-list', 200);
    el.setAttribute('role', 'listbox');
    el.innerHTML = [...sel.options].map((o, i) => `<button type="button" class="opt ${i === sel.selectedIndex ? 'on' : ''}" data-i="${i}" role="option" aria-selected="${i === sel.selectedIndex}"><span>${esc(o.textContent)}</span>${I('check', 'ic opt-ck')}</button>`).join('');
    popIn(el);
    const opts = $$('.opt', el);
    opts.forEach(o => o.onclick = () => {
      const i = +o.dataset.i;
      opts.forEach(x => x.classList.toggle('on', x === o));
      if (sel.selectedIndex !== i) { sel.selectedIndex = i; sel.dispatchEvent(new Event('change', { bubbles: true })); }
      setTimeout(() => { closePop(); b.focus({ preventScroll: true }); }, motionOn() ? 120 : 0);
    });
    const cur = opts[sel.selectedIndex] || opts[0];
    if (cur) { el.scrollTop = cur.offsetTop - el.clientHeight / 2 + cur.offsetHeight / 2; cur.focus({ preventScroll: true }); }
    if (motionOn()) opts.slice(0, 14).forEach((o, i) => o.animate([{ opacity: 0, transform: 'translateY(-6px)' }, { opacity: 1, transform: 'none' }], { duration: 300, delay: 20 + i * 22, easing: 'cubic-bezier(.2,.8,.2,1)', fill: 'backwards' }));
    el.onkeydown = e => {
      const i = opts.indexOf(document.activeElement);
      if (e.key === 'ArrowDown') { e.preventDefault(); (opts[i + 1] || opts[0]).focus(); }
      if (e.key === 'ArrowUp') { e.preventDefault(); (opts[i - 1] || opts[opts.length - 1]).focus(); }
    };
  };
}

/* Tanggal, jam, dan tanggal + jam */
function fmtPick(type, v) {
  if (!v) return '';
  if (type === 'time') return hhmm(v);
  const d = new Date(type === 'date' ? v + 'T00:00' : v);
  if (isNaN(d)) return v;
  const ds = d.toLocaleDateString(LOC, { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' });
  return type === 'date' ? ds : ds + ' · ' + pad2(d.getHours()) + TS + pad2(d.getMinutes());
}
function enhDate(inp) {
  const type = inp.type;
  const b = pickBtn(inp, type === 'time' ? 'clock' : 'cal', 'dialog');
  const ph = inp.dataset.ph || (type === 'time' ? 'Pilih jam' : type === 'date' ? 'Pilih tanggal' : 'Pilih tanggal & jam');
  const upd = () => { const pv = $('.pv', b); pv.textContent = inp.value ? fmtPick(type, inp.value) : ph; pv.classList.toggle('ph', !inp.value); };
  upd(); inp.addEventListener('change', upd); inp.addEventListener('input', upd);
  b.onclick = () => { if (POP && POP.anchor === b) { closePop(); return; } openDatePop(inp, b, type); };
}
function openDatePop(inp, b, type) {
  const hasDate = type !== 'time', hasTime = type !== 'date';
  let sel = null, h = 7, m = 0;
  if (type === 'time') { const t = (inp.value || '07:00').split(':'); h = +t[0] || 0; m = +t[1] || 0; }
  else if (inp.value) {
    const d = new Date(type === 'date' ? inp.value + 'T00:00' : inp.value);
    if (!isNaN(d)) { sel = new Date(d.getFullYear(), d.getMonth(), d.getDate()); h = d.getHours(); m = d.getMinutes(); }
  } else if (type === 'datetime-local') { h = 23; m = 59; }
  const view = sel ? new Date(sel) : new Date(); view.setDate(1);
  const wide = innerWidth >= 600;
  const el = openPop(b, 'pop-date', type === 'datetime-local' ? (wide ? 500 : 320) : type === 'time' ? 230 : 320);
  el.setAttribute('role', 'dialog');
  const today = sod(Date.now());
  const calHtml = () => {
    const y = view.getFullYear(), mo = view.getMonth(), first = (new Date(y, mo, 1).getDay() + 6) % 7;
    let cells = '';
    for (let i = 0; i < 42; i++) {
      const d = new Date(y, mo, 1 - first + i), t = d.getTime();
      cells += `<button type="button" class="day ${d.getMonth() !== mo ? 'out' : ''} ${t === today ? 'today' : ''} ${sel && t === sel.getTime() ? 'on' : ''}" data-t="${t}">${d.getDate()}</button>`;
    }
    return `<div class="cal-head"><button type="button" class="icon-btn sm" data-nav="-1" aria-label="Bulan sebelumnya">${I('chevl')}</button><b>${BULAN[mo]} ${y}</b><button type="button" class="icon-btn sm" data-nav="1" aria-label="Bulan berikutnya">${I('chevr')}</button></div>
      <div class="cal-wd">${[1, 2, 3, 4, 5, 6, 0].map(i => HARI_S[i]).map(x => `<span>${x}</span>`).join('')}</div><div class="cal-grid">${cells}</div>`;
  };
  const colHtml = (k, n, v) => `<div><div class="tp-lbl">${k === 'h' ? 'Jam' : 'Menit'}</div><div class="tp-col" data-k="${k}">${Array.from({ length: n }, (_, i) => `<button type="button" class="${i === v ? 'on' : ''}" data-v="${i}">${pad2(i)}</button>`).join('')}</div></div>`;
  const tpHtml = () => `<div class="tp">${colHtml('h', 24, h)}<div class="tp-sep">:</div>${colHtml('m', 60, m)}</div>`;
  const foot = type === 'date'
    ? `<button type="button" class="btn ghost sm" data-today>Hari ini</button>`
    : type === 'time' ? `<button type="button" class="btn grad sm" data-ok>Selesai</button>`
      : `${inp.value ? '<button type="button" class="btn ghost sm" data-clear>Tanpa deadline</button>' : ''}<button type="button" class="btn grad sm" data-ok>Simpan</button>`;
  el.innerHTML = `${hasDate && hasTime ? `<div class="dt-wrap"><div class="cal">${calHtml()}</div>${tpHtml()}</div>` : hasDate ? `<div class="cal">${calHtml()}</div>` : tpHtml()}<div class="pop-foot">${foot}</div>`;
  const apply = () => {
    if (type === 'time') setVal(inp, pad2(h) + ':' + pad2(m));
    else if (type === 'date') { if (sel) setVal(inp, ymd(sel)); }
    else { const d = sel || new Date(today); setVal(inp, ymd(d) + 'T' + pad2(h) + ':' + pad2(m)); }
  };
  const bindCal = () => {
    const c = $('.cal', el); if (!c) return;
    $$('[data-nav]', c).forEach(x => x.onclick = () => {
      view.setMonth(view.getMonth() + +x.dataset.nav); c.innerHTML = calHtml(); bindCal();
      if (motionOn()) $('.cal-grid', c).animate([{ opacity: 0, transform: `translateX(${+x.dataset.nav * 14}px)` }, { opacity: 1, transform: 'none' }], { duration: 320, easing: 'cubic-bezier(.2,.8,.2,1)' });
    });
    $$('.day', c).forEach(x => x.onclick = () => {
      sel = new Date(+x.dataset.t);
      $$('.day', c).forEach(y => y.classList.toggle('on', y === x));
      if (motionOn()) x.animate([{ transform: 'scale(.8)' }, { transform: 'scale(1)' }], { duration: SP.d, easing: SP.e });
      if (type === 'date') { apply(); setTimeout(() => closePop(), motionOn() ? 160 : 0); }
      else if (x.classList.contains('out')) { view.setFullYear(sel.getFullYear(), sel.getMonth(), 1); c.innerHTML = calHtml(); bindCal(); }
    });
  };
  bindCal();
  $$('.tp-col', el).forEach(col => {
    col.onclick = e => {
      const x = e.target.closest('button'); if (!x) return;
      if (col.dataset.k === 'h') h = +x.dataset.v; else m = +x.dataset.v;
      $$('button', col).forEach(y => y.classList.toggle('on', y === x));
      col.scrollTo({ top: x.offsetTop - col.clientHeight / 2 + x.offsetHeight / 2, behavior: motionOn() ? 'smooth' : 'auto' });
      if (type === 'time') apply();
    };
  });
  const ok = $('[data-ok]', el); if (ok) ok.onclick = () => { apply(); closePop(); b.focus({ preventScroll: true }); };
  const td = $('[data-today]', el); if (td) td.onclick = () => { sel = new Date(today); apply(); closePop(); };
  const cl = $('[data-clear]', el); if (cl) cl.onclick = () => { setVal(inp, ''); closePop(); };
  popIn(el);
  $$('.tp-col', el).forEach(col => { const on = $('.on', col); if (on) col.scrollTop = on.offsetTop - col.clientHeight / 2 + on.offsetHeight / 2; });
}

/* ================= Poin & level ================= */
function add(p, what, kind, extra) {
  p = Math.round(p);
  if (!p) return null;
  const before = levelOf(S.earned).i;
  S.balance += p;
  if (p > 0) S.earned += p;
  const entry = Object.assign({ id: uid(), t: nowIso(), p, what, kind }, extra || {});
  S.log.unshift(entry);
  if (S.log.length > 1000) S.log.length = 1000;
  persist();
  const after = levelOf(S.earned).i;
  if (after > before) setTimeout(() => toast(T`Naik level! Sekarang: ${tx(S.levels[after].n)}`), 2600);
  return entry.id;
}
function undoLog(id) {
  const i = S.log.findIndex(l => l.id === id);
  if (i < 0) return;
  const l = S.log[i];
  S.balance -= l.p;
  if (l.p > 0) S.earned -= l.p;
  S.log.splice(i, 1);
}
function levelOf(e) {
  const L = [...S.levels].sort((a, b) => a.min - b.min);
  let i = 0;
  L.forEach((l, k) => { if (e >= l.min) i = k; });
  S.levels = L;
  return { i, cur: L[i], next: L[i + 1] };
}

/* ================= Waktu ================= */
const sod = ms => { const d = new Date(ms); d.setHours(0, 0, 0, 0); return d.getTime(); };
const dayDiff = ms => Math.round((sod(ms) - sod(Date.now())) / DAY);
const fdt = ms => new Date(ms).toLocaleString(LOC, { weekday: 'short', day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });
const fd = ms => new Date(ms).toLocaleDateString(LOC, { weekday: 'long', day: 'numeric', month: 'long' });
const dlMs = t => t.dl ? new Date(t.dl).getTime() : null;
const examAt = e => new Date(e.tgl + 'T' + (e.jam || '07:00')).getTime();
function examNight(e) {
  const d = new Date(e.tgl + 'T00:00'); d.setDate(d.getDate() - 1);
  const [h, m] = (S.remind.exam || '19:00').split(':');
  d.setHours(+h || 0, +m || 0, 0, 0);
  return d.getTime();
}
function dueChip(ms) {
  const diff = ms - Date.now(), dd = dayDiff(ms);
  if (diff < 0) { const h = Math.floor(-diff / 36e5); return `<span class="chip danger">${I('warn')}${h < 1 ? T`Terlambat ${Math.max(1, Math.floor(-diff / 6e4))} mnt` : h < 24 ? T`Terlambat ${h} jam` : T`Terlambat ${Math.floor(h / 24)} hari`}</span>`; }
  if (dd === 0) { const h = Math.floor(diff / 36e5), m = Math.floor(diff % 36e5 / 6e4); return `<span class="chip danger">${I('clock')}${h ? T`Hari ini · ${h} j ${m} mnt` : T`Hari ini · ${m} mnt`}</span>`; }
  if (dd === 1) return `<span class="chip warn">${I('clock')}Besok</span>`;
  return `<span class="chip">${I('cal')}${T`${dd} hari lagi`}</span>`;
}
function greeting() {
  const h = new Date().getHours();
  return tx(h < 11 ? 'Selamat pagi' : h < 15 ? 'Selamat siang' : h < 18 ? 'Selamat sore' : 'Selamat malam');
}
const gutc = ms => new Date(ms).toISOString().replace(/[-:]/g, '').replace(/\.\d{3}/, '');
const gcal = (title, start, end, details, recur) => 'https://calendar.google.com/calendar/render?action=TEMPLATE&text=' + encodeURIComponent(title) + '&dates=' + gutc(start) + '/' + gutc(end) + '&details=' + encodeURIComponent(details || tx('Dari remind+')) + (recur ? '&recur=' + encodeURIComponent(recur) : '');
function alarmIntent(ms, msg) {
  const d = new Date(ms);
  return 'intent:#Intent;action=android.intent.action.SET_ALARM;i.android.intent.extra.alarm.HOUR=' + d.getHours() + ';i.android.intent.extra.alarm.MINUTES=' + d.getMinutes() + ';S.android.intent.extra.alarm.MESSAGE=' + encodeURIComponent(('remind+ · ' + msg).slice(0, 60)) + ';B.android.intent.extra.alarm.SKIP_UI=false;end';
}
/* iPhone / iPad: Safari tidak bisa membuat alarm di aplikasi Jam, jadi diganti file kalender (.ics) berpengingat */
const IS_IOS = /iPad|iPhone|iPod/.test(navigator.userAgent) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
const IS_STANDALONE = (window.matchMedia && matchMedia('(display-mode: standalone)').matches) || navigator.standalone === true;
const canAlarm = ms => ms > Date.now() && ms - Date.now() < DAY;
const alarmBtn = (ms, msg, rrule) => {
  if (IS_IOS) return ms > Date.now() || rrule ? `<button class="btn alarm-btn sm" data-ics="${esc(JSON.stringify({ t: msg, s: ms, r: rrule || '' }))}" title="Simpan pengingat ke Kalender iPhone">${I('alarm')}Pengingat iPhone</button>` : '';
  return canAlarm(ms) ? `<a class="btn alarm-btn sm" href="${alarmIntent(ms, msg)}" title="Pasang alarm di aplikasi Jam">${I('alarm')}Alarm HP</a>` : '';
};
const icsText = s => String(s || '').replace(/\\/g, '\\\\').replace(/[,;]/g, m => '\\' + m).replace(/\n/g, '\\n');
function makeIcs(title, start, mins, rrule) {
  const z = ms => new Date(ms).toISOString().replace(/[-:]/g, '').replace(/\.\d{3}/, '');
  return ['BEGIN:VCALENDAR', 'VERSION:2.0', 'PRODID:-//remind+//ID', 'CALSCALE:GREGORIAN', 'METHOD:PUBLISH', 'BEGIN:VEVENT',
    'UID:' + uid() + '@remindplus', 'DTSTAMP:' + z(Date.now()), 'DTSTART:' + z(start), 'DTEND:' + z(start + mins * 6e4),
    'SUMMARY:' + icsText('⏰ ' + title), 'DESCRIPTION:' + icsText(tx('Pengingat dari remind+')), rrule ? rrule : null,
    'BEGIN:VALARM', 'ACTION:DISPLAY', 'DESCRIPTION:' + icsText(title), 'TRIGGER:-PT0M', 'END:VALARM',
    'BEGIN:VALARM', 'ACTION:DISPLAY', 'DESCRIPTION:' + icsText(title), 'TRIGGER:-PT10M', 'END:VALARM',
    'END:VEVENT', 'END:VCALENDAR'].filter(Boolean).join('\r\n');
}
document.addEventListener('click', e => {
  const b = e.target.closest('[data-ics]'); if (!b) return;
  let d; try { d = JSON.parse(b.dataset.ics); } catch (x) { return; }
  const start = d.r && d.s < Date.now() ? d.s + DAY : d.s;
  const blob = new Blob([makeIcs(d.t, start, 15, d.r)], { type: 'text/calendar;charset=utf-8' });
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob); a.download = 'remind-plus.ics';
  document.body.appendChild(a); a.click(); a.remove();
  setTimeout(() => URL.revokeObjectURL(a.href), 60000);
  toast('Buka file lalu ketuk "Tambahkan ke Kalender"');
});
const calBtn = (title, start, end, details, recur) => `<a class="btn ghost sm" target="_blank" rel="noopener" href="${gcal(title, start, end, details, recur)}" title="Simpan ke Google Kalender">${I('calplus')}Kalender</a>`;

/* ================= Statistik ================= */
function weekStats() {
  const since = Date.now() - 7 * DAY;
  let pts = 0, mins = 0, tasks = 0;
  for (const l of S.log) {
    const t = Date.parse(l.t);
    if (t < since) break;
    if (l.p > 0) pts += l.p;
    if (l.kind === 'belajar') { const m = l.min || Number((/(\d+) menit/.exec(l.what) || [])[1]) || 0; mins += m; }
    if (l.kind === 'tugas') tasks++;
  }
  return { pts, mins, tasks };
}
function streak() {
  const days = activeDays();
  let d = sod(Date.now()), n = 0, g = 0;
  if (!days.has(d)) d -= DAY;
  /* Hari libur tidak memutus streak (dan tidak ikut dihitung) */
  while (g++ < 4000) { if (days.has(d)) n++; else if (!vacOf(ymd(new Date(d)))) break; d -= DAY; }
  return n;
}
/* ---------- Mode libur ---------- */
const vacOf = d => (S.vac || []).find(v => d >= v.from && d <= v.to) || null;
const vacNow = () => vacOf(ymd(new Date()));
const vacGapOk = (a, b) => { for (let d = a + DAY; d < b - DAY / 2; d += DAY) if (!vacOf(ymd(new Date(d)))) return false; return true; };
const hm = m => m >= 60 ? Math.floor(m / 60) + (LANG === 'en' ? 'h ' : 'j ') + (m % 60) + 'm' : m + (LANG === 'en' ? ' min' : ' mnt');

/* ================= Layar akun ================= */
function authArt() {
  return `<section class="auth-art">
    <div class="brand"><img src="logo.svg" alt=""><span>remind<b>+</b></span></div>
    <div>
      <h1>Ingat.<br>Kerjakan.<br>Dapat poin.</h1>
      <p>Pengingat ujian dan deadline yang benar-benar berbunyi, plus poin untuk setiap usaha belajar.</p>
    </div>
    <div class="feat">
      <div><span class="fi">${I('alarm')}</span>Alarm belajar malam sebelum ujian</div>
      <div><span class="fi">${I('checks')}</span>Deadline tugas dengan tingkat kesulitan</div>
      <div><span class="fi">${I('trophy')}</span>Poin dan level untuk setiap usaha</div>
      <div><span class="fi">${I('cloud')}</span>Tersinkron di semua perangkatmu</div>
    </div>
  </section>`;
}
let AUTH = { mode: 'login', email: '' };
function showAuth(mode, opts = {}) {
  stopLoops();
  AUTH = Object.assign({ email: AUTH.email || '' }, opts, { mode });
  $('#root').innerHTML = `<div class="auth">${authArt()}
    <section class="auth-form"><div class="auth-theme"><button class="icon-btn lang-btn" data-lang-toggle title="Bahasa / Language">${LANG === 'en' ? 'ID' : 'EN'}</button><button class="icon-btn" data-theme-toggle></button></div><div class="auth-card" id="authCard"></div></section></div>`;
  $('[data-theme-toggle]').onclick = quickToggleTheme;
  $('[data-lang-toggle]').onclick = () => setLang(LANG === 'en' ? 'id' : 'en');
  refreshThemeButtons();
  authCard();
  if (motionOn()) {
    $('.auth-card').animate([{ opacity: 0, transform: 'translateY(24px) scale(.97)' }, { opacity: 1, transform: 'none' }], { duration: SP_SOFT.d, easing: SP_SOFT.e });
    $$('.auth-art h1, .auth-art p, .feat > div').forEach((el, i) => el.animate([{ opacity: 0, transform: 'translateY(14px)' }, { opacity: 1, transform: 'none' }], { duration: SP_SOFT.d, delay: 80 + i * 60, easing: SP_SOFT.e, fill: 'backwards' }));
  }
}
const pwField = (id, label, ph, ac) => `<label class="field"><span>${label}</span><div class="input-wrap"><input class="input" id="${id}" type="password" placeholder="${ph}" autocomplete="${ac}" minlength="6" required><button type="button" class="icon-btn sm eye" data-eye="${id}" aria-label="Tampilkan password">${I('eye')}</button></div></label>`;
function msgBox() { return AUTH.error ? `<div class="err">${esc(AUTH.error)}</div>` : AUTH.info ? `<div class="ok">${esc(AUTH.info)}</div>` : ''; }
function authCard() {
  const c = $('#authCard');
  const m = AUTH.mode;
  const noServer = !sb;
  const localLink = `<div class="auth-foot"><button class="linkish" id="goLocal">Pakai tanpa akun</button> <span class="faint">· data hanya di perangkat ini</span></div>`;
  if (noServer && m !== 'server') {
    c.innerHTML = `<h2>Selamat datang</h2><p class="sub">Atur server akun dulu agar bisa daftar dan masuk.</p>
      <div class="notice"><b>Server akun belum disiapkan</b>Masukkan alamat server Supabase Anda, atau pakai remind+ tanpa akun dulu. Data tetap bisa dipindahkan ke akun nanti.</div>
      <div class="stack"><button class="btn grad block" id="goServer">${I('server')}Atur server akun</button><button class="btn ghost block" id="goLocal">Pakai tanpa akun</button></div>`;
  } else if (m === 'login') {
    c.innerHTML = `<h2>Masuk</h2><p class="sub">Selamat datang kembali di remind+.</p>
      <form id="f" novalidate>${msgBox()}
        <label class="field"><span>Email</span><input class="input" id="em" type="email" inputmode="email" autocomplete="email" placeholder="nama@email.com" value="${esc(AUTH.email)}" required></label>
        ${pwField('pw', 'Password', 'Password Anda', 'current-password')}
        <div class="auth-links"><span></span><button type="button" id="goForgot">Lupa password?</button></div>
        <button class="btn grad block" type="submit">Masuk</button>
      </form>
      <div id="oauthSlot"></div>
      <div class="auth-foot">Belum punya akun? <button class="linkish" id="goSignup">Daftar gratis</button></div>${localLink}`;
  } else if (m === 'signup') {
    c.innerHTML = `<h2>Buat akun</h2><p class="sub">Satu akun untuk semua perangkatmu.</p>
      <form id="f" novalidate>${msgBox()}
        <label class="field"><span>Nama panggilan</span><input class="input" id="nm" autocomplete="nickname" placeholder="Contoh: Vano" required></label>
        <label class="field"><span>Email</span><input class="input" id="em" type="email" inputmode="email" autocomplete="email" placeholder="nama@email.com" value="${esc(AUTH.email)}" required></label>
        ${pwField('pw', 'Password', 'Minimal 6 karakter', 'new-password')}
        ${pwField('pw2', 'Ulangi password', 'Ketik ulang password', 'new-password')}
        <button class="btn grad block" type="submit">Daftar</button>
      </form>
      <div id="oauthSlot"></div>
      <div class="auth-foot">Sudah punya akun? <button class="linkish" id="goLogin">Masuk</button></div>${localLink}`;
  } else if (m === 'forgot') {
    c.innerHTML = `<h2>Lupa password</h2><p class="sub">Kami kirim tautan untuk membuat password baru ke email Anda.</p>
      <form id="f" novalidate>${msgBox()}
        <label class="field"><span>Email</span><input class="input" id="em" type="email" inputmode="email" autocomplete="email" placeholder="nama@email.com" value="${esc(AUTH.email)}" required></label>
        <button class="btn grad block" type="submit">Kirim tautan reset</button>
      </form>
      <div class="auth-foot"><button class="linkish" id="goLogin">← Kembali ke Masuk</button></div>`;
  } else if (m === 'reset') {
    c.innerHTML = `<h2>Buat password baru</h2><p class="sub">${T`Untuk akun ${esc(sb && sb.user ? sb.user.email : '')}.`}</p>
      <form id="f" novalidate>${msgBox()}
        ${pwField('pw', 'Password baru', 'Minimal 6 karakter', 'new-password')}
        ${pwField('pw2', 'Ulangi password baru', 'Ketik ulang password', 'new-password')}
        <button class="btn grad block" type="submit">Simpan & masuk</button>
      </form>`;
  } else if (m === 'confirm') {
    c.innerHTML = `<div class="avatar lg" style="margin-bottom:18px">${I('mail')}</div><h2>Cek email Anda</h2>
      <p class="sub">${T`Kami mengirim tautan konfirmasi ke <b>${esc(AUTH.email)}</b>. Buka email itu di perangkat ini dan ketuk tautannya untuk mengaktifkan akun. Periksa juga folder Spam.`}</p>
      <button class="btn ghost block" id="goLogin">Sudah konfirmasi? Masuk</button>`;
  } else if (m === 'server') {
    const cur = lsGet(SERVER_KEY) || {};
    c.innerHTML = `<h2>Server akun</h2><p class="sub">Isi dari Supabase → Project Settings → API.</p>
      <form id="f" novalidate>${msgBox()}
        <label class="field"><span>Project URL</span><input class="input" id="su" inputmode="url" placeholder="https://xxxx.supabase.co" value="${esc(cur.url || '')}" required></label>
        <label class="field"><span>Anon public key</span><textarea class="input" id="sk" rows="3" placeholder="eyJhbGciOi…" required>${esc(cur.key || '')}</textarea></label>
        <button class="btn grad block" type="submit">Simpan server</button>
      </form>
      <div class="auth-foot"><button class="linkish" id="goBack">← Kembali</button></div>`;
  }
  // tautan antar layar
  const nav = (id, mode) => { const b = $('#' + id, c); if (b) b.onclick = () => { AUTH.email = ($('#em', c) || {}).value || AUTH.email; AUTH.error = AUTH.info = ''; AUTH.mode = mode; authCard(); }; };
  nav('goSignup', 'signup'); nav('goLogin', 'login'); nav('goForgot', 'forgot'); nav('goServer', 'server'); nav('goBack', 'login');
  const gl = $('#goLocal', c); if (gl) gl.onclick = startLocal;
  $$('[data-eye]', c).forEach(b => b.onclick = () => { const i = $('#' + b.dataset.eye); const show = i.type === 'password'; i.type = show ? 'text' : 'password'; b.innerHTML = I(show ? 'eyeoff' : 'eye'); });
  const f = $('#f', c);
  if (f) f.onsubmit = e => { e.preventDefault(); submitAuth(f); };
  oauthButtons(c);
  const first = $('input:not([value]):not([type=hidden]), input[value=""]', c) || $('input', c);
  if (first && matchMedia('(min-width: 900px)').matches) first.focus();
}
/* Tombol "Lanjut dengan Google": hanya tampil kalau Google sudah diaktifkan di server akun. */
const GOOGLE_ICON = `<svg class="ic" viewBox="0 0 24 24" aria-hidden="true"><path fill="#4285F4" d="M23.5 12.3c0-.8-.1-1.6-.2-2.3H12v4.5h6.5a5.6 5.6 0 0 1-2.4 3.6v3h3.9c2.3-2.1 3.5-5.2 3.5-8.8z"/><path fill="#34A853" d="M12 24c3.2 0 6-1.1 8-2.9l-3.9-3c-1.1.7-2.4 1.2-4.1 1.2-3.1 0-5.8-2.1-6.7-5H1.3v3.1A12 12 0 0 0 12 24z"/><path fill="#FBBC05" d="M5.3 14.3a7.2 7.2 0 0 1 0-4.6V6.6h-4a12 12 0 0 0 0 10.8l4-3.1z"/><path fill="#EA4335" d="M12 4.8c1.8 0 3.3.6 4.6 1.8l3.4-3.4A12 12 0 0 0 1.3 6.6l4 3.1c.9-2.9 3.6-4.9 6.7-4.9z"/></svg>`;
async function oauthButtons(c) {
  const slot = $('#oauthSlot', c);
  if (!slot || !sb) return;
  const p = await sb.providers();
  if (!p.google || !slot.isConnected) return;
  slot.innerHTML = `<div class="auth-or"><span>atau</span></div><button type="button" class="btn ghost block" id="goGoogle">${GOOGLE_ICON}Lanjut dengan Google</button>`;
  $('#goGoogle', slot).onclick = () => {
    $('#goGoogle', slot).disabled = true;
    // Google tidak mengizinkan login di dalam WebView, jadi aplikasi Android membuka browser
    // lalu kembali lewat tautan remindplus://auth.
    location.href = sb.oauthUrl('google', NATIVE ? 'remindplus://auth' : APP_URL);
    setTimeout(() => { const b = $('#goGoogle'); if (b) b.disabled = false; }, 4000);
  };
}
/* Tampilkan pesan galat tanpa menghapus isian formulir */
function authFail(msg) {
  AUTH.error = msg; AUTH.info = '';
  const f = $('#f');
  if (!f) { authCard(); return; }
  let e = $('.err', f) || $('.ok', f);
  if (!e) { e = document.createElement('div'); f.prepend(e); }
  e.className = 'err'; e.textContent = msg;
  const btn = $('button[type=submit]', f);
  if (btn) { btn.disabled = false; if (btn.dataset.l) btn.textContent = btn.dataset.l; }
}
async function submitAuth(f) {
  const m = AUTH.mode, v = id => (($('#' + id, f) || {}).value || '').trim();
  const btn = $('button[type=submit]', f);
  const busy = on => { btn.disabled = on; btn.textContent = on ? 'Memproses…' : btn.dataset.l || btn.textContent; };
  btn.dataset.l = btn.textContent;
  try {
    if (m === 'server') {
      const url = v('su'), key = v('sk');
      if (!/^https:\/\/.+/.test(url)) return authFail('Project URL harus diawali https://');
      if (key.length < 30) return authFail('Anon key terlalu pendek. Salin lengkap dari Supabase.');
      lsSet(SERVER_KEY, { url, key });
      location.reload();
      return;
    }
    if (m === 'login') {
      AUTH.email = v('em');
      if (!AUTH.email || !v('pw')) return authFail('Isi email dan password.');
      busy(true);
      await sb.signIn(AUTH.email, $('#pw', f).value);
      enterApp(userFromSession());
    } else if (m === 'signup') {
      AUTH.email = v('em');
      const name = v('nm'), pw = $('#pw', f).value, pw2 = $('#pw2', f).value;
      if (!name) return authFail('Isi nama panggilan.');
      if (!AUTH.email) return authFail('Isi email.');
      if (pw.length < 6) return authFail('Password minimal 6 karakter.');
      if (pw !== pw2) return authFail('Kedua password tidak sama.');
      busy(true);
      const r = await sb.signUp(AUTH.email, pw, name, APP_URL);
      if (r.needsConfirm) { AUTH.error = ''; AUTH.mode = 'confirm'; authCard(); }
      else { enterApp(userFromSession()); toast(T`Akun dibuat. Selamat datang, ${name}!`); }
    } else if (m === 'forgot') {
      AUTH.email = v('em');
      if (!AUTH.email) return authFail('Isi email Anda.');
      busy(true);
      await sb.recover(AUTH.email, APP_URL);
      AUTH.error = ''; AUTH.info = 'Jika email terdaftar, tautan reset sudah dikirim. Buka email Anda di perangkat ini.'; authCard();
    } else if (m === 'reset') {
      const pw = $('#pw', f).value, pw2 = $('#pw2', f).value;
      if (pw.length < 6) return authFail('Password minimal 6 karakter.');
      if (pw !== pw2) return authFail('Kedua password tidak sama.');
      busy(true);
      await sb.updateUser({ password: pw });
      enterApp(userFromSession());
      toast('Password baru disimpan');
    }
  } catch (e) {
    authFail(tr(e));
  }
}
function userFromSession() {
  const u = sb.user || {};
  const md = u.user_metadata || {};
  return { id: u.id, email: u.email || '', name: md.name || md.full_name || '', local: false };
}
function startLocal() {
  lsSet(LOCAL_MODE_KEY, true);
  enterApp({ id: 'local', email: '', name: '', local: true });
}

/* ================= Aplikasi ================= */
const NAV = [
  ['home', 'Beranda', 'home'], ['tugas', 'Tugas', 'checks'], ['ujian', 'Ujian', 'cap'], ['jadwal', 'Jadwal', 'cal'], ['kas', 'Kas', 'wallet'], ['ingat', 'Pengingat', 'bell'],
  ['riwayat', 'Riwayat', 'history'], ['atur', 'Pengaturan', 'sliders']
];
const TITLES = { tugas: 'Tugas', ujian: 'Ujian', jadwal: 'Jadwal Pelajaran', kas: 'Uang Kas', ingat: 'Pengingat', belajar: 'Belajar', riwayat: 'Riwayat', atur: 'Pengaturan' };
const displayName = () => (USER && (USER.local ? S.profile.name : USER.name)) || (USER && USER.email ? USER.email.split('@')[0] : '') || tx('Kamu');
const initial = () => (displayName().trim()[0] || 'R').toUpperCase();

function enterApp(user) {
  USER = user;
  merge(lsGet(stateKey(user.id)));
  if (user.local && isFresh(S)) {
    const legacy = lsGet(LEGACY_KEY);
    const done = lsGet('remindplus:migrated', {});
    if (legacy && Array.isArray(legacy.log) && !isFresh(legacy) && !done[LEGACY_KEY]) { merge(legacy); S.meta = clone(DEF.meta); markMigrated(LEGACY_KEY); saveLocal(); }
  }
  shell();
  if (user.local) setSync('local', 'Mode lokal · di perangkat ini');
  else setSync('busy', 'Menyinkronkan…');
  go(V && NAV.some(n => n[0] === V) ? V : 'home');
  startLoops();
  if (!user.local) pull(true);
  setTimeout(() => { if (USER && $('#modal').hidden) pendingImport(); }, 700);
  setTimeout(() => { if (USER && !S.onb && $('#modal').hidden) guideModal(); }, 1600);
}

function shell() {
  $('#root').innerHTML = `
  <svg width="0" height="0" style="position:absolute" aria-hidden="true"><defs><linearGradient id="ringGrad" x1="0" y1="0" x2="1" y2="1"><stop offset="0" style="stop-color:rgb(var(--a0))"/><stop offset=".55" style="stop-color:rgb(var(--g2))"/><stop offset="1" style="stop-color:rgb(var(--g3))"/></linearGradient></defs></svg>
  <div class="app">
    <aside class="side"><span class="nav-blob" aria-hidden="true"></span>
      <div class="brand"><img src="logo.svg" alt=""><span>remind<b>+</b></span></div>
      ${NAV.map(([k, l, ic]) => `<button class="nav-item" data-go="${k}">${I(ic)}<span>${l}</span></button>`).join('')}
      <div class="side-foot">
        <div class="sync"></div>
        <button class="me" data-go="atur"><span class="avatar" data-av></span><span class="who"><b data-name></b><span data-mail></span></span></button>
      </div>
    </aside>
    <main class="main">
      <header class="top">
        <div style="display:flex;align-items:center;gap:12px;min-width:0">
          <img class="mobile-brand" src="logo.svg" alt="remind+" width="40" height="40" style="border-radius:12px">
          <div style="min-width:0"><div class="hello" id="hello"></div><h1 id="title"></h1></div>
        </div>
        <div class="top-actions">
          <button class="icon-btn" data-theme-toggle></button>
          <button class="avatar mobile-brand" data-go="atur" data-av style="border:0;cursor:pointer" aria-label="Akun"></button>
        </div>
      </header>
      <div id="hTabsSlot"></div>
      <div id="alerts" class="alerts"></div>
      <div id="view"></div>
    </main>
    <nav class="bottom-nav"><span class="nav-blob" aria-hidden="true"></span>${NAV.map(([k, l, ic]) => `<button data-go="${k}">${I(ic)}<span>${k === 'atur' ? 'Atur' : k === 'ingat' ? 'Ingat' : l}</span></button>`).join('')}</nav>
  </div>`;
  $$('[data-go]').forEach(b => b.onclick = () => go(b.dataset.go));
  $$('[data-theme-toggle]').forEach(b => b.onclick = quickToggleTheme);
  refreshThemeButtons();
  setSync(SYNC.st, SYNC.txt);
}
function updateIdentity() {
  $$('[data-av]').forEach(e => avPaint(e));
  $$('[data-name]').forEach(e => { e.textContent = displayName(); });
  $$('[data-mail]').forEach(e => { e.textContent = USER.local ? 'Mode tanpa akun' : USER.email; });
}
let ENTER = true;
function go(v) {
  if (v !== V) ENTER = true;
  if (v === 'atur') { if (ASEC_KEEP) ASEC_KEEP = false; else ASEC = null; }
  V = v;
  $$('[data-go]').forEach(b => b.classList.toggle('on', b.dataset.go === v && !b.classList.contains('me') && !b.classList.contains('avatar')));
  render();
  moveBlobs();
  window.scrollTo({ top: 0, behavior: motionOn() ? 'smooth' : 'auto' });
}
function render() {
  if (!USER || !$('#view')) return;
  closePop(true);
  const pages = { home, tugas, ujian, jadwal, kas, ingat, riwayat, atur };
  if (typeof V === 'string' && V.startsWith('atur:')) { ASEC = V.slice(5) || null; V = 'atur'; $$('[data-go]').forEach(b => b.classList.toggle('on', b.dataset.go === 'atur' && !b.classList.contains('me') && !b.classList.contains('avatar'))); }
  if (V !== 'home' && $('#hTabsSlot')) $('#hTabsSlot').innerHTML = '';
  if (!pages[V]) { V = 'home'; $$('[data-go]').forEach(b => b.classList.toggle('on', b.dataset.go === 'home' && !b.classList.contains('me') && !b.classList.contains('avatar'))); }
  if (V === 'home') { $('#hello').textContent = greeting() + ' 👋'; $('#title').textContent = displayName(); }
  else { $('#hello').textContent = new Date().toLocaleDateString(LOC, { weekday: 'long', day: 'numeric', month: 'long' }); $('#title').textContent = TITLES[V]; }
  pages[V]();
  enhance(view());
  if (ENTER) { ENTER = false; enterAnim(view()); }
  updateIdentity();
  alerts();
  badges();
  syncReminders();
  achCheck();
}
function badges() {
  const now = Date.now();
  const t = S.tasks.filter(x => !x.done && x.dl && dlMs(x) - now <= S.remind.taskH * 36e5).length;
  const u = S.exams.filter(e => !e.done && !e.studied && dayDiff(examAt(e)) === 1).length;
  const today = ymd(new Date());
  const k = S.kas.filter(x => kasUnpaid(x).length).length;
  const ri = S.rem.filter(r => { const d = remOcc(r, now, now)[0]; return d && !r.done.includes(d); }).length;
  $$('[data-go="tugas"], [data-go="ujian"], [data-go="kas"], [data-go="ingat"]').forEach(b => {
    const n = b.dataset.go === 'tugas' ? t : b.dataset.go === 'ujian' ? u : b.dataset.go === 'kas' ? k : ri;
    let d = $('.dot', b);
    if (!n) { if (d) d.remove(); return; }
    if (!d) { d = document.createElement('span'); d.className = 'dot'; b.appendChild(d); }
    d.textContent = b.classList.contains('nav-item') ? n : '';
  });
}
const view = () => $('#view');
const emptyBox = (ic, t, s) => `<div class="empty">${I(ic)}<b>${t}</b>${s}</div>`;

/* ---------- Beranda ---------- */
/* Beranda dibagi jadi beberapa tab agar tidak ramai */
const HOME_TABS = [['utama', 'Utama', 'home'], ['kalender', 'Kalender', 'cal'], ['agenda', 'Agenda', 'bell'], ['statistik', 'Statistik', 'spark']];
let HOME_TAB = (() => { try { const t = localStorage.getItem('remindplus:hometab'); return HOME_TABS.some(x => x[0] === t) ? t : 'utama'; } catch (e) { return 'utama'; } })();
function homeAgenda() {
  const now = Date.now();
  return [
    ...S.tasks.filter(t => !t.done && t.dl).map(t => ({ at: dlMs(t), kind: 'tugas', t: t.n, sub: esc(t.d), ic: 'checks', tone: 't-brand' })),
    ...S.exams.filter(e => !e.done && examAt(e) > now - 3 * 36e5).map(e => ({ at: examAt(e), kind: 'ujian', t: T`Ujian ${e.mapel}`, sub: esc(e.jam), ic: 'cap', tone: 't-warn' })),
    ...S.kas.map(k => { const d = kasUnpaid(k)[0] || kasNext(k); return d && ymdMs(d) - now < 8 * DAY ? { at: kasAt(k, d), kind: 'kas', t: k.n + ' · ' + rp(k.amt), ic: 'wallet', tone: 't-mint' } : null; }).filter(Boolean),
    ...S.rem.map(r => { const d = remNext(r); const c = REM_CAT[r.cat] || REM_CAT.sekolah; return d && ymdMs(d) - now < 4 * DAY ? { at: remAt(r, d), kind: 'ingat', t: r.t, ic: c.ic, tone: c.tone } : null; }).filter(Boolean)
  ].sort((a, b) => a.at - b.at).slice(0, 8);
}
function homeBody(tab) {
  if (tab === 'kalender') return calHomeHtml().replace('style="margin-top:16px"', '');
  if (tab === 'agenda') {
    const agenda = homeAgenda();
    return `${cdHomeCard()}
  <div class="grid">
    <section class="card">
      <div class="card-head"><h2>Agenda terdekat</h2><button class="btn ghost sm" data-go2="ujian">${I('plus')}Ujian</button></div>
      <div class="list">${agenda.length ? agenda.map(a => `
        <div class="item" data-go2="${a.kind}" style="cursor:pointer"><div class="lead ${a.tone}">${I(a.ic)}</div>
          <div class="body"><div class="ttl">${esc(a.t)}</div><div class="meta">${dueChip(a.at)}<span class="faint small">${fdt(a.at)}</span></div></div></div>`).join('')
        : emptyBox('cal', 'Tidak ada agenda', 'Tambahkan deadline tugas atau jadwal ujian.')}</div>
    </section>
  </div>`;
  }
  if (tab === 'statistik') {
    const w = weekStats(), now = Date.now(), recent = S.log.slice(0, 8);
    return `  <div class="grid g4">
    <div class="card stat"><div class="ico t-brand">${I('spark')}</div><div class="v num">${fmt(w.pts)}</div><div class="l">Poin 7 hari</div></div>
    <div class="card stat"><div class="ico t-mint">${I('cap')}</div><div class="v num">${S.exams.filter(e => !e.done && examAt(e) > now).length}</div><div class="l">Ujian mendatang</div></div>
    <div class="card stat"><div class="ico t-warn">${I('checks')}</div><div class="v num">${w.tasks}</div><div class="l">Tugas selesai</div></div>
    <div class="card stat"><div class="ico t-danger">${I('trophy')}</div><div class="v num">${S.tasks.filter(t => !t.done).length}</div><div class="l">Tugas aktif</div></div>
  </div>
  <div class="grid" style="margin-top:16px">
    <section class="card">
      <div class="card-head"><h2>Aktivitas terbaru</h2><button class="btn ghost sm" data-go2="riwayat">Semua</button></div>
      <div class="list">${recent.length ? recent.map(logItem).join('') : emptyBox('history', 'Belum ada aktivitas', 'Selesaikan tugas untuk dapat poin.')}</div>
    </section>
  </div>`;
  }
  const { cur, next } = levelOf(S.earned);
  const pct = next ? Math.min(1, (S.earned - cur.min) / (next.min - cur.min)) : 1;
  const C = 2 * Math.PI * 40, st = streak();
  const fz = freezeState(), achN = ACH.filter(a => S.ach && S.ach[a[0]]).length;
  return `${startCardHtml()}
  ${ttWidget()}
  <div class="grid g-home">
    <section class="hero"><span class="liq" aria-hidden="true"></span>
      <div class="lbl">Saldo poin</div>
      <div class="big num"><span id="balNum">${fmt(LAST_BAL === null ? 0 : LAST_BAL)}</span><small>poin</small></div>
      <div class="meta">${T`Total didapat ${fmt(S.earned)} poin`}</div>
      <div class="acts">
        <button class="btn" data-go2="tugas">${I('plus')}Tambah tugas</button>
        <button class="btn glass" data-go2="jadwal">${I('cal')}Lihat jadwal</button>
      </div>
    </section>
    <section class="card level">
      <div class="ring"><svg width="96" height="96" viewBox="0 0 96 96"><circle class="track" cx="48" cy="48" r="40" fill="none" stroke-width="9"/><circle class="val" cx="48" cy="48" r="40" fill="none" stroke-width="9" stroke-linecap="round" stroke-dasharray="${C}" stroke-dashoffset="${ENTER && motionOn() ? C : C * (1 - pct)}" data-to="${C * (1 - pct)}"/></svg>
        <div class="lv"><div><small>Level</small>${levelOf(S.earned).i + 1}</div></div></div>
      <div style="min-width:0">
        <h3>${esc(cur.n)}</h3>
        <div class="muted small" style="margin:2px 0 10px">${next ? T`${fmt(next.min - S.earned)} poin lagi menuju <b>${esc(tx(next.n))}</b>` : tx('Level tertinggi tercapai')}</div>
        <div class="lv-chips"><span class="chip ${st ? 'danger' : ''}">${I('flame')}${st ? T`${st} hari beruntun` : tx('Mulai streak hari ini')}${fz.frozen ? ' ❄️' : ''}</span>
        <button class="chip ach-chip" id="achGo">🏅 ${achN}/${ACH.length}</button>
        ${fz.can ? `<button class="chip frz-chip" id="frzGo">❄️ ${T`Lindungi · ${FREEZE_COST} poin`}</button>` : ''}</div>
      </div>
    </section>
  </div>
  ${planHomeCard()}
  ${weekCardHtml()}`;
}
function homeBind() {
  const v = view();
  $$('#hBody [data-go2]', v).forEach(b => b.onclick = () => go(b.dataset.go2));
  const ach = $('#achGo', v); if (ach) ach.onclick = () => { go('atur'); aturGo('ach'); };
  startCardBind();
  cdBind(v);
  calBind();
  if ($('#frzGo')) $('#frzGo').onclick = freezeStreak;
  if ($('#wkX')) $('#wkX').onclick = () => { const n = new Date(); S.wkSeen = n.getDay() === 0 ? weekKey(n) : addDays(weekKey(n), -7); persist(); render(); };
  if ($('#wkO')) $('#wkO').onclick = () => { const n = new Date(); weekModal(n.getDay() === 0 ? weekKey(n) : addDays(weekKey(n), -7)); };
  $$('[data-ht]', v).forEach(b => b.onclick = () => { const [eid, tid] = b.dataset.ht.split(':'); const e = S.exams.find(x => x.id === eid), x = e && e.topics.find(y => y.id === tid); if (!x) return; b.classList.add('on'); topicToggle(e, x); toast(T`+${5} poin`); setTimeout(render, 350); });
  const bal = $('#balNum'); if (bal) countUp(bal, S.balance);
  const ringV = $('.ring .val'); if (ringV) requestAnimationFrame(() => requestAnimationFrame(() => { ringV.style.strokeDashoffset = ringV.dataset.to; }));
  const hero = $('.hero');
  if (hero) hero.addEventListener('pointermove', e => { const r = hero.getBoundingClientRect(); hero.style.setProperty('--mx', (e.clientX - r.left) + 'px'); hero.style.setProperty('--my', (e.clientY - r.top) + 'px'); });
}
function home() {
  const nAg = homeAgenda().filter(a => a.at - Date.now() < 3 * DAY).length;
  $('#hTabsSlot').innerHTML = `<div class="seg full home-tabs" id="hTabs"><span class="nav-blob tab-blob" aria-hidden="true"></span>${HOME_TABS.map(([k, n, ic]) => `<button type="button" data-ht2="${k}" class="${k === HOME_TAB ? 'on' : ''}">${I(ic)}<span>${tx(n)}</span>${k === 'agenda' && nAg ? `<i class="tab-n">${nAg}</i>` : ''}</button>`).join('')}</div>`;
  view().innerHTML = `<div id="hBody">${homeBody(HOME_TAB)}</div>`;
  const tabs = $('#hTabs');
  placeBlob($('.tab-blob', tabs), $('button.on', tabs), true);
  $$('[data-ht2]', tabs).forEach(b => b.onclick = () => homeTab(b.dataset.ht2));
  homeBind();
}
addEventListener('resize', () => { const t = $('#hTabs'); if (t) placeBlob($('.tab-blob', t), $('button.on', t), true); });
function homeTab(t) {
  if (t === HOME_TAB) return;
  const order = HOME_TABS.map(x => x[0]), dir = order.indexOf(t) > order.indexOf(HOME_TAB) ? 1 : -1;
  HOME_TAB = t;
  try { localStorage.setItem('remindplus:hometab', t); } catch (e) {}
  const tabs = $('#hTabs');
  $$('button', tabs).forEach(b => b.classList.toggle('on', b.dataset.ht2 === t));
  placeBlob($('.tab-blob', tabs), $('button.on', tabs));
  const body = $('#hBody');
  alerts();
  ENTER = true;
  body.innerHTML = homeBody(t);
  homeBind();
  ENTER = false;
  if (motionOn()) {
    body.animate([{ opacity: 0, transform: `translateX(${dir * 36}px)`, filter: 'blur(8px)' }, { opacity: 1, transform: 'none', filter: 'blur(0)' }], { duration: SP_SOFT.d, easing: SP_SOFT.e });
    $$('#hBody > *', view()).slice(0, 6).forEach((el, i) => el.animate([{ opacity: 0, transform: `translateY(14px)` }, { opacity: 1, transform: 'none' }], { duration: SP.d, delay: 30 + i * 40, easing: SP.e, fill: 'backwards' }));
  }
}
function logItem(l) {
  const ic = { tugas: 'checks', belajar: 'book', reward: 'gift', ujian: 'cap', kas: 'wallet', ingat: 'bell', koreksi: 'pencil', freeze: 'flame' }[l.kind] || 'spark';
  const tone = l.p > 0 ? 't-mint' : 't-danger';
  return `<div class="item"><div class="lead ${tone}">${I(ic)}</div><div class="body"><div class="ttl">${esc(logWhat(l.what))}</div><div class="faint small">${new Date(l.t).toLocaleString(LOC, { dateStyle: 'medium', timeStyle: 'short' })}</div></div><span class="pts num ${l.p > 0 ? 'plus' : 'minus'}">${l.p > 0 ? '+' : ''}${fmt(l.p)}</span></div>`;
}

/* ---------- Tugas ---------- */
let TF = 'aktif';
function tugas() {
  const nw = Date.now();
  const open = S.tasks.filter(t => !t.done).sort((a, b) => (dlMs(a) ?? 9e15) - (dlMs(b) ?? 9e15));
  const done = S.tasks.filter(t => t.done).slice(0, 30);
  const list = TF === 'aktif' ? open : done;
  view().innerHTML = `
  <section class="card">
    <h2>Tambah tugas</h2><p class="sub">Tentukan sendiri tingkat kesulitannya. Makin sulit, makin banyak poin.</p>
    <div class="form-row">
      <label class="field grow2"><span>Nama tugas</span><input class="input" id="tn" placeholder="Contoh: Laporan praktikum biologi"></label>
      <label class="field"><span>Kesulitan</span><select class="input" id="td">${S.diff.map((d, i) => `<option value="${i}">${T`${esc(tx(d.n))} · ${d.p} poin`}</option>`).join('')}</select></label>
      <label class="field"><span>Deadline (opsional)</span><input class="input" id="tdl" type="datetime-local" data-ph="Tanpa deadline"></label>
      <button class="btn grad" id="ta">${I('plus')}Tambah</button>
    </div>
    ${S.remind.latePct ? `<p class="faint small" style="margin:12px 0 0">${T`Tugas yang selesai lewat deadline hanya mendapat ${100 - S.remind.latePct}% poin.`}</p>` : ''}
  </section>
  <div class="sec-title"><div class="seg" id="tf"><button data-f="aktif" class="${TF === 'aktif' ? 'on' : ''}">${T`Aktif · ${open.length}`}</button><button data-f="selesai" class="${TF === 'selesai' ? 'on' : ''}">Selesai</button></div></div>
  <div class="list">${list.length ? list.map(t => {
    const d = dlMs(t), late = d && d < nw;
    const p = !t.done && late && S.remind.latePct ? Math.round(t.p * (1 - S.remind.latePct / 100)) : (t.done ? (t.got ?? t.p) : t.p);
    const rAt = d ? Math.max(nw + 6e4, d - S.remind.taskH * 36e5) : 0;
    return `<div class="item ${t.done ? 'done' : ''}" data-id="${t.id}">
      <button class="check ${t.done ? 'on' : ''}" data-done="${t.id}" aria-label="Tandai selesai" ${t.done ? 'disabled' : ''}>${I('check')}</button>
      <div class="body"><div class="ttl">${esc(t.n)}</div>
        <div class="meta"><span class="chip brand">${esc(t.d)}</span>${t.done ? (t.late ? '<span class="chip danger">Terlambat</span>' : '<span class="chip mint">Selesai</span>') : (d ? dueChip(d) + `<span class="faint small">${fdt(d)}</span>` : '<span class="faint small">Tanpa deadline</span>')}</div></div>
      <span class="pts num plus">+${p}</span>
      ${t.done ? `<div class="acts"><button class="icon-btn sm danger" data-del="${t.id}" aria-label="Hapus">${I('trash')}</button></div>` : `<div class="acts">
        ${d && !late ? alarmBtn(rAt, T`Deadline: ${t.n}`) + calBtn('⏰ ' + T`Deadline: ${t.n}`, rAt, rAt + 18e5, T`Tugas "${t.n}" jatuh tempo ${fdt(d)}.`) : ''}
        <button class="btn ghost sm" data-edl="${t.id}">${I('cal')}${d ? 'Ubah' : 'Deadline'}</button>
        <button class="icon-btn sm danger" data-del="${t.id}" aria-label="Hapus">${I('trash')}</button></div>`}
    </div>`;
  }).join('') : TF === 'aktif' ? emptyBox('checks', 'Belum ada tugas aktif', 'Tambahkan tugas di atas, lalu centang saat selesai.') : emptyBox('trophy', 'Belum ada yang selesai', 'Tugas yang dicentang akan muncul di sini.')}</div>`;
  const addT = () => {
    const n = $('#tn').value.trim(); if (!n) { $('#tn').focus(); return; }
    const d = S.diff[$('#td').value], dl = $('#tdl').value || '';
    S.tasks.unshift({ id: uid(), n, d: d.n, p: d.p, done: false, dl, c: Date.now() });
    persist(); TF = 'aktif'; render();
    toast(dl ? T`Tugas ditambah · pengingat ${S.remind.taskH} jam sebelum deadline` : tx('Tugas ditambah'));
  };
  $('#ta').onclick = addT; $('#tn').onkeydown = e => { if (e.key === 'Enter') addT(); };
  $$('#tf button').forEach(b => b.onclick = () => { TF = b.dataset.f; render(); });
  $$('[data-done]', view()).forEach(b => b.onclick = () => {
    const r = b.getBoundingClientRect(), id = b.dataset.done;
    if (!motionOn()) { completeTask(id); return; }
    b.classList.add('on', 'pop'); b.disabled = true;
    setTimeout(() => { const p = completeTask(id); if (p) floatPoints(r.left + r.width / 2, r.top - 6, '+' + p); }, 300);
  });
  $$('[data-del]', view()).forEach(b => b.onclick = async () => {
    if (!await ask('Hapus tugas?', 'Tugas ini akan dihapus. Poin yang sudah didapat tidak berubah.', 'Hapus', 'danger solid')) return;
    S.tasks = S.tasks.filter(x => x.id !== b.dataset.del); persist(); render();
  });
  $$('[data-edl]', view()).forEach(b => b.onclick = () => {
    const t = S.tasks.find(x => x.id === b.dataset.edl), item = b.closest('.item');
    if ($('.inline-edit', item)) return;
    const box = document.createElement('div'); box.className = 'inline-edit';
    box.innerHTML = `<input class="input" type="datetime-local" value="${esc(t.dl || '')}"><button class="btn sm">Simpan</button>${t.dl ? '<button class="btn ghost sm">Hapus deadline</button>' : ''}`;
    item.style.flexWrap = 'wrap'; item.appendChild(box);
    const [inp, sv, rm] = $$('input,button', box);
    inp.dataset.ph = 'Pilih tanggal & jam'; enhance(box); setTimeout(() => inp._btn && inp._btn.click(), 60);
    sv.onclick = () => { t.dl = inp.value || ''; t.c = Date.now(); persist(); render(); toast('Deadline disimpan'); };
    if (rm) rm.onclick = () => { t.dl = ''; persist(); render(); toast('Deadline dihapus'); };
  });
}
function completeTask(id) {
  const t = S.tasks.find(x => x.id === id); if (!t || t.done) return;
  const d = dlMs(t), late = !!(d && Date.now() > d);
  let p = t.p; if (late && S.remind.latePct) p = Math.round(p * (1 - S.remind.latePct / 100));
  t.done = true; t.at = nowIso(); t.late = late; t.got = p;
  const logId = add(p, 'Tugas: ' + t.n + (late ? ' (terlambat)' : ''), 'tugas');
  S.tasks = [...S.tasks.filter(x => !x.done), ...S.tasks.filter(x => x.done).sort((a, b) => (b.at || '').localeCompare(a.at || ''))].slice(0, 400);
  persist(); render();
  toast(late && S.remind.latePct ? T`+${p} poin (dipotong karena terlambat)` : T`+${p} poin`, {
    label: 'Batalkan', fn: () => { const x = S.tasks.find(y => y.id === id); if (x) { x.done = false; delete x.at; delete x.late; delete x.got; } undoLog(logId); persist(); render(); toast('Dibatalkan'); }
  });
  return p;
}

/* ---------- Ujian ---------- */
let EXT = 'ujian';
function ujian() {
  const tabs = `<div class="sec-title" style="margin-top:0"><div class="seg" id="exTab"><button data-t="ujian" class="${EXT === 'ujian' ? 'on' : ''}">${I('cap')}Ujian</button><button data-t="nilai" class="${EXT === 'nilai' ? 'on' : ''}">${I('trophy')}${tx('Nilai')}</button></div></div>`;
  const bindTabs = () => $$('#exTab button', view()).forEach(b => b.onclick = () => { if (EXT === b.dataset.t) return; EXT = b.dataset.t; ENTER = true; render(); });
  if (EXT === 'nilai') { view().innerHTML = tabs + gradesView(); bindTabs(); gradesBind(view()); return; }
  const now = Date.now();
  const up = S.exams.filter(e => !e.done).sort((a, b) => examAt(a) - examAt(b));
  const past = S.exams.filter(e => e.done).sort((a, b) => examAt(b) - examAt(a)).slice(0, 20);
  const tm = new Date(now + DAY);
  const tv = tm.getFullYear() + '-' + String(tm.getMonth() + 1).padStart(2, '0') + '-' + String(tm.getDate()).padStart(2, '0');
  view().innerHTML = tabs + `
  <section class="card">
    <h2>Tambah jadwal ujian</h2><p class="sub">${T`remind+ mengingatkan Anda belajar malam sebelumnya, jam <b>${esc(hhmm(S.remind.exam))}</b>. Bonus <b>+${S.remind.examBonus} poin</b> kalau sudah belajar.`}</p>
    <div class="form-row">
      <label class="field grow2"><span>Mata pelajaran / materi</span><input class="input" id="em" data-suggest autocomplete="off" placeholder="Contoh: Matematika – Trigonometri"></label>
      <label class="field"><span>Tanggal</span><input class="input" id="et" type="date" value="${tv}"></label>
      <label class="field"><span>Jam mulai</span><input class="input" id="ej" type="time" value="07:30"></label>
    </div>
    <div class="tt-from" id="exTT" hidden></div>
    <div class="form-row" style="margin-top:12px">
      <label class="field grow2"><span>Catatan (opsional)</span><input class="input" id="en" placeholder="Contoh: bab 4–6, bawa kalkulator"></label>
      <button class="btn grad" id="ea">${I('plus')}Tambah ujian</button>
    </div>
  </section>
  <div class="sec-title"><h3>Ujian mendatang <span class="count">${up.length}</span></h3></div>
  <div class="list">${up.length ? up.map(e => {
    const at = examAt(e), nt = examNight(e), passed = at < now;
    return `<div class="item"><div class="lead t-warn">${I('cap')}</div>
      <div class="body"><div class="ttl">${esc(e.mapel)}</div>
        <div class="faint small" style="margin-top:2px">${fd(at)} · ${esc(e.jam)}${e.catatan ? ' · ' + esc(e.catatan) : ''}</div>
        <div class="meta">${!passed && examCount(e) ? `<span class="chip warn">${examCount(e)}</span>` : ''}${e.topics && e.topics.length ? `<span class="chip ${e.topics.every(x => x.done) ? 'mint' : ''}">${I('book')}${T`${e.topics.filter(x => x.done).length}/${e.topics.length} topik`}</span>` : ''}${passed ? '<span class="chip">Sudah lewat</span>' : dueChip(at)}${e.studied ? `<span class="chip mint">${I('check')}Sudah belajar</span>` : `<span class="chip">${I('bell')}${T`Belajar ${fdt(nt)}`}</span>`}</div></div>
      <div class="acts">
        ${!passed ? alarmBtn(nt, T`Belajar ujian ${e.mapel}`) : ''}
        ${!passed && nt > now ? calBtn('📚 ' + T`Belajar untuk ujian ${e.mapel}`, nt, nt + 2 * 36e5, T`Ujian ${e.mapel} ${fdt(at)}` + (e.catatan ? '. ' + e.catatan : '')) : ''}
        ${!passed ? `<button class="btn soft sm" data-epl="${e.id}">${I('book')}${tx('Rencana')}</button>` : ''}
        ${!e.studied && !passed ? `<button class="btn mint sm" data-esd="${e.id}">${I('check')}Sudah belajar</button>` : ''}
        ${passed ? `<button class="btn mint sm" data-edn="${e.id}">${I('check')}Selesai</button>` : ''}
        <button class="icon-btn sm" data-ett="${e.tgl}" title="Lihat di jadwal" aria-label="Lihat di jadwal">${I('cal')}</button>
        <button class="icon-btn sm danger" data-edel="${e.id}" aria-label="Hapus">${I('trash')}</button>
      </div></div>`;
  }).join('') : emptyBox('cap', 'Belum ada jadwal ujian', 'Tambahkan ujian agar remind+ bisa mengingatkan Anda belajar.')}</div>
  ${past.length ? `<div class="sec-title"><h3>Selesai</h3></div><div class="list">${past.map(e => `
    <div class="item done"><div class="lead t-mint">${I('check')}</div><div class="body"><div class="ttl">${esc(e.mapel)}</div><div class="faint small">${fd(examAt(e))}</div></div>
    ${e.studied ? `<span class="chip mint">Belajar ✓</span>` : ''}${gradeSubjFor(e.mapel) ? `<button class="btn ghost sm" data-egr="${e.id}">${I('trophy')}${tx('Isi nilai')}</button>` : ''}<button class="icon-btn sm danger" data-edel="${e.id}" aria-label="Hapus">${I('trash')}</button></div>`).join('')}</div>` : ''}`;
  bindTabs();
  $$('[data-epl]', view()).forEach(b => b.onclick = () => planModal(S.exams.find(x => x.id === b.dataset.epl)));
  $$('[data-egr]', view()).forEach(b => b.onclick = () => { const e = S.exams.find(x => x.id === b.dataset.egr), sj = gradeSubjFor(e.mapel); gradeModal({ s: sj && sj.id, n: e.mapel, d: e.tgl }); });
  const addE = () => {
    const m = $('#em').value.trim(), t = $('#et').value, j = $('#ej').value || '07:00';
    if (!m) { $('#em').focus(); return; } if (!t) { $('#et').focus(); return; }
    const e = { id: uid(), mapel: m, tgl: t, jam: j, catatan: $('#en').value.trim(), done: false, studied: false, c: Date.now() };
    S.exams.push(e); persist(); render();
    toast(examNight(e) > Date.now() ? T`Ujian ditambah · pengingat ${fdt(examNight(e))}` : tx('Ujian ditambah'));
  };
  $('#ea').onclick = addE; $('#em').onkeydown = e => { if (e.key === 'Enter') addE(); };
  /* Pilih langsung dari jadwal pelajaran di tanggal itu */
  const fillTT = () => {
    const d = $('#et').value, box = $('#exTT');
    const ls = ttHas(d) ? ttSlots(S.tt[d]).filter(x => x.it.k !== 'b') : [];
    box.hidden = !ls.length;
    box.innerHTML = ls.length ? `<span class="faint small">${tx('Dari jadwal:')}</span>` + ls.map(x => `<button type="button" data-n="${esc(subjName(x.it.s))}" data-j="${rawMin(x.a)}" style="--h:${subjHue(x.it.s)}">${esc(subjName(x.it.s))}<small>${fromMin(x.a)}</small></button>`).join('') : '';
    $$('button', box).forEach(b => b.onclick = () => {
      $('#em').value = b.dataset.n; setVal($('#ej'), b.dataset.j);
      $$('button', box).forEach(x => x.classList.toggle('on', x === b));
      if (motionOn()) b.animate([{ transform: 'scale(.9)' }, { transform: 'scale(1)' }], { duration: SP.d, easing: SP.e });
    });
  };
  $('#et').addEventListener('change', fillTT); fillTT();
  $$('[data-ett]', view()).forEach(b => b.onclick = () => { TTD = b.dataset.ett; go('jadwal'); });
  $$('[data-esd]', view()).forEach(b => b.onclick = () => examStudied(b.dataset.esd));
  $$('[data-edn]', view()).forEach(b => b.onclick = () => { const e = S.exams.find(x => x.id === b.dataset.edn); e.done = true; persist(); render(); });
  $$('[data-edel]', view()).forEach(b => b.onclick = async () => {
    if (!await ask('Hapus jadwal ujian?', 'Pengingat untuk ujian ini juga dihapus.', 'Hapus', 'danger solid')) return;
    S.exams = S.exams.filter(x => x.id !== b.dataset.edel); persist(); render();
  });
}
function examStudied(id) {
  const e = S.exams.find(x => x.id === id); if (!e || e.studied) return;
  e.studied = true;
  add(S.remind.examBonus, 'Bonus belajar sebelum ujian: ' + e.mapel, 'ujian');
  render();
  toast(T`+${S.remind.examBonus} poin. Semoga lancar ujiannya!`);
}

/* ---------- Uang kas ---------- */
const HARI = LANG === 'en' ? ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'] : ['Minggu', 'Senin', 'Selasa', 'Rabu', 'Kamis', 'Jumat', 'Sabtu'];
const BYDAY = ['SU', 'MO', 'TU', 'WE', 'TH', 'FR', 'SA'];
const p2 = n => String(n).padStart(2, '0');
const ymd = d => d.getFullYear() + '-' + p2(d.getMonth() + 1) + '-' + p2(d.getDate());
const ymdMs = s => new Date(s + 'T00:00').getTime();
/* Tanggal-tanggal jatuh tempo kas antara dua waktu (inklusif per hari) */
function kasDue(k, fromMs, toMs) {
  const out = [], d = new Date(sod(Math.max(fromMs, ymdMs(k.start)))), end = sod(toMs);
  let g = 0;
  while (d.getTime() <= end && g++ < 900) {
    const dow = d.getDay(), dt = d.getDate(), dim = new Date(d.getFullYear(), d.getMonth() + 1, 0).getDate();
    if (((k.f === 'w' && dow === k.dow) || (k.f === 's' && dow >= 1 && dow <= 5) || (k.f === 'm' && dt === Math.min(k.dom, dim))) && !vacOf(ymd(d))) out.push(ymd(d));
    d.setDate(d.getDate() + 1);
  }
  return out;
}
const kasAt = (k, date) => new Date(date + 'T' + (k.jam || '06:30')).getTime();
const kasUnpaid = k => kasDue(k, Date.now() - 180 * DAY, Date.now()).filter(x => !k.paid.includes(x));
const kasNext = k => kasDue(k, Date.now() + DAY, Date.now() + 40 * DAY).find(x => !k.paid.includes(x));
const kasSched = k => k.f === 'w' ? T`Setiap ${HARI[k.dow]}` : k.f === 's' ? tx('Setiap hari sekolah (Sen–Jum)') : T`Setiap tanggal ${k.dom}`;
const kasRule = k => k.f === 'w' ? 'RRULE:FREQ=WEEKLY;BYDAY=' + BYDAY[k.dow] : k.f === 's' ? 'RRULE:FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR' : 'RRULE:FREQ=MONTHLY;BYMONTHDAY=' + k.dom;

function kasForm(k) {
  k = k || { n: tx('Uang kas kelas'), amt: 5000, f: 'w', dow: 1, dom: 1, jam: '06:30', bonus: 5, h1: true };
  return `
    <div class="stack">
      <div class="form-row">
        <label class="field grow2"><span>Nama</span><input class="input" id="kn" value="${esc(k.n)}" placeholder="Uang kas kelas"></label>
        <label class="field"><span>Nominal (Rp)</span><input class="input" id="ka2" type="number" inputmode="numeric" min="0" value="${k.amt}"></label>
      </div>
      <div class="form-row">
        <label class="field"><span>Jadwal bayar</span><select class="input" id="kf">
          <option value="w" ${k.f === 'w' ? 'selected' : ''}>Mingguan</option>
          <option value="s" ${k.f === 's' ? 'selected' : ''}>Harian (hari sekolah)</option>
          <option value="m" ${k.f === 'm' ? 'selected' : ''}>Bulanan</option></select></label>
        <label class="field" id="kdowW"><span>Hari bayar</span><select class="input" id="kdow">${HARI.map((h, i) => `<option value="${i}" ${k.dow === i ? 'selected' : ''}>${h}</option>`).join('')}</select></label>
        <label class="field" id="kdomW"><span>Tanggal bayar</span><select class="input" id="kdom">${Array.from({ length: 31 }, (_, i) => `<option value="${i + 1}" ${k.dom === i + 1 ? 'selected' : ''}>${i + 1}</option>`).join('')}</select></label>
        <label class="field"><span>Jam pengingat</span><input class="input" id="kj" type="time" value="${esc(k.jam)}"></label>
      </div>
      <div class="form-row">
        <label class="field"><span>Bonus poin bayar tepat waktu</span><input class="input" id="kb" type="number" inputmode="numeric" min="0" value="${k.bonus}"></label>
        <label class="switch" style="flex:1 1 220px;min-height:48px"><input type="checkbox" id="kh1" ${k.h1 ? 'checked' : ''}>Ingatkan juga malam sebelumnya</label>
      </div>
    </div>`;
}
function kasFormBind(root) {
  const f = $('#kf', root), sync = () => { $('#kdowW', root).hidden = f.value !== 'w'; $('#kdomW', root).hidden = f.value !== 'm'; };
  f.onchange = sync; sync();
}
function kasRead(root) {
  const n = $('#kn', root).value.trim(), amt = Math.max(0, Math.round(Number($('#ka2', root).value) || 0));
  if (!n) { $('#kn', root).focus(); toast('Isi nama kas'); return null; }
  if (!amt) { $('#ka2', root).focus(); toast('Isi nominal'); return null; }
  return { n, amt, f: $('#kf', root).value, dow: Number($('#kdow', root).value), dom: Number($('#kdom', root).value), jam: $('#kj', root).value || '06:30', bonus: Math.max(0, Math.round(Number($('#kb', root).value) || 0)), h1: $('#kh1', root).checked };
}

function kas() {
  const now = Date.now();
  const mStart = new Date(); mStart.setDate(1); mStart.setHours(0, 0, 0, 0);
  const paidMonth = S.kasPay.filter(p => Date.parse(p.t) >= mStart.getTime()).reduce((a, b) => a + b.amt, 0);
  const owed = S.kas.reduce((a, k) => a + kasUnpaid(k).length * k.amt, 0);
  view().innerHTML = `
  <div class="grid g3" style="margin-bottom:16px">
    <div class="card stat"><div class="ico t-mint">${I('check')}</div><div class="v num">${rp(paidMonth)}</div><div class="l">Dibayar bulan ini</div></div>
    <div class="card stat"><div class="ico ${owed ? 't-danger' : 't-brand'}">${I('wallet')}</div><div class="v num ${owed ? 'minus' : ''}">${rp(owed)}</div><div class="l">Tunggakan</div></div>
    <div class="card stat"><div class="ico t-warn">${I('flame')}</div><div class="v num">${S.kasPay.filter(p => p.ontime).length}×</div><div class="l">Bayar tepat waktu</div></div>
  </div>
  <section class="card">
    <h2>Tambah pengingat kas</h2><p class="sub">${T`remind+ mengingatkan di hari bayar, dan bisa juga malam sebelumnya jam ${esc(hhmm(S.remind.exam))}.`}</p>
    <div id="kform">${kasForm()}</div>
    <div style="margin-top:14px"><button class="btn grad" id="kadd">${I('plus')}Tambah</button></div>
  </section>
  <div class="sec-title"><h3>Daftar kas <span class="count">${S.kas.length}</span></h3></div>
  <div class="list">${S.kas.length ? S.kas.map(k => {
    const un = kasUnpaid(k), today = ymd(new Date()), nx = kasNext(k);
    const dueToday = un.includes(today);
    const late = un.filter(x => x !== today);
    const nextDate = dueToday ? today : nx;
    const rAt = nextDate ? kasAt(k, nextDate) : 0;
    const hist = S.kasPay.filter(p => p.kasId === k.id).slice(0, 4);
    let st;
    if (late.length) st = `<span class="chip danger">${I('warn')}${T`Nunggak ${late.length}× · ${rp(late.length * k.amt)}`}</span>`;
    else if (dueToday) st = `<span class="chip warn">${I('clock')}Bayar hari ini</span>`;
    else st = `<span class="chip mint">${I('check')}Lunas</span>`;
    return `<div class="item" style="flex-wrap:wrap">
      <div class="lead ${late.length ? 't-danger' : dueToday ? 't-warn' : 't-mint'}">${I('wallet')}</div>
      <div class="body"><div class="ttl">${esc(k.n)} · ${rp(k.amt)}</div>
        <div class="faint small" style="margin-top:2px">${kasSched(k)} · ${T`pengingat ${esc(hhmm(k.jam))}`}${k.bonus ? ' · ' + T`bonus +${k.bonus} poin tepat waktu` : ''}</div>
        <div class="meta">${st}${!dueToday && !late.length && nx ? `<span class="faint small">${T`Berikutnya ${fd(ymdMs(nx))}`}</span>` : ''}</div>
        ${hist.length ? `<div class="faint small" style="margin-top:6px">${tx('Terakhir bayar:')} ${hist.map(h => new Date(ymdMs(h.date)).toLocaleDateString(LOC, { day: 'numeric', month: 'short' })).join(', ')}</div>` : ''}</div>
      <div class="acts">
        ${un.length > 1 ? `<button class="btn mint sm" data-kpall="${k.id}">${I('check')}${T`Bayar semua ${rp(un.length * k.amt)}`}</button>` : ''}
        ${un.length ? `<button class="btn ${un.length > 1 ? 'ghost' : 'mint'} sm" data-kp="${k.id}">${I('check')}${un.length > 1 ? 'Bayar 1' : 'Sudah bayar'}</button>` : `<button class="btn ghost sm" data-kp="${k.id}">Bayar duluan</button>`}
        ${rAt ? alarmBtn(rAt, T`Bayar ${k.n}`, kasRule(k)) : ''}
        ${calBtn('💰 ' + T`Bayar ${k.n}` + ' ' + rp(k.amt), kasAt(k, nextDate || nx || today), kasAt(k, nextDate || nx || today) + 9e5, k.n + ' ' + rp(k.amt) + ' — ' + kasSched(k), kasRule(k))}
        <button class="icon-btn sm" data-ke="${k.id}" aria-label="Ubah">${I('pencil')}</button>
        <button class="icon-btn sm danger" data-kd="${k.id}" aria-label="Hapus">${I('trash')}</button>
      </div></div>`;
  }).join('') : emptyBox('wallet', 'Belum ada pengingat kas', 'Tambahkan uang kas kelas atau iuran rutin lainnya.')}</div>`;
  kasFormBind($('#kform'));
  $('#kadd').onclick = () => {
    const d = kasRead($('#kform')); if (!d) return;
    S.kas.push(Object.assign({ id: uid(), paid: [], start: ymd(new Date()), c: Date.now() }, d));
    persist(); render(); toast(T`Pengingat kas ditambah · ${kasSched(d)}`);
  };
  $$('[data-kp]', view()).forEach(b => b.onclick = () => payKas(b.dataset.kp, false));
  $$('[data-kpall]', view()).forEach(b => b.onclick = () => payKas(b.dataset.kpall, true));
  $$('[data-kd]', view()).forEach(b => b.onclick = async () => {
    if (!await ask('Hapus pengingat kas?', 'Riwayat pembayarannya tetap tersimpan di Riwayat.', 'Hapus', 'danger solid')) return;
    S.kas = S.kas.filter(x => x.id !== b.dataset.kd); persist(); render();
  });
  $$('[data-ke]', view()).forEach(b => b.onclick = async () => {
    const k = S.kas.find(x => x.id === b.dataset.ke); if (!k) return;
    const p = modal({ wide: true, title: 'Ubah pengingat kas', html: '<div id="kedit">' + kasForm(k) + '</div>', actions: [{ label: 'Batal', cls: 'ghost', value: null }, { label: 'Simpan', cls: 'grad', validate: m => !!kasRead($('#kedit', m)), get: m => kasRead($('#kedit', m)) }] });
    kasFormBind($('#kedit'));
    const d = await p; if (!d) return;
    Object.assign(k, d, { c: Date.now() }); persist(); render(); toast('Pengingat kas diperbarui');
  });
}
function payKas(id, all) {
  const k = S.kas.find(x => x.id === id); if (!k) return;
  const un = kasUnpaid(k);
  const dates = un.length ? (all ? un : [un[0]]) : [kasNext(k)].filter(Boolean);
  if (!dates.length) return;
  const today = sod(Date.now()), logIds = [], payIds = [];
  let bonus = 0;
  dates.forEach(date => {
    const ontime = ymdMs(date) >= today;
    k.paid.push(date);
    const pid = uid(); payIds.push(pid);
    S.kasPay.unshift({ id: pid, kasId: k.id, n: k.n, date, amt: k.amt, t: nowIso(), ontime });
    if (ontime && k.bonus) bonus += k.bonus;
  });
  if (k.paid.length > 400) k.paid = k.paid.slice(-400);
  if (S.kasPay.length > 500) S.kasPay.length = 500;
  const total = dates.length * k.amt;
  if (bonus) logIds.push(add(bonus, 'Bayar ' + k.n + ' tepat waktu (' + rp(total) + ')', 'kas'));
  else persist();
  render();
  toast(T`Tercatat lunas ${rp(total)}` + (bonus ? ' · ' + T`+${bonus} poin` : ''), {
    label: 'Batalkan', fn: () => {
      k.paid = k.paid.filter(x => !dates.includes(x));
      S.kasPay = S.kasPay.filter(p => !payIds.includes(p.id));
      logIds.forEach(undoLog); persist(); render(); toast('Dibatalkan');
    }
  });
}

/* ---------- Pengingat non-akademik (hanya notifikasi, tanpa alarm) ---------- */
const REM_CAT = {
  sekolah: { n: 'Sekolah', sub: 'Non-akademik', ic: 'backpack', tone: 't-brand', chip: 'brand' },
  pribadi: { n: 'Pribadi', sub: 'Di luar sekolah', ic: 'heart', tone: 't-mint', chip: 'mint' },
  acara: { n: 'Acara sekolah', sub: 'Upacara, lomba, rapat', ic: 'flag', tone: 't-warn', chip: 'warn' }
};
const REM_TPL = {
  sekolah: [
    ['Bawa baju olahraga', { rep: 'weekly', days: [1], jam: '06:00', lead: 'eve' }],
    ['Piket kelas', { rep: 'weekly', days: [2], jam: '06:30', lead: 'eve' }],
    ['Ekskul', { rep: 'weekly', days: [5], jam: '14:00', lead: 60 }],
    ['Rapat OSIS', { rep: 'once', jam: '13:00', lead: 60 }],
    ['Bawa bekal', { rep: 'weekly', days: [1, 2, 3, 4, 5], jam: '06:00', lead: 0 }],
    ['Kembalikan buku perpustakaan', { rep: 'once', jam: '07:00', lead: 'eve' }],
    ['Kumpulkan surat izin / formulir', { rep: 'once', jam: '07:00', lead: 'eve' }],
    ['Pakai seragam batik', { rep: 'weekly', days: [4], jam: '05:45', lead: 'eve' }]
  ],
  pribadi: [
    ['Ulang tahun teman', { rep: 'yearly', jam: '08:00', lead: 'eve' }],
    ['Les / kursus', { rep: 'weekly', days: [3], jam: '16:00', lead: 60 }],
    ['Beli kuota internet', { rep: 'monthly', jam: '19:00', lead: 0 }],
    ['Olahraga', { rep: 'weekly', days: [6], jam: '07:00', lead: 15 }],
    ['Cuci sepatu', { rep: 'weekly', days: [6], jam: '09:00', lead: 0 }],
    ['Rapikan kamar', { rep: 'weekly', days: [0], jam: '09:00', lead: 0 }],
    ['Telepon keluarga', { rep: 'weekly', days: [0], jam: '19:00', lead: 0 }],
    ['Minum air putih', { rep: 'daily', jam: '10:00', lead: 0 }]
  ],
  acara: [
    ['Upacara bendera', { rep: 'once', jam: '07:00', lead: 'eve' }],
    ['Class meeting', { rep: 'once', jam: '07:30', lead: 'eve' }],
    ['Pentas seni', { rep: 'once', jam: '08:00', lead: 'eve' }],
    ['Study tour / field trip', { rep: 'once', jam: '06:30', lead: 'eve' }],
    ['Lomba', { rep: 'once', jam: '08:00', lead: 'eve' }],
    ['Rapat orang tua', { rep: 'once', jam: '09:00', lead: 'eve' }],
    ['Pembagian rapor', { rep: 'once', jam: '08:00', lead: 'eve' }],
    ['Peringatan hari besar', { rep: 'once', jam: '07:00', lead: 'eve' }],
    ['Libur sekolah', { rep: 'once', jam: '07:00', lead: 'eve' }]
  ]
};
const LEAD = { 0: 'Tepat waktu', 15: '15 menit sebelum', 60: '1 jam sebelum', eve: 'Malam sebelumnya', both: 'Malam sebelumnya + tepat waktu' };
const HARI_S = LANG === 'en' ? ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'] : ['Min', 'Sen', 'Sel', 'Rab', 'Kam', 'Jum', 'Sab'];
const REP_N = { once: 'Sekali', daily: 'Setiap hari', weekly: 'Mingguan', monthly: 'Bulanan', yearly: 'Tahunan' };

function remOcc(r, fromMs, toMs) {
  const from = sod(fromMs), to = sod(toMs);
  if (r.rep === 'once') { const t = ymdMs(r.date); return t >= from && t <= to ? [r.date] : []; }
  const out = [], base = r.date ? new Date(r.date + 'T00:00') : new Date(ymdMs(r.start));
  const d = new Date(Math.max(from, ymdMs(r.start), r.rep === 'monthly' && r.date ? ymdMs(r.date) : 0)); let g = 0;
  while (d.getTime() <= to && g++ < 800) {
    const dow = d.getDay(), dt = d.getDate(), mo = d.getMonth(), dim = new Date(d.getFullYear(), mo + 1, 0).getDate();
    const ok = r.rep === 'daily' || (r.rep === 'weekly' && (r.days || []).includes(dow)) ||
      (r.rep === 'monthly' && dt === Math.min(base.getDate(), dim)) ||
      (r.rep === 'yearly' && mo === base.getMonth() && dt === Math.min(base.getDate(), dim));
    if (ok && !(r.cat === 'sekolah' && vacOf(ymd(d)))) out.push(ymd(d));
    d.setDate(d.getDate() + 1);
  }
  return out;
}
const remAt = (r, date) => new Date(date + 'T' + (r.jam || '07:00')).getTime();
const remNext = r => remOcc(r, Date.now(), Date.now() + 370 * DAY).find(d => !r.done.includes(d));
function remTimes(r, date) {
  const at = remAt(r, date), ev = new Date(date + 'T00:00');
  ev.setDate(ev.getDate() - 1);
  const [h, m] = (S.remind.exam || '19:00').split(':'); ev.setHours(+h || 19, +m || 0, 0, 0);
  if (r.lead === 'eve') return [[ev.getTime(), 'eve']];
  if (r.lead === 'both') return [[ev.getTime(), 'eve'], [at, 'now']];
  return [[at - (Number(r.lead) || 0) * 6e4, Number(r.lead) ? 'pre' : 'now']];
}
function remSched(r) {
  const jam = hhmm(r.jam || '');
  if (r.rep === 'once') return (r.end && r.end > r.date ? fd(ymdMs(r.date)) + ' – ' + fd(ymdMs(r.end)) : fd(ymdMs(r.date))) + ' · ' + jam;
  if (r.rep === 'daily') return tx('Setiap hari') + ' · ' + jam;
  if (r.rep === 'weekly') {
    const ds = [...(r.days || [])].sort((a, b) => ((a + 6) % 7) - ((b + 6) % 7));
    if (ds.length === 7) return tx('Setiap hari') + ' · ' + jam;
    const txt = ds.join() === '1,2,3,4,5' ? tx('Sen–Jum') : ds.map(x => HARI_S[x]).join(', ');
    return T`Setiap ${txt}` + ' · ' + jam;
  }
  const b = new Date(r.date + 'T00:00');
  if (r.rep === 'monthly') return T`Tiap tanggal ${b.getDate()}` + ' · ' + jam;
  return tx('Tiap') + ' ' + b.toLocaleDateString(LOC, { day: 'numeric', month: 'long' }) + ' · ' + jam;
}
function remRule(r) {
  if (r.rep === 'daily') return 'RRULE:FREQ=DAILY';
  if (r.rep === 'weekly') return 'RRULE:FREQ=WEEKLY;BYDAY=' + (r.days || []).map(x => BYDAY[x]).join(',');
  if (r.rep === 'monthly') return 'RRULE:FREQ=MONTHLY;BYMONTHDAY=' + new Date(r.date + 'T00:00').getDate();
  if (r.rep === 'yearly') return 'RRULE:FREQ=YEARLY';
  return '';
}
const softCalBtn = (title, start, rrule, details) => IS_IOS
  ? `<button class="btn ghost sm" data-ics="${esc(JSON.stringify({ t: title, s: start, r: rrule || '' }))}">${I('calplus')}Kalender</button>`
  : calBtn('🔔 ' + title, start, start + 18e5, details, rrule);

function remForm(r) {
  r = r || { cat: RFORM_CAT, t: '', rep: 'once', days: [1], jam: '07:00', lead: 'eve', note: '', pts: 0, date: ymd(new Date(Date.now() + DAY)) };
  const dayOrder = [1, 2, 3, 4, 5, 6, 0];
  return `<div class="rform" data-cat="${r.cat}">
    <div class="cat-pick">${Object.entries(REM_CAT).map(([k, c]) => `<button type="button" data-cat="${k}" class="${r.cat === k ? 'on' : ''}"><span class="ico ${c.tone}">${I(c.ic)}</span><span>${c.n}<small>${c.sub}</small></span></button>`).join('')}</div>
    <div class="tpl"></div>
    <div class="stack">
      <div class="form-row">
        <label class="field grow2"><span>Judul</span><input class="input" data-f="t" value="${esc(r.t)}" placeholder="Contoh: Bawa baju olahraga"></label>
        <label class="field"><span>Ulangi</span><select class="input" data-f="rep">${Object.entries(REP_N).map(([k, n]) => `<option value="${k}" ${r.rep === k ? 'selected' : ''}>${n}</option>`).join('')}</select></label>
      </div>
      <div class="form-row">
        <label class="field" data-w="date"><span data-dl>Tanggal</span><input class="input" type="date" data-f="date" value="${esc(r.date || '')}"></label>
        <label class="field" data-w="end"><span>Sampai (opsional)</span><input class="input" type="date" data-f="end" data-ph="Satu hari" value="${esc(r.end || '')}"></label>
        <div class="field" data-w="days"><span>Hari</span><div class="dchips">${dayOrder.map(d => `<button type="button" data-d="${d}" class="${(r.days || []).includes(d) ? 'on' : ''}">${HARI_S[d]}</button>`).join('')}</div></div>
        <label class="field"><span>Jam</span><input class="input" type="time" data-f="jam" value="${esc(r.jam)}"></label>
        <label class="field"><span>Ingatkan</span><select class="input" data-f="lead">${Object.entries(LEAD).map(([k, n]) => `<option value="${k}" ${String(r.lead) === k ? 'selected' : ''}>${n}</option>`).join('')}</select></label>
      </div>
      <div class="form-row">
        <label class="field grow2"><span>Catatan (opsional)</span><input class="input" data-f="note" value="${esc(r.note || '')}" placeholder="Contoh: kaos olahraga + sepatu"></label>
        <label class="field"><span>Poin saat selesai (opsional)</span><input class="input" type="number" inputmode="numeric" min="0" data-f="pts" value="${r.pts || 0}"></label>
      </div>
    </div></div>`;
}
function remFormBind(root) {
  const f = $('.rform', root), q = k => $(`[data-f="${k}"]`, f);
  const sync = () => {
    const rep = q('rep').value;
    $('[data-w="date"]', f).hidden = rep === 'daily' || rep === 'weekly';
    $('[data-w="days"]', f).hidden = rep !== 'weekly';
    $('[data-w="end"]', f).hidden = rep !== 'once';
    $('[data-dl]', f).textContent = rep === 'monthly' ? 'Mulai (tanggal tiap bulan)' : rep === 'yearly' ? 'Tanggal (tiap tahun)' : 'Tanggal';
  };
  const tpl = () => {
    $('.tpl', f).innerHTML = REM_TPL[f.dataset.cat].map(([n], i) => `<button type="button" data-i="${i}">${esc(n)}</button>`).join('');
    $$('.tpl button', f).forEach(b => b.onclick = () => {
      const [n, o] = REM_TPL[f.dataset.cat][+b.dataset.i];
      q('t').value = tx(n); setVal(q('rep'), o.rep); setVal(q('jam'), o.jam); setVal(q('lead'), String(o.lead));
      if (o.days) $$('.dchips button', f).forEach(x => x.classList.toggle('on', o.days.includes(+x.dataset.d)));
      if (!q('date').value) setVal(q('date'), ymd(new Date(Date.now() + DAY)));
      sync();
      if (motionOn()) b.animate([{ transform: 'scale(.9)' }, { transform: 'scale(1)' }], { duration: SP.d, easing: SP.e });
    });
  };
  $$('.cat-pick button', f).forEach(b => b.onclick = () => {
    f.dataset.cat = b.dataset.cat; if (!root.closest || !root.closest('#modal')) RFORM_CAT = b.dataset.cat;
    $$('.cat-pick button', f).forEach(x => x.classList.toggle('on', x === b)); tpl();
    if (motionOn()) $$('.tpl button', f).forEach((x, i) => x.animate([{ opacity: 0, transform: 'translateY(6px)' }, { opacity: 1, transform: 'none' }], { duration: 300, delay: i * 25, easing: 'cubic-bezier(.2,.8,.2,1)', fill: 'backwards' }));
  });
  $$('.dchips button', f).forEach(b => b.onclick = () => b.classList.toggle('on'));
  q('rep').addEventListener('change', sync);
  tpl(); sync();
}
function remRead(root) {
  const f = $('.rform', root), q = k => $(`[data-f="${k}"]`, f);
  const t = q('t').value.trim(), rep = q('rep').value;
  const days = $$('.dchips button.on', f).map(b => +b.dataset.d);
  if (!t) { toast('Isi judul pengingat'); q('t').focus(); return null; }
  if (rep === 'weekly' && !days.length) { toast('Pilih minimal satu hari'); return null; }
  if ((rep === 'once' || rep === 'monthly' || rep === 'yearly') && !q('date').value) { toast('Pilih tanggal'); return null; }
  const lead = q('lead').value, end = rep === 'once' && q('end').value > q('date').value ? q('end').value : '';
  return { cat: f.dataset.cat, t, rep, days, end, date: q('date').value || ymd(new Date()), jam: q('jam').value || '07:00', lead: lead === 'eve' || lead === 'both' ? lead : Number(lead), note: q('note').value.trim(), pts: Math.max(0, Math.round(Number(q('pts').value) || 0)) };
}

let RCAT = 'semua', RFORM_CAT = 'sekolah';
function ingat() {
  const now = Date.now(), today = ymd(new Date());
  const list = S.rem.filter(r => RCAT === 'semua' || r.cat === RCAT);
  const groups = { today: [], missed: [], next: [], done: [] };
  list.forEach(r => {
    const tOcc = remOcc(r, now, now)[0];
    if (tOcc && !r.done.includes(tOcc)) groups.today.push({ r, d: tOcc });
    else if (r.rep === 'once' && r.date < today && !r.done.includes(r.date)) groups.missed.push({ r, d: r.date });
    else { const n = remNext(r); if (n) groups.next.push({ r, d: n }); else groups.done.push({ r, d: r.date }); }
  });
  groups.today.sort((a, b) => remAt(a.r, a.d) - remAt(b.r, b.d));
  groups.next.sort((a, b) => remAt(a.r, a.d) - remAt(b.r, b.d));
  const perm = ('Notification' in window) ? Notification.permission : 'unsupported';
  const item = ({ r, d }, kind) => {
    const c = REM_CAT[r.cat] || REM_CAT.sekolah, at = remAt(r, d), rule = remRule(r);
    const when = kind === 'today' ? `<span class="chip ${at < now ? 'warn' : 'brand'}">${I('clock')}${T`Hari ini ${hhmm(r.jam)}`}${at < now ? ' · ' + tx('lewat') : ''}</span>`
      : kind === 'missed' ? `<span class="chip danger">${I('warn')}Terlewat</span>`
        : kind === 'next' ? `<span class="chip">${I('cal')}${dayDiff(at) === 1 ? tx('Besok') : fd(at)} ${hhmm(r.jam)}</span>` : `<span class="chip mint">${I('check')}Selesai</span>`;
    return `<div class="item ${kind === 'done' ? 'done' : ''}" style="flex-wrap:wrap">
      <div class="lead ${c.tone}">${I(c.ic)}</div>
      <div class="body"><div class="ttl">${esc(r.t)}</div>
        <div class="faint small" style="margin-top:2px">${remSched(r)}${r.note ? ' · ' + esc(r.note) : ''}</div>
        <div class="meta"><span class="chip ${c.chip}">${c.n}</span>${when}<span class="chip">${I('bell')}${LEAD[r.lead]}</span>${r.pts ? `<span class="chip">${I('spark')}+${r.pts}</span>` : ''}</div></div>
      <div class="acts">
        ${kind === 'today' || kind === 'missed' ? `<button class="btn mint sm" data-rd="${r.id}" data-date="${d}">${I('check')}Selesai</button>` : ''}
        ${kind !== 'done' && kind !== 'missed' ? softCalBtn(r.t, rule ? remAt(r, remNext(r) || d) : at, rule, remSched(r) + (r.note ? '. ' + r.note : '')) : ''}
        <button class="icon-btn sm" data-re="${r.id}" aria-label="Ubah">${I('pencil')}</button>
        <button class="icon-btn sm danger" data-rx="${r.id}" aria-label="Hapus">${I('trash')}</button>
      </div></div>`;
  };
  const sec = (title, arr, kind) => arr.length ? `<div class="sec-title"><h3>${title} <span class="count">${arr.length}</span></h3></div><div class="list">${arr.map(x => item(x, kind)).join('')}</div>` : '';
  view().innerHTML = `
  ${perm === 'default' ? `<section class="card" style="margin-bottom:16px;display:flex;gap:14px;align-items:center;flex-wrap:wrap"><div class="lead t-brand" style="width:44px;height:44px;border-radius:13px;display:grid;place-items:center">${I('bell')}</div><div style="flex:1;min-width:200px"><b>Izinkan notifikasi</b><div class="muted small">Pengingat di menu ini muncul sebagai notifikasi biasa, tanpa sirene atau alarm.</div></div><button class="btn grad" id="rperm">${I('bell')}Izinkan</button></section>` : ''}
  <section class="card">
    <h2>Tambah pengingat</h2><p class="sub">${T`Untuk hal di luar pelajaran. Muncul sebagai <b>notifikasi biasa</b>, tanpa alarm. Pilih contoh di bawah atau tulis sendiri.`}</p>
    <div id="rform">${remForm()}</div>
    <div style="margin-top:14px"><button class="btn grad" id="radd">${I('plus')}Tambah pengingat</button></div>
  </section>
  <div class="sec-title"><div class="seg" id="rcat">${[['semua', 'Semua'], ['sekolah', 'Sekolah'], ['pribadi', 'Pribadi'], ['acara', 'Acara sekolah']].map(([k, n]) => `<button class="${RCAT === k ? 'on' : ''}" data-c="${k}">${tx(n)} · ${k === 'semua' ? S.rem.length : S.rem.filter(r => r.cat === k).length}</button>`).join('')}</div></div>
  ${list.length ? sec('Hari ini', groups.today, 'today') + sec('Terlewat', groups.missed, 'missed') + sec('Akan datang', groups.next, 'next') + sec('Selesai', groups.done.slice(0, 10), 'done')
      : emptyBox('bell', 'Belum ada pengingat', 'Tambahkan pengingat sekolah atau pribadi di atas.')}`;
  remFormBind($('#rform'));
  $('#radd').onclick = () => {
    const d = remRead($('#rform')); if (!d) return;
    S.rem.push(Object.assign({ id: uid(), done: [], start: ymd(new Date()), c: Date.now() }, d));
    persist(); RFORM_CAT = d.cat; render();
    const n = S.rem[S.rem.length - 1], nx = remNext(n);
    toast(nx ? T`Pengingat ditambah · ${dayDiff(remAt(n, nx)) === 0 ? tx('hari ini') : dayDiff(remAt(n, nx)) === 1 ? tx('besok') : fd(remAt(n, nx))} ${hhmm(n.jam)}` : tx('Pengingat ditambah'));
  };
  if ($('#rperm')) $('#rperm').onclick = async () => { try { await Notification.requestPermission(); } catch (e) {} if (Notification.permission === 'granted') { regPeriodic(); toast('Notifikasi aktif'); } render(); };
  $$('#rcat button').forEach(b => b.onclick = () => { RCAT = b.dataset.c; render(); });
  $$('[data-rd]', view()).forEach(b => b.onclick = () => remDone(b.dataset.rd, b.dataset.date));
  $$('[data-rx]', view()).forEach(b => b.onclick = async () => {
    if (!await ask('Hapus pengingat?', 'Pengingat ini dan jadwal berulangnya dihapus.', 'Hapus', 'danger solid')) return;
    S.rem = S.rem.filter(x => x.id !== b.dataset.rx); persist(); render();
  });
  $$('[data-re]', view()).forEach(b => b.onclick = async () => {
    const r = S.rem.find(x => x.id === b.dataset.re); if (!r) return;
    const p = modal({ wide: true, title: 'Ubah pengingat', html: '<div id="redit">' + remForm(r) + '</div>', actions: [{ label: 'Batal', cls: 'ghost', value: null }, { label: 'Simpan', cls: 'grad', validate: m => !!remRead($('#redit', m)), get: m => remRead($('#redit', m)) }] });
    remFormBind($('#redit'));
    const d = await p; if (!d) return;
    Object.assign(r, d, { c: Date.now() }); persist(); render(); toast('Pengingat diperbarui');
  });
}
function remDone(id, date) {
  const r = S.rem.find(x => x.id === id); if (!r || r.done.includes(date)) return;
  r.done.push(date); if (r.done.length > 300) r.done = r.done.slice(-300);
  const logId = r.pts ? add(r.pts, 'Pengingat: ' + r.t, 'ingat') : (persist(), null);
  render();
  toast((r.pts ? T`+${r.pts} poin` + ' · ' : '') + tx('Ditandai selesai'), {
    label: 'Batalkan', fn: () => { r.done = r.done.filter(x => x !== date); if (logId) undoLog(logId); persist(); render(); toast('Dibatalkan'); }
  });
}

/* ---------- Jadwal pelajaran (diisi per tanggal, karena jadwal berubah tiap minggu) ---------- */
const toMin = s => { const [h, m] = String(s || '07:00').split(':'); return (+h || 0) * 60 + (+m || 0); };
const fromMin = m => hhmm(p2(Math.floor(m / 60) % 24) + ':' + p2(m % 60));
const nowMin = () => { const d = new Date(); return d.getHours() * 60 + d.getMinutes(); };
const subjOf = id => S.subj.find(x => x.id === id);
const subjName = id => { const s = subjOf(id); return s ? s.n : tx('Mapel dihapus'); };
const subjHue = id => { const s = subjOf(id); return s ? s.h : 220; };
function ttSlots(day) {
  let m = toMin(day.start);
  return (day.items || []).map((it, i) => {
    const len = it.k === 'b' ? Math.max(0, Number(it.min) || 0) : Number(it.min) > 0 ? Number(it.min) : Math.max(1, Number(it.n) || 1) * S.ttMin;
    const r = { it, i, a: m, b: m + len }; m += len; return r;
  });
}
const ttHas = d => !!(S.tt[d] && S.tt[d].items && S.tt[d].items.length);
const exLabel = m => /^(ujian|exam)\b/i.test(m) ? m : T`Ujian ${m}`;
const rawMin = m => p2(Math.floor(m / 60) % 24) + ':' + p2(m % 60);
const ttExams = d => S.exams.filter(e => e.tgl === d && !e.done);
/* Ujian yang jamnya jatuh di dalam satu pelajaran ditempel ke pelajaran itu */
const ttExamFor = (d, sl) => {
  if (sl.it.k === 'b') return null;
  const names = ttHas(d) ? S.tt[d].items.filter(x => x.k !== 'b').map(x => subjName(x.s).toLowerCase()) : [];
  const me = subjName(sl.it.s).toLowerCase();
  return ttExams(d).find(e => {
    if (toMin(e.jam) < sl.a || toMin(e.jam) >= sl.b) return false;
    const n = String(e.mapel).toLowerCase();
    return n.includes(me) || !names.some(x => x !== me && n.includes(x));
  }) || null;
};
const ttDotCls = d => ttExams(d).length ? 'ex' : vacOf(d) ? 'vac' : ttHas(d) ? 'has' : '';
function ttDefaultDate() { const d = new Date(); if (d.getDay() === 0) d.setDate(d.getDate() + 1); return ymd(d); }
function weekOf(date) {
  const d = new Date(date + 'T00:00'); d.setDate(d.getDate() - (d.getDay() + 6) % 7);
  return Array.from({ length: 6 }, (_, i) => { const x = new Date(d); x.setDate(d.getDate() + i); return ymd(x); });
}
const addDays = (date, n) => { const d = new Date(date + 'T00:00'); d.setDate(d.getDate() + n); return ymd(d); };
function ttTouch(date) { const d = S.tt[date]; if (d) d.c = Date.now(); persist(); }
function ttPrune() { const lim = ymd(new Date(Date.now() - 200 * DAY)); for (const k in S.tt) if (k < lim || (!ttHas(k) && k !== TTD)) delete S.tt[k]; }
const subjDL = () => `<datalist id="subjDL">${S.subj.map(s => `<option value="${esc(s.n)}"></option>`).join('')}</datalist>`;

/* Halaman jadwal: strip minggu dengan sorotan cair, isi hari diganti tanpa memuat ulang halaman */
let TTD = null, TT_OPEN = -1;
const ttLive = (a, b) => TTD === ymd(new Date()) && nowMin() >= a && nowMin() < b;
function jadwal() {
  if (!TTD) TTD = ttDefaultDate();
  if (new Date(TTD + 'T00:00').getDay() === 0) TTD = addDays(TTD, 1);
  TT_OPEN = -1;
  ttPrune();
  view().innerHTML = `
  <section class="card tt-card">
    <div class="tt-top">
      <h2 id="ttMonth"></h2>
      <div class="tt-tools">
        <button class="icon-btn sm" id="ttShare" title="Bagikan jadwal" aria-label="Bagikan jadwal">${I('qr')}</button>
        <button class="icon-btn sm" id="ttSubj" title="Mata pelajaran & guru" aria-label="Mata pelajaran & guru">${I('book')}</button>
        <button class="icon-btn sm" id="ttSet" title="Pengaturan jadwal" aria-label="Pengaturan jadwal">${I('sliders')}</button>
      </div>
    </div>
    <div class="tt-week">
      <button class="icon-btn sm" data-wk="-7" aria-label="Minggu sebelumnya">${I('chevl')}</button>
      <div class="tt-days" id="ttDays"></div>
      <button class="icon-btn sm" data-wk="7" aria-label="Minggu berikutnya">${I('chevr')}</button>
    </div>
    <div class="tt-body" id="ttBody"></div>
  </section>`;
  ttWeek(0);
  ttDayDraw(0);
  $$('[data-wk]', view()).forEach(b => b.onclick = () => ttGo(addDays(TTD, +b.dataset.wk)));
  $('#ttSubj').onclick = subjModal;
  $('#ttShare').onclick = ttShareModal;
  $('#ttSet').onclick = ttSettingsModal;
  // geser ke kiri/kanan untuk pindah hari
  const body = $('#ttBody'); let sx = null, sy = 0;
  body.addEventListener('pointerdown', e => { if (e.pointerType !== 'mouse') { sx = e.clientX; sy = e.clientY; } }, { passive: true });
  body.addEventListener('pointerup', e => {
    if (sx === null) return; const dx = e.clientX - sx, dy = e.clientY - sy; sx = null;
    if (Math.abs(dx) > 70 && Math.abs(dy) < 45) ttStep(dx < 0 ? 1 : -1);
  }, { passive: true });
}
/* ================= Kalender bulanan ================= */
let CAL_M = null, CAL_SEL = null;
/* Semua agenda di satu tanggal */
function calItems(d) {
  const out = [], ms = ymdMs(d);
  const v = vacOf(d);
  if (v) out.push({ k: 'vac', ic: 'palm', tone: 't-mint', t: v.n, sub: tx('Libur'), go: () => { go('atur'); aturGo('libur'); } });
  S.exams.filter(e => e.tgl === d && !e.done).sort((a, b) => toMin(a.jam) - toMin(b.jam)).forEach(e => out.push({ k: 'ex', ic: 'cap', tone: 't-warn', t: exLabel(e.mapel), sub: hhmm(e.jam) + (e.catatan ? ' · ' + e.catatan : ''), go: () => go('ujian') }));
  S.rem.forEach(r => {
    if (!(r.cat === 'acara' || r.rep === 'once')) return;
    if (!remOcc(r, ms, ms).length) return;
    const c = REM_CAT[r.cat] || REM_CAT.sekolah;
    out.push({ k: r.cat === 'acara' ? 'ev' : 'rem', ic: c.ic, tone: c.tone, t: r.t, sub: hhmm(r.jam || '') + ' · ' + tx(c.n), go: () => go('ingat') });
  });
  S.tasks.filter(t => !t.done && t.dl && String(t.dl).slice(0, 10) === d).forEach(t => out.push({ k: 'task', ic: 'checks', tone: 't-brand', t: t.n, sub: tx('Deadline') + ' ' + hhmm(String(t.dl).slice(11, 16)), go: () => go('tugas') }));
  S.kas.forEach(k => { if (kasDue(k, ms, ms).length && !k.paid.includes(d)) out.push({ k: 'kas', ic: 'wallet', tone: 't-mint', t: k.n, sub: rp(k.amt), go: () => go('kas') }); });
  (S.cd || []).filter(c => c.d === d).forEach(c => out.push({ k: 'cd', ic: 'hourglass', tone: 't-danger', t: c.n, sub: tx('Hitung mundur'), go: async () => { if (await cdModal(c)) calDraw(0); } }));
  return out;
}
/* Minggu (baris) yang dibutuhkan untuk satu bulan, mulai Senin */
function calDays(ym) {
  const first = new Date(ym + '-01T00:00'), start = new Date(first);
  start.setDate(1 - (first.getDay() + 6) % 7);
  const last = new Date(first.getFullYear(), first.getMonth() + 1, 0);
  const days = [];
  for (const d = new Date(start); d <= last || days.length % 7; d.setDate(d.getDate() + 1)) days.push(ymd(d));
  return days;
}
const calShift = (ym, n) => { const d = new Date(ym + '-01T00:00'); d.setMonth(d.getMonth() + n); return ymd(d).slice(0, 7); };

function calHomeHtml() {
  if (!CAL_SEL) CAL_SEL = ymd(new Date());
  if (!CAL_M) CAL_M = CAL_SEL.slice(0, 7);
  const hd = [1, 2, 3, 4, 5, 6, 0].map(i => `<span class="${i === 0 ? 'sun' : ''}">${HARI_S[i]}</span>`).join('');
  return `
  <section class="card cal-card" style="margin-top:16px">
    <div class="cal-nav">
      <button class="icon-btn sm" data-cm="-1" aria-label="Bulan sebelumnya">${I('chevl')}</button>
      <h2 id="calTitle"></h2>
      <button class="icon-btn sm" data-cm="1" aria-label="Bulan berikutnya">${I('chevr')}</button>
      <button class="btn ghost sm cal-today" id="calToday">${tx('Hari ini')}</button>
    </div>
    <div class="cal-head">${hd}</div>
    <div class="cal-wrap" id="calWrap"><div class="cal-grid" id="calGrid"></div></div>
    <div class="cal-legend"><span><i class="m-ex"></i>${tx('Ujian')}</span><span><i class="m-ev"></i>${tx('Acara')}</span><span><i class="m-task"></i>${tx('Tugas')}</span><span><i class="m-kas"></i>${tx('Kas')}</span><span><i class="m-vac"></i>${tx('Libur')}</span></div>
  </section>
  <section class="card cal-day" id="calDay"></section>`;
}
function calBind() {
  if (!$('#calGrid')) return;
  $$('[data-cm]', view()).forEach(b => b.onclick = () => calMove(+b.dataset.cm));
  $('#calToday').onclick = () => { const t = ymd(new Date()); const dir = t.slice(0, 7) === CAL_M ? 0 : t > CAL_SEL ? 1 : -1; if (t === CAL_SEL && !dir) return; CAL_SEL = t; CAL_M = t.slice(0, 7); calDraw(dir || (t > CAL_SEL ? 1 : -1)); };
  const w = $('#calWrap'); let sx = null, sy = 0;
  w.addEventListener('pointerdown', e => { if (e.pointerType !== 'mouse') { sx = e.clientX; sy = e.clientY; } }, { passive: true });
  w.addEventListener('pointerup', e => { if (sx === null) return; const dx = e.clientX - sx, dy = e.clientY - sy; sx = null; if (Math.abs(dx) > 70 && Math.abs(dy) < 50) calMove(dx < 0 ? 1 : -1); }, { passive: true });
  calDraw(0);
}
function calMove(n) {
  CAL_M = calShift(CAL_M, n);
  const today = ymd(new Date());
  CAL_SEL = today.slice(0, 7) === CAL_M ? today : CAL_M + '-01';
  calDraw(n);
}
function calDraw(dir) {
  const grid = $('#calGrid'); if (!grid) return;
  const today = ymd(new Date()), days = calDays(CAL_M);
  const m0 = new Date(CAL_M + '-01T00:00');
  $('#calTitle').textContent = BULAN[m0.getMonth()] + ' ' + m0.getFullYear();
  const cell = (d, i) => {
    const it = calItems(d), out = d.slice(0, 7) !== CAL_M, v = vacOf(d);
    const kinds = [...new Set(it.filter(x => x.k !== 'vac').map(x => x.k))].slice(0, 4);
    const prevV = v && vacOf(addDays(d, -1)) === v && i % 7 !== 0, nextV = v && vacOf(addDays(d, 1)) === v && i % 7 !== 6;
    const labels = it.filter(x => x.k !== 'vac').slice(0, 2);
    const dow = new Date(d + 'T00:00').getDay();
    return `<button type="button" class="cal-c${out ? ' out' : ''}${d === today ? ' today' : ''}${d === CAL_SEL ? ' on' : ''}${dow === 0 ? ' sun' : ''}" data-cd="${d}">
      ${v ? `<span class="cal-vac${prevV ? ' l' : ''}${nextV ? ' r' : ''}"></span>` : ''}
      <b>${+d.slice(8)}</b>
      <span class="cal-mk">${kinds.map(k => `<i class="m-${k}"></i>`).join('')}${!kinds.length && ttHas(d) && !v ? '<i class="m-tt"></i>' : ''}</span>
      <span class="cal-lbs">${v && !prevV ? `<span class="cal-lb m-vacl">${esc(v.n)}</span>` : ''}${labels.map(x => `<span class="cal-lb m-${x.k}">${esc(x.t)}</span>`).join('')}${it.filter(x => x.k !== 'vac').length > 2 ? `<span class="cal-more">+${it.filter(x => x.k !== 'vac').length - 2}</span>` : ''}</span>
    </button>`;
  };
  grid.innerHTML = `<span class="nav-blob cal-blob" aria-hidden="true"></span>` + days.map(cell).join('');
  $$('.cal-c', grid).forEach(b => b.onclick = () => calPick(b.dataset.cd));
  placeBlob($('.cal-blob', grid), $('.cal-c.on', grid), true);
  if (dir && motionOn()) {
    grid.animate([{ opacity: 0, transform: `translateX(${dir * 40}px)`, filter: 'blur(8px)' }, { opacity: 1, transform: 'none', filter: 'blur(0)' }], { duration: SP_SOFT.d, easing: SP_SOFT.e });
    $('#calTitle').animate([{ opacity: 0, transform: `translateY(${dir * 10}px)` }, { opacity: 1, transform: 'none' }], { duration: SP.d, easing: SP.e });
  }
  calDayDraw(dir ? dir : 0);
}
function calPick(d) {
  if (d === CAL_SEL) return;
  if (d.slice(0, 7) !== CAL_M) { const dir = d > CAL_SEL ? 1 : -1; CAL_SEL = d; CAL_M = d.slice(0, 7); calDraw(dir); return; }
  const dir = d > CAL_SEL ? 1 : -1;
  CAL_SEL = d;
  const grid = $('#calGrid');
  $$('.cal-c', grid).forEach(b => b.classList.toggle('on', b.dataset.cd === d));
  placeBlob($('.cal-blob', grid), $('.cal-c.on', grid));
  calDayDraw(dir);
}
function calDayDraw(dir) {
  const box = $('#calDay'); if (!box) return;
  const d = CAL_SEL, it = calItems(d), today = ymd(new Date());
  const slots = ttHas(d) ? ttSlots(S.tt[d]) : [], les = slots.filter(s => s.it.k !== 'b');
  const dd = dayDiff(ymdMs(d));
  const rel = dd === 0 ? tx('Hari ini') : dd === 1 ? tx('Besok') : dd === -1 ? tx('Kemarin') : dd > 1 ? T`${dd} hari lagi` : '';
  const isSun = new Date(d + 'T00:00').getDay() === 0;
  box.innerHTML = `
    <div class="card-head"><div style="min-width:0"><h2>${fd(ymdMs(d))}</h2>
      <div class="muted small">${rel ? `<b class="cal-rel">${rel}</b> · ` : ''}${les.length ? T`${les.length} pelajaran · ${fromMin(slots[0].a)}–${fromMin(slots[slots.length - 1].b)}` : tx(vacOf(d) ? 'Hari libur' : isSun ? 'Hari Minggu' : 'Belum ada jadwal pelajaran')}</div></div>
      ${isSun ? '' : `<button class="btn ghost sm" id="calOpen">${I('cal')}${tx('Buka jadwal')}</button>`}</div>
    ${les.length ? `<div class="tt-strip cal-strip">${les.map(s => `<div class="tt-chip ${d === today && nowMin() >= s.a && nowMin() < s.b ? 'now' : ''}" style="--h:${subjHue(s.it.s)}"><b>${esc(subjName(s.it.s))}</b><span>${fromMin(s.a)}–${fromMin(s.b)}</span></div>`).join('')}</div>` : ''}
    <div class="list" style="margin-top:${les.length ? 14 : 4}px">${it.length ? it.map((x, i) => `
      <div class="item cal-it" data-ci="${i}" style="cursor:pointer"><div class="lead ${x.tone}">${I(x.ic)}</div>
        <div class="body"><div class="ttl">${esc(x.t)}</div><div class="faint small">${esc(x.sub)}</div></div>${I('chevr', 'ic set-chev')}</div>`).join('')
      : `<p class="muted small" style="margin:6px 0 0">${tx('Tidak ada agenda')}</p>`}</div>`;
  $$('[data-ci]', box).forEach(el => el.onclick = () => it[+el.dataset.ci].go());
  const o = $('#calOpen', box); if (o) o.onclick = () => { TTD = d; go('jadwal'); };
  if (dir && motionOn()) box.animate([{ opacity: 0, transform: `translateY(${10}px)`, filter: 'blur(6px)' }, { opacity: 1, transform: 'none', filter: 'blur(0)' }], { duration: SP_SOFT.d, easing: SP_SOFT.e });
}

/* Pindah ke hari berikut/sebelumnya (lewati Minggu) */
function ttStep(n) { let d = addDays(TTD, n); if (new Date(d + 'T00:00').getDay() === 0) d = addDays(d, n); ttGo(d); }
function ttGo(d) {
  if (d === TTD) return;
  const dir = d > TTD ? 1 : -1, sameWeek = weekOf(d)[0] === weekOf(TTD)[0];
  TTD = d; TT_OPEN = -1;
  if (sameWeek) ttMoveBlob(); else ttWeek(dir);
  ttDayDraw(dir);
}
function ttWeek(dir) {
  const box = $('#ttDays'); if (!box) return;
  const wk = weekOf(TTD), today = ymd(new Date()), mon = new Date(wk[0] + 'T00:00');
  $('#ttMonth').textContent = BULAN[mon.getMonth()] + ' ' + mon.getFullYear();
  box.innerHTML = `<span class="nav-blob tt-blob" aria-hidden="true"></span>` + wk.map(d => { const x = new Date(d + 'T00:00'); return `<button class="tt-day ${d === TTD ? 'on' : ''} ${d === today ? 'today' : ''}" data-d="${d}"><small>${HARI_S[x.getDay()]}</small><b>${x.getDate()}</b><i class="${ttDotCls(d)}"></i></button>`; }).join('');
  $$('.tt-day', box).forEach(b => b.onclick = () => ttGo(b.dataset.d));
  placeBlob($('.tt-blob', box), $('.tt-day.on', box), true);
  if (dir && motionOn()) $$('.tt-day', box).forEach((b, i) => b.animate(
    [{ opacity: 0, transform: `translateX(${dir * 26}px) scale(.94)` }, { opacity: 1, transform: 'none' }],
    { duration: SP.d, delay: (dir > 0 ? i : 5 - i) * 28, easing: SP.e, fill: 'backwards' }));
  if (dir && motionOn()) { const bl = $('.tt-blob', box); bl.animate([{ opacity: 0, transform: bl.style.transform + ' scale(.6)' }, { opacity: 1, transform: bl.style.transform }], { duration: SP.d, easing: SP.e }); }
}
function ttMoveBlob() {
  const box = $('#ttDays'); if (!box) return;
  $$('.tt-day', box).forEach(b => b.classList.toggle('on', b.dataset.d === TTD));
  placeBlob($('.tt-blob', box), $('.tt-day.on', box));
}
function ttDots() { $$('#ttDays .tt-day').forEach(b => $('i', b).className = ttDotCls(b.dataset.d)); }
addEventListener('resize', () => { const bl = $('#ttDays .tt-blob'); if (bl) placeBlob(bl, $('#ttDays .tt-day.on'), true); });

function ttRowHtml(s, ex) {
  const { it, i, a, b } = s, open = TT_OPEN === i, live = ttLive(a, b);
  const ctl = open ? `<div class="tt-ctl">
      ${it.k === 'b' ? `<button class="btn ghost sm" data-tbe="${i}">${I('pencil')}${tx('Ubah')}</button><button class="btn ghost sm" data-tbl="${i}">${I('book')}${tx('Jadikan pelajaran')}</button>`
        : `<div class="tt-step"><button class="icon-btn sm" data-tm="${i}" aria-label="Kurangi sesi">−</button><b class="num">${it.min > 0 ? T`${it.min} menit` : T`${it.n} sesi`}</b><button class="icon-btn sm" data-tp="${i}" aria-label="Tambah sesi">+</button></div>`
          + (ex ? `<button class="btn ghost sm" data-tgo="ujian">${I('cap')}${tx('Lihat ujian')}</button>` : `<button class="btn ghost sm" data-txm="${i}" data-a="${a}">${I('cap')}${tx('Jadikan ujian')}</button>`)
          + `<button class="btn ghost sm" data-tnt="${i}">${I('pencil')}${tx('Catatan')}</button>`}
      <span style="flex:1"></span>
      <button class="icon-btn sm" data-tu="${i}" aria-label="Naikkan" ${i ? '' : 'disabled'}>${I('chevu')}</button>
      <button class="icon-btn sm" data-td="${i}" aria-label="Turunkan" ${i < S.tt[TTD].items.length - 1 ? '' : 'disabled'}>${I('chev')}</button>
      <button class="icon-btn sm danger" data-tx="${i}" aria-label="Hapus">${I('trash')}</button></div>` : '';
  if (it.k === 'b') return `<div class="tt-row tt-brk ${open ? 'open' : ''} ${live ? 'now' : ''}" data-i="${i}">
      <div class="tt-main"><div class="tt-time"><b>${fromMin(a)}</b></div>
      <div class="tt-brk-l"><span>${esc(tx(it.l) || tx('Istirahat'))} · ${T`${it.min} menit`}</span></div></div>${ctl}</div>`;
  const sub = subjOf(it.s);
  return `<div class="tt-row ${open ? 'open' : ''} ${live ? 'now' : ''} ${ex ? 'exam' : ''}" data-i="${i}" style="--h:${subjHue(it.s)}">
      <div class="tt-main"><div class="tt-time"><b>${fromMin(a)}</b><span>${fromMin(b)}</span></div>
      <div class="tt-txt"><div class="ttl">${esc(subjName(it.s))}</div><div class="tt-sub">${ex ? esc(exLabel(ex.mapel) + ' · ' + fromMin(toMin(ex.jam))) : sub && sub.t ? esc(sub.t) : ''}</div>${it.note ? `<div class="tt-note">${I('pencil')}${esc(it.note)}</div>` : ''}</div>
      ${ex ? `<span class="tt-exam">${I('cap')}${T`Ujian${''}`}</span>` : live ? `<span class="tt-now">${tx('Sekarang')}</span>` : `<span class="tt-n">${it.min > 0 ? it.min + '′' : it.n + '×'}</span>`}</div>${ctl}</div>`;
}
/* Ujian yang tidak menempel ke pelajaran tampil sebagai baris sendiri */
function ttExamRow(e) {
  return `<div class="tt-row tt-xrow" data-tgo="ujian"><div class="tt-main"><div class="tt-time"><b>${fromMin(toMin(e.jam))}</b></div>
    <div class="tt-txt"><div class="ttl">${esc(exLabel(e.mapel))}</div><div class="tt-sub">${esc(e.catatan || tx('Dari menu Ujian'))}</div></div>
    <span class="tt-exam">${I('cap')}${T`Ujian${''}`}</span></div></div>`;
}
function ttDayDraw(dir, keepOpen) {
  const box = $('#ttBody'); if (!box) return;
  if (!keepOpen) TT_OPEN = Math.min(TT_OPEN, -1);
  const day = S.tt[TTD], slots = day ? ttSlots(day) : [];
  const lessons = slots.filter(x => x.it.k !== 'b');
  const prevSame = addDays(TTD, -7);
  const exs = ttExams(TTD), used = new Set();
  const att = slots.map(sl => { const e = ttExamFor(TTD, sl); if (e) used.add(e.id); return e; });
  const loose = exs.filter(e => !used.has(e.id)).sort((x, y) => toMin(x.jam) - toMin(y.jam));
  let rows = '', li = 0;
  slots.forEach((sl, k) => { while (li < loose.length && toMin(loose[li].jam) < sl.a) rows += ttExamRow(loose[li++]); rows += ttRowHtml(sl, att[k]); });
  while (li < loose.length) rows += ttExamRow(loose[li++]);
  box.innerHTML = `
    <div class="tt-head">
      <div style="min-width:0"><h3>${fd(ymdMs(TTD))}</h3>
        <div class="muted small">${slots.length ? T`${lessons.length} pelajaran · selesai ${fromMin(slots[slots.length - 1].b)}` : tx('Belum diisi')}${exs.length ? ' · ' + T`${exs.length} ujian` : ''}</div></div>
      <div class="tt-start"><input class="input" type="time" id="tts" value="${esc(day ? day.start : (S.ttStart || '07:00'))}"></div>
    </div>
    ${vacOf(TTD) ? `<div class="tt-vac">${I('palm')}<span>${T`Hari libur · ${esc(vacOf(TTD).n)}`}</span><small>${tx('Pengingat pelajaran tidak dibunyikan')}</small></div>` : ''}
    <div class="tt-list">${slots.length ? rows
      : (loose.length ? `<div class="tt-list" style="margin-bottom:6px">${rows}</div>` : '') + `<div class="tt-empty">${I('cal')}<b>${tx('Belum ada pelajaran')}</b>${ttHas(prevSame) ? `<button class="btn soft sm" id="ttPrev">${I('copy')}${T`Salin dari ${fd(ymdMs(prevSame))}`}</button>` : `<span>${tx('Tambah pelajaran, atau salin dari hari lain.')}</span>`}</div>`}</div>
    <div class="tt-foot">
      <button class="btn grad sm" id="ttAddL">${I('plus')}Pelajaran</button>
      <button class="btn ghost sm" id="ttAddB">${I('plus')}Istirahat</button>
      <span style="flex:1"></span>
      <button class="icon-btn sm" id="ttMore" aria-label="Lainnya">${I('more')}</button>
    </div>`;
  enhance(box);
  ttBindDay(box);
  if (dir && motionOn()) {
    box.animate([{ opacity: 0, transform: `translateX(${dir * 34}px)`, filter: 'blur(8px)' }, { opacity: 1, transform: 'none', filter: 'blur(0)' }], { duration: SP_SOFT.d, easing: SP_SOFT.e });
    $$('.tt-row', box).slice(0, 10).forEach((r, k) => r.animate([{ opacity: 0, transform: `translateX(${dir * 18}px)` }, { opacity: 1, transform: 'none' }], { duration: SP.d, delay: 40 + k * 32, easing: SP.e, fill: 'backwards' }));
  }
}
function ttChanged(open) { const d = S.tt[TTD]; if (d) d.c = Date.now(); persist(); TT_OPEN = open === undefined ? TT_OPEN : open; ttDayDraw(0, true); ttDots(); badges(); }
function ttBindDay(box) {
  const ensure = () => { if (!S.tt[TTD]) S.tt[TTD] = { start: $('#tts', box).value || S.ttStart || '07:00', items: [], c: Date.now() }; return S.tt[TTD]; };
  const items = () => S.tt[TTD].items;
  $('#tts', box).onchange = e => { if (!e.target.value) return; ensure().start = e.target.value; ttChanged(); };
  $$('.tt-row[data-i]', box).forEach(r => $('.tt-main', r).onclick = () => {
    const i = +r.dataset.i, was = TT_OPEN;
    TT_OPEN = was === i ? -1 : i;
    ttDayDraw(0, true);
    const nr = $(`.tt-row[data-i="${TT_OPEN}"] .tt-ctl`, box);
    if (nr && motionOn()) nr.animate([{ opacity: 0, transform: 'translateY(-8px) scale(.97)' }, { opacity: 1, transform: 'none' }], { duration: SP.d, easing: SP.e });
  });
  $$('[data-tp]', box).forEach(b => b.onclick = () => { const x = items()[+b.dataset.tp]; if (x.min > 0) x.min = Math.min(240, x.min + 5); else x.n = Math.min(8, x.n + 1); ttChanged(); });
  $$('[data-tm]', box).forEach(b => b.onclick = () => { const x = items()[+b.dataset.tm]; if (x.min > 0) { if (x.min > 5) { x.min = Math.max(5, x.min - 5); ttChanged(); } } else if (x.n > 1) { x.n--; ttChanged(); } });
  const swap = (i, j) => { const a = items(); if (j < 0 || j >= a.length) return; [a[i], a[j]] = [a[j], a[i]]; ttChanged(j); };
  $$('[data-tu]', box).forEach(b => b.onclick = () => swap(+b.dataset.tu, +b.dataset.tu - 1));
  $$('[data-td]', box).forEach(b => b.onclick = () => swap(+b.dataset.td, +b.dataset.td + 1));
  $$('[data-tx]', box).forEach(b => b.onclick = () => {
    const i = +b.dataset.tx, old = items()[i], date = TTD;
    const row = b.closest('.tt-row');
    const done = () => { items().splice(i, 1); ttChanged(-1); };
    if (motionOn() && row) row.animate([{ opacity: 1, transform: 'none' }, { opacity: 0, transform: 'translateX(-30px) scale(.96)' }], { duration: 200, easing: 'ease-in', fill: 'forwards' }).onfinish = done; else done();
    toast(tx('Dihapus dari jadwal'), { label: 'Batalkan', fn: () => { if (!S.tt[date]) S.tt[date] = { start: S.ttStart || '07:00', items: [], c: Date.now() }; S.tt[date].items.splice(i, 0, old); if (TTD === date) ttChanged(-1); else persist(); } });
  });
  $$('[data-tgo]', box).forEach(b => b.onclick = e => { e.stopPropagation(); go(b.dataset.tgo); });
  $$('[data-txm]', box).forEach(b => b.onclick = () => {
    const x = items()[+b.dataset.txm], a = +b.dataset.a;
    const e = { id: uid(), mapel: subjName(x.s), tgl: TTD, jam: rawMin(a), catatan: '', done: false, studied: false, c: Date.now() };
    S.exams.push(e); persist(); TT_OPEN = -1; ttDayDraw(0); ttDots(); badges();
    toast(examNight(e) > Date.now() ? T`Ujian ditambah · pengingat ${fdt(examNight(e))}` : tx('Ujian ditambah'), { label: 'Lihat', fn: () => go('ujian') });
  });
  $$('[data-tnt]', box).forEach(b => b.onclick = async () => { const x = items()[+b.dataset.tnt]; const v = await ttNoteModal(x); if (!v) return; if (v.v) x.note = v.v; else delete x.note; ttChanged(); });
  $$('[data-tbe]', box).forEach(b => b.onclick = async () => { const x = items()[+b.dataset.tbe]; const d = await breakModal(x); if (d) { Object.assign(x, d); ttChanged(); } });
  $$('[data-tbl]', box).forEach(b => b.onclick = async () => {
    const x = items()[+b.dataset.tbl]; const sid = await toLessonModal(x); if (!sid) return;
    const name = tx(x.l) || tx('Istirahat');
    x.k = 'l'; x.s = sid; x.n = 1; delete x.l; // durasi menit tetap sama
    TT_OPEN = -1; ttChanged();
    toast(T`${name} dijadikan pelajaran`);
  });
  $('#ttAddL', box).onclick = async () => {
    if (!S.subj.length) { toast(tx('Tambahkan mata pelajaran dulu')); subjModal(); return; }
    const d = await lessonModal(); if (!d) return;
    ensure().items.push({ k: 'l', s: d.s, n: d.n }); ttChanged(-1); ttFlashLast();
  };
  $('#ttAddB', box).onclick = async () => { const d = await breakModal(); if (!d) return; ensure().items.push(Object.assign({ k: 'b' }, d)); ttChanged(-1); ttFlashLast(); };
  if ($('#ttPrev', box)) $('#ttPrev', box).onclick = () => ttCopyDay(addDays(TTD, -7));
  $('#ttMore', box).onclick = e => ttMoreMenu(e.currentTarget);
}
function ttFlashLast() { const r = $$('#ttBody .tt-row').pop(); if (r && motionOn()) r.animate([{ opacity: 0, transform: 'translateY(14px) scale(.96)' }, { opacity: 1, transform: 'none' }], { duration: SP.d, easing: SP.e }); }
function ttCopyDay(src) { S.tt[TTD] = { start: S.tt[src].start, items: stripNotes(S.tt[src].items), c: Date.now() }; TT_OPEN = -1; persist(); ttDayDraw(1); ttDots(); toast(T`Disalin dari ${fd(ymdMs(src))}`); }

/* Menu ⋯ : salin & kosongkan */
function ttMoreMenu(anchor) {
  if (POP && POP.anchor === anchor) { closePop(); return; }
  const el = openPop(anchor, 'pop-list', 240);
  const has = ttHas(TTD), wkHas = weekOf(TTD).filter(ttHas).length;
  el.innerHTML = `<button type="button" class="opt" data-m="day"><span>${tx('Salin dari hari lain…')}</span>${I('copy')}</button>
    <button type="button" class="opt" data-m="week"><span>${tx('Salin minggu lalu ke hari kosong')}</span>${I('refresh')}</button>
    <button type="button" class="opt" data-m="share"><span>${tx('Bagikan lewat QR')}</span>${I('qr')}</button>
    <button type="button" class="opt" data-m="recv"><span>${tx('Terima jadwal teman')}</span>${I('scan')}</button>
    <button type="button" class="opt" data-m="pdf"><span>${tx('Impor dari PDF')}</span>${I('upload')}</button>
    <button type="button" class="opt" data-m="vac"><span>${tx('Mode libur')}</span>${I('palm')}</button>
    ${has ? `<button type="button" class="opt" data-m="clr" style="color:var(--danger)"><span>${tx('Kosongkan hari ini')}</span>${I('trash')}</button>` : ''}
    ${wkHas ? `<button type="button" class="opt" data-m="clrw" style="color:var(--danger)"><span>${tx('Hapus semua jadwal minggu ini')}</span>${I('trash')}</button>` : ''}`;
  popIn(el);
  $$('.opt', el).forEach(o => o.onclick = async () => {
    closePop();
    if (o.dataset.m === 'day') ttCopyModal();
    else if (o.dataset.m === 'share') ttShareModal();
    else if (o.dataset.m === 'recv') scanModal();
    else if (o.dataset.m === 'pdf') pdfImportModal();
    else if (o.dataset.m === 'vac') { go('atur'); aturGo('libur'); }
    else if (o.dataset.m === 'week') {
      let n = 0;
      weekOf(TTD).forEach(d => { const s = addDays(d, -7); if (ttHas(s) && !ttHas(d)) { S.tt[d] = { start: S.tt[s].start, items: stripNotes(S.tt[s].items), c: Date.now() }; n++; } });
      if (n) { persist(); ttDayDraw(0); ttDots(); }
      toast(n ? T`${n} hari disalin dari minggu lalu` : tx('Tidak ada hari kosong yang bisa diisi'));
    } else if (o.dataset.m === 'clr') {
      if (!await ask(tx('Kosongkan jadwal hari ini?'), tx('Semua pelajaran dan istirahat di hari ini dihapus.'), 'Kosongkan', 'danger solid')) return;
      delete S.tt[TTD]; persist(); ttDayDraw(0); ttDots();
    } else if (o.dataset.m === 'clrw') {
      const wk = weekOf(TTD), ds = wk.filter(ttHas);
      if (!ds.length) return;
      const range = fdShort(wk[0]) + ' – ' + fdShort(wk[wk.length - 1]);
      if (!await ask(tx('Hapus semua jadwal minggu ini?'), T`Jadwal ${ds.length} hari (${range}) dihapus. Ujian dan tugas tidak ikut terhapus.`, 'Hapus', 'danger solid')) return;
      const old = {}; ds.forEach(d => { old[d] = S.tt[d]; delete S.tt[d]; });
      persist(); ttDayDraw(0); ttDots(); badges();
      toast(T`Jadwal ${ds.length} hari dihapus`, { label: 'Batalkan', fn: () => { Object.assign(S.tt, old); persist(); ttDayDraw(0); ttDots(); badges(); toast('Dibatalkan'); } });
    }
  });
}
function ttCopyModal() {
  const days = Object.keys(S.tt).filter(d => d !== TTD && ttHas(d)).sort().reverse().slice(0, 21);
  if (!days.length) { toast(tx('Belum ada hari lain yang sudah diisi')); return; }
  const p = modal({ title: tx('Salin dari hari lain'), wide: true,
    html: `<div class="tt-src">${days.map(d => `<button type="button" class="opt" data-src="${d}"><span><b>${fd(ymdMs(d))}</b><small>${S.tt[d].items.filter(x => x.k !== 'b').map(x => esc(subjName(x.s))).join(' · ')}</small></span>${I('chevr')}</button>`).join('')}</div>`,
    actions: [{ label: 'Batal', cls: 'ghost', value: null }] });
  const m = $('#modal');
  $$('[data-src]', m).forEach(b => b.onclick = () => { m._src = b.dataset.src; $('.acts .btn', m).click(); });
  p.then(() => { const s = m._src; m._src = null; if (s) ttCopyDay(s); });
}

/* Mata pelajaran & guru (lembar terpisah agar halaman tetap rapi) */
function subjModal() {
  const rows = () => S.subj.map((s, i) => `<div class="tt-sj" style="--h:${s.h}"><span class="tt-dot"></span><div class="tt-sf"><input class="input" data-sn="${i}" value="${esc(s.n)}" placeholder="Mata pelajaran"><input class="input" data-st="${i}" value="${esc(s.t)}" placeholder="Guru"></div><button type="button" class="sj-g ${s.g ? 'on' : ''}" data-sg="${i}" title="Lacak nilai" aria-label="Lacak nilai">${I('trophy')}<span>Nilai</span></button><button type="button" class="icon-btn sm danger" data-sx="${i}" aria-label="Hapus">${I('x')}</button></div>`).join('') || `<p class="faint small">${tx('Belum ada.')}</p>`;
  const p = modal({ title: tx('Mata pelajaran & guru'), wide: true,
    html: `<div class="tt-sjs" id="sjRows">${rows()}</div><button type="button" class="btn soft sm" id="sjAdd" style="margin-top:12px">${I('plus')}Tambah</button>`,
    actions: [{ label: 'Selesai', cls: 'grad', value: true }] });
  const m = $('#modal');
  setTimeout(() => { const f = document.activeElement; if (f && m.contains(f)) f.blur(); }, 90);
  const bind = () => {
    $$('[data-sn]', m).forEach(el => el.onchange = () => { S.subj[el.dataset.sn].n = el.value.trim() || tx('Tanpa nama'); persist(); });
    $$('[data-st]', m).forEach(el => el.onchange = () => { S.subj[el.dataset.st].t = el.value.trim(); persist(); });
    $$('[data-sg]', m).forEach(b => b.onclick = () => { const x = S.subj[+b.dataset.sg]; x.g = !x.g; if (!x.g) delete x.g; b.classList.toggle('on', !!x.g); persist(); if (motionOn()) b.animate([{ transform: 'scale(.85)' }, { transform: 'scale(1)' }], { duration: SP.d, easing: SP.e }); });
    $$('[data-sx]', m).forEach(b => b.onclick = () => {
      const i = +b.dataset.sx, s = S.subj[i];
      S.subj.splice(i, 1); persist(); $('#sjRows', m).innerHTML = rows(); bind();
      toast(T`${s.n} dihapus`, { label: 'Batalkan', fn: () => { S.subj.splice(i, 0, s); persist(); if (!m.hidden && $('#sjRows', m)) { $('#sjRows', m).innerHTML = rows(); bind(); } if (V === 'jadwal') ttDayDraw(0); } });
    });
  };
  bind();
  $('#sjAdd', m).onclick = () => {
    S.subj.push({ id: uid(), n: tx('Mapel baru'), t: '', h: (S.subj.length * 47 + 15) % 360 }); persist();
    $('#sjRows', m).innerHTML = rows(); bind();
    const x = $$('[data-sn]', m).pop(); if (x) { x.scrollIntoView({ block: 'center', behavior: motionOn() ? 'smooth' : 'auto' }); x.focus(); x.select(); }
  };
  p.then(() => { if (V === 'jadwal') ttDayDraw(0); else if (V === 'ujian') render(); });
}
function ttSettingsModal() {
  const p = modal({ title: tx('Pengaturan jadwal'),
    html: `<div class="stack">
      <label class="field"><span>${tx('Durasi 1 sesi (menit)')}</span><input class="input" type="number" inputmode="numeric" min="5" id="ttMin" value="${S.ttMin}"></label>
      <label class="field"><span>${tx('Jam mulai biasanya')}</span><input class="input" type="time" id="ttSt" value="${esc(S.ttStart || '07:00')}"></label>
      <label class="field"><span>${tx('Ingatkan sebelum pelajaran')}</span><select class="input" id="ttLead">${[0, 5, 10, 15].map(m => `<option value="${m}" ${S.remind.ttLead === m ? 'selected' : ''}>${m ? T`${m} menit sebelum` : tx('Mati')}</option>`).join('')}</select></label>
      <p class="faint small" style="margin:0">${tx('Muncul sebagai notifikasi biasa, tanpa alarm.')}</p></div>`,
    actions: [{ label: 'Batal', cls: 'ghost', value: null }, { label: 'Simpan', cls: 'grad', get: m => ({ min: Math.max(5, Math.round(Number($('#ttMin', m).value) || 35)), st: $('#ttSt', m).value || '07:00', lead: Number($('#ttLead', m).value) || 0 }) }] });
  p.then(d => {
    if (!d) return;
    S.ttMin = d.min; S.ttStart = d.st;
    if (S.remind.ttLead !== d.lead) { S.remind.ttLead = d.lead; S.remind.ttAt = Date.now(); }
    persist(); ttDayDraw(0); toast(tx('Pengaturan jadwal disimpan'));
  });
}

/* Pilih mata pelajaran untuk ditambahkan */
function lessonModal() {
  let n = 2;
  const p = modal({ title: tx('Tambah pelajaran'), wide: true,
    html: `<div class="field"><span>${tx('Jumlah sesi')}</span><div class="seg" id="lmN">${[1, 2, 3, 4].map(k => `<button type="button" data-n="${k}" class="${k === n ? 'on' : ''}">${k}</button>`).join('')}</div></div>
      <p class="faint small" style="margin:8px 0 14px">${T`1 sesi = ${S.ttMin} menit. Ketuk mata pelajaran untuk menambahkannya.`}</p>
      <div class="tt-pick">${S.subj.map(s => `<button type="button" data-s="${s.id}" style="--h:${s.h}"><b>${esc(s.n)}</b><small>${esc(s.t || '')}</small></button>`).join('')}</div>`,
    actions: [{ label: 'Batal', cls: 'ghost', value: null }] });
  const m = $('#modal');
  $$('#lmN button', m).forEach(b => b.onclick = () => { n = +b.dataset.n; $$('#lmN button', m).forEach(x => x.classList.toggle('on', x === b)); });
  $$('.tt-pick button', m).forEach(b => b.onclick = () => { m._pick = { s: b.dataset.s, n }; $('.acts .btn', m).click(); });
  return p.then(() => { const r = m._pick; m._pick = null; return r || null; });
}
/* Kegiatan/istirahat → pelajaran biasa: pilih mapel, atau buat mapel baru dengan nama kegiatan itu */
function toLessonModal(x) {
  const name = (tx(x.l) || '').trim(), key = name.toLowerCase();
  const subs = [...S.subj].sort((a, b) => (b.n.toLowerCase() === key) - (a.n.toLowerCase() === key));
  const p = modal({ title: tx('Jadikan pelajaran'), wide: true,
    html: `<p class="muted small" style="margin:-4px 0 14px">${T`${name || tx('Kegiatan')} · ${x.min} menit`}. ${tx('Durasinya tetap sama. Pilih mata pelajarannya:')}</p>
      <div class="tt-pick">${name ? `<button type="button" data-new="1" style="--h:${(S.subj.length * 47 + 15) % 360}"><b>${I('plus')} ${esc(name)}</b><small>${tx('Buat mata pelajaran baru')}</small></button>` : ''}${subs.map(s => `<button type="button" data-s="${s.id}" style="--h:${s.h}"><b>${esc(s.n)}</b><small>${esc(s.t || '')}</small></button>`).join('')}</div>`,
    actions: [{ label: 'Batal', cls: 'ghost', value: null }] });
  const m = $('#modal');
  $$('.tt-pick button', m).forEach(b => b.onclick = () => {
    if (b.dataset.new) {
      let s = S.subj.find(y => y.n.toLowerCase() === key);
      if (!s) { s = { id: uid(), n: name.slice(0, 80), t: '', h: (S.subj.length * 47 + 15) % 360 }; S.subj.push(s); }
      m._pick = s.id;
    } else m._pick = b.dataset.s;
    $('.acts .btn', m).click();
  });
  return p.then(() => { const r = m._pick; m._pick = null; return r || null; });
}
/* Istirahat / kegiatan dengan durasi bebas */
function breakModal(x) {
  x = x || { l: 'Istirahat', min: 15 };
  const presets = ['Istirahat', 'Sholat & makan siang', 'Kegiatan pagi', 'Sholat Dhuha'];
  const p = modal({ title: tx(x.k ? 'Ubah istirahat' : 'Tambah istirahat'),
    html: `<div class="tpl" id="bmP">${presets.map(k => `<button type="button" data-l="${esc(k)}">${esc(tx(k))}</button>`).join('')}</div>
      <div class="stack"><label class="field"><span>${tx('Nama')}</span><input class="input" id="bmL" value="${esc(tx(x.l))}"></label>
      <label class="field"><span>${tx('Durasi (menit)')}</span><input class="input" id="bmM" type="number" inputmode="numeric" min="1" value="${x.min}"></label></div>`,
    actions: [{ label: 'Batal', cls: 'ghost', value: null }, { label: 'Simpan', cls: 'grad', validate: m => Number($('#bmM', m).value) > 0, get: m => ({ l: $('#bmL', m).value.trim() || tx('Istirahat'), min: Math.round(Number($('#bmM', m).value)) }) }] });
  const m = $('#modal');
  $$('#bmP button', m).forEach(b => b.onclick = () => { $('#bmL', m).value = tx(b.dataset.l); });
  return p;
}

/* Kartu jadwal di Beranda */
function ttHomeCard() {
  const today = ymd(new Date());
  let date = today, label = tx('Jadwal hari ini');
  const tSlots = ttHas(today) ? ttSlots(S.tt[today]) : [];
  if (!tSlots.length || nowMin() >= tSlots[tSlots.length - 1].b) {
    const tm = addDays(today, 1);
    if (ttHas(tm)) { date = tm; label = tx('Jadwal besok'); }
    else if (!tSlots.length) return `<section class="card" style="margin-top:16px"><div class="card-head"><h2>${tx('Jadwal hari ini')}</h2><button class="btn ghost sm" data-go2="jadwal">${I('plus')}Isi jadwal</button></div><p class="muted small" style="margin:0">${tx('Belum ada pelajaran untuk hari ini.')}</p></section>`;
  }
  const slots = ttSlots(S.tt[date]), nm = nowMin(), isT = date === today;
  const next = isT ? slots.find(s => s.it.k !== 'b' && s.a > nm) : null;
  const cur = isT ? slots.find(s => nm >= s.a && nm < s.b) : null;
  const sub = cur && cur.it.k !== 'b' ? T`Sekarang: ${subjName(cur.it.s)}` + (next ? ' · ' + T`berikutnya ${subjName(next.it.s)} jam ${fromMin(next.a)}` : '')
    : next ? T`Berikutnya: ${subjName(next.it.s)} jam ${fromMin(next.a)}` : isT ? tx('Pelajaran hari ini sudah selesai') : fd(ymdMs(date));
  return `<section class="card" style="margin-top:16px">
    <div class="card-head"><div><h2>${label}</h2><div class="muted small" style="margin-top:4px">${esc(sub)}</div></div><button class="btn ghost sm" data-go2="jadwal">${tx('Lihat')}</button></div>
    <div class="tt-strip">${slots.filter(s => s.it.k !== 'b').map(s => { const ex = ttExamFor(date, s); return `<div class="tt-chip ${isT && nm >= s.a && nm < s.b ? 'now' : ''} ${isT && nm >= s.b ? 'past' : ''} ${ex ? 'exam' : ''}" style="--h:${subjHue(s.it.s)}"><b>${esc(subjName(s.it.s))}</b><span>${ex ? I('cap') + T`Ujian${''}` + ' · ' : ''}${fromMin(s.a)}–${fromMin(s.b)}</span></div>`; }).join('')}</div>
  </section>`;
}

/* Notifikasi sebelum pelajaran (lembut) */
function ttReminders(push) {
  const lead = S.remind.ttLead; if (!lead) return;
  const today = ymd(new Date());
  [today, addDays(today, 1)].forEach(d => {
    if (!ttHas(d) || vacOf(d)) return;
    const day = S.tt[d], base = ymdMs(d);
    ttSlots(day).filter(s => s.it.k !== 'b').forEach(s => {
      const sub = subjOf(s.it.s);
      push(Math.max(day.c || 0, S.remind.ttAt || 0), { id: 'tt-' + d + '-' + s.i + '-' + s.it.s + '-' + s.a, at: base + (s.a - lead) * 6e4, soft: true,
        title: subjName(s.it.s), body: T`Mulai ${fromMin(s.a)}` + (sub && sub.t ? ' · ' + sub.t : '') });
    });
  });
}

/* ---------- Belajar ---------- */
/* ---------- Riwayat ---------- */
let RF = 'semua';
function riwayat() {
  const L = S.log.filter(l => RF === 'semua' || l.kind === RF);
  const today = sod(Date.now());
  const td = S.log.filter(l => sod(Date.parse(l.t)) === today);
  const inT = td.filter(l => l.p > 0).reduce((a, b) => a + b.p, 0), outT = -td.filter(l => l.p < 0).reduce((a, b) => a + b.p, 0);
  view().innerHTML = `
  <div class="grid g3">
    <div class="card stat"><div class="ico t-mint">${I('up')}</div><div class="v num plus">+${fmt(inT)}</div><div class="l">Didapat hari ini</div></div>
    <div class="card stat"><div class="ico t-danger">${I('down')}</div><div class="v num minus">−${fmt(outT)}</div><div class="l">Dipakai hari ini</div></div>
    <div class="card stat"><div class="ico t-brand">${I('trophy')}</div><div class="v num">${fmt(S.earned)}</div><div class="l">Total sepanjang waktu</div></div>
  </div>
  <button class="btn soft sm" id="wkH" style="margin-top:16px">${I('history')}${tx('Ringkasan mingguan')}</button>
  <div class="sec-title"><div class="seg" id="rf">${[['semua', 'Semua'], ['tugas', 'Tugas'], ...(S.log.some(l => l.kind === 'belajar') ? [['belajar', 'Belajar']] : []), ['ujian', 'Ujian'], ['kas', 'Kas'], ['ingat', 'Pengingat'], ...(S.log.some(l => l.kind === 'reward') ? [['reward', 'Reward']] : []), ['koreksi', 'Koreksi']].map(([k, n]) => `<button class="${k === RF ? 'on' : ''}" data-f="${k}">${n}</button>`).join('')}</div></div>
  <div class="list">${L.length ? L.slice(0, 250).map(logItem).join('') : emptyBox('history', 'Belum ada catatan', 'Riwayat poin akan muncul di sini.')}</div>`;
  $$('#rf button').forEach(b => b.onclick = () => { RF = b.dataset.f; render(); });
  $('#wkH').onclick = () => weekModal();
}

/* ================= Foto profil ================= */
const AV_EMO = ['🦊', '🐱', '🐼', '🐨', '🐯', '🦁', '🐸', '🐧', '🦉', '🐙', '🦄', '🐲', '🚀', '⚡', '🔥', '🌙', '⭐', '🎧', '🎮', '⚽', '🏀', '📚', '🎨', '😎'];
const AV_HUE = [258, 220, 190, 160, 130, 40, 15, 330];
const avBg = h => `linear-gradient(135deg, hsl(${h} 82% 64%), hsl(${(h + 38) % 360} 76% 46%))`;
function avPaint(el, a) {
  a = a === undefined ? S.profile.av : a;
  el.classList.remove('av-img', 'av-emo'); el.style.background = '';
  if (a && a.t === 'img' && a.d) { el.classList.add('av-img'); el.innerHTML = `<img src="${a.d}" alt="" draggable="false">`; }
  else if (a && a.t === 'emo') { el.classList.add('av-emo'); el.textContent = a.e; el.style.background = avBg(a.c); }
  else el.textContent = initial();
}
/* Potong foto menjadi persegi 256px (JPEG kecil, ikut tersinkron di akun) */
function avatarModal() {
  let cur = S.profile.av ? clone(S.profile.av) : null;
  let crop = null; // { img, z, x, y }
  const hue0 = cur && cur.t === 'emo' ? cur.c : AV_HUE[0];
  const p = modal({ title: tx('Foto profil'), wide: true,
    html: `<div class="av-ed">
      <div class="av-stage" id="avStage"><div class="avatar av-prev" id="avPrev"></div><canvas id="avCv" width="520" height="520" hidden></canvas><div class="av-ring" hidden></div></div>
      <div class="av-zoom" id="avZoomW" hidden><input type="range" id="avZoom" min="1" max="4" step="0.01" value="1" aria-label="Zoom"><span class="faint small">${tx('Geser foto untuk mengatur posisi')}</span></div>
      <div class="av-btns">
        <label class="btn grad sm av-file">${I('upload')}${tx('Pilih foto')}<input type="file" id="avFile" accept="image/*" hidden></label>
        <button type="button" class="btn ghost sm" id="avInit">${tx('Pakai inisial')}</button>
      </div>
      <div class="field"><span>${tx('Atau pilih emoji')}</span><div class="av-emos">${AV_EMO.map(e => `<button type="button" data-e="${e}">${e}</button>`).join('')}</div></div>
      <div class="av-hues">${AV_HUE.map(h => `<button type="button" data-h="${h}" style="background:${avBg(h)}" aria-label="Warna" class="${h === hue0 ? 'on' : ''}"></button>`).join('')}</div>
    </div>`,
    actions: [{ label: 'Batal', cls: 'ghost', value: null }, { label: 'Simpan', cls: 'grad', get: () => (crop ? { t: 'img', d: cropOut() } : cur) || { t: 'none' } }] });
  const m = $('#modal'), prev = $('#avPrev', m), cv = $('#avCv', m), ctx = cv.getContext('2d');
  let hue = hue0;
  const showPrev = () => { crop = null; cv.hidden = true; $('.av-ring', m).hidden = true; $('#avZoomW', m).hidden = true; prev.hidden = false; avPaint(prev, cur); pulse(prev); };
  const pulse = el => { if (motionOn()) el.animate([{ transform: 'scale(.86)' }, { transform: 'scale(1)' }], { duration: SP.d, easing: SP.e }); };
  showPrev();
  $$('.av-emos button', m).forEach(b => b.onclick = () => { cur = { t: 'emo', e: b.dataset.e, c: hue }; $$('.av-emos button', m).forEach(x => x.classList.toggle('on', x === b)); showPrev(); });
  $$('.av-hues button', m).forEach(b => b.onclick = () => {
    hue = +b.dataset.h; $$('.av-hues button', m).forEach(x => x.classList.toggle('on', x === b));
    cur = { t: 'emo', e: cur && cur.t === 'emo' ? cur.e : AV_EMO[0], c: hue }; showPrev();
  });
  $('#avInit', m).onclick = () => { cur = null; $$('.av-emos button', m).forEach(x => x.classList.remove('on')); showPrev(); };
  // ---- potong foto ----
  const draw = () => {
    const { img, z } = crop, W = cv.width, base = Math.max(W / img.width, W / img.height), s = base * z;
    const w = img.width * s, h = img.height * s;
    crop.x = Math.min(0, Math.max(W - w, crop.x)); crop.y = Math.min(0, Math.max(W - h, crop.y));
    ctx.clearRect(0, 0, W, W); ctx.drawImage(img, crop.x, crop.y, w, h);
  };
  function cropOut() {
    const o = document.createElement('canvas'); o.width = o.height = 256;
    o.getContext('2d').drawImage(cv, 0, 0, 256, 256);
    return o.toDataURL('image/jpeg', 0.86);
  }
  $('#avFile', m).onchange = e => {
    const f = e.target.files && e.target.files[0]; if (!f) return;
    const url = URL.createObjectURL(f), img = new Image();
    img.onload = () => {
      const W = cv.width, s = Math.max(W / img.width, W / img.height);
      crop = { img, z: 1, x: (W - img.width * s) / 2, y: (W - img.height * s) / 2 };
      prev.hidden = true; cv.hidden = false; $('.av-ring', m).hidden = false; $('#avZoomW', m).hidden = false; $('#avZoom', m).value = 1;
      $$('.av-emos button', m).forEach(x => x.classList.remove('on'));
      draw(); pulse(cv); URL.revokeObjectURL(url);
    };
    img.onerror = () => { toast(tx('Foto tidak bisa dibuka')); URL.revokeObjectURL(url); };
    img.src = url;
  };
  $('#avZoom', m).oninput = e => {
    if (!crop) return;
    const W = cv.width, c = W / 2, oz = crop.z, nz = +e.target.value;
    crop.x = c - (c - crop.x) * nz / oz; crop.y = c - (c - crop.y) * nz / oz; crop.z = nz; draw();
  };
  let drag = null;
  cv.addEventListener('pointerdown', e => { if (!crop) return; cv.setPointerCapture(e.pointerId); drag = { x: e.clientX, y: e.clientY }; });
  cv.addEventListener('pointermove', e => {
    if (!drag || !crop) return;
    const k = cv.width / cv.getBoundingClientRect().width;
    crop.x += (e.clientX - drag.x) * k; crop.y += (e.clientY - drag.y) * k; drag = { x: e.clientX, y: e.clientY }; draw();
  });
  cv.addEventListener('pointerup', () => { drag = null; });
  cv.addEventListener('wheel', e => { if (!crop) return; e.preventDefault(); const z = $('#avZoom', m); z.value = Math.min(4, Math.max(1, +z.value - e.deltaY * 0.002)); z.oninput({ target: z }); }, { passive: false });
  setTimeout(() => { const f = document.activeElement; if (f && m.contains(f)) f.blur(); }, 90);
  p.then(v => {
    if (!v) return;
    S.profile.av = v.t === 'none' ? null : v;
    persist(); updateIdentity(); if (V === 'atur') render();
    toast(tx('Foto profil disimpan'));
  });
}

/* Changelog (CHANGELOG.md) */
async function changelogModal() {
  let md = '';
  try { const r = await fetch('CHANGELOG.md', { cache: 'no-cache' }); md = await r.text(); } catch (e) { try { const r = await caches.match('./CHANGELOG.md'); md = r ? await r.text() : ''; } catch (x) {} }
  if (!md) { toast(tx('Changelog belum bisa dimuat. Coba lagi saat online.')); return; }
  const inl = t => esc(t).replace(/\*\*(.+?)\*\*/g, '<b>$1</b>');
  let html = '', open = false;
  for (const ln of md.split('\n')) {
    const l = ln.trim();
    if (l.startsWith('- ')) { if (!open) { html += '<ul>'; open = true; } html += '<li>' + inl(l.slice(2)) + '</li>'; continue; }
    if (open) { html += '</ul>'; open = false; }
    if (l.startsWith('## ')) { const [v, d] = l.slice(3).split(' — '); html += `<div class="cl-v"><span class="cl-tag">v${esc(v)}</span><span class="faint small">${esc(d || '')}</span></div>`; }
    else if (l.startsWith('### ')) html += '<h4>' + inl(l.slice(4)) + '</h4>';
  }
  if (open) html += '</ul>';
  modal({ title: 'Changelog', wide: true, html: `<div class="cl">${html}</div>`, actions: [{ label: 'Tutup', cls: 'grad', value: true }] });
}
/* ---------- Pengaturan: menu utama + halaman per bagian ---------- */
let ASEC = (() => { try { const v = sessionStorage.getItem('remindplus:asec'); sessionStorage.removeItem('remindplus:asec'); return v || null; } catch (e) { return null; } })(), ADIR = 0, ASEC_KEEP = !!ASEC;
const ASECS = [
  ['akun', 'Profil & akun', 'user', 't-brand'],
  ['tampilan', 'Tampilan', 'sun', 't-warn'],
  ['ingat', 'Pengingat & alarm', 'bell', 't-danger'],
  ['libur', 'Mode libur', 'palm', 't-mint'],
  ['poin', 'Poin & level', 'trophy', 't-mint'],
  ['ach', 'Pencapaian', 'spark', 't-warn'],
  ['widget', 'Widget & cuaca', 'cloud', 't-brand'],
  ['data', 'Data & cadangan', 'server', 't-brand'],
  ['tentang', 'Tentang', 'info', 't-mint']
];
function aturGo(k) {
  ADIR = k ? 1 : -1; ASEC = k; ENTER = false; closePop(true);
  render(); window.scrollTo({ top: 0, behavior: 'auto' });
}
function atur() {
  const local = USER.local;
  const notifSt = !('Notification' in window) ? 'Tidak didukung di browser ini' : Notification.permission === 'granted' ? 'Aktif' : Notification.permission === 'denied' ? 'Diblokir. Izinkan dari pengaturan aplikasi.' : 'Belum diizinkan';
  const legacy = lsGet(LEGACY_KEY);
  const themeN = { light: 'Terang', dark: 'Gelap', auto: 'Otomatis' }[themePref()] || 'Otomatis';
  const sum = {
    akun: local ? tx('Mode tanpa akun') : USER.email,
    tampilan: tx(themeN) + ' · ' + (LANG === 'en' ? 'English' : 'Bahasa Indonesia'),
    ingat: T`Belajar jam ${hhmm(S.remind.exam)} · tugas ${S.remind.taskH} jam sebelum`,
    libur: vacNow() ? T`Aktif sampai ${fdShort(vacNow().to)}` : (S.vac || []).some(v => v.from > ymd(new Date())) ? T`${(S.vac || []).filter(v => v.from > ymd(new Date())).length} libur terjadwal` : tx('Tidak aktif'),
    poin: T`${S.diff.length} tingkat kesulitan · ${S.levels.length} level`,
    data: tx(local ? 'Hanya di perangkat ini' : 'Tersimpan di akun'),
    tentang: T`Versi ${VERSION}`,
    widget: NATIVE ? wxSummary() : '',
    ach: T`${ACH.filter(a => S.ach && S.ach[a[0]]).length} dari ${ACH.length} terbuka`
  };
  const secs = {
    libur: ASEC === 'libur' ? vacSection() : '',
    widget: ASEC === 'widget' ? wxSection() : '',
    akun: `
    <section class="card">
      <div style="display:flex;gap:16px;align-items:center;flex-wrap:wrap">
        <button class="avatar lg av-edit" id="avEdit" data-av aria-label="Ubah foto profil"></button>
        <div style="flex:1;min-width:180px"><h2 style="margin:0">${esc(displayName())}</h2><div class="muted small">${local ? 'Mode tanpa akun · data hanya di perangkat ini' : esc(USER.email)}</div><div class="sync" style="padding:6px 0 0"></div></div>
      </div>
      <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:16px">
        ${local ? (sb ? `<button class="btn grad sm" id="toAcc">${I('cloud')}Buat akun / Masuk</button>` : `<button class="btn grad sm" id="toServer">${I('server')}Atur server akun</button>`) : `<button class="btn ghost sm" id="syncNow">${I('refresh')}Sinkronkan</button>`}
        <button class="btn ghost sm" id="logout">${I('logout')}${local ? 'Keluar mode lokal' : 'Keluar'}</button>
      </div>
    </section>
    <section class="card">
      <h2>Profil</h2><p class="sub">${local ? 'Nama yang tampil di aplikasi.' : 'Nama dan password akun Anda.'}</p>
      <div class="stack">
        <div class="form-row"><label class="field"><span>Nama panggilan</span><input class="input" id="pn" value="${esc(displayName())}"></label><button class="btn ghost" id="pnS">Simpan</button></div>
        ${local ? '' : `<div class="form-row"><label class="field"><span>Password baru</span><input class="input" id="pp" type="password" autocomplete="new-password" placeholder="Minimal 6 karakter"></label><button class="btn ghost" id="ppS">${I('lock')}Ubah</button></div>`}
      </div>
    </section>
    ${local ? '' : `<section class="card"><h2>Hapus akun</h2><p class="sub">${tx('Akun dan semua datanya dihapus dari server.')}</p><button class="btn danger" id="delAcc">${I('trash')}Hapus akun</button></section>`}`,
    tampilan: `
    <section class="card">
      <h2>Tema</h2><p class="sub">Pilih tema. Otomatis mengikuti pengaturan tablet.</p>
      <div class="theme-pick">
        <button data-t="light"><span class="sw sw-light"></span>${I('sun')}Terang</button>
        <button data-t="dark"><span class="sw sw-dark"></span>${I('moon')}Gelap</button>
        <button data-t="auto"><span class="sw sw-auto"></span>${I('monitor')}Otomatis</button>
      </div>
    </section>
    <section class="card">
      <h2>${tx('Warna aksen')}</h2><p class="sub">${tx('Warna tombol, sorotan, dan gradasi di seluruh aplikasi.')}</p>
      <div class="acc-pick">${ACCENTS.map(([k, n]) => `<button type="button" data-acc="${k}" data-accent="${k}" class="${accentPref() === k ? 'on' : ''}"><span class="dot">${I('check')}</span>${tx(n)}</button>`).join('')}</div>
    </section>
    <section class="card">
      <h2>Bahasa / Language</h2>
      <div class="seg" id="langPick" style="margin-top:6px"><button data-l="id" class="${LANG === 'id' ? 'on' : ''}">Bahasa Indonesia</button><button data-l="en" class="${LANG === 'en' ? 'on' : ''}">English</button></div>
    </section>
    <section class="card">
      <h2>Efek</h2>
      <div class="stack" style="gap:12px">
        <label class="switch"><input type="checkbox" id="fxg" ${FX.glass ? 'checked' : ''}>Efek kaca (liquid glass)</label>
        <label class="switch"><input type="checkbox" id="fxm" ${FX.motion ? 'checked' : ''}>Animasi halus</label>
        <label class="switch"><input type="checkbox" id="fxl" ${FX.lite ? 'checked' : ''}>${tx('Mode lancar (latar diam, kaca lebih ringan)')}</label>
        <p class="faint small" style="margin:0">Matikan salah satunya jika tablet terasa lambat atau baterai cepat habis.</p>
      </div>
    </section>`,
    ingat: `
    <section class="card">
      <h2>Waktu pengingat</h2><p class="sub">Atur kapan remind+ mengingatkan Anda.</p>
      <div class="stack">
        <label class="field"><span>Jam belajar (malam sebelum ujian)</span><input class="input" type="time" id="rx" value="${esc(S.remind.exam)}"></label>
        <label class="field"><span>Ingatkan tugas (jam sebelum deadline)</span><input class="input" type="number" inputmode="numeric" id="rh" value="${S.remind.taskH}"></label>
      </div>
    </section>
    <section class="card">
      <h2>Alarm & notifikasi</h2>
      <div class="stack">
        <label class="switch"><input type="checkbox" id="rs2" ${S.remind.siren ? 'checked' : ''}>Alarm darurat layar penuh + sirene</label>
        <div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center">
          <button class="btn alarm-btn sm" id="atest">${I('alarm')}Tes alarm</button>
          ${('Notification' in window) && Notification.permission === 'default' ? `<button class="btn soft sm" id="nb">${I('bell')}Izinkan notifikasi</button>` : ''}
          <button class="btn ghost sm" id="nt">${I('bell')}Tes notifikasi</button>
        </div>
        <span class="faint small">${T`Notifikasi: ${tx(notifSt)}`}</span>
        <p class="faint small" style="margin:0">${IS_IOS ? T`Di iPhone/iPad, notifikasi hanya muncul saat remind+ terbuka. Agar <b>pasti berbunyi walau aplikasi tertutup</b>, ketuk <b>Pengingat iPhone</b> pada ujian, tugas, atau kas, lalu simpan ke Kalender. Supaya tetap berbunyi saat Fokus aktif, buka <b>Pengaturan iPhone → Notifikasi → Kalender</b> lalu nyalakan <b>Notifikasi Sensitif Waktu</b>.` : T`Agar alarm <b>pasti berbunyi walau mode Jangan Ganggu aktif</b>, ketuk <b>Alarm HP</b> pada ujian atau tugas. Tombolnya muncul saat pengingat tinggal kurang dari 24 jam.`}</p>
      </div>
    </section>`,
    poin: `
    <section class="card">
      <h2>Aturan poin</h2><p class="sub">Berapa nilai usaha Anda.</p>
      <div class="stack">
        <div class="form-row"><label class="field"><span>Bonus belajar sebelum ujian</span><input class="input" type="number" inputmode="numeric" id="rb" value="${S.remind.examBonus}"></label>
        <label class="field"><span>Potongan poin jika telat (%)</span><input class="input" type="number" inputmode="numeric" id="rl" min="0" max="100" value="${S.remind.latePct}"></label></div>
      </div>
    </section>
    <section class="card">
      <div class="card-head"><h2>Tingkat kesulitan</h2><button class="btn soft sm" id="da">${I('plus')}Tambah</button></div>
      <div class="rows">${S.diff.map((d, i) => `<div class="r"><input class="input" data-dn="${i}" value="${esc(d.n)}"><input class="input w-num" type="number" inputmode="numeric" data-dp="${i}" value="${d.p}"><button class="icon-btn sm danger" data-dx="${i}" aria-label="Hapus">${I('x')}</button></div>`).join('')}</div>
    </section>
    <section class="card">
      <div class="card-head"><h2>Level</h2><button class="btn soft sm" id="la">${I('plus')}Tambah</button></div>
      <div class="rows">${S.levels.map((l, i) => `<div class="r"><input class="input" data-ln="${i}" value="${esc(l.n)}"><input class="input w-num" type="number" inputmode="numeric" data-lm="${i}" value="${l.min}" ${i === 0 ? 'disabled' : ''}>${i === 0 ? '<span style="width:38px;flex:none"></span>' : `<button class="icon-btn sm danger" data-lx="${i}" aria-label="Hapus">${I('x')}</button>`}</div>`).join('')}</div>
      <p class="faint small" style="margin:10px 0 0">Angka = total poin yang dibutuhkan untuk mencapai level.</p>
    </section>
    <section class="card">
      <h2>Koreksi poin</h2><p class="sub">Bonus atau potongan manual.</p>
      <div class="form-row"><label class="field"><span>Poin (+/−)</span><input class="input" type="number" inputmode="numeric" id="kp" placeholder="50 atau -30"></label><label class="field"><span>Alasan</span><input class="input" id="ka" placeholder="Opsional"></label><button class="btn ghost" id="kgo">Terapkan</button></div>
    </section>`,
    data: `
    <section class="card">
      <h2>Cadangan</h2><p class="sub">${local ? 'Data hanya tersimpan di perangkat ini. Buat cadangan secara rutin.' : 'Data tersimpan di akun dan di perangkat ini.'}</p>
      <div style="display:flex;gap:8px;flex-wrap:wrap">
        <button class="btn ghost" id="ex">${I('copy')}Salin cadangan</button>
        <button class="btn ghost" id="im">${I('upload')}Pulihkan cadangan</button>
        ${legacy && Array.isArray(legacy.log) && !isFresh(legacy) ? `<button class="btn ghost" id="imOld">${I('wand')}Impor data Poin Mandiri</button>` : ''}
      </div>
      <div id="bxw" hidden style="margin-top:12px"><textarea class="input" id="bx" rows="4" placeholder="Tempel teks cadangan di sini"></textarea><button class="btn" id="bxgo" style="margin-top:10px">Pulihkan</button></div>
    </section>
    <section class="card">
      <h2>Reset</h2><p class="sub">Poin, tugas, ujian, riwayat, dan pengaturan kembali ke awal. Tidak bisa dibatalkan.</p>
      <button class="btn danger" id="rs">${I('reset')}Reset data</button>
    </section>`,
    ach: achSection(),
    tentang: `
    <section class="card set-about">
      <img src="logo.svg" alt="" width="64" height="64" id="eggLogo" class="egg-logo" draggable="false">
      <h2>remind<b>+</b></h2>
      <div class="muted">${T`remind+ versi ${VERSION}`}</div>
      <div style="display:flex;gap:8px;flex-wrap:wrap;justify-content:center;margin-top:14px"><button class="btn soft sm" id="clog">${I('history')}${tx('Lihat changelog')}</button><button class="btn soft sm" id="gdOpen">${I('info')}${tx('Lihat panduan')}</button></div>
      ${NATIVE ? `<p class="faint small" style="margin:16px 0 0;max-width:420px">${tx('Aplikasi Android. Tambahkan widget: tekan lama layar utama → Widget → remind+.')}</p>${BUNDLED ? `<p class="faint small" style="margin:6px 0 0;max-width:420px">${T`Build ${APK_BUILD} · berjalan dari file di perangkat, tidak perlu internet untuk membuka aplikasi.`}</p><button class="btn soft sm" id="apkChk" style="margin-top:10px">${I('refresh')}${tx('Cek pembaruan aplikasi')}</button>` : ''}` : `<a class="btn ghost sm" style="margin-top:10px" href="https://github.com/vanoofiahkahi/poin-mandiri/releases/latest" target="_blank" rel="noopener">${I('upload')}${tx('Unduh aplikasi Android (dengan widget)')}</a>`}
    </section>`
  };

  if (!ASEC) {
    view().innerHTML = `
    <button class="card set-me" id="aMe">
      <span class="avatar lg" data-av></span>
      <span class="set-me-t"><b>${esc(displayName())}</b><span class="muted small">${local ? 'Mode tanpa akun' : esc(USER.email)}</span><span class="sync" style="padding:4px 0 0"></span></span>
      ${I('chevr', 'ic set-chev')}
    </button>
    <section class="card set-list">${ASECS.filter(x => x[0] !== 'akun' && (x[0] !== 'widget' || NATIVE)).map(([k, n, ic, tone]) => `
      <button class="set-row" data-sec="${k}"><span class="set-ico ${tone}">${I(ic)}</span><span class="set-t"><b>${n}</b><span>${esc(sum[k])}</span></span>${I('chevr', 'ic set-chev')}</button>`).join('')}
    </section>`;
    $('#aMe').onclick = () => aturGo('akun');
    $$('[data-sec]', view()).forEach(b => b.onclick = () => aturGo(b.dataset.sec));
  } else {
    const meta = ASECS.find(x => x[0] === ASEC) || ASECS[0];
    $('#title').textContent = tx(meta[1]);
    view().innerHTML = `<button class="set-back" id="aBack">${I('chevl')}<span>Pengaturan</span></button><div class="set-sec">${secs[ASEC] || ''}</div>`;
    $('#aBack').onclick = () => aturGo(null);
  }
  if (ADIR && motionOn()) {
    view().animate([{ opacity: 0, transform: `translateX(${ADIR * 40}px)`, filter: 'blur(8px)' }, { opacity: 1, transform: 'none', filter: 'blur(0)' }], { duration: SP_SOFT.d, easing: SP_SOFT.e });
    $$('.set-row, .set-sec > .card', view()).forEach((el, i) => el.animate([{ opacity: 0, transform: `translateX(${ADIR * 24}px)` }, { opacity: 1, transform: 'none' }], { duration: SP.d, delay: 50 + i * 40, easing: SP.e, fill: 'backwards' }));
  }
  ADIR = 0;
  setSync(SYNC.st, SYNC.txt);
  refreshThemeButtons();
  const c = (id, fn, ev = 'onclick') => { const el = $('#' + id, view()); if (el) el[ev] = fn; };
  const num = (v, min = 0) => Math.max(min, Math.round(Number(v) || 0));
  const on = (sel, fn) => $$(sel, view()).forEach(el => el.addEventListener('change', () => { fn(el); persist(); }));
  on('[data-dn]', el => S.diff[el.dataset.dn].n = el.value.trim() || tx('Tanpa nama'));
  on('[data-dp]', el => S.diff[el.dataset.dp].p = num(el.value, 1));
  on('[data-ln]', el => S.levels[el.dataset.ln].n = el.value.trim() || 'Level');
  on('[data-lm]', el => { S.levels[el.dataset.lm].min = num(el.value, 1); levelOf(S.earned); setTimeout(render, 0); });
  on('#rx', el => S.remind.exam = el.value || '19:00'); on('#rh', el => S.remind.taskH = num(el.value, 1));
  on('#rb', el => S.remind.examBonus = num(el.value, 0)); on('#rl', el => S.remind.latePct = Math.min(100, num(el.value, 0)));
  on('#rs2', el => S.remind.siren = el.checked);
  const rm = (attr, arr, keep) => $$('[data-' + attr + ']', view()).forEach(b => b.onclick = () => {
    if (S[arr].length <= keep) { toast(T`Minimal ${keep} item`); return; }
    S[arr].splice(Number(b.dataset[attr]), 1); persist(); render();
  });
  rm('dx', 'diff', 1); rm('lx', 'levels', 1);
  c('da', () => { S.diff.push({ n: tx('Baru'), p: 30 }); persist(); render(); });
  c('la', () => { const mx = Math.max(...S.levels.map(l => l.min)); S.levels.push({ n: tx('Level baru'), min: mx + 5000 }); persist(); render(); });
  $$('.theme-pick button', view()).forEach(b => b.onclick = e => themeTransition(() => setTheme(b.dataset.t), e));
  $$('.acc-pick button', view()).forEach(b => b.onclick = e => { if (b.dataset.acc === accentPref()) return; themeTransition(() => setAccent(b.dataset.acc), e); });
  $$('#langPick button', view()).forEach(b => b.onclick = () => { if (b.dataset.l === LANG) return; try { sessionStorage.setItem('remindplus:back', 'atur'); sessionStorage.setItem('remindplus:asec', 'tampilan'); } catch (e) {} setLang(b.dataset.l); });
  c('fxg', e => { setFx({ glass: e.target.checked }); toast(e.target.checked ? 'Efek kaca aktif' : 'Efek kaca dimatikan'); }, 'onchange');
  c('fxm', e => { setFx({ motion: e.target.checked }); toast(e.target.checked ? 'Animasi aktif' : 'Animasi dimatikan'); }, 'onchange');
  c('fxl', e => { setFx({ lite: e.target.checked }); toast(tx(e.target.checked ? 'Mode lancar aktif' : 'Mode lancar dimatikan')); }, 'onchange');
  // akun
  c('pnS', async () => {
    const n = $('#pn').value.trim(); if (!n) return;
    if (local) { S.profile.name = n; persist(); render(); toast('Nama disimpan'); return; }
    try { await sb.updateUser({ data: { name: n } }); USER.name = n; render(); toast('Nama disimpan'); } catch (e) { toast(tr(e)); }
  });
  c('ppS', async () => {
    const p = $('#pp').value; if (p.length < 6) { toast('Password minimal 6 karakter'); return; }
    try { await sb.updateUser({ password: p }); $('#pp').value = ''; toast('Password diubah'); } catch (e) { toast(tr(e)); }
  });
  c('syncNow', async () => { if (S.meta.dirty) await pushNow(); await pull(true); });
  c('toAcc', () => { lsDel(LOCAL_MODE_KEY); USER = null; showAuth('signup'); });
  c('toServer', () => { lsDel(LOCAL_MODE_KEY); USER = null; showAuth('server'); });
  c('logout', logout);
  c('clog', changelogModal);
  c('gdOpen', guideModal);
  if (ASEC === 'libur') vacBind(view());
  if (ASEC === 'widget') wxBind(view());
  const ac = $('#apkChk', view()); if (ac) ac.onclick = () => apkCheck(true);
  if ($('#eggLogo')) eggBind($('#eggLogo'));
  c('avEdit', avatarModal);
  c('delAcc', deleteAccount);
  // pengingat
  c('atest', () => { const v = S.remind.siren; S.remind.siren = true; alarm({ id: 'test', title: tx('Tes alarm'), body: tx('Beginilah bunyi pengingat ujian dan deadline.') }); S.remind.siren = v; });
  c('nb', async () => { try { await Notification.requestPermission(); } catch (e) {} if (Notification.permission === 'granted') { regPeriodic(); toast('Notifikasi aktif'); } render(); });
  c('nt', async () => { if (!(await notify({ id: 'test', title: 'remind+', body: tx('Notifikasi berfungsi. Semangat belajar!') }))) toast('Izinkan notifikasi dulu'); });
  // koreksi
  c('kgo', async () => {
    const p = Math.round(Number($('#kp').value)); if (!p) { $('#kp').focus(); return; }
    if (p < 0 && -p > S.balance && !await ask('Saldo jadi minus', 'Lanjutkan koreksi ini?', 'Lanjutkan')) return;
    add(p, 'Koreksi: ' + ($('#ka').value.trim() || 'manual'), 'koreksi'); render(); toast('Saldo diperbarui');
  });
  // data
  c('ex', async () => {
    const t = JSON.stringify(Object.assign({}, S, { meta: undefined }));
    try { await navigator.clipboard.writeText(t); toast('Cadangan disalin. Simpan di catatan Anda.'); }
    catch (e) { $('#bxw').hidden = false; $('#bxgo').hidden = true; $('#bx').value = t; $('#bx').select(); toast('Salin teks di kotak'); }
  });
  c('im', () => { $('#bxw').hidden = false; $('#bxgo').hidden = false; $('#bx').value = ''; $('#bx').focus(); });
  c('bxgo', async () => {
    let d; try { d = JSON.parse($('#bx').value); if (typeof d !== 'object' || !Array.isArray(d.log)) throw 0; } catch (e) { toast('Teks cadangan tidak valid'); return; }
    if (!await ask('Pulihkan cadangan?', 'Semua data sekarang diganti dengan isi cadangan.', 'Pulihkan', 'danger solid')) return;
    const meta = S.meta; merge(d); S.meta = meta; persist(); render(); toast('Data dipulihkan');
  });
  c('imOld', async () => {
    if (!await ask('Impor data Poin Mandiri?', T`Data sekarang diganti dengan data dari aplikasi lama (${fmt(legacy.balance)} poin).`, 'Impor', 'grad')) return;
    const meta = S.meta; merge(legacy); S.meta = meta; markMigrated(LEGACY_KEY); persist(); render(); toast('Data lama diimpor');
  });
  c('rs', async () => {
    if (!await ask('Reset semua data?', 'Poin, tugas, ujian, riwayat, dan pengaturan kembali ke awal. Tidak bisa dibatalkan.', 'Reset', 'danger solid')) return;
    const meta = S.meta, prof = S.profile; S = clone(DEF); S.meta = meta; S.profile = prof; persist(); render(); toast('Data direset');
  });
}
async function logout() {
  if (USER.local) {
    if (!await ask('Keluar dari mode lokal?', 'Data tetap tersimpan di perangkat ini dan bisa dipindahkan ke akun saat Anda masuk.', 'Keluar')) return;
    lsDel(LOCAL_MODE_KEY); USER = null; showAuth('login'); return;
  }
  if (S.meta.dirty) await pushNow();
  if (S.meta.dirty && !await ask('Ada perubahan belum tersinkron', 'Perubahan terakhir belum terkirim karena offline. Jika keluar sekarang, perubahan itu tidak masuk ke akun.', 'Tetap keluar', 'danger solid')) return;
  const id = USER.id;
  LOGGING_OUT = true; await sb.signOut(); LOGGING_OUT = false;
  lsDel(stateKey(id)); USER = null;
  showAuth('login', { info: 'Anda sudah keluar.', error: '' });
}
async function deleteAccount() {
  const v = await modal({
    title: 'Hapus akun permanen?',
    html: `<p>${T`Akun <b>${esc(USER.email)}</b> dan seluruh datanya akan dihapus dari server. Tindakan ini tidak bisa dibatalkan.`}</p><label class="field" style="margin-top:12px"><span>${T`Ketik ${tx('HAPUS')} untuk konfirmasi`}</span><input class="input" id="cf" autocomplete="off"></label>`,
    actions: [{ label: 'Batal', cls: 'ghost', value: false }, { label: 'Hapus akun', cls: 'danger solid', validate: m => $('#cf', m).value.trim().toUpperCase() === tx('HAPUS'), value: true }]
  });
  if (!v) return;
  try {
    await sb.rpc('delete_my_account');
    const id = USER.id;
    LOGGING_OUT = true; await sb.signOut(); LOGGING_OUT = false;
    lsDel(stateKey(id)); USER = null;
    showAuth('login', { info: 'Akun Anda sudah dihapus.', error: '' });
  } catch (e) { toast(tr(e)); }
}

/* ================= Widget jadwal berikutnya (Beranda) ================= */
/* Tampilkan pelajaran sekarang; setelah lewat setengah jalan, tampilkan juga pelajaran berikutnya */
function ttWidget() {
  const today = ymd(new Date()), nm = nowMin();
  const lessonCard = (s, d, kind) => {
    const sub = subjOf(s.it.s), ex = ttExamFor(d, s), note = s.it.note;
    const isNow = kind === 'now', p = isNow ? Math.min(1, Math.max(0, (nm - s.a) / (s.b - s.a))) : 0;
    return `<div class="w-les ${kind}" style="--h:${subjHue(s.it.s)}">
      <div class="w-lbl">${kind === 'now' ? `<i class="w-live"></i>${tx('Sekarang')}` : kind === 'next' ? tx('Berikutnya') : kind === 'first' ? tx('Pelajaran pertama') : esc(kind)}<span>${fromMin(s.a)}–${fromMin(s.b)}</span></div>
      <div class="w-subj">${esc(subjName(s.it.s))}${ex ? ` <span class="tt-exam">${I('cap')}${T`Ujian${''}`}</span>` : ''}</div>
      <div class="w-meta">${sub && sub.t ? esc(sub.t) : ''}${note ? `<span class="w-note">${I('pencil')}${esc(note)}</span>` : ''}</div>
      ${isNow ? `<div class="w-bar"><i style="width:${(p * 100).toFixed(1)}%"></i></div><div class="w-left">${T`sisa ${s.b - nm} menit`}</div>` : ''}
    </div>`;
  };
  const wrap = (body, sub) => `<section class="card w-card" data-go2="jadwal"><div class="w-head"><span class="w-ico">${I('cal')}</span><b>${tx('Jadwal berikutnya')}</b><span class="faint small">${sub || ''}</span>${I('chevr', 'ic set-chev')}</div>${body}</section>`;
  const vc = vacNow();
  if (vc) {
    let nx = '';
    for (let k = 1; k <= 30 && !nx; k++) { const d = addDays(vc.to, k); if (!ttHas(d) || vacOf(d)) continue; const l2 = ttSlots(S.tt[d]).filter(s => s.it.k !== 'b'); if (l2.length) nx = lessonCard(l2[0], d, fd(ymdMs(d))); }
    const left = dayDiff(ymdMs(vc.to)) + 1;
    return wrap(`<div class="w-vac"><span>${I('palm')}</span><div><b>${esc(vc.n)}</b><small>${T`Libur sampai ${fd(ymdMs(vc.to))}`} · ${left === 1 ? tx('hari terakhir') : T`sisa ${left} hari`}</small></div></div>` + nx, tx('Mode libur'));
  }
  const slots = ttHas(today) ? ttSlots(S.tt[today]) : [];
  const les = slots.filter(s => s.it.k !== 'b');
  if (les.length && nm < les[les.length - 1].b) {
    const cur = slots.find(s => nm >= s.a && nm < s.b);
    const nextL = les.find(s => s.a >= (cur ? cur.b : nm));
    const left = les.filter(s => s.b > nm).length;
    let body = '';
    if (!cur && nm < slots[0].a) body = lessonCard(les[0], today, 'first') + `<div class="w-soon">${T`Mulai dalam ${fmtDur(les[0].a - nm)}`}</div>`;
    else if (cur && cur.it.k === 'b') body = `<div class="w-brk"><i class="w-live"></i>${esc(tx(cur.it.l) || tx('Istirahat'))}<span>${T`sampai ${fromMin(cur.b)}`}</span></div>` + (nextL ? lessonCard(nextL, today, 'next') : '');
    else if (cur) body = lessonCard(cur, today, 'now') + ((nm - cur.a) / (cur.b - cur.a) >= .5 && nextL ? lessonCard(nextL, today, 'next') : '');
    else if (nextL) body = lessonCard(nextL, today, 'next');
    return wrap(body, T`${left} pelajaran lagi hari ini`);
  }
  for (let k = 1; k <= 7; k++) {
    const d = addDays(today, k);
    if (!ttHas(d)) continue;
    const l2 = ttSlots(S.tt[d]).filter(s => s.it.k !== 'b');
    if (!l2.length) continue;
    return wrap(lessonCard(l2[0], d, k === 1 ? tx('Besok') : fd(ymdMs(d))), T`${l2.length} pelajaran`);
  }
  return wrap(`<p class="muted small" style="margin:6px 0 0">${tx('Isi jadwal pelajaran agar pelajaran berikutnya tampil di sini.')}</p>`, '');
}
const fmtDur = m => m >= 60 ? T`${Math.floor(m / 60)} jam ${m % 60} menit` : T`${m} menit`;

/* ================= Catatan per pelajaran ================= */
async function ttNoteModal(it) {
  const v = await modal({ title: tx('Catatan pelajaran'),
    html: `<p class="muted small" style="margin:0 0 10px">${esc(subjName(it.s))}</p><textarea class="input" id="tnN" rows="3" placeholder="${esc(tx('Contoh: bawa kalkulator, hal. 45–50'))}">${esc(it.note || '')}</textarea>`,
    actions: [{ label: 'Batal', cls: 'ghost', value: null }, { label: 'Simpan', cls: 'grad', get: m => ({ v: $('#tnN', m).value.trim() }) }] });
  return v;
}
const stripNotes = items => clone(items).map(x => { delete x.note; return x; });

/* ================= PR setelah pelajaran ================= */
function hwPending() {
  const today = ymd(new Date()), nm = nowMin();
  if (!ttHas(today) || vacOf(today)) return [];
  const asked = (S.hwAsk && S.hwAsk[today]) || [];
  return ttSlots(S.tt[today]).filter(s => s.it.k !== 'b' && s.b <= nm && nm - s.b < 10 * 60 && !asked.includes(s.i + ':' + s.it.s));
}
function hwMark(s) {
  const today = ymd(new Date());
  S.hwAsk = S.hwAsk || {};
  for (const k in S.hwAsk) if (k < addDays(today, -3)) delete S.hwAsk[k];
  (S.hwAsk[today] = S.hwAsk[today] || []).push(s.i + ':' + s.it.s);
  persist();
}
/* Deadline otomatis: pelajaran yang sama berikutnya di jadwal, atau besok pagi */
function hwDeadline(sid) {
  const today = ymd(new Date());
  for (let k = 1; k <= 21; k++) {
    const d = addDays(today, k); if (!ttHas(d)) continue;
    const s = ttSlots(S.tt[d]).find(x => x.it.k !== 'b' && x.it.s === sid);
    if (s) return d + 'T' + rawMin(s.a);
  }
  return addDays(today, 1) + 'T07:00';
}
async function hwModal(s) {
  const name = subjName(s.it.s);
  const v = await modal({ title: T`PR ${name}`,
    html: `<div class="stack">
      <label class="field"><span>${tx('Nama tugas')}</span><input class="input" id="hwN" value="${esc(T`PR ${name}`)}"></label>
      <label class="field"><span>${tx('Kesulitan')}</span><select class="input" id="hwD">${S.diff.map((d, i) => `<option value="${i}" ${i === 1 ? 'selected' : ''}>${T`${esc(tx(d.n))} · ${d.p} poin`}</option>`).join('')}</select></label>
      <label class="field"><span>${tx('Deadline')}</span><input class="input" id="hwL" type="datetime-local" value="${hwDeadline(s.it.s)}"></label>
      <p class="faint small" style="margin:0">${tx('Deadline otomatis diisi dengan pelajaran yang sama berikutnya di jadwal.')}</p></div>`,
    actions: [{ label: 'Batal', cls: 'ghost', value: null }, { label: 'Tambah', cls: 'grad', get: m => ({ n: $('#hwN', m).value.trim() || T`PR ${name}`, d: S.diff[+$('#hwD', m).value] || S.diff[0], dl: $('#hwL', m).value || '' }) }] });
  if (!v) return false;
  S.tasks.unshift({ id: uid(), n: v.n, d: v.d.n, p: v.d.p, done: false, dl: v.dl, c: Date.now(), hw: 1 });
  hwMark(s); toast(tx('PR ditambahkan ke Tugas'), { label: 'Lihat', fn: () => go('tugas') });
  return true;
}

/* ================= Rencana belajar ujian ================= */
const examDaysLeft = e => dayDiff(examAt(e));
const examCount = e => { const n = examDaysLeft(e); return n > 0 ? T`H-${n}` : n === 0 ? tx('Hari H') : ''; };
function planSpread(e) {
  const t = e.topics || [], open = t.filter(x => !x.done);
  if (!open.length) return;
  const today = ymd(new Date()), last = addDays(e.tgl, -1);
  const days = []; for (let d = today; d <= last && days.length < 60; d = addDays(d, 1)) days.push(d);
  if (!days.length) days.push(today);
  open.forEach((x, i) => { x.d = days[Math.min(days.length - 1, Math.floor(i * days.length / open.length))]; });
}
function topicToggle(e, x) {
  x.done = !x.done;
  if (x.done) x.lg = add(5, 'Topik ujian: ' + x.n + ' (' + e.mapel + ')', 'ujian');
  else { if (x.lg) undoLog(x.lg); x.lg = null; }
  persist();
}
async function planModal(e) {
  e.topics = e.topics || [];
  const list = () => {
    const t = e.topics, dn = t.filter(x => x.done).length;
    return `<div class="pl-top"><span class="chip warn">${I('cap')}${examCount(e) || fd(examAt(e))}</span><span class="faint small">${T`${dn}/${t.length} topik selesai`}</span></div>
      ${t.length ? `<div class="w-bar" style="margin:10px 0 14px"><i style="width:${t.length ? dn / t.length * 100 : 0}%"></i></div>` : ''}
      <div class="pl-list">${t.map((x, i) => `<div class="pl-row ${x.done ? 'done' : ''}"><button type="button" class="check ${x.done ? 'on' : ''}" data-pt="${i}" aria-label="Tandai selesai">${I('check')}</button><div class="pl-t"><b>${esc(x.n)}</b><span>${x.d ? fd(ymdMs(x.d)) : tx('Belum dijadwalkan')}</span></div><button type="button" class="icon-btn sm danger" data-px="${i}" aria-label="Hapus">${I('x')}</button></div>`).join('') || `<p class="faint small">${tx('Tulis bab atau materi yang perlu dipelajari, lalu remind+ membaginya ke hari-hari sebelum ujian.')}</p>`}</div>`;
  };
  const p = modal({ title: T`Rencana belajar: ${e.mapel}`, wide: true,
    html: `<div class="form-row"><label class="field grow2"><span>${tx('Topik / bab')}</span><input class="input" id="plN" placeholder="${esc(tx('Contoh: Bab 3 – Sel'))}"></label><button type="button" class="btn soft" id="plA">${I('plus')}Tambah</button></div>
      <div id="plL" style="margin-top:14px">${list()}</div>
      <button type="button" class="btn ghost sm" id="plS" style="margin-top:12px">${I('refresh')}${tx('Bagi ulang ke hari-hari')}</button>`,
    actions: [{ label: 'Selesai', cls: 'grad', value: true }] });
  const m = $('#modal');
  const redraw = () => { $('#plL', m).innerHTML = list(); bind(); };
  const bind = () => {
    $$('[data-pt]', m).forEach(b => b.onclick = () => { const x = e.topics[+b.dataset.pt]; topicToggle(e, x); redraw(); if (x.done) toast(T`+${5} poin`); });
    $$('[data-px]', m).forEach(b => b.onclick = () => { e.topics.splice(+b.dataset.px, 1); planSpread(e); persist(); redraw(); });
  };
  const addT = () => { const v = $('#plN', m).value.trim(); if (!v) return; e.topics.push({ id: uid(), n: v, d: '', done: false }); planSpread(e); persist(); $('#plN', m).value = ''; redraw(); $('#plN', m).focus(); };
  $('#plA', m).onclick = addT; $('#plN', m).onkeydown = ev => { if (ev.key === 'Enter') addT(); };
  $('#plS', m).onclick = () => { planSpread(e); persist(); redraw(); toast(tx('Topik dibagi ulang')); };
  bind();
  await p; render();
}
function todayTopics() {
  const today = ymd(new Date()), out = [];
  S.exams.filter(e => !e.done && e.topics).forEach(e => e.topics.forEach(x => { if (!x.done && x.d && x.d <= today) out.push({ e, x }); }));
  return out;
}
function planHomeCard() {
  const tt = todayTopics(); if (!tt.length) return '';
  return `<section class="card" style="margin-top:16px"><div class="card-head"><h2>${tx('Rencana belajar hari ini')}</h2><span class="faint small">${T`${tt.length} topik`}</span></div>
    <div class="pl-list">${tt.slice(0, 6).map(({ e, x }) => `<div class="pl-row"><button type="button" class="check" data-ht="${e.id}:${x.id}" aria-label="Tandai selesai">${I('check')}</button><div class="pl-t"><b>${esc(x.n)}</b><span>${esc(exLabel(e.mapel))} · ${examCount(e)}${x.d < ymd(new Date()) ? ' · ' + tx('tertunda') : ''}</span></div></div>`).join('')}</div></section>`;
}

/* ================= Streak & pembeku streak ================= */
const FREEZE_COST = 50;
function activeDays() {
  const s = new Set(S.log.filter(l => l.p > 0).map(l => sod(Date.parse(l.t))));
  (S.freeze || []).forEach(d => s.add(ymdMs(d)));
  return s;
}
function bestStreak() {
  const ds = [...activeDays()].sort((a, b) => a - b); let best = 0, run = 0, prev = null;
  for (const d of ds) { run = prev !== null && (Math.round((d - prev) / DAY) === 1 || vacGapOk(prev, d)) ? run + 1 : 1; best = Math.max(best, run); prev = d; }
  return best;
}
function freezeState() {
  const today = ymd(new Date()), act = activeDays(), st = streak();
  const frozen = (S.freeze || []).includes(today), activeToday = act.has(ymdMs(today));
  const recent = (S.freeze || []).filter(d => d > addDays(today, -7)).length;
  return { st, frozen, can: st > 0 && !activeToday && !frozen && recent < 2 && !vacNow(), recent };
}
async function freezeStreak() {
  if (S.balance < FREEZE_COST) { toast(T`Butuh ${FREEZE_COST} poin`); return; }
  if (!await ask(tx('Lindungi streak hari ini?'), T`${FREEZE_COST} poin dipakai agar streak ${streak()} hari tetap aman walau hari ini tidak belajar. Maksimal 2 kali per minggu.`, 'Lindungi', 'grad')) return;
  S.freeze = S.freeze || []; S.freeze.push(ymd(new Date())); if (S.freeze.length > 60) S.freeze = S.freeze.slice(-60);
  add(-FREEZE_COST, 'Pembeku streak', 'freeze'); render(); toast(tx('❄️ Streak aman hari ini'));
}

/* ================= Ringkasan mingguan ================= */
function weekKey(d) { return weekOf(ymd(d))[0]; }
function weekReport(monday) {
  const start = ymdMs(monday), end = start + 7 * DAY;
  const L = S.log.filter(l => { const t = Date.parse(l.t); return t >= start && t < end; });
  const pts = L.filter(l => l.p > 0).reduce((a, l) => a + l.p, 0);
  const study = L.filter(l => l.kind === 'belajar');
  const mins = study.reduce((a, l) => a + (l.min || 0), 0);
  const per = {};
  study.forEach(l => {
    const topic = String(l.what || '').replace(/^Belajar \d+ menit:?\s*/, '').toLowerCase();
    const s = S.subj.find(x => topic && topic.includes(x.n.toLowerCase()));
    const k = s ? s.n : tx('Lainnya'); per[k] = (per[k] || 0) + (l.min || 0);
  });
  const tasks = S.tasks.filter(t => t.done && t.at && Date.parse(t.at) >= start && Date.parse(t.at) < end);
  const late = tasks.filter(t => t.late).length;
  const days = {}; L.filter(l => l.p > 0).forEach(l => { const d = ymd(new Date(l.t)); days[d] = (days[d] || 0) + l.p; });
  const best = Object.entries(days).sort((a, b) => b[1] - a[1])[0];
  const nStart = addDays(monday, 7), nEnd = addDays(monday, 14);
  const exams = S.exams.filter(e => !e.done && e.tgl >= nStart && e.tgl < nEnd).sort((a, b) => examAt(a) - examAt(b));
  return { pts, mins, per, tasks: tasks.length, late, best, exams, monday, act: Object.keys(days).length };
}
function weekCardHtml() {
  const now = new Date(), dow = now.getDay();
  const show = (dow === 0 && now.getHours() >= 15) || dow === 1;
  if (!show) return '';
  const mon = dow === 0 ? weekKey(now) : addDays(weekKey(now), -7);
  if (S.wkSeen === mon) return '';
  const r = weekReport(mon);
  return `<section class="card wk-card" style="margin-top:16px"><div class="card-head"><div><h2>${tx('Ringkasan minggu ini')}</h2><div class="muted small">${fd(ymdMs(mon))} – ${fd(ymdMs(addDays(mon, 6)))}</div></div><button class="icon-btn sm" id="wkX" aria-label="Tutup">${I('x')}</button></div>
    <div class="egg-stats wk-stats"><div><b class="num">+${fmt(r.pts)}</b><span>${tx('poin')}</span></div><div><b class="num">${r.act}</b><span>${tx('hari aktif')}</span></div><div><b class="num">${r.tasks}</b><span>${tx('tugas selesai')}</span></div><div><b class="num">${r.exams.length}</b><span>${tx('ujian minggu depan')}</span></div></div>
    <button class="btn soft sm" id="wkO" style="margin-top:12px">${I('history')}${tx('Lihat ringkasan lengkap')}</button></section>`;
}
function weekModal(mon) {
  mon = mon || weekKey(new Date());
  const r = weekReport(mon);
  const prevM = addDays(mon, -7), nextM = addDays(mon, 7), canNext = nextM <= weekKey(new Date());
  const p = modal({ title: tx('Ringkasan mingguan'), wide: true,
    html: `<div class="wk-nav"><button type="button" class="icon-btn sm" data-wm="${prevM}" aria-label="Minggu sebelumnya">${I('chevl')}</button><b>${fd(ymdMs(mon))} – ${fd(ymdMs(addDays(mon, 6)))}</b><button type="button" class="icon-btn sm" data-wm="${nextM}" ${canNext ? '' : 'disabled'} aria-label="Minggu berikutnya">${I('chevr')}</button></div>
      <div class="egg-stats wk-stats"><div><b class="num">+${fmt(r.pts)}</b><span>${tx('poin')}</span></div><div><b class="num">${r.act}</b><span>${tx('hari aktif')}</span></div><div><b class="num">${r.tasks}</b><span>${T`tugas selesai · ${r.late} terlambat`}</span></div><div><b class="num">${r.best ? fmt(r.best[1]) : 0}</b><span>${r.best ? T`hari terbaik: ${fd(ymdMs(r.best[0]))}` : tx('hari terbaik')}</span></div></div>
      <h4 class="wk-h">${tx('Ujian minggu depan')}</h4>
      ${r.exams.length ? `<div class="pl-list">${r.exams.map(e => `<div class="pl-row"><span class="w-ico">${I('cap')}</span><div class="pl-t"><b>${esc(e.mapel)}</b><span>${fd(examAt(e))} · ${hhmm(e.jam)}</span></div></div>`).join('')}</div>` : `<p class="faint small">${tx('Tidak ada ujian minggu depan.')}</p>`}`,
    actions: [{ label: 'Tutup', cls: 'grad', value: true }] });
  const m = $('#modal');
  $$('[data-wm]', m).forEach(b => b.onclick = () => { m._wm = b.dataset.wm; $('.acts .btn', m).click(); });
  p.then(() => { const w = m._wm; m._wm = null; if (w) setTimeout(() => weekModal(w), 220); });
}

/* ================= Pencapaian ================= */
function achStats() {
  const done = S.tasks.filter(t => t.done);
  return {
    tasks: done.length, ontime: done.filter(t => t.dl && !t.late).length,
    mins: S.log.filter(l => l.kind === 'belajar').reduce((a, l) => a + (l.min || 0), 0),
    best: bestStreak(), lvl: levelOf(S.earned).i + 1, earned: S.earned,
    studied: S.exams.filter(e => e.studied).length,
    plan: S.exams.some(e => e.topics && e.topics.length >= 2 && e.topics.every(x => x.done)),
    kas: S.kasPay.filter(p => p.ontime).length,
    ttWeek: Object.keys(S.tt).reduce((a, d) => { if (ttHas(d)) { const k = weekKey(new Date(d + 'T00:00')); a[k] = (a[k] || 0) + 1; } return a; }, {}),
    hw: S.tasks.filter(t => t.hw).length,
    grade: (S.grades || []).some(g => g.max && g.v / g.max >= .9),
    egg: !!S.eggFound
  };
}
const ACH = [
  ['task1', '✅', 'Langkah pertama', 'Selesaikan 1 tugas', s => s.tasks, 1],
  ['task10', '📝', 'Rajin mengerjakan', 'Selesaikan 10 tugas', s => s.tasks, 10],
  ['task50', '🚀', 'Mesin tugas', 'Selesaikan 50 tugas', s => s.tasks, 50],
  ['ontime10', '⏱️', 'Tepat waktu', '10 tugas selesai sebelum deadline', s => s.ontime, 10],
  ['streak3', '🔥', 'Mulai panas', 'Streak 3 hari', s => s.best, 3],
  ['streak7', '🌟', 'Seminggu penuh', 'Streak 7 hari', s => s.best, 7],
  ['streak30', '👑', 'Sebulan konsisten', 'Streak 30 hari', s => s.best, 30],
  ['exam1', '🎯', 'Siap ujian', 'Belajar sebelum ujian', s => s.studied, 1],
  ['plan', '🗺️', 'Rencana tuntas', 'Selesaikan semua topik rencana belajar satu ujian', s => s.plan ? 1 : 0, 1],
  ['hw5', '🎒', 'Tidak ada PR terlewat', 'Catat 5 PR dari jadwal', s => s.hw, 5],
  ['kas5', '💰', 'Bendahara teladan', 'Bayar kas tepat waktu 5 kali', s => s.kas, 5],
  ['ttweek', '📅', 'Jadwal lengkap', 'Isi jadwal 6 hari dalam satu minggu', s => Math.max(0, ...Object.values(s.ttWeek)), 6],
  ['lvl3', '⬆️', 'Naik kelas', 'Capai level 3', s => s.lvl, 3],
  ['pts1000', '💎', 'Seribu poin', 'Kumpulkan 1.000 poin', s => s.earned, 1000],
  ['grade90', '🏆', 'Nilai gemilang', 'Dapat nilai 90 atau lebih', s => s.grade ? 1 : 0, 1],
  ['egg', '🥚', 'Penjelajah', 'Temukan rahasia remind+', s => s.egg ? 1 : 0, 1]
];
function achCheck() {
  if (!USER) return;
  const st = achStats(), got = ACH.filter(a => a[4](st) >= a[5]).map(a => a[0]);
  if (!S.ach || typeof S.ach !== 'object') { S.ach = {}; got.forEach(id => S.ach[id] = nowIso()); saveLocal(); return; }
  const fresh = got.filter(id => !S.ach[id]);
  if (!fresh.length) return;
  fresh.forEach(id => S.ach[id] = nowIso()); persist();
  const a = ACH.find(x => x[0] === fresh[0]);
  setTimeout(() => toast(T`🏅 Pencapaian baru: ${a[1]} ${tx(a[2])}` + (fresh.length > 1 ? ' ' + T`+${fresh.length - 1} lagi` : ''), { label: 'Lihat', fn: () => { go('atur'); aturGo('ach'); } }), 900);
}
function achSection() {
  const st = achStats(), n = ACH.filter(a => S.ach && S.ach[a[0]]).length;
  return `<section class="card"><div class="card-head"><h2>${T`${n} dari ${ACH.length} terbuka`}</h2></div>
    <div class="w-bar" style="margin-bottom:16px"><i style="width:${n / ACH.length * 100}%"></i></div>
    <div class="ach-grid">${ACH.map(([id, e, name, desc, f, goal]) => {
      const on = S.ach && S.ach[id], v = Math.min(goal, f(st));
      return `<div class="ach ${on ? 'on' : ''}"><span class="ach-e">${on ? e : '🔒'}</span><b>${tx(name)}</b><span>${tx(desc)}</span>${on ? `<small>${new Date(S.ach[id]).toLocaleDateString(LOC, { day: 'numeric', month: 'short', year: 'numeric' })}</small>` : goal > 1 ? `<div class="w-bar sm"><i style="width:${v / goal * 100}%"></i></div><small>${fmt(v)} / ${fmt(goal)}</small>` : ''}</div>`;
    }).join('')}</div></section>`;
}

/* ================= Nilai (opsional per mata pelajaran) ================= */
const gradeSubj = () => S.subj.filter(s => s.g);
const pct = g => g.max ? g.v / g.max * 100 : 0;
async function gradeModal(pre) {
  const subs = gradeSubj(); if (!subs.length) { toast(tx('Aktifkan nilai di mata pelajaran dulu')); return; }
  pre = pre || {};
  const v = await modal({ title: tx('Tambah nilai'),
    html: `<div class="stack">
      <label class="field"><span>${tx('Mata pelajaran')}</span><select class="input" id="gS">${subs.map(s => `<option value="${s.id}" ${pre.s === s.id ? 'selected' : ''}>${esc(s.n)}</option>`).join('')}</select></label>
      <label class="field"><span>${tx('Nama penilaian')}</span><input class="input" id="gN" value="${esc(pre.n || '')}" placeholder="${esc(tx('Contoh: Ulangan Bab 3'))}"></label>
      <div class="form-row"><label class="field"><span>${tx('Nilai yang didapat')}</span><input class="input" id="gV" type="number" inputmode="decimal" min="0" step="0.5" placeholder="85"></label><label class="field"><span>${tx('Nilai maksimal')}</span><input class="input" id="gM" type="number" inputmode="decimal" min="1" value="100"></label></div>
      <label class="field"><span>${tx('Tanggal')}</span><input class="input" id="gD" type="date" value="${pre.d || ymd(new Date())}"></label></div>`,
    actions: [{ label: 'Batal', cls: 'ghost', value: null }, { label: 'Simpan', cls: 'grad', validate: m => $('#gV', m).value !== '' && Number($('#gM', m).value) > 0, get: m => ({ s: $('#gS', m).value, n: $('#gN', m).value.trim() || tx('Penilaian'), v: Number($('#gV', m).value), max: Number($('#gM', m).value) || 100, d: $('#gD', m).value || ymd(new Date()) }) }] });
  if (!v) return;
  S.grades = S.grades || []; S.grades.push(Object.assign({ id: uid() }, v)); persist(); render(); toast(tx('Nilai disimpan'));
}
function spark(arr) {
  if (arr.length < 2) return '';
  const w = 120, h = 34, mn = Math.min(...arr, 60), mx = Math.max(...arr, 100), k = mx - mn || 1;
  const pts = arr.map((v, i) => `${(i / (arr.length - 1) * w).toFixed(1)},${(h - 3 - (v - mn) / k * (h - 6)).toFixed(1)}`).join(' ');
  return `<svg class="g-spark" viewBox="0 0 ${w} ${h}" width="${w}" height="${h}" aria-hidden="true"><polyline points="${pts}" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"/></svg>`;
}
function gradesView() {
  const subs = gradeSubj();
  if (!subs.length) return `<section class="card"><div class="empty">${I('trophy')}<b>${tx('Pelacak nilai belum aktif')}</b>${tx('Pilih mata pelajaran yang nilainya ingin kamu catat. Mapel lain tidak ikut tampil.')}<div style="margin-top:14px"><button class="btn grad sm" id="gEn">${I('book')}${tx('Pilih mata pelajaran')}</button></div></div></section>`;
  const G = S.grades || [];
  const all = G.filter(g => subs.some(s => s.id === g.s));
  const avg = all.length ? all.reduce((a, g) => a + pct(g), 0) / all.length : 0;
  return `<section class="card"><div class="card-head"><div><h2>${tx('Nilai')}</h2><div class="muted small">${all.length ? T`Rata-rata semua: ${avg.toFixed(1)}` : tx('Belum ada nilai')}</div></div><div style="display:flex;gap:6px"><button class="icon-btn sm" id="gEn" aria-label="Pilih mata pelajaran">${I('book')}</button><button class="btn grad sm" id="gAdd">${I('plus')}${tx('Nilai')}</button></div></div></section>
  <div class="g-grid">${subs.map(s => {
    const g = G.filter(x => x.s === s.id).sort((a, b) => a.d.localeCompare(b.d));
    const a = g.length ? g.reduce((t, x) => t + pct(x), 0) / g.length : null;
    const trend = g.length >= 2 ? pct(g[g.length - 1]) - pct(g[g.length - 2]) : 0;
    return `<section class="card g-card" style="--h:${s.h}"><div class="g-head"><div style="min-width:0"><b>${esc(s.n)}</b><span class="faint small">${T`${g.length} nilai`}</span></div><div class="g-avg">${a === null ? '–' : a.toFixed(1)}${g.length >= 2 ? `<small class="${trend >= 0 ? 'plus' : 'minus'}">${trend >= 0 ? '▲' : '▼'} ${Math.abs(trend).toFixed(1)}</small>` : ''}</div></div>
      ${spark(g.slice(-10).map(pct))}
      <div class="g-list">${g.slice(-5).reverse().map(x => `<div class="g-row"><span>${esc(x.n)}<small>${new Date(x.d + 'T00:00').toLocaleDateString(LOC, { day: 'numeric', month: 'short' })}</small></span><b class="num">${fmt(x.v)}<small>/${fmt(x.max)}</small></b><button class="icon-btn sm danger" data-gx="${x.id}" aria-label="Hapus">${I('x')}</button></div>`).join('') || `<p class="faint small" style="margin:6px 0 0">${tx('Belum ada nilai')}</p>`}</div>
      <button class="btn ghost sm" data-ga="${s.id}" style="margin-top:10px">${I('plus')}${tx('Tambah nilai')}</button></section>`;
  }).join('')}</div>`;
}
function gradesBind(root) {
  const en = $('#gEn', root); if (en) en.onclick = subjModal;
  const ad = $('#gAdd', root); if (ad) ad.onclick = () => gradeModal();
  $$('[data-ga]', root).forEach(b => b.onclick = () => gradeModal({ s: b.dataset.ga }));
  $$('[data-gx]', root).forEach(b => b.onclick = () => {
    const i = S.grades.findIndex(x => x.id === b.dataset.gx); if (i < 0) return;
    const old = S.grades.splice(i, 1)[0]; persist(); render();
    toast(tx('Nilai dihapus'), { label: 'Batalkan', fn: () => { S.grades.splice(i, 0, old); persist(); render(); } });
  });
}
/* Cocokkan nama ujian dengan mapel yang nilainya aktif */
const gradeSubjFor = name => gradeSubj().find(s => String(name).toLowerCase().includes(s.n.toLowerCase()));

/* ================= Panduan untuk pengguna baru ================= */
const GUIDE = [
  ['spark', 'Selamat datang di remind+', 'Teman belajar yang mengingatkan ujian, tugas, dan jadwalmu, sekaligus memberi poin untuk setiap usaha. Ikuti panduan singkat ini, cuma 1 menit.'],
  ['checks', 'Tugas & poin', 'Tambahkan tugas di menu Tugas dan pilih tingkat kesulitannya. Centang saat selesai untuk dapat poin. Makin rajin, makin tinggi levelmu.'],
  ['cap', 'Ujian & rencana belajar', 'Catat jadwal ujian di menu Ujian. remind+ mengingatkan belajar malam sebelumnya, dan tombol Rencana membagi bab yang harus dipelajari ke hari-hari sebelum ujian.'],
  ['cal', 'Jadwal pelajaran', 'Isi jadwal per hari di menu Jadwal. Jadwal minggu lalu bisa disalin dengan sekali ketuk. Pelajaran sekarang dan berikutnya tampil di Beranda.'],
  ['bell', 'Pengingat & uang kas', 'Menu Ingat untuk hal di luar pelajaran: bawa baju olahraga, acara sekolah, ulang tahun teman. Menu Kas mengingatkan bayar uang kas.'],
  ['alarm', 'Nyalakan notifikasi', 'Supaya pengingat benar-benar berbunyi, izinkan notifikasi untuk remind+.'],
  ['trophy', 'Siap mulai!', 'Ikuti daftar "Mulai di sini" di Beranda untuk langkah pertamamu. Panduan ini bisa dibuka lagi kapan saja dari Atur → Tentang.']
];
function guideModal() {
  let i = 0;
  const slide = k => {
    const [ic, t, d] = GUIDE[k];
    const perm = ic === 'alarm';
    const ps = ('Notification' in window) ? Notification.permission : 'unsupported';
    return `<div class="gd-slide"><div class="gd-ico">${I(ic)}</div><h3>${tx(t)}</h3><p>${tx(d)}</p>
      ${perm ? (ps === 'granted' ? `<span class="chip mint">${I('check')}${tx('Notifikasi sudah aktif')}</span>` : ps === 'unsupported' ? `<span class="chip">${tx('Tidak didukung di browser ini')}</span>` : `<button type="button" class="btn grad sm" id="gdPerm">${I('bell')}Izinkan notifikasi</button>`) : ''}</div>`;
  };
  const p = modal({ title: '', html: `<div class="gd"><button type="button" class="linkish gd-skip" id="gdX">${tx('Lewati')}</button><div class="gd-stage" id="gdS">${slide(0)}</div>
      <div class="gd-dots">${GUIDE.map((_, k) => `<i class="${k === 0 ? 'on' : ''}"></i>`).join('')}</div>
      <div class="gd-nav"><button type="button" class="btn ghost sm" id="gdB" hidden>${I('chevl')}${tx('Kembali')}</button><span style="flex:1"></span><button type="button" class="btn grad" id="gdN">${tx('Lanjut')}${I('chevr')}</button></div></div>`,
    actions: [{ label: 'Lewati', cls: 'ghost', value: 'skip' }] });
  const m = $('#modal'); $('h3', m).remove(); m.querySelector('.box').classList.add('gd-box');
  $('.acts', m).style.display = 'none';
  $('#gdX', m).onclick = () => $('.acts .btn', m).click();
  const draw = dir => {
    const st = $('#gdS', m); st.innerHTML = slide(i);
    $$('.gd-dots i', m).forEach((d, k) => d.classList.toggle('on', k === i));
    $('#gdB', m).hidden = i === 0;
    $('#gdN', m).innerHTML = i === GUIDE.length - 1 ? `${tx('Mulai')}${I('check')}` : `${tx('Lanjut')}${I('chevr')}`;
    $('#gdX', m).style.visibility = i === GUIDE.length - 1 ? 'hidden' : '';
    if (dir && motionOn()) {
      st.animate([{ opacity: 0, transform: `translateX(${dir * 40}px)`, filter: 'blur(6px)' }, { opacity: 1, transform: 'none', filter: 'blur(0)' }], { duration: SP_SOFT.d, easing: SP_SOFT.e });
      const ico = $('.gd-ico', st); ico.animate([{ transform: 'scale(.6) rotate(-12deg)' }, { transform: 'none' }], { duration: SP.d, easing: SP.e });
    }
    const pb = $('#gdPerm', st);
    if (pb) pb.onclick = async () => { try { await Notification.requestPermission(); } catch (e) {} if (Notification.permission === 'granted') { regPeriodic(); toast('Notifikasi aktif'); } draw(0); };
  };
  $('#gdN', m).onclick = () => { if (i < GUIDE.length - 1) { i++; draw(1); } else { m._gd = 'done'; $('.acts .btn', m).click(); } };
  $('#gdB', m).onclick = () => { if (i > 0) { i--; draw(-1); } };
  let sx = null;
  const stg = $('#gdS', m);
  stg.addEventListener('pointerdown', e => { sx = e.clientX; });
  stg.addEventListener('pointerup', e => { if (sx === null) return; const dx = e.clientX - sx; sx = null; if (dx < -60 && i < GUIDE.length - 1) { i++; draw(1); } else if (dx > 60 && i > 0) { i--; draw(-1); } });
  draw(0);
  return p.then(() => { m._gd = null; if (!S.onb) { S.onb = 1; persist(); } if (V === 'home') render(); });
}

/* Daftar "Mulai di sini" di Beranda */
function startSteps() {
  const perm = ('Notification' in window) ? Notification.permission === 'granted' : true;
  return [
    ['notif', 'bell', 'Izinkan notifikasi', perm, () => { go('atur'); aturGo('ingat'); }],
    ['photo', 'user', 'Pasang foto profil & nama', !!S.profile.av, () => { go('atur'); aturGo('akun'); }],
    ['tt', 'cal', 'Isi jadwal pelajaran', Object.keys(S.tt).some(ttHas), () => go('jadwal')],
    ['task', 'checks', 'Tambah tugas pertama', S.tasks.length > 0, () => go('tugas')],
    ['exam', 'cap', 'Catat jadwal ujian', S.exams.length > 0, () => go('ujian')]
  ];
}
function startCardHtml() {
  if (S.onbHide) return '';
  const st = startSteps(), n = st.filter(x => x[3]).length;
  if (n === st.length) return '';
  return `<section class="card st-card"><div class="card-head"><div><h2>${tx('Mulai di sini')}</h2><div class="muted small">${T`${n} dari ${st.length} langkah selesai`}</div></div>
      <div style="display:flex;gap:6px"><button class="icon-btn sm" id="stG" title="Panduan" aria-label="Panduan">${I('info')}</button><button class="icon-btn sm" id="stX" aria-label="Tutup">${I('x')}</button></div></div>
    <div class="w-bar" style="margin:0 0 12px"><i style="width:${n / st.length * 100}%"></i></div>
    <div class="st-list">${st.map(([k, ic, t, done]) => `<button class="st-row ${done ? 'done' : ''}" data-st="${k}"><span class="st-ck">${I(done ? 'check' : ic)}</span><span>${tx(t)}</span>${done ? '' : I('chevr', 'ic set-chev')}</button>`).join('')}</div></section>`;
}
function startCardBind() {
  const x = $('#stX'); if (!x) return;
  x.onclick = () => { S.onbHide = true; persist(); render(); toast(tx('Panduan bisa dibuka lagi dari Atur → Tentang')); };
  $('#stG').onclick = guideModal;
  const st = startSteps();
  $$('[data-st]', view()).forEach(b => b.onclick = () => { const s = st.find(y => y[0] === b.dataset.st); if (s && !s[3]) s[4](); });
}

/* ================= Mode libur ================= */
const vacSorted = () => (S.vac || []).slice().sort((a, b) => a.from < b.from ? -1 : 1);
function vacPrune() { const lim = addDays(ymd(new Date()), -200); S.vac = (S.vac || []).filter(v => v.to >= lim); }
async function vacModal(v) {
  const today = ymd(new Date()), isNew = !v;
  v = v || { n: '', from: today, to: addDays(today, 13) };
  const r = await modal({ title: tx(isNew ? 'Tambah libur' : 'Ubah libur'),
    html: `<div class="stack">
      <label class="field"><span>Nama libur</span><input class="input" id="vN" value="${esc(v.n)}" placeholder="${esc(tx('Contoh: Libur semester'))}"></label>
      <div class="form-row"><label class="field"><span>Mulai</span><input class="input" type="date" id="vF" value="${v.from}"></label>
      <label class="field"><span>Sampai</span><input class="input" type="date" id="vT" value="${v.to}"></label></div>
      <p class="faint small" style="margin:0">${tx('Selama libur: pengingat pelajaran, pertanyaan PR, uang kas, dan pengingat sekolah berhenti. Streak tidak putus. Ujian dan tugas tetap diingatkan.')}</p></div>`,
    actions: [...(isNew ? [] : [{ label: 'Hapus', cls: 'ghost danger', value: 'del' }]), { label: 'Batal', cls: 'ghost', value: null },
      { label: 'Simpan', cls: 'grad', validate: m => { const f = $('#vF', m).value, t = $('#vT', m).value; if (!f || !t || t < f) { toast(tx('Tanggal selesai harus setelah tanggal mulai')); return false; } return true; },
        get: m => ({ n: $('#vN', m).value.trim() || tx('Libur'), from: $('#vF', m).value, to: $('#vT', m).value }) }] });
  if (!r) return false;
  if (r === 'del') S.vac = S.vac.filter(x => x.id !== v.id);
  else if (isNew) S.vac.push({ id: uid(), ...r });
  else Object.assign(S.vac.find(x => x.id === v.id) || {}, r);
  vacPrune(); persist(); syncReminders();
  toast(r === 'del' ? tx('Libur dihapus') : vacOf(today) ? tx('🌴 Mode libur aktif') : tx('Libur disimpan'));
  return true;
}
async function vacEndNow() {
  const v = vacNow(); if (!v) return;
  const y = addDays(ymd(new Date()), -1);
  if (v.from > y) S.vac = S.vac.filter(x => x !== v); else v.to = y;
  persist(); syncReminders(); toast(tx('Mode libur diakhiri. Selamat sekolah lagi!'));
}
/* ---------- Widget besar & cuaca (aplikasi Android) ---------- */
const natV = () => { try { return NATIVE && NATIVE.version ? NATIVE.version() : 0; } catch (e) { return 0; } };
const wxState = () => { try { return JSON.parse(NATIVE.wxState()) || {}; } catch (e) { return {}; } };
let WXM = null, WXR = [], WXBUSY = false;
function wxLine(st) {
  const l = st.loc || {}, w = st.wx || {};
  if ((l.mode || 'auto') === 'off') return tx('Cuaca dimatikan');
  if (l.lat == null) return tx('Lokasi belum diatur');
  const fresh = w.t != null && Date.now() - (w.at || 0) < 3 * 3600e3 && Math.abs((w.lat ?? 999) - l.lat) < .02;
  return '📍 ' + (l.name || tx('Lokasi saat ini')) + (fresh ? ' · ' + WX_IC(w.code, w.day !== 0) + ' ' + Math.round(w.t) + '° ' + WX_L()[WX_KEY(w.code)] : '');
}
function wxSummary() { return natV() >= 3 ? wxLine(wxState()) : tx('Perlu aplikasi Android terbaru'); }
/* Sama dengan WidgetLogic.java: blok utama (sekarang/berikutnya + progres) dan sisa jadwal. */
function wxModel(date, nm) {
  const after = (sl, x) => { const o = sl.slice(sl.indexOf(x) + 1); while (o.length && o[o.length - 1].it.k === 'b') o.pop(); return o; };
  const slots = ttHas(date) && !vacOf(date) ? ttSlots(S.tt[date]) : [], les = slots.filter(x => x.it.k !== 'b');
  if (les.length && nm < les[les.length - 1].b) {
    const cur = slots.find(x => nm >= x.a && nm < x.b), nextL = les.find(x => x.a >= (cur ? cur.b : nm)), rt = tx('Sisa jadwal hari ini');
    if (!cur && nm < slots[0].a) return { date, main: { k: 'first', s: les[0], extra: T`Mulai dalam ${fmtDur(les[0].a - nm)}` }, rest: after(slots, les[0]), rt };
    if (cur && cur.it.k === 'b') return { date, main: { k: 'brk', s: cur }, rest: after(slots, cur), rt };
    if (cur) return { date, main: { k: 'now', s: cur, p: (nm - cur.a) / (cur.b - cur.a), extra: T`sisa ${cur.b - nm} menit` }, rest: after(slots, cur), rt };
    if (nextL) return { date, main: { k: 'next', s: nextL }, rest: after(slots, nextL), rt };
  }
  for (let k = 1; k <= 7; k++) {
    const d = addDays(date, k); if (!ttHas(d) || vacOf(d)) continue;
    const sl = ttSlots(S.tt[d]), l2 = sl.filter(x => x.it.k !== 'b'); if (!l2.length) continue;
    const lbl = k === 1 ? tx('Besok') : fd(ymdMs(d));
    return { date, main: { k: 'day', lbl, s: l2[0] }, rest: after(sl, l2[0]), rt: lbl };
  }
  return { date, main: null, rest: [], rt: '' };
}
/* Contoh tampilan saat pelajaran berlangsung: pertengahan pelajaran ke-2 di hari sekolah terdekat. */
function wxDemo() {
  for (let k = 0; k <= 7; k++) {
    const d = addDays(ymd(new Date()), k); if (!ttHas(d) || vacOf(d)) continue;
    const l = ttSlots(S.tt[d]).filter(x => x.it.k !== 'b'); if (!l.length) continue;
    const x = l[Math.min(1, l.length - 1)]; return [d, Math.round(x.a + (x.b - x.a) * .6)];
  }
  return [ymd(new Date()), nowMin()];
}
let WXDEMO = false;
function wxPreview(st) {
  const l = st.loc || {}, w = st.wx || {}, off = (l.mode || 'auto') === 'off';
  const fresh = !off && w.t != null && l.lat != null && Date.now() - (w.at || 0) < 3 * 3600e3;
  const [date, nm] = WXDEMO ? wxDemo() : [ymd(new Date()), nowMin()];
  const md = wxModel(date, nm), m = md.main;
  const row = x => x.it.k === 'b'
    ? `<div class="wxp-row brk"><b>${fromMin(x.a)}</b><i></i><span>${esc(tx(x.it.l) || tx('Istirahat'))}</span><em>${fromMin(x.b)}</em></div>`
    : `<div class="wxp-row"><b>${fromMin(x.a)}</b><i style="background:${hslHex(subjHue(x.it.s))}"></i><span>${esc(subjName(x.it.s))}<small>${esc((subjOf(x.it.s) || {}).t || '')}</small></span><em>${fromMin(x.b)}</em></div>`;
  let main = '';
  if (m) {
    const brk = m.k === 'brk', live = m.k === 'now' || brk;
    const lbl = m.k === 'now' || brk ? tx('Sekarang') : m.k === 'next' ? tx('Berikutnya') : m.k === 'first' ? tx('Pelajaran pertama') : m.lbl;
    main = `<div class="wxp-b"><i style="background:${brk ? 'rgba(255,255,255,.35)' : hslHex(subjHue(m.s.it.s))}"></i><div>
      <div class="wxp-bl"><span class="${live ? 'live' : ''}">${live ? '● ' : ''}${esc(lbl)}</span><span>${brk ? T`sampai ${fromMin(m.s.b)}` : fromMin(m.s.a) + '–' + fromMin(m.s.b)}</span></div>
      <b>${esc(brk ? tx(m.s.it.l) || tx('Istirahat') : subjName(m.s.it.s))}</b>
      ${!brk && (subjOf(m.s.it.s) || {}).t ? `<small>${esc(subjOf(m.s.it.s).t)}</small>` : ''}
      ${m.p != null ? `<div class="wxp-prog"><i style="width:${(m.p * 100).toFixed(1)}%"></i></div>` : ''}
      ${m.extra ? `<em>${esc(m.extra)}</em>` : ''}</div></div>`;
  }
  const n = md.rest.filter(x => x.it.k !== 'b').length;
  return `<div class="seg wxp-mode" id="wxDemo" style="margin-top:12px">
      <button type="button" data-d="0" class="${WXDEMO ? '' : 'on'}">${tx('Saat ini')}</button><button type="button" data-d="1" class="${WXDEMO ? 'on' : ''}">${tx('Contoh saat pelajaran')}</button></div>
    <div class="wxp" aria-hidden="true">
    <div class="wxp-h"><div><b>${new Date(ymdMs(date)).toLocaleDateString(LOC, { weekday: 'long', day: 'numeric', month: 'long' })}</b>
      ${off ? '' : `<span>📍 ${esc(l.lat == null ? tx('Ketuk untuk atur lokasi cuaca') : l.name || tx('Lokasi saat ini'))}</span>`}</div>
      ${fresh ? `<div class="wxp-w"><b>${WX_IC(w.code, w.day !== 0)} ${Math.round(w.t)}°</b><span>${WX_L()[WX_KEY(w.code)]}${w.hi != null ? ` · ${Math.round(w.lo)}°/${Math.round(w.hi)}°` : ''}</span></div>` : ''}</div>
    ${main || `<div class="wxp-t">${tx('Isi jadwal pelajaran agar pelajaran berikutnya tampil di sini.')}</div>`}
    ${m ? (md.rest.length ? `<div class="wxp-t"><span>${esc(md.rt)}</span><span>${n === 1 ? tx('1 pelajaran') : T`${n} pelajaran`}</span></div>${md.rest.slice(0, 5).map(row).join('')}${md.rest.length > 5 ? `<div class="wxp-more">${T`+${md.rest.length - 5} lagi`}</div>` : ''}`
      : `<div class="wxp-t">${tx('Tidak ada pelajaran lagi setelah ini')}</div>`) : ''}
  </div>
  ${!WXDEMO && m && m.k === 'day' ? `<p class="faint small" style="margin:8px 0 0">${tx('Di luar jam sekolah, widget menampilkan pelajaran pertama besok. Progres dan sisa menit muncul saat pelajaran sedang berlangsung.')}</p>` : ''}`;
}
function wxSection() {
  if (natV() < 3) return `<section class="card"><h2>${tx('Widget besar')}</h2>
    <p class="sub">${tx('Widget besar dengan cuaca butuh aplikasi Android versi terbaru. Unduh lalu pasang ulang APK-nya, datamu tetap aman.')}</p>
    <a class="btn grad sm" href="https://github.com/vanoofiahkahi/poin-mandiri/releases/latest" target="_blank" rel="noopener">${I('upload')}${tx('Unduh aplikasi Android')}</a></section>`;
  const st = wxState(), l = st.loc || {}, mode = WXM || (l.mode === 'city' ? 'city' : l.mode === 'off' ? 'off' : 'auto');
  return `
    <section class="card">
      <h2>${tx('Widget besar')}</h2>
      <p class="sub">${tx('Cuaca, pelajaran sekarang, dan sisa jadwal hari ini. Bisa dipasang di layar utama, dan di layar kunci kalau tabletmu mendukung.')}</p>
      ${wxPreview(st)}
    </section>
    <section class="card">
      <h2>${tx('Screensaver')}</h2>
      <p class="sub">${tx('Saat tablet diisi daya, remind+ bisa tampil di layar penuh: jam, cuaca, pelajaran sekarang dengan progres, sisa jadwal, agenda, hitung mundur, dan poin.')}</p>
      <div class="vac-rules" style="margin-top:10px"><div><span class="ico t-brand">${I('monitor')}</span>${tx('Aktifkan: Pengaturan tablet → Tampilan → Screen saver → pilih remind+. Atur juga kapan mulai, misalnya saat mengisi daya.')}</div></div>
      <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:12px"><button class="btn soft sm" id="drPrev">${I('play')}${tx('Lihat screensaver')}</button>
      ${NATIVE && NATIVE.dreamSettings ? `<button class="btn ghost sm" id="drSet">${I('monitor')}${tx('Buka pengaturan screen saver')}</button>` : ''}</div>
    </section>
    <section class="card">
      <h2>${tx('Lokasi cuaca')}</h2>
      <div class="seg full" id="wxM" style="margin-top:10px">${[['auto', 'Otomatis'], ['city', 'Pilih kota'], ['off', 'Mati']].map(([k, n]) => `<button type="button" data-m="${k}" class="${mode === k ? 'on' : ''}">${tx(n)}</button>`).join('')}</div>
      <p class="muted small" id="wxNow" style="margin:12px 0 0">${esc(wxLine(st))}</p>
      ${mode === 'auto' ? `<p class="faint small" style="margin:6px 0 12px">${tx('Memakai lokasi tablet, diperbarui saat aplikasi dibuka. Lokasi tidak dikirim ke server remind+.')}</p>
        <button class="btn soft sm" id="wxLoc" ${WXBUSY ? 'disabled' : ''}>${I('refresh')}${tx(WXBUSY ? 'Mencari lokasi…' : 'Perbarui lokasi')}</button>`
      : mode === 'city' ? `<div class="form-row" style="margin-top:12px"><input class="input" id="wxQ" style="flex:1 1 160px;width:auto" placeholder="${esc(tx('Cari kota, mis. Bandung'))}" autocomplete="off" enterkeyhint="search"><button type="button" class="btn grad sm" id="wxS">${tx('Cari')}</button></div>
        <div class="wx-res" id="wxR">${WXR.map((r, i) => `<button type="button" class="opt" data-wr="${i}"><span><b>${esc(r.name)}</b><small>${esc([r.admin1, r.country].filter(Boolean).join(', '))}</small></span>${I('chevr')}</button>`).join('')}</div>`
      : `<p class="faint small" style="margin:6px 0 0">${tx('Widget hanya menampilkan tanggal dan jadwal.')}</p>`}
      <p class="faint small" style="margin:14px 0 0">${tx('Data cuaca dari Open-Meteo, diperbarui tiap 30 menit.')}</p>
    </section>
    <section class="card">
      <h2>${tx('Cara memasang')}</h2>
      <div class="vac-rules">
        <div><span class="ico t-brand">${I('home')}</span>${tx('Layar utama: tekan lama layar → Widget → remind+ → "Jadwal hari ini + cuaca".')}</div>
        <div><span class="ico t-mint">${I('lock')}</span>${tx('Layar kunci: tekan lama layar kunci → Widget. Kalau remind+ tidak ada di daftar, versi One UI tabletmu belum mengizinkan widget aplikasi lain di layar kunci.')}</div>
        <div><span class="ico t-warn">${I('clock')}</span>${tx('Widget kecil "Jadwal berikutnya" tetap ada dan bisa dipakai bersamaan.')}</div>
      </div>
    </section>`;
}
const WX_ERR = { perm: 'Izin lokasi ditolak. Izinkan lokasi untuk remind+ di Pengaturan tablet, atau pilih kota.', off: 'Lokasi tablet sedang mati. Nyalakan lokasi, lalu coba lagi.', none: 'Lokasi belum ditemukan. Coba lagi sebentar lagi.', net: 'Lokasi tersimpan, tapi cuaca belum bisa diambil. Cek internet.', bad: 'Gagal menyimpan lokasi' };
window.__wxCb = err => {
  WXBUSY = false;
  if (err) toast(tx(WX_ERR[err] || 'Gagal memperbarui cuaca'));
  else toast(tx('Widget diperbarui'));
  if (V === 'atur' && ASEC === 'widget') { if (!err) WXM = null; render(); }
};
function wxBind(root) {
  $$('#wxM button', root).forEach(b => b.onclick = () => {
    const m = b.dataset.m; WXM = m; WXR = [];
    if (m === 'off') { NATIVE.setWxMode('off'); WXM = null; }
    else if (m === 'auto') { WXBUSY = true; NATIVE.setWxMode('auto'); }
    render();
  });
  const dp = $('#drPrev', root); if (dp) dp.onclick = () => { location.href = location.pathname + '?dream=1'; };
  const ds = $('#drSet', root); if (ds) ds.onclick = () => NATIVE.dreamSettings();
  $$('#wxDemo button', root).forEach(b => b.onclick = () => { WXDEMO = b.dataset.d === '1'; render(); });
  const loc = $('#wxLoc', root); if (loc) loc.onclick = () => { WXBUSY = true; NATIVE.locate(); render(); };
  const q = $('#wxQ', root), go = $('#wxS', root);
  const search = async () => {
    const v = q.value.trim(); if (v.length < 2) { q.focus(); return; }
    go.disabled = true;
    try {
      const r = await fetch('https://geocoding-api.open-meteo.com/v1/search?count=6&format=json&language=' + (LANG === 'en' ? 'en' : 'id') + '&name=' + encodeURIComponent(v));
      const j = await r.json(); WXR = (j.results || []).map(x => ({ name: x.name, admin1: x.admin1 || '', country: x.country || '', lat: x.latitude, lon: x.longitude }));
      if (!WXR.length) toast(tx('Kota tidak ditemukan'));
    } catch (e) { WXR = []; toast(tx('Tidak bisa mencari. Cek internet.')); }
    render(); const nq = $('#wxQ'); if (nq) nq.value = v;
  };
  if (go) go.onclick = search;
  if (q) q.onkeydown = e => { if (e.key === 'Enter') { e.preventDefault(); search(); } };
  $$('[data-wr]', root).forEach(b => b.onclick = () => {
    const r = WXR[+b.dataset.wr]; if (!r) return;
    NATIVE.setPlace(JSON.stringify({ name: r.name, lat: r.lat, lon: r.lon })); WXR = []; toast(T`Lokasi: ${r.name}`);
  });
}
function vacSection() {
  const today = ymd(new Date()), now = vacNow(), list = vacSorted().filter(v => v.to >= today), past = vacSorted().filter(v => v.to < today).reverse().slice(0, 3);
  const row = v => { const on = v.from <= today && v.to >= today, dd = dayDiff(ymdMs(v.from));
    return `<button class="set-row" data-vac="${v.id}"><span class="set-ico ${on ? 't-mint' : 't-brand'}">${I('palm')}</span><span class="set-t"><b>${esc(v.n)}</b><span>${fdShort(v.from)} – ${fdShort(v.to)}</span></span>${on ? `<span class="chip mint">${tx('Aktif')}</span>` : dd > 0 ? `<span class="faint small">${dd === 1 ? tx('Besok') : T`${dd} hari lagi`}</span>` : ''}${I('chevr', 'ic set-chev')}</button>`; };
  return `
    <section class="card vac-hero ${now ? 'on' : ''}">
      <div class="vac-ic">${I('palm')}</div>
      <div style="flex:1;min-width:0"><h2 style="margin:0">${now ? esc(now.n) : tx('Mode libur')}</h2>
        <p class="sub" style="margin:4px 0 0">${now ? T`Aktif sampai ${fd(ymdMs(now.to))}` : tx('Hentikan pengingat sekolah saat libur tanpa memutus streak.')}</p></div>
      ${now ? `<button class="btn ghost sm" id="vacEnd">${tx('Akhiri sekarang')}</button>` : `<button class="btn grad sm" data-vadd>${I('plus')}${tx('Tambah libur')}</button>`}
    </section>
    <section class="card">
      <div class="card-head"><h2>${tx('Jadwal libur')}</h2>${now ? `<button class="btn soft sm" data-vadd>${I('plus')}${tx('Tambah')}</button>` : ''}</div>
      ${list.length ? `<div class="vac-list">${list.map(row).join('')}</div>` : `<p class="muted small" style="margin:0">${tx('Belum ada libur. Tambahkan libur semester atau libur hari raya dari kalender sekolah.')}</p>`}
      ${past.length ? `<div class="sec-title" style="margin-top:14px"><h3>${tx('Sudah lewat')}</h3></div><div class="vac-list faded">${past.map(row).join('')}</div>` : ''}
    </section>
    <section class="card">
      <h2>${tx('Yang berubah saat libur')}</h2>
      <div class="vac-rules">
        <div><span class="ico t-danger">${I('bell')}</span>${tx('Pengingat pelajaran & pertanyaan PR berhenti')}</div>
        <div><span class="ico t-mint">${I('wallet')}</span>${tx('Uang kas tidak ditagih')}</div>
        <div><span class="ico t-brand">${I('backpack')}</span>${tx('Pengingat kategori Sekolah berhenti')}</div>
        <div><span class="ico t-warn">${I('flame')}</span>${tx('Streak tidak putus walau tidak belajar')}</div>
        <div><span class="ico t-mint">${I('cap')}</span>${tx('Ujian, tugas, acara, dan pengingat pribadi tetap jalan')}</div>
      </div>
    </section>`;
}
const fdShort = d => new Date(ymdMs(d)).toLocaleDateString(LOC, { day: 'numeric', month: 'short' });
function vacBind(root) {
  $$('[data-vadd]', root).forEach(b => b.onclick = async () => { if (await vacModal()) render(); });
  const e = $('#vacEnd', root); if (e) e.onclick = async () => { if (await ask(tx('Akhiri mode libur?'), tx('Pengingat sekolah akan aktif lagi mulai hari ini.'), 'Akhiri', 'grad')) { await vacEndNow(); render(); } };
  $$('[data-vac]', root).forEach(b => b.onclick = async () => { if (await vacModal(S.vac.find(v => v.id === b.dataset.vac))) render(); });
}

/* ================= Hitung mundur ================= */
function cdItems() {
  const today = ymd(new Date()), lim = addDays(today, 366), out = [];
  S.exams.filter(e => !e.done && e.tgl >= today && e.tgl <= lim).forEach(e => out.push({ d: e.tgl, n: exLabel(e.mapel), ic: 'cap', h: 32, go: 'ujian' }));
  S.rem.filter(r => r.cat === 'acara').forEach(r => { const d = remNext(r); if (d && d <= lim) out.push({ d, n: r.t, ic: 'flag', h: 280, go: 'ingat' }); });
  (S.vac || []).forEach(v => {
    if (v.from > today && v.from <= lim) out.push({ d: v.from, n: v.n, ic: 'palm', h: 160, go: 'vac', sub: tx('mulai') });
    else if (v.from <= today && v.to >= today) out.push({ d: addDays(v.to, 1), n: tx('Masuk sekolah lagi'), ic: 'backpack', h: 200, go: 'vac' });
  });
  (S.cd || []).forEach(c => { if (c.d >= today) out.push({ d: c.d, n: c.n, ic: 'hourglass', h: c.h == null ? 255 : c.h, go: 'cd', id: c.id }); });
  return out.sort((a, b) => a.d < b.d ? -1 : a.d > b.d ? 1 : 0);
}
function cdHomeCard() {
  const it = cdItems();
  if (!it.length) return `<section class="card cd-card cd-empty"><span class="cd-ic" style="--h:255">${I('hourglass')}</span><div style="flex:1;min-width:0"><b>${tx('Hitung mundur')}</b><div class="muted small">${tx('Ujian, acara, dan libur akan muncul di sini.')}</div></div><button class="btn ghost sm" id="cdAdd">${I('plus')}${tx('Tambah')}</button></section>`;
  return `<section class="card cd-card"><div class="card-head"><h2>${tx('Hitung mundur')}</h2><button class="btn ghost sm" id="cdAdd">${I('plus')}${tx('Tambah')}</button></div>
    <div class="cd-strip">${it.slice(0, 8).map((x, k) => { const n = dayDiff(ymdMs(x.d)); return `<button class="cd-tile" data-cd="${k}" style="--h:${x.h}">
      <span class="cd-ic">${I(x.ic)}</span>
      <span class="cd-n ${n > 1 ? 'num' : 'wd'}">${n <= 0 ? tx('Hari ini') : n === 1 ? tx('Besok') : n}</span><span class="cd-u">${n > 1 ? tx('hari lagi') : '&nbsp;'}</span>
      <span class="cd-t">${esc(x.n)}</span><span class="cd-d">${x.sub ? esc(x.sub) + ' · ' : ''}${fdShort(x.d)}</span></button>`; }).join('')}</div></section>`;
}
function cdBind(root) {
  const a = $('#cdAdd', root); if (!a) return;
  a.onclick = async () => { if (await cdModal()) render(); };
  const it = cdItems();
  $$('[data-cd]', root).forEach(b => b.onclick = async () => {
    const x = it[+b.dataset.cd]; if (!x) return;
    if (x.go === 'cd') { if (await cdModal(S.cd.find(c => c.id === x.id))) render(); }
    else if (x.go === 'vac') { go('atur'); aturGo('libur'); }
    else go(x.go);
  });
}
const CD_HUES = [255, 330, 20, 45, 150, 195];
async function cdModal(c) {
  const isNew = !c; c = c || { n: '', d: addDays(ymd(new Date()), 30), h: 255 };
  let hue = c.h == null ? 255 : c.h;
  const p = modal({ title: tx(isNew ? 'Hitung mundur baru' : 'Ubah hitung mundur'),
    html: `<div class="stack"><label class="field"><span>Nama</span><input class="input" id="cdN" value="${esc(c.n)}" placeholder="${esc(tx('Contoh: Study tour, lomba, ulang tahun'))}"></label>
      <label class="field"><span>Tanggal</span><input class="input" type="date" id="cdD" value="${c.d}"></label>
      <div class="cd-hues">${CD_HUES.map(h => `<button type="button" class="${h === hue ? 'on' : ''}" data-h="${h}" style="--h:${h}" aria-label="Warna"></button>`).join('')}</div>
      <p class="faint small" style="margin:0">${tx('Ujian, acara sekolah, dan libur sudah otomatis muncul di hitung mundur.')}</p></div>`,
    actions: [...(isNew ? [] : [{ label: 'Hapus', cls: 'ghost danger', value: 'del' }]), { label: 'Batal', cls: 'ghost', value: null },
      { label: 'Simpan', cls: 'grad', validate: m => { if (!$('#cdN', m).value.trim()) { $('#cdN', m).focus(); return false; } return !!$('#cdD', m).value; },
        get: m => ({ n: $('#cdN', m).value.trim(), d: $('#cdD', m).value, h: hue }) }] });
  const m = $('#modal');
  $$('[data-h]', m).forEach(b => b.onclick = () => { hue = +b.dataset.h; $$('[data-h]', m).forEach(x => x.classList.toggle('on', x === b)); });
  const r = await p;
  if (!r) return false;
  if (r === 'del') S.cd = S.cd.filter(x => x.id !== c.id);
  else if (isNew) S.cd.push({ id: uid(), ...r });
  else Object.assign(S.cd.find(x => x.id === c.id) || {}, r);
  const lim = addDays(ymd(new Date()), -30); S.cd = S.cd.filter(x => x.d >= lim);
  persist(); return true;
}

/* ================= Bagikan jadwal lewat QR ================= */
const B64 = {
  enc: u8 => { let s = ''; for (let i = 0; i < u8.length; i += 0x8000) s += String.fromCharCode.apply(null, u8.subarray(i, i + 0x8000)); return btoa(s).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, ''); },
  dec: s => { s = s.replace(/-/g, '+').replace(/_/g, '/'); while (s.length % 4) s += '='; const b = atob(s), u = new Uint8Array(b.length); for (let i = 0; i < b.length; i++) u[i] = b.charCodeAt(i); return u; }
};
async function zip(data, inflate) {
  const s = new Blob([data]).stream().pipeThrough(inflate ? new DecompressionStream('deflate-raw') : new CompressionStream('deflate-raw'));
  return new Uint8Array(await new Response(s).arrayBuffer());
}
async function ttPack(days, withEx) {
  const sj = [], idx = {};
  const si = id => { if (!(id in idx)) { const s = subjOf(id) || { n: tx('Mapel dihapus'), t: '', h: 220 }; idx[id] = sj.length; sj.push([s.n, s.t || '', s.h]); } return idx[id]; };
  const d = days.filter(ttHas).map(k => [k, S.tt[k].start, S.tt[k].items.map(x => x.k === 'b' ? [-1, Number(x.min) || 0, x.l || ''] : x.min > 0 ? [si(x.s), Number(x.n) || 1, Number(x.min)] : [si(x.s), Number(x.n) || 1])]);
  const e = withEx ? S.exams.filter(x => !x.done && days.includes(x.tgl)).map(x => [x.mapel, x.tgl, x.jam]) : [];
  const by = displayName() === tx('Kamu') ? '' : displayName();
  const json = JSON.stringify({ v: 1, by, m: S.ttMin, s: sj, d, e });
  let payload;
  try { payload = '1' + B64.enc(await zip(json)); } catch (er) { payload = '0' + B64.enc(new TextEncoder().encode(json)); }
  return { url: location.origin + location.pathname + '#tt=' + payload, nd: d.length, ne: e.length };
}
async function ttUnpack(p) {
  const raw = B64.dec(p.slice(1));
  const o = JSON.parse(new TextDecoder().decode(p[0] === '1' ? await zip(raw, true) : raw));
  if (!o || o.v !== 1 || !Array.isArray(o.d) || !Array.isArray(o.s)) throw new Error('bad');
  return o;
}
const ttPayloadOf = txt => { const m = /#tt=([01][A-Za-z0-9_-]+)/.exec(String(txt || '')); return m ? m[1] : null; };
const qrSvg = text => window.RemindQR.svg(text, 'L');
async function shareText(url, title) {
  if (NATIVE && NATIVE.share) { try { NATIVE.share(title, url); return; } catch (e) {} }
  if (navigator.share) { try { await navigator.share({ title, url }); return; } catch (e) { if (e && e.name === 'AbortError') return; } }
  copyText(url);
}
async function copyText(t) {
  try { await navigator.clipboard.writeText(t); toast(tx('Link disalin')); return; } catch (e) {}
  const a = document.createElement('textarea'); a.value = t; a.style.position = 'fixed'; a.style.opacity = '0'; document.body.appendChild(a); a.select();
  try { document.execCommand('copy'); toast(tx('Link disalin')); } catch (e) { toast(tx('Gagal menyalin')); }
  a.remove();
}
function ttShareModal() {
  const base = weekOf(TTD || ttDefaultDate());
  const ranges = [['w0', tx('Minggu ini'), base], ['w1', tx('Minggu depan'), weekOf(addDays(base[0], 7))], ['w2', tx('2 minggu'), [...base, ...weekOf(addDays(base[0], 7))]]];
  let rk = 'w0', ex = true, cur = null, seq = 0;
  const range = () => ranges.find(r => r[0] === rk)[2];
  const p = modal({ title: tx('Bagikan jadwal'), wide: true,
    html: `<div class="qr-wrap">
      <div class="seg qr-seg">${ranges.map(r => `<button type="button" data-rk="${r[0]}" class="${r[0] === rk ? 'on' : ''}">${r[1]}</button>`).join('')}</div>
      <div class="faint small" id="qrR"></div>
      <div class="qr-box" id="qrB"></div>
      <div class="muted small" id="qrI"></div>
      <label class="switch"><input type="checkbox" id="qrE" checked>${tx('Sertakan jadwal ujian')}</label>
      <div class="qr-acts"><button type="button" class="btn grad sm" id="qrS">${I('share')}${tx('Bagikan link')}</button><button type="button" class="btn ghost sm" id="qrC">${I('copy')}${tx('Salin link')}</button></div>
      <p class="faint small" style="margin:0">${tx('Teman cukup memindai QR ini dengan kamera HP, lalu membuka link-nya.')}</p>
      <button type="button" class="btn soft sm" id="qrScan">${I('scan')}${tx('Terima jadwal teman')}</button></div>`,
    actions: [{ label: 'Tutup', cls: 'ghost', value: null }] });
  const m = $('#modal');
  const draw = async () => {
    const my = ++seq, ds = range();
    $('#qrR', m).textContent = fdShort(ds[0]) + ' – ' + fdShort(ds[ds.length - 1]);
    const box = $('#qrB', m), info = $('#qrI', m);
    const pk = await ttPack(ds, ex);
    if (my !== seq || m.hidden) return;
    cur = pk;
    const none = !cur.nd;
    $('#qrS', m).disabled = $('#qrC', m).disabled = none;
    if (none) { box.innerHTML = `<div class="qr-empty">${I('cal')}<span>${tx('Belum ada jadwal di rentang ini')}</span></div>`; info.textContent = ''; return; }
    try { box.innerHTML = qrSvg(cur.url); }
    catch (e) { box.innerHTML = `<div class="qr-empty">${I('warn')}<span>${tx('Jadwal terlalu panjang untuk satu QR. Pilih rentang yang lebih pendek, atau bagikan lewat link.')}</span></div>`; }
    if (motionOn() && box.firstChild) box.firstChild.animate([{ opacity: 0, transform: 'scale(.92)' }, { opacity: 1, transform: 'none' }], { duration: SP.d, easing: SP.e });
    info.textContent = T`${cur.nd} hari` + (cur.ne ? ' · ' + T`${cur.ne} ujian` : '');
  };
  $$('[data-rk]', m).forEach(b => b.onclick = () => { rk = b.dataset.rk; $$('[data-rk]', m).forEach(x => x.classList.toggle('on', x === b)); draw(); });
  $('#qrE', m).onchange = e => { ex = e.target.checked; draw(); };
  $('#qrS', m).onclick = () => cur && shareText(cur.url, displayName() === tx('Kamu') ? tx('Jadwal pelajaran') : T`Jadwal pelajaran dari ${displayName()}`);
  $('#qrC', m).onclick = () => cur && copyText(cur.url);
  $('#qrScan', m).onclick = () => { m._scan = 1; $('.acts .btn', m).click(); };
  draw();
  p.then(() => { if (m._scan) { m._scan = 0; setTimeout(scanModal, 60); } });
}

/* Pindai QR: kamera (pembaca QR bawaan browser), atau tempel link */
const HAS_BD = 'BarcodeDetector' in window;
let BD = null;
async function qrDecode(src) {
  if (!HAS_BD) return null;
  try { BD = BD || new BarcodeDetector({ formats: ['qr_code'] }); const r = await BD.detect(src); return r && r[0] ? r[0].rawValue : null; } catch (e) { return null; }
}
function scanModal() {
  let stream = null, alive = true, busy = false;
  const p = modal({ title: tx('Terima jadwal teman'),
    html: `${HAS_BD ? `<div class="scan-box" id="scB"><video id="scV" playsinline muted></video><span class="scan-frame"></span><div class="scan-msg" id="scM">${tx('Menyalakan kamera…')}</div></div>
      <div class="qr-acts" style="margin-top:10px"><label class="btn ghost sm">${I('image')}${tx('Pilih foto QR')}<input type="file" accept="image/*" id="scF" hidden></label></div>`
      : `<div class="scan-alt">${I('scan')}<p>${tx('Pindai QR teman dengan aplikasi Kamera HP atau Google Lens, lalu buka link yang muncul. Jadwalnya langsung masuk ke remind+.')}</p></div>`}
      <label class="field" style="margin-top:14px"><span>${tx('Atau tempel link jadwal')}</span><div class="form-row"><input class="input" id="scL" placeholder="https://…#tt=…"><button type="button" class="btn grad sm" id="scGo">${tx('Buka')}</button></div></label>`,
    actions: [{ label: 'Tutup', cls: 'ghost', value: null }] });
  const m = $('#modal'), v = $('#scV', m), msg = $('#scM', m);
  const say = t => { if (msg) { msg.textContent = t; msg.hidden = false; } else toast(t); };
  const found = txt => {
    const pl = ttPayloadOf(txt);
    if (!pl) { say(tx('Ini bukan QR jadwal remind+')); return false; }
    alive = false; m._pl = pl; $('.acts .btn', m).click(); return true;
  };
  $('#scGo', m).onclick = () => { const t = $('#scL', m).value.trim(); if (t) found(t); };
  $('#scL', m).onkeydown = e => { if (e.key === 'Enter') { e.preventDefault(); $('#scGo', m).click(); } };
  if (HAS_BD) {
    const loop = async () => {
      if (!alive) return;
      if (!busy && v.readyState >= 2 && v.videoWidth) { busy = true; const t = await qrDecode(v); if (t && found(t)) return; busy = false; }
      setTimeout(() => requestAnimationFrame(loop), 160);
    };
    (async () => {
      try {
        stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment', width: { ideal: 1280 }, height: { ideal: 720 } }, audio: false });
        if (!alive) { stream.getTracks().forEach(t => t.stop()); return; }
        v.srcObject = stream; await v.play(); msg.hidden = true; loop();
      } catch (e) { say(tx('Kamera tidak bisa dibuka. Pilih foto QR saja.')); $('#scB', m).classList.add('off'); }
    })();
    $('#scF', m).onchange = async e => {
      const f = e.target.files && e.target.files[0]; if (!f) return;
      say(tx('Membaca foto…'));
      try { const img = await createImageBitmap(f); const t = await qrDecode(img); if (!t) say(tx('QR tidak terbaca. Coba foto yang lebih jelas.')); else found(t); }
      catch (er) { say(tx('QR tidak terbaca. Coba foto yang lebih jelas.')); }
    };
  }
  p.then(() => { alive = false; if (stream) stream.getTracks().forEach(t => t.stop()); const pl = m._pl; m._pl = null; if (pl) setTimeout(() => importModal(pl), 60); });
}

/* ================= Impor jadwal dari PDF (dibaca oleh Google Gemini, kunci API milik pengguna) ================= */
const PDF_KELAS_KEY = 'remindplus:pdfKelas';
const GEMINI_KEY = 'remindplus:geminiKey'; // hanya disimpan di perangkat ini
const GEMINI_MODELS = ['gemini-flash-latest', 'gemini-flash-lite-latest']; // kedua = cadangan saat yang pertama sibuk
const PDF_MAX_MB = 14; // batas permintaan inline Gemini 20 MB, base64 menambah ~33%
const HARI_EN = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
class GeminiErr extends Error { constructor(msg, retry) { super(msg); this.retry = retry; } }
const b64 = buf => { const u = new Uint8Array(buf); let s = ''; for (let i = 0; i < u.length; i += 0x8000) s += String.fromCharCode.apply(null, u.subarray(i, i + 0x8000)); return btoa(s); };
const parseHHMM = t => { const m = /^(\d{1,2})[:.](\d{2})/.exec(String(t || '').trim()); return m && +m[1] < 24 && +m[2] < 60 ? +m[1] * 60 + +m[2] : null; };
async function geminiCall(model, key, body, ms) {
  const ctrl = new AbortController(), timer = setTimeout(() => ctrl.abort(), ms);
  let r;
  try {
    r = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent`, {
      method: 'POST', signal: ctrl.signal, headers: { 'Content-Type': 'application/json', 'x-goog-api-key': key }, body: JSON.stringify(body) });
  } catch (e) {
    throw new GeminiErr(ctrl.signal.aborted ? 'Gemini terlalu lama menjawab (server Google sedang sibuk). Coba lagi sebentar lagi.' : 'Tidak bisa terhubung ke Gemini. Periksa internet.', true);
  } finally { clearTimeout(timer); }
  const j = await r.json().catch(() => ({}));
  if (!r.ok) {
    const msg = (j.error && j.error.message) || '';
    if (r.status === 400 && /api key/i.test(msg)) throw new GeminiErr('Kunci Gemini ditolak. Periksa lagi kuncinya.', false);
    if (r.status === 429) throw new GeminiErr('Kuota Gemini habis atau terlalu banyak permintaan. Tunggu sebentar lalu coba lagi.', true);
    if (r.status >= 500) throw new GeminiErr('Server Gemini sedang sibuk. Coba lagi sebentar lagi.', true);
    throw new GeminiErr('Gemini error ' + r.status + (msg ? ': ' + msg : ''), false);
  }
  const c = j.candidates && j.candidates[0];
  const text = c && c.content && (c.content.parts || []).filter(p => !p.thought && p.text).map(p => p.text).join('');
  if (!text) throw new GeminiErr((j.promptFeedback && j.promptFeedback.blockReason) || (c && /SAFETY|BLOCK|PROHIBITED/.test(c.finishReason)) ? 'Gemini menolak membaca PDF ini.' : 'Gemini tidak memberi jawaban. Coba lagi.', true);
  try { return JSON.parse(text); } catch (e) { throw new GeminiErr('Jawaban Gemini tidak lengkap. Coba lagi.', true); }
}
/* Kirim PDF ke Gemini → { days: {0..5: [{a, z, text}]}, classes: [...] } (bentuk yang sama dengan pembaca lama) */
async function geminiReadSchedule(buf, kelas, key) {
  const S_ = (type, extra) => Object.assign({ type }, extra);
  const body = {
    contents: [{ role: 'user', parts: [
      { inlineData: { mimeType: 'application/pdf', data: b64(buf) } },
      { text: `This PDF is a school timetable. Extract the weekly timetable for the class "${kelas}".
- "classes": every class/group name that has its own timetable in the PDF (e.g. Y7, Y8, 9A), written exactly as in the PDF.
- "found": true if a timetable for "${kelas}" (or an obvious match, e.g. "Year 9" for "Y9") exists.
- "days": for each school day of that class, every time slot in order from first to last, including breaks, lunch, assembly and other non-lesson blocks.
- For each slot give start and end in 24-hour HH:MM, the subject or activity name exactly as written, and the teacher if shown (else empty).
- If one block spans several consecutive time rows (a merged cell), return it once with the first start and the END OF THE LAST ROW it covers. Most lessons span two rows.
- Slots must follow each other with no gaps: each slot starts exactly when the previous one ends.
- Do not invent slots. If "found" is false, return an empty "days" list.` }
    ] }],
    generationConfig: {
      responseMimeType: 'application/json',
      responseSchema: S_('OBJECT', { required: ['classes', 'found', 'days'], properties: {
        classes: S_('ARRAY', { items: S_('STRING') }),
        found: S_('BOOLEAN'),
        days: S_('ARRAY', { items: S_('OBJECT', { required: ['day', 'slots'], properties: {
          day: S_('STRING', { enum: HARI_EN }),
          slots: S_('ARRAY', { items: S_('OBJECT', { required: ['start', 'end', 'subject'], properties: {
            start: S_('STRING'), end: S_('STRING'), subject: S_('STRING'), teacher: S_('STRING') } }) })
        } }) })
      } })
    }
  };
  let out, last;
  for (let i = 0; i < GEMINI_MODELS.length && !out; i++) {
    try { out = await geminiCall(GEMINI_MODELS[i], key, body, i ? 90000 : 40000); }
    catch (e) { last = e; if (!e.retry) throw e; }
  }
  if (!out) throw last;
  const days = {};
  if (out.found !== false) (out.days || []).forEach(d => {
    const di = HARI_EN.indexOf(d.day); if (di < 0) return;
    const cells = (d.slots || []).map(s => {
      const a = parseHHMM(s.start), z = parseHHMM(s.end), sub = String(s.subject || '').trim(), t = String(s.teacher || '').trim();
      return a != null && z != null && z > a ? { a, z, text: t ? `${sub} (${t})` : sub } : null;
    }).filter(Boolean).sort((x, y) => x.a - y.a);
    if (cells.length) days[di] = (days[di] || []).concat(cells).sort((x, y) => x.a - y.a);
  });
  const classes = [...new Set((out.classes || []).map(c => String(c).trim()).filter(Boolean))].sort((a, b) => a.localeCompare(b, undefined, { numeric: true }));
  return { days, classes };
}
const subjKey = s => String(s || '').toLowerCase().replace(/[^a-z0-9]/g, '');
function lev(a, b) {
  if (Math.abs(a.length - b.length) > 3) return 9;
  const d = Array.from({ length: a.length + 1 }, (_, i) => [i]);
  for (let j = 1; j <= b.length; j++) d[0][j] = j;
  for (let i = 1; i <= a.length; i++) for (let j = 1; j <= b.length; j++) d[i][j] = Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + (a[i - 1] === b[j - 1] ? 0 : 1));
  return d[a.length][b.length];
}
/* Cocokkan nama dari PDF dengan mata pelajaran yang sudah ada (abaikan tanda baca & salah ketik kecil) */
function matchSubj(name) {
  const k = subjKey(name); if (!k) return null;
  return S.subj.find(s => subjKey(s.n) === k) || (k.length >= 7 ? S.subj.find(s => lev(subjKey(s.n), k) <= 2) : null) || null;
}
/* Sel PDF → format data yang sama dengan link/QR jadwal, lalu dipratinjau lewat importData() */
function pdfToData(res, kelas, wk, weeks) {
  const BRK = /\b(break|istirahat|lunch|makan|dzuhur|zuhur|prayer|sholat|shalat)\b/i;
  const ACT = /\b(ceremony|assembly|exercise|activity|upacara|senam|chat ?time|preparation|persiapan|registrasi|registration)\b/i;
  const sj = [], idx = {};
  const si = (n, t, ex) => {
    const k = subjKey(n);
    if (!(k in idx)) { idx[k] = sj.length; sj.push([n, ex && ex.t ? ex.t : t, ex ? ex.h : (S.subj.length + sj.length) * 47 % 360]); }
    else if (t && !sj[idx[k]][1]) sj[idx[k]][1] = t;
    return idx[k];
  };
  const label = s => s.length > 40 ? s.slice(0, 39).trim() + '…' : s;
  const pattern = {}, starts = {};
  Object.entries(res.days || {}).forEach(([di, cells]) => {
    const st = starts[di] = [];
    if (!cells.length) return;
    const items = []; let cur = cells[0].a;
    /* Celah tanpa isi di jadwal sekolah = sambungan blok sebelumnya (sel yang memanjang beberapa baris),
       bukan istirahat. Contoh: pelajaran 08.40–09.15 lalu kosong sampai 09.50 → pelajaran 08.40–09.50. */
    const stretch = gap => {
      const last = items[items.length - 1];
      if (!last) { items.push([-1, gap, '']); return; }
      if (last[0] === -1) { last[1] += gap; return; }
      const mins = (last[2] || last[1] * S.ttMin) + gap, n = Math.max(1, Math.round(mins / S.ttMin));
      last.length = 2; last[1] = n; if (mins !== n * S.ttMin) last[2] = mins;
    };
    cells.forEach(c => {
      if (c.z <= cur) return;
      if (c.a > cur) stretch(c.a - cur);
      const a = Math.max(c.a, cur), dur = c.z - a, text = String(c.text || '').trim();
      const m = /^(.*?)\s*\(([^()]*)\)\s*$/.exec(text);
      const name = (m ? m[1] : text).trim(), teacher = m ? m[2].trim() : '';
      const ex = matchSubj(name);
      if (text && (ex || (!BRK.test(text) && !ACT.test(text)))) {
        const id = si(ex ? ex.n : name.slice(0, 80), teacher.slice(0, 120), ex);
        // Durasi asli dari PDF: kalau bukan kelipatan 1 sesi (mis. HRT 15 menit), simpan menitnya.
        const n = Math.max(1, Math.round(dur / S.ttMin)), odd = dur !== n * S.ttMin;
        const last = items[items.length - 1];
        if (!(last && last[0] === id)) st.push([id, a]);
        if (last && last[0] === id) {
          const lm = last[2] || last[1] * S.ttMin;
          last[1] += n;
          if (odd || last[2]) last[2] = lm + dur;
        } else items.push(odd ? [id, n, dur] : [id, n]);
      } else if (!text) stretch(dur); // sel kosong = baris lanjutan dari sel di atasnya
      else {
        const last = items[items.length - 1];
        if (last && last[0] === -1 && last[2] === label(text)) last[1] += dur; // blok yang sama terpecah jadi beberapa baris
        else items.push([-1, dur, label(text)]);
      }
      cur = c.z;
    });
    pattern[di] = [rawMin(cells[0].a), items];
  });
  const d = [], e = [], dates = res.dates || {};
  const dated = Object.keys(pattern).length && Object.keys(pattern).every(di => /^\d{4}-\d\d-\d\d$/.test(dates[di] || ''));
  if (dated) {
    /* PDF bertanggal (mis. jadwal ujian 30 Nov–3 Des): pakai tanggal dari PDF, tanpa pengulangan mingguan */
    Object.keys(pattern).sort((a, b) => dates[a] < dates[b] ? -1 : 1).forEach(di => {
      d.push([dates[di], pattern[di][0], pattern[di][1]]);
      if (res.exam) starts[di].forEach(([id, a]) => e.push([sj[id][0], dates[di], rawMin(a)]));
    });
  } else {
    const first = weekOf(addDays(weekOf(ttDefaultDate())[0], wk * 7))[0];
    for (let w = 0; w < weeks; w++) weekOf(addDays(first, w * 7)).forEach((date, di) => { if (pattern[di]) d.push([date, pattern[di][0], pattern[di][1]]); });
  }
  return { v: 1, by: 'PDF · ' + kelas, m: S.ttMin, s: sj, d, e, dated, title: tx(res.exam && dated ? 'Hasil baca jadwal ujian' : 'Hasil baca PDF') };
}
async function pdfImportModal() {
  let file = null, wk = 0, busy = false;
  const p = modal({ title: tx('Impor jadwal dari PDF'), wide: true,
    html: `<div class="stack">
      <label class="pdf-drop" id="pdD"><input type="file" accept="application/pdf,.pdf" id="pdF" hidden>${I('upload')}<b id="pdN">${tx('Pilih file PDF jadwal')}</b><small>${T`Jadwal sekolah, atau format lain dengan AI · maksimal ${PDF_MAX_MB} MB`}</small></label>
      <div class="field" id="pdKeyW"></div>
      <label class="field"><span>${tx('Kelas kamu di PDF')}</span><input class="input" id="pdK" value="${esc(lsGet(PDF_KELAS_KEY) || '')}" placeholder="${esc(tx('Contoh: Y9, 8A'))}" autocomplete="off"></label>
      <div class="field"><span>${tx('Isi mulai')}</span><div class="seg full" id="pdW"><button type="button" class="on" data-w="0">${tx('Minggu ini')}</button><button type="button" data-w="1">${tx('Minggu depan')}</button></div></div>
      <label class="field"><span>${tx('Ulangi jadwal selama')}</span><select class="input" id="pdR">${[1, 2, 4, 8, 12, 16].map(n => `<option value="${n}" ${n === 4 ? 'selected' : ''}>${T`${n} minggu`}</option>`).join('')}</select></label>
      <p class="faint small" style="margin:0">${tx('Jadwal sekolah (Regular Program Schedule) dibaca langsung di perangkat ini. Format lain dikirim ke Google Gemini untuk dibaca, memakai kunci API milikmu. Hasilnya bisa kamu periksa dulu sebelum disimpan.')}</p>
      <div class="pdf-status" id="pdS" hidden></div></div>`,
    actions: [{ label: 'Batal', cls: 'ghost', value: null }, { label: tx('Baca PDF'), cls: 'grad', validate: m => { start(m); return false; } }] });
  const m = $('#modal');
  const say = (html, cls) => { const s = $('#pdS', m); s.hidden = false; s.className = 'pdf-status ' + (cls || ''); s.innerHTML = html; };
  const keyHelp = `<small class="faint">${tx('Gratis di')} <a href="https://aistudio.google.com/apikey" target="_blank" rel="noopener">aistudio.google.com/apikey</a>. ${tx('Kunci hanya disimpan di perangkat ini.')}</small>`;
  function drawKey(edit) {
    const w = $('#pdKeyW', m), has = !!lsGet(GEMINI_KEY);
    if (has && !edit) {
      w.innerHTML = `<span>${tx('Kunci API Gemini')}</span><div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap"><span class="small">✓ ${tx('Kunci tersimpan')}</span>
        <button type="button" class="chip" id="pdKeyE">${tx('Ganti')}</button><button type="button" class="chip" id="pdKeyX">${tx('Hapus')}</button></div>`;
      $('#pdKeyE', m).onclick = () => drawKey(true);
      $('#pdKeyX', m).onclick = () => { localStorage.removeItem(GEMINI_KEY); drawKey(false); };
    } else {
      w.innerHTML = `<span>${tx('Kunci API Gemini (opsional, untuk format lain)')}</span><input class="input" id="pdKey" type="password" placeholder="AIza…" autocomplete="off" spellcheck="false">${keyHelp}`;
    }
  }
  drawKey(false);
  $('#pdF', m).onchange = e => {
    const f = e.target.files && e.target.files[0]; if (!f) return;
    if (!/pdf$/i.test(f.type) && !/\.pdf$/i.test(f.name)) { say(I('warn') + tx('File harus berformat PDF.'), 'err'); return; }
    if (f.size > PDF_MAX_MB * 1048576) { say(I('warn') + T`PDF terlalu besar (maksimal ${PDF_MAX_MB} MB).`, 'err'); return; }
    file = f; $('#pdN', m).textContent = f.name; $('#pdD', m).classList.add('on'); $('#pdS', m).hidden = true;
  };
  $$('[data-w]', m).forEach(b => b.onclick = () => { wk = +b.dataset.w; $$('[data-w]', m).forEach(x => x.classList.toggle('on', x === b)); });
  async function start(mm) {
    if (busy) return;
    const kelas = $('#pdK', mm).value.trim();
    if (!file) { say(I('warn') + tx('Pilih file PDF dulu.'), 'err'); return; }
    if (!kelas) { say(I('warn') + tx('Tulis kelasmu seperti di PDF, misalnya Y9.'), 'err'); $('#pdK', mm).focus(); return; }
    const ki = $('#pdKey', mm), typed = ki ? ki.value.trim() : '';
    const key = typed || lsGet(GEMINI_KEY) || '';
    const weeks = +$('#pdR', mm).value || 4;
    busy = true;
    say(`<span class="spin"></span>${tx('Membaca PDF…')}`);
    try {
      const buf = await file.arrayBuffer();
      /* 1) Pembaca bawaan: tepat & instan untuk format jadwal sekolah (Regular Program Schedule) */
      let res = null;
      if (window.RemindPDF) { try { res = await RemindPDF.read(buf.slice(0), kelas); } catch (e) { res = null; } }
      let o = res ? pdfToData(res, kelas, wk, weeks) : null;
      /* 2) Format lain (pembaca bawaan tidak mengenali kelas apa pun) → Google Gemini */
      if (!o || (!o.d.length && !res.classes.length)) {
        if (!key) { busy = false; say(I('warn') + tx('PDF ini bukan format jadwal sekolah yang dikenal. Tempel kunci API Gemini di atas agar bisa dibaca dengan AI.'), 'err'); if (ki) ki.focus(); return; }
        if (!navigator.onLine) { busy = false; say(I('warn') + tx('Butuh internet untuk membaca PDF dengan AI.'), 'err'); return; }
        say(`<span class="spin"></span>${tx('Gemini sedang membaca PDF… biasanya 10–60 detik.')}`);
        res = await geminiReadSchedule(buf, kelas, key);
        if (typed) { lsSet(GEMINI_KEY, typed); drawKey(false); } // simpan hanya kalau kuncinya terbukti jalan
        o = pdfToData(res, kelas, wk, weeks);
      }
      if (!o.d.length) {
        busy = false;
        if (res.classes.length) {
          say(`${I('warn')}<div>${T`Kelas ${esc(kelas)} tidak ditemukan. Pilih kelasmu:`}<div class="pdf-kls">${res.classes.map(k => `<button type="button" class="chip" data-kls="${esc(k)}">${esc(k)}</button>`).join('')}</div></div>`, 'err');
          $$('[data-kls]', mm).forEach(b => b.onclick = () => { $('#pdK', mm).value = b.dataset.kls; start(mm); });
        } else say(I('warn') + tx('Gemini tidak menemukan jadwal di PDF ini. Pastikan PDF-nya berisi jadwal pelajaran.'), 'err');
        return;
      }
      lsSet(PDF_KELAS_KEY, kelas);
      mm._out = o; busy = false; $('.acts .btn', mm).click();
    } catch (e) {
      busy = false;
      say(I('warn') + esc(e instanceof GeminiErr ? tx(e.message) : tx('PDF ini tidak bisa dibaca.') + ' ' + (e && e.message ? tx(e.message) : '')), 'err');
    }
  }
  await p;
  const out = m._out; m._out = null;
  if (out) setTimeout(() => importData(out, out.dated ? tx('Tanggal diambil langsung dari PDF, jadi pilihan minggu dan pengulangan tidak dipakai.') : ''), 60);
}

/* Terima jadwal dari link/QR */
const IMP_KEY = 'remindplus:import';
function captureImport() {
  const pl = ttPayloadOf(location.hash);
  if (!pl) return;
  lsSet(IMP_KEY, { pl, at: Date.now() });
  try { history.replaceState(null, '', location.pathname + location.search); } catch (e) {}
}
function pendingImport() {
  const x = lsGet(IMP_KEY); if (!x) return false;
  try { localStorage.removeItem(IMP_KEY); } catch (e) {}
  if (Date.now() - x.at < 2 * DAY) { importModal(x.pl); return true; }
  return false;
}
addEventListener('hashchange', () => { if (ttPayloadOf(location.hash)) { captureImport(); if (USER) pendingImport(); } });
async function importModal(pl) {
  let o;
  try { o = await ttUnpack(pl); } catch (e) { toast(tx('Link jadwal rusak atau tidak lengkap')); return; }
  return importData(o);
}
async function importData(o, note) {
  const isD = s => /^\d{4}-\d\d-\d\d$/.test(s);
  const days = o.d.filter(x => Array.isArray(x) && isD(x[0]) && Array.isArray(x[2])).sort((a, b) => a[0] < b[0] ? -1 : 1);
  if (!days.length) { toast(tx('Link jadwal ini kosong')); return; }
  const exs = (o.e || []).filter(x => Array.isArray(x) && x[0] && isD(x[1]));
  const sname = i => String((o.s[i] || [tx('Mapel')])[0]);
  const clash = days.filter(d => ttHas(d[0])).length;
  const newEx = exs.filter(x => !S.exams.some(e => e.tgl === x[1] && e.mapel.toLowerCase() === String(x[0]).toLowerCase()));
  let mode = 'empty';
  const p = modal({ title: o.title || tx('Terima jadwal'), wide: true,
    html: `<p class="muted small" style="margin:0 0 10px">${o.by ? T`Dari ${esc(o.by)}` + ' · ' : ''}${T`${days.length} hari`}${exs.length ? ' · ' + T`${exs.length} ujian` : ''}</p>${note ? `<p class="faint small pdf-note">${I('info')}${esc(note)}</p>` : ''}
      <div class="imp-list">${days.map(d => `<div class="imp-day"><span><b>${fd(ymdMs(d[0]))}</b><small>${d[2].filter(x => x[0] >= 0).map(x => esc(sname(x[0]))).join(' · ')}</small></span>${ttHas(d[0]) ? `<span class="chip">${tx('sudah ada')}</span>` : ''}</div>`).join('')}</div>
      ${clash ? `<div class="seg imp-seg"><button type="button" class="on" data-im="empty">${tx('Isi hari kosong saja')}</button><button type="button" data-im="all">${tx('Timpa semua')}</button></div>` : ''}
      ${newEx.length ? `<label class="switch" style="margin-top:12px"><input type="checkbox" id="imE" checked>${T`Tambahkan ${newEx.length} ujian`}</label>` : ''}
      ${o.m && o.m !== S.ttMin ? `<p class="faint small" style="margin:10px 0 0">${T`Catatan: satu sesi di jadwal ini ${o.m} menit, sedangkan milikmu ${S.ttMin} menit.`}</p>` : ''}`,
    actions: [{ label: 'Batal', cls: 'ghost', value: null }, { label: 'Terima', cls: 'grad', get: m => ({ mode, ex: !!($('#imE', m) && $('#imE', m).checked) }) }] });
  const m = $('#modal');
  $$('[data-im]', m).forEach(b => b.onclick = () => { mode = b.dataset.im; $$('[data-im]', m).forEach(x => x.classList.toggle('on', x === b)); });
  const r = await p;
  if (!r) return;
  const map = {};
  const sid = i => {
    if (i in map) return map[i];
    const [n, t, h] = o.s[i] || [tx('Mapel'), '', 220];
    let s = S.subj.find(x => x.n.trim().toLowerCase() === String(n).trim().toLowerCase());
    if (!s) { s = { id: uid(), n: String(n).slice(0, 80), t: String(t || '').slice(0, 120), h: (Number(h) || 0) % 360 }; S.subj.push(s); }
    else if (!s.t && t) s.t = String(t).slice(0, 120);
    return (map[i] = s.id);
  };
  let nd = 0;
  days.forEach(([d, start, items]) => {
    if (ttHas(d) && r.mode !== 'all') return;
    S.tt[d] = { start: /^\d\d:\d\d$/.test(start) ? start : (S.ttStart || '07:00'), c: Date.now(),
      items: items.filter(Array.isArray).map(x => x[0] < 0 ? { k: 'b', min: Math.max(0, Math.min(240, Number(x[1]) || 0)), l: String(x[2] || '').slice(0, 40) } : Object.assign({ s: sid(x[0]), n: Math.max(1, Math.min(12, Number(x[1]) || 1)) }, Number(x[2]) > 0 ? { min: Math.max(5, Math.min(240, Math.round(Number(x[2])))) } : {})) };
    nd++;
  });
  let ne = 0;
  if (r.ex) newEx.forEach(([mp, tg, jm]) => { S.exams.push({ id: uid(), mapel: String(mp).slice(0, 80), tgl: tg, jam: /^\d\d:\d\d$/.test(jm) ? jm : '07:00', catatan: o.by ? T`Dari ${o.by}` : '', done: false, studied: false, c: Date.now() }); ne++; });
  persist(); syncReminders();
  TTD = days[0][0];
  go('jadwal');
  toast(T`Jadwal diterima · ${nd} hari` + (ne ? ' · ' + T`${ne} ujian` : ''));
}

/* ================= Telur paskah: ketuk logo 5× di Atur → Tentang ================= */
const EGG_KEY = 'remindplus:egg';
const eggApply = () => document.documentElement.setAttribute('data-egg', lsGet(EGG_KEY) ? 'on' : 'off');
eggApply();
function eggBind(logo) {
  let n = 0, t = null;
  logo.onclick = () => {
    n++; clearTimeout(t); t = setTimeout(() => { n = 0; }, 1600);
    if (motionOn()) logo.animate([{ transform: `scale(.82) rotate(${n * -8}deg)` }, { transform: `scale(${1 + n * .06}) rotate(${n * 6}deg)` }, { transform: 'none' }], { duration: SP.d, easing: SP.e });
    try { navigator.vibrate && navigator.vibrate(12 + n * 6); } catch (e) {}
    if (n === 3) toast(tx('2 kali lagi…'));
    if (n === 4) toast(tx('Sekali lagi…'));
    if (n >= 5) { n = 0; clearTimeout(t); hideToast(); eggBurst(logo); }
  };
}
function eggBurst(logo) {
  const r = logo.getBoundingClientRect(), cx = r.left + r.width / 2, cy = r.top + r.height / 2;
  try { navigator.vibrate && navigator.vibrate([30, 40, 60]); } catch (e) {}
  if (motionOn()) {
    logo.animate([{ transform: 'scale(1) rotate(0)', filter: 'none' }, { transform: 'scale(1.5) rotate(360deg)', filter: 'drop-shadow(0 0 24px #8C74FF)', offset: .55 }, { transform: 'scale(1) rotate(720deg)', filter: 'none' }], { duration: 1100, easing: 'cubic-bezier(.2,.8,.2,1)' });
    const cv = document.createElement('canvas'), dpr = Math.min(2, devicePixelRatio || 1);
    cv.className = 'egg-cv'; cv.width = innerWidth * dpr; cv.height = innerHeight * dpr; document.body.appendChild(cv);
    const g = cv.getContext('2d'); g.scale(dpr, dpr);
    const cols = ['#7B5CFF', '#4E6BFF', '#1FC9A2', '#FFB547', '#FF5C8A', '#FFFFFF'], emo = ['✨', '🎉', '⭐', '💜', '🥚'];
    const P = Array.from({ length: 140 }, (_, i) => {
      const a = Math.random() * Math.PI * 2, v = 5 + Math.random() * 9;
      return { x: cx, y: cy, vx: Math.cos(a) * v, vy: Math.sin(a) * v - 5, r: 3 + Math.random() * 5, c: cols[i % cols.length], rot: Math.random() * 6, vr: (Math.random() - .5) * .4, e: i % 9 === 0 ? emo[i % emo.length] : null, life: 1 };
    });
    const t0 = performance.now();
    const step = now => {
      const k = (now - t0) / 2600; g.clearRect(0, 0, innerWidth, innerHeight);
      for (const p of P) {
        p.vy += .28; p.vx *= .985; p.vy *= .985; p.x += p.vx; p.y += p.vy; p.rot += p.vr; p.life = Math.max(0, 1 - k);
        g.save(); g.globalAlpha = p.life; g.translate(p.x, p.y); g.rotate(p.rot);
        if (p.e) { g.font = '22px system-ui'; g.fillText(p.e, -11, 8); } else { g.fillStyle = p.c; g.fillRect(-p.r, -p.r / 2, p.r * 2, p.r); }
        g.restore();
      }
      if (k < 1) requestAnimationFrame(step); else cv.remove();
    };
    requestAnimationFrame(step);
  }
  setTimeout(eggModal, motionOn() ? 900 : 0);
}
function eggModal() {
  if (!S.eggFound) { S.eggFound = true; persist(); }
  const done = S.tasks.filter(x => x.done).length;
  const first = S.log.length ? Math.min(...S.log.map(l => Date.parse(l.t))) : Date.now();
  const days = Math.max(1, Math.round((sod(Date.now()) - sod(first)) / DAY) + 1);
  const p = modal({ title: tx('🥚 Kamu menemukan rahasia!'),
    html: `<div class="egg-box">
      <img src="logo.svg" alt="" class="egg-float" width="88" height="88">
      <p>${T`remind+ dibuat khusus oleh <b>${esc(displayName())}</b>, untuk belajar lebih mandiri.`}</p>
      <div class="egg-stats">
        <div><b class="num">${fmt(S.earned)}</b><span>${tx('poin total')}</span></div>
        <div><b class="num">${done}</b><span>${tx('tugas selesai')}</span></div>
        <div><b class="num">${bestStreak()}</b><span>${tx('streak terbaik')}</span></div>
        <div><b class="num">${days}</b><span>${tx('hari bersama')}</span></div>
      </div>
      <label class="switch egg-sw"><input type="checkbox" id="eggSw" ${lsGet(EGG_KEY) ? 'checked' : ''}>${tx('Mode rahasia: aurora pelangi')}</label>
    </div>`,
    actions: [{ label: 'Tutup', cls: 'grad', value: true }] });
  const sw = $('#eggSw');
  sw.onchange = () => { lsSet(EGG_KEY, sw.checked); eggApply(); toast(tx(sw.checked ? 'Aurora pelangi aktif 🌈' : 'Aurora pelangi dimatikan')); };
  return p;
}

/* ================= Peringatan & pengingat ================= */
function alerts() {
  const box = $('#alerts'); if (!box) return;
  if (V === 'home' && HOME_TAB !== 'utama') { box.innerHTML = ''; return; }
  const out = [], now = Date.now();
  S.exams.filter(e => !e.done).forEach(e => {
    const dd = dayDiff(examAt(e));
    if (dd === 1 && !e.studied) out.push(`<div class="alert warn"><div class="ico">${I('cap')}</div><div class="body"><b>${T`Ujian ${esc(e.mapel)} besok, ${timeShort(examAt(e))}`}</b><span class="small muted">${now >= examNight(e) ? tx('Waktunya belajar malam ini.') : T`Jadwal belajar malam ini jam ${esc(hhmm(S.remind.exam))}.`}</span></div>
      <div class="acts">${alarmBtn(examNight(e), T`Belajar ujian ${e.mapel}`)}<button class="btn mint sm" data-asd="${e.id}">${I('check')}${T`Sudah (+${S.remind.examBonus})`}</button></div></div>`);
    else if (dd === 0 && examAt(e) > now - 3 * 36e5) out.push(`<div class="alert info"><div class="ico">${I('cap')}</div><div class="body"><b>${T`Ujian ${esc(e.mapel)} hari ini, ${timeShort(examAt(e))}`}</b><span class="small muted">Semangat! Kamu pasti bisa.</span></div></div>`);
  });
  const today = ymd(new Date());
  S.kas.forEach(k => {
    const un = kasUnpaid(k), late = un.filter(x => x !== today);
    if (late.length) out.push(`<div class="alert danger"><div class="ico">${I('wallet')}</div><div class="body"><b>${T`Nunggak ${esc(k.n)} ${late.length}× · ${rp(late.length * k.amt)}`}</b><span class="small muted">Segera lunasi ya.</span></div><div class="acts"><button class="btn mint sm" data-akall="${k.id}">${I('check')}Bayar semua</button>${V !== 'kas' ? '<button class="btn ghost sm" data-ago="kas">Lihat</button>' : ''}</div></div>`);
    else if (un.includes(today)) out.push(`<div class="alert warn"><div class="ico">${I('wallet')}</div><div class="body"><b>${T`Bayar ${esc(k.n)} hari ini · ${rp(k.amt)}`}</b><span class="small muted">${k.bonus ? T`Bayar hari ini dapat bonus +${k.bonus} poin.` : tx('Jangan lupa siapkan uangnya.')}</span></div><div class="acts"><button class="btn mint sm" data-ak="${k.id}">${I('check')}Sudah bayar</button></div></div>`);
    else { const nx = kasNext(k); if (nx && dayDiff(ymdMs(nx)) === 1 && k.h1) out.push(`<div class="alert info"><div class="ico">${I('wallet')}</div><div class="body"><b>${T`Besok bayar ${esc(k.n)} · ${rp(k.amt)}`}</b><span class="small muted">Siapkan uangnya malam ini.</span></div></div>`); }
  });
  const late = S.tasks.filter(t => !t.done && t.dl && dlMs(t) < now);
  const soon = S.tasks.filter(t => !t.done && t.dl && dlMs(t) >= now && dlMs(t) - now <= S.remind.taskH * 36e5);
  if (late.length) out.push(`<div class="alert danger"><div class="ico">${I('warn')}</div><div class="body"><b>${T`${late.length} tugas lewat deadline`}</b><span class="small muted">${late.slice(0, 3).map(t => esc(t.n)).join(', ')}${late.length > 3 ? '…' : ''}</span></div>${V !== 'tugas' ? `<div class="acts"><button class="btn ghost sm" data-ago="tugas">Lihat</button></div>` : ''}</div>`);
  if (soon.length) out.push(`<div class="alert warn"><div class="ico">${I('clock')}</div><div class="body"><b>${T`${soon.length} tugas deadline dalam ${S.remind.taskH} jam`}</b><span class="small muted">${soon.slice(0, 3).map(t => esc(t.n) + ' (' + fdt(dlMs(t)) + ')').join(', ')}</span></div>${V !== 'tugas' ? `<div class="acts"><button class="btn ghost sm" data-ago="tugas">Lihat</button></div>` : ''}</div>`);
  if (V === 'home') {
    const td = S.rem.map(r => ({ r, d: remOcc(r, now, now)[0] })).filter(x => x.d && !x.r.done.includes(x.d)).sort((a, b) => remAt(a.r, a.d) - remAt(b.r, b.d));
    if (td.length) out.push(`<div class="alert info"><div class="ico">${I('bell')}</div><div class="body"><b>${T`${td.length} pengingat hari ini`}</b><span class="small muted">${td.slice(0, 3).map(x => esc(x.r.t) + ' ' + hhmm(x.r.jam)).join(' · ')}${td.length > 3 ? '…' : ''}</span></div><div class="acts"><button class="btn ghost sm" data-ago="ingat">Lihat</button></div></div>`);
  }
  const hw = hwPending();
  if (hw.length) out.unshift(`<div class="alert info hw-alert"><div class="ico">${I('backpack')}</div><div class="body"><b>${hw.length === 1 ? T`Ada PR dari ${esc(subjName(hw[0].it.s))}?` : tx('Ada PR dari pelajaran hari ini?')}</b><span class="small muted">${tx('Ketuk pelajaran yang ada PR-nya.')}</span>
    <div class="hw-chips">${hw.map((s, k) => `<button class="hw-chip" data-hwy="${k}" style="--h:${subjHue(s.it.s)}">${I('plus')}${esc(subjName(s.it.s))}</button>`).join('')}</div></div>
    <div class="acts"><button class="btn ghost sm" data-hwn>${tx(hw.length > 1 ? 'Tidak ada PR' : 'Tidak ada')}</button></div></div>`);
  if (IS_IOS && !IS_STANDALONE && !lsGet('remindplus:ios-hint')) out.unshift(`<div class="alert info"><div class="ico">${I('upload')}</div><div class="body"><b>Pasang remind+ di iPhone/iPad</b><span class="small muted">${T`Di Safari, ketuk tombol Bagikan (kotak dengan panah ke atas), lalu pilih <strong>Tambahkan ke Layar Utama</strong>. Notifikasi baru bisa aktif setelah dipasang.`}</span></div><div class="acts"><button class="btn ghost sm" data-iosok>Mengerti</button></div></div>`);
  box.innerHTML = out.join('');
  const iosOk = $('[data-iosok]', box); if (iosOk) iosOk.onclick = () => { lsSet('remindplus:ios-hint', true); alerts(); };
  $$('[data-ago]', box).forEach(b => b.onclick = () => go(b.dataset.ago));
  $$('[data-asd]', box).forEach(b => b.onclick = () => examStudied(b.dataset.asd));
  $$('[data-ak]', box).forEach(b => b.onclick = () => payKas(b.dataset.ak, false));
  $$('[data-akall]', box).forEach(b => b.onclick = () => payKas(b.dataset.akall, true));
  $$('[data-hwy]', box).forEach(b => b.onclick = async () => { if (await hwModal(hw[+b.dataset.hwy])) render(); });
  const hn = $('[data-hwn]', box); if (hn) hn.onclick = () => { hw.forEach(hwMark); alerts(); };
}

function reminderList() {
  const L = [];
  // Pengingat yang waktunya sudah lewat saat item dibuat/diubah tidak dibunyikan
  const push = (c, r) => { if (!c || r.at >= c) L.push(r); };
  S.exams.filter(e => !e.done).forEach(e => push(e.c, { id: 'ex-' + e.id + '-' + e.tgl, at: examNight(e), title: T`Belajar malam ini: ${e.mapel}`, body: T`Ujian ${e.mapel} besok, ${fdt(examAt(e))}. Ayo belajar sekarang!` }));
  S.tasks.filter(t => !t.done && t.dl).forEach(t => {
    const d = dlMs(t);
    push(t.c, { id: 'dl-' + t.id + '-' + t.dl, at: d - S.remind.taskH * 36e5, title: T`Deadline mendekat: ${t.n}`, body: T`Jatuh tempo ${fdt(d)}.` });
    push(t.c, { id: 'due-' + t.id + '-' + t.dl, at: d, title: T`Deadline sekarang: ${t.n}`, body: tx('Waktunya habis. Selesaikan secepatnya.') });
  });
  const today = ymd(new Date());
  S.kas.forEach(k => {
    kasDue(k, Date.now(), Date.now() + 2 * DAY).filter(d => !k.paid.includes(d)).forEach(d => {
      push(k.c, { id: 'kas-' + k.id + '-' + d, at: kasAt(k, d), title: d === today ? T`Bayar ${k.n} hari ini` : T`Bayar ${k.n}`, body: rp(k.amt) + ' · ' + kasSched(k) + '.' });
      if (k.h1) { const ev = new Date(d + 'T00:00'); ev.setDate(ev.getDate() - 1); const [h, m] = (S.remind.exam || '19:00').split(':'); ev.setHours(+h || 19, +m || 0, 0, 0); push(k.c, { id: 'kas1-' + k.id + '-' + d, at: ev.getTime(), title: T`Besok bayar ${k.n}`, body: T`Siapkan ${rp(k.amt)} malam ini.` }); }
    });
  });
  ttReminders(push);
  S.rem.forEach(r => {
    remOcc(r, Date.now() - DAY, Date.now() + 2 * DAY).filter(d => !r.done.includes(d)).forEach(d => {
      remTimes(r, d).forEach(([at, k], i) => push(r.c, {
        id: 'rem-' + r.id + '-' + d + '-' + i, at, soft: true, title: r.t,
        body: (k === 'eve' ? tx('Besok') + ' ' : k === 'pre' ? tx('Nanti') + ' ' : '') + hhmm(r.jam || '') + ' · ' + (r.note || tx((REM_CAT[r.cat] || REM_CAT.sekolah).n))
      }));
    });
  });
  return L;
}
const NKEY = 'remindplus:notified';
const getN = () => lsGet(NKEY, {});
const setN = n => lsSet(NKEY, n);
async function notify(r) {
  if (NATIVE) {
    if (Notification.permission !== 'granted') return false;
    if (r.id === 'test') NATIVE.notifyNow((r.soft ? '🔔 ' : '⏰ ') + r.title, r.body, !!r.soft);
    return true; // pengingat terjadwal dibunyikan oleh aplikasi Android
  }
  if (!('Notification' in window) || Notification.permission !== 'granted') return false;
  const opt = r.soft
    ? { body: r.body, tag: r.id, icon: 'icon-192.png', badge: 'badge-96.png', renotify: false, requireInteraction: false, silent: false, vibrate: [180, 90, 180] }
    : { body: r.body, tag: r.id, icon: 'icon-192.png', badge: 'badge-96.png', renotify: true, requireInteraction: true, silent: false, vibrate: [800, 300, 800, 300, 800, 300, 800] };
  const title = (r.soft ? '🔔 ' : '⏰ ') + r.title;
  try { const reg = await navigator.serviceWorker.ready; await reg.showNotification(title, opt); return true; }
  catch (e) { try { new Notification(title, opt); return true; } catch (x) { return false; } }
}
let RT = [];
async function syncReminders() {
  if (!USER) return;
  const L = reminderList(), now = Date.now(), N = getN();
  try { const c = await caches.open('pm-data'), r = await c.match('./reminders.json'); if (r) { const d = await r.json(); Object.assign(N, d.notified || {}); } } catch (e) {}
  for (const r of L) { if (r.at <= now && now - r.at < 12 * 36e5 && !N[r.id]) { N[r.id] = now; if (NATIVE) continue; await notify(r); if (!r.soft) alarm(r); else softAlert(r); } }
  for (const k in N) if (now - N[k] > 30 * DAY) delete N[k];
  setN(N);
  RT.forEach(clearTimeout); RT = [];
  L.filter(r => r.at > now && r.at - now < DAY).forEach(r => RT.push(setTimeout(async () => {
    const n = getN(); if (n[r.id]) return;
    await notify(r); n[r.id] = Date.now(); setN(n); if (!r.soft) alarm(r); else softAlert(r); alerts();
  }, r.at - now)));
  try { const c = await caches.open('pm-data'); await c.put('./reminders.json', new Response(JSON.stringify({ list: L, notified: getN() }), { headers: { 'Content-Type': 'application/json' } })); } catch (e) {}
  natSync(L);
}

/* Kirim jadwal (untuk widget) & pengingat ke aplikasi Android */
const WX_L = () => ({ w_clear: tx('Cerah'), w_mostly: tx('Cerah berawan'), w_partly: tx('Berawan sebagian'), w_cloudy: tx('Berawan'), w_fog: tx('Berkabut'),
  w_drizzle: tx('Gerimis'), w_rain: tx('Hujan'), w_heavy: tx('Hujan lebat'), w_snow: tx('Salju'), w_storm: tx('Badai petir') });
const WX_KEY = c => c === 0 ? 'w_clear' : c === 1 ? 'w_mostly' : c === 2 ? 'w_partly' : c === 3 ? 'w_cloudy' : c === 45 || c === 48 ? 'w_fog' : c >= 51 && c <= 57 ? 'w_drizzle'
  : c === 65 || c === 67 || c === 82 ? 'w_heavy' : (c >= 61 && c <= 67) || (c >= 80 && c <= 82) ? 'w_rain' : (c >= 71 && c <= 77) || c === 85 || c === 86 ? 'w_snow' : c >= 95 ? 'w_storm' : 'w_cloudy';
const WX_IC = (c, day) => c === 0 ? (day ? '☀️' : '🌙') : c <= 2 ? (day ? '⛅' : '☁️') : c === 3 ? '☁️' : c === 45 || c === 48 ? '🌫️' : c >= 95 ? '⛈️' : (c >= 71 && c <= 77) || c === 85 || c === 86 ? '🌨️' : c >= 51 ? (day ? '🌦️' : '🌧️') : '☁️';

function hslHex(h, s = 72, l = 58) {
  s /= 100; l /= 100;
  const k = n => (n + h / 30) % 12, a = s * Math.min(l, 1 - l), f = n => l - a * Math.max(-1, Math.min(k(n) - 3, Math.min(9 - k(n), 1)));
  return '#' + [f(0), f(8), f(4)].map(x => Math.round(x * 255).toString(16).padStart(2, '0')).join('');
}
function widgetData() {
  const today = ymd(new Date()), days = [];
  for (let k = 0; k <= 8; k++) {
    const d = addDays(today, k); if (!ttHas(d) || vacOf(d)) continue;
    days.push({ d, label: fd(ymdMs(d)), s: ttSlots(S.tt[d]).map(sl => sl.it.k === 'b'
      ? { k: 'b', a: sl.a, b: sl.b, n: tx(sl.it.l) || tx('Istirahat') }
      : { k: 'l', a: sl.a, b: sl.b, n: subjName(sl.it.s), t: (subjOf(sl.it.s) || {}).t || '', note: sl.it.note || '', c: hslHex(subjHue(sl.it.s)), x: ttExamFor(d, sl) ? 1 : 0 }) });
  }
  const P = '{0}', Q = '{1}';
  return { v: 1, sep: TS, lang: LANG, days, L: {
    restToday: tx('Sisa jadwal hari ini'), lastOne: tx('Tidak ada pelajaran lagi setelah ini'), more: T`+${P} lagi`,
    setLoc: tx('Ketuk untuk atur lokasi cuaca'), here: tx('Lokasi saat ini'), ...WX_L(),
    title: 'remind+', now: tx('Sekarang'), next: tx('Berikutnya'), first: tx('Pelajaran pertama'), brk: tx('Istirahat'),
    until: T`sampai ${P}`, leftMin: T`sisa ${P} menit`, startsIn: T`Mulai dalam ${P}`, min: T`${P} menit`, hm: T`${P} jam ${Q} menit`,
    leftOne: T`${1} pelajaran lagi hari ini`, leftMany: T`${P} pelajaran lagi hari ini`, lessonsOne: T`${1} pelajaran`, lessonsMany: T`${P} pelajaran`,
    tomorrow: tx('Besok'), exam: T`Ujian${''}`, empty: tx('Isi jadwal pelajaran agar pelajaran berikutnya tampil di sini.') } };
}
function natSync(L) {
  if (!NATIVE || !USER) return;
  try {
    const now = Date.now();
    const sj = JSON.stringify((L || reminderList()).filter(r => r.at > now).map(r => ({ id: r.id, at: r.at, title: r.title, body: r.body, soft: !!r.soft })));
    if (sj !== NAT_SCHED) { NAT_SCHED = sj; NATIVE.schedule(sj); }
    const wj = JSON.stringify(widgetData());
    if (wj !== NAT_WID) { NAT_WID = wj; NATIVE.setWidget(wj); }
  } catch (e) {}
}

/* Pengingat lembut saat aplikasi terbuka: cukup toast, tanpa sirene */
function softAlert(r) { if (!document.hidden) toast('🔔 ' + r.title + ' · ' + r.body); }

/* Alarm darurat layar penuh */
let AL = null, ACX = null;
function audioCtx() {
  try { if (!ACX) ACX = new (window.AudioContext || window.webkitAudioContext)(); if (ACX.state === 'suspended') ACX.resume(); } catch (e) {}
  return ACX;
}
/* iOS & Chrome hanya mengizinkan suara setelah layar disentuh: siapkan sekali di sentuhan pertama */
['pointerdown', 'keydown'].forEach(ev => addEventListener(ev, function unlock() { const c = audioCtx(); if (c && c.state === 'running') removeEventListener(ev, unlock); }, { passive: true }));
function alarm(r) {
  if (!S.remind.siren) return;
  $('#alT').textContent = r.title; $('#alB').textContent = r.body; $('#alarm').hidden = false;
  stopSiren();
  AL = { r, v: null };
  try {
    const AC = audioCtx();
    const g = AC.createGain(); g.gain.value = .9; g.connect(AC.destination);
    const o = AC.createOscillator(); o.type = 'square'; o.connect(g); o.start();
    const t0 = AC.currentTime; for (let i = 0; i < 600; i++) o.frequency.setValueAtTime(i % 2 ? 650 : 1050, t0 + i * .45);
    AL.g = g; AL.o = o;
  } catch (e) {}
  const vib = () => { try { navigator.vibrate && navigator.vibrate([700, 250, 700]); } catch (e) {} };
  vib(); AL.v = setInterval(vib, 1200);
}
function stopSiren() { if (!AL) return; try { AL.o && AL.o.stop(); AL.g && AL.g.disconnect(); } catch (e) {} clearInterval(AL.v); try { navigator.vibrate && navigator.vibrate(0); } catch (e) {} }
function closeAlarm() { stopSiren(); AL = null; $('#alarm').hidden = true; }
$('#alOff').onclick = closeAlarm;
$('#alGo').onclick = () => { const r = AL && AL.r; closeAlarm(); if (!USER || !r) return; if (r.id.startsWith('ex-')) go('ujian'); else if (r.id.startsWith('kas')) go('kas'); else go('tugas'); };
$('#alSn').onclick = () => { const r = AL && AL.r; closeAlarm(); if (!r) return; toast('Ditunda 10 menit'); RT.push(setTimeout(() => { notify(r); alarm(r); }, 6e5)); };

/* ================= Loop & siklus hidup ================= */
let LOOP = null, PULL_LOOP = null, LOGGING_OUT = false;
function startLoops() {
  stopLoops();
  LOOP = setInterval(() => { if (!USER) return; alerts(); badges(); if (V === 'tugas' || V === 'ujian' || V === 'home') render(); }, 60000);
  PULL_LOOP = setInterval(() => { if (USER && !USER.local && !document.hidden) { if (S.meta.dirty) push(); else pull(); } }, 5 * 60000);
}
function stopLoops() { clearInterval(LOOP); clearInterval(PULL_LOOP); RT.forEach(clearTimeout); RT = []; }
document.addEventListener('visibilitychange', () => {
  if (document.hidden) { if (USER && !USER.local && S.meta.dirty) pushNow(); return; }
  if (!USER) return;
  render();
  if (!USER.local) { if (S.meta.dirty) push(); else pull(); }
});
addEventListener('online', () => { if (USER && !USER.local) { if (S.meta.dirty) push(); else pull(); } });
addEventListener('offline', () => { if (USER && !USER.local) setSync('warn', 'Offline · disimpan di perangkat'); });

/* ================= Service worker ================= */
async function regPeriodic() { try { const r = await navigator.serviceWorker.ready; if (r.periodicSync) await r.periodicSync.register('pm-remind', { minInterval: 60 * 60 * 1000 }); } catch (e) {} }
if (BUNDLED && 'serviceWorker' in navigator) {
  /* File sudah ada di APK: service worker & cache dari versi website tidak dipakai lagi */
  const was = !!navigator.serviceWorker.controller;
  navigator.serviceWorker.getRegistrations().then(rs => Promise.all(rs.map(r => r.unregister())))
    .then(() => window.caches ? caches.keys().then(ks => Promise.all(ks.filter(k => k !== 'pm-data').map(k => caches.delete(k)))) : 0)
    .then(() => { if (was && !sessionStorage.getItem('rp-unsw')) { sessionStorage.setItem('rp-unsw', '1'); location.reload(); } }).catch(() => {});
} else if ('serviceWorker' in navigator) {
  const hadSW = !!navigator.serviceWorker.controller;
  addEventListener('load', () => navigator.serviceWorker.register('sw.js', { updateViaCache: 'none' }).then(reg => {
    /* Cek versi baru saat aplikasi dibuka lagi dan tiap 30 menit */
    document.addEventListener('visibilitychange', () => { if (!document.hidden) reg.update().catch(() => {}); });
    setInterval(() => reg.update().catch(() => {}), 30 * 6e4);
  }).catch(() => {}));
  /* Versi baru aktif → tawarkan muat ulang */
  navigator.serviceWorker.addEventListener('controllerchange', () => {
    if (!hadSW) return;
    const show = () => toast(tx('Versi baru remind+ sudah siap'), { label: tx('Muat ulang'), fn: () => location.reload() });
    show(); setTimeout(() => { if ($('#toast').hidden) show(); }, 6500);
  });
}
try { navigator.storage && navigator.storage.persist && navigator.storage.persist(); } catch (e) {}
if ('Notification' in window && Notification.permission === 'granted') regPeriodic();

/* Pembaruan aplikasi Android: file ada di APK, jadi versi baru = APK baru dari Releases */
const APK_URL = 'https://github.com/vanoofiahkahi/poin-mandiri/releases/latest';
async function apkCheck(manual) {
  if (!BUNDLED || !APK_BUILD) return;
  const k = 'remindplus:apkcheck', today = ymd(new Date());
  if (!manual) { try { if (localStorage.getItem(k) === today) return; localStorage.setItem(k, today); } catch (e) {} }
  try {
    const r = await fetch('https://api.github.com/repos/vanoofiahkahi/poin-mandiri/releases/latest', { cache: 'no-store' });
    const j = await r.json(), n = parseInt(String(j.tag_name || '').replace(/\D+/g, ''), 10) || 0;
    if (n > APK_BUILD) toast(T`Versi baru aplikasi Android tersedia (build ${n})`, { label: tx('Unduh'), fn: () => window.open(APK_URL, '_blank') });
    else if (manual) toast(tx('Aplikasi Android sudah versi terbaru'));
  } catch (e) { if (manual) toast(tx('Tidak bisa cek pembaruan. Cek internet.')); }
}
setTimeout(() => apkCheck(false), 4000);

/* ================= Mulai ================= */
/* ================= Screensaver (Android "Screen saver" / ?dream=1) =================
   Layar penuh, hanya baca: jam, cuaca, pelajaran sekarang + progres, sisa jadwal, agenda, hitung mundur, poin.
   Tidak menyimpan atau menyinkronkan apa pun. */
const DREAM = (() => { try { return new URLSearchParams(location.search).get('dream') === '1'; } catch (e) { return false; } })();
function dreamLoad() {
  let id = 'local';
  try { if (sb && sb.session && sb.user && !lsGet(LOCAL_MODE_KEY)) { USER = userFromSession(); id = USER.id; } else USER = { id: 'local', email: '', name: '', local: true }; } catch (e) { USER = { id: 'local', local: true }; }
  S = clone(DEF); merge(lsGet(stateKey(id)));
}
function dreamHtml() {
  const d = new Date(), today = ymd(d), nm = nowMin(), vc = vacNow();
  const st = NATIVE && NATIVE.wxState ? wxState() : {}, l = st.loc || {}, w = st.wx || {};
  const wxOk = (l.mode || 'auto') !== 'off' && w.t != null && l.lat != null && Date.now() - (w.at || 0) < 3 * 3600e3;
  const md = wxModel(today, nm), m = md.main;
  const row = x => x.it.k === 'b'
    ? `<div class="dr-row brk"><b>${fromMin(x.a)}</b><i></i><span>${esc(tx(x.it.l) || tx('Istirahat'))}</span><em>${fromMin(x.b)}</em></div>`
    : `<div class="dr-row"><b>${fromMin(x.a)}</b><i style="background:${hslHex(subjHue(x.it.s))}"></i><span>${esc(subjName(x.it.s))}<small>${esc((subjOf(x.it.s) || {}).t || '')}</small></span><em>${fromMin(x.b)}</em></div>`;
  let now = '';
  if (vc) now = `<div class="dr-now"><i style="background:#2FE0B5"></i><div><div class="dr-nl"><span>🌴 ${esc(tx('Mode liburan'))}</span><span>${T`sampai ${fdShort(vc.to)}`}</span></div><b>${esc(vc.n || tx('Libur'))}</b></div></div>`;
  else if (m) {
    const brk = m.k === 'brk', live = m.k === 'now' || brk;
    const lbl = live ? tx('Sekarang') : m.k === 'next' ? tx('Berikutnya') : m.k === 'first' ? tx('Pelajaran pertama') : m.lbl;
    now = `<div class="dr-now"><i style="background:${brk ? 'rgba(255,255,255,.35)' : hslHex(subjHue(m.s.it.s))}"></i><div>
      <div class="dr-nl"><span class="${live ? 'live' : ''}">${live ? '● ' : ''}${esc(lbl)}</span><span>${brk ? T`sampai ${fromMin(m.s.b)}` : fromMin(m.s.a) + '–' + fromMin(m.s.b)}</span></div>
      <b>${esc(brk ? tx(m.s.it.l) || tx('Istirahat') : subjName(m.s.it.s))}</b>
      ${!brk && (subjOf(m.s.it.s) || {}).t ? `<small>${esc(subjOf(m.s.it.s).t)}</small>` : ''}
      ${m.p != null ? `<div class="dr-prog"><i style="width:${(m.p * 100).toFixed(1)}%"></i></div>` : ''}
      ${m.extra ? `<em>${esc(m.extra)}</em>` : ''}</div></div>`;
  }
  const rest = vc ? [] : md.rest, n = rest.filter(x => x.it.k !== 'b').length;
  const ag = homeAgenda().slice(0, 5), cd = cdItems().slice(0, 4);
  const { cur } = levelOf(S.earned), sk = streak(), open = S.tasks.filter(t => !t.done).length;
  return `<div class="dr-in" id="drIn">
    <div class="dr-l">
      <div class="dr-clock num">${d.toLocaleTimeString(LOC, { hour: '2-digit', minute: '2-digit' })}</div>
      <div class="dr-date">${d.toLocaleDateString(LOC, { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })}</div>
      ${wxOk ? `<div class="dr-wx"><span class="dr-wi">${WX_IC(w.code, w.day !== 0)}</span><b>${Math.round(w.t)}°</b><span>${WX_L()[WX_KEY(w.code)]}${w.hi != null ? ` · ${Math.round(w.lo)}°/${Math.round(w.hi)}°` : ''}${w.pop >= 30 ? ` · 💧${w.pop}%` : ''}<br><small>📍 ${esc(l.name || tx('Lokasi saat ini'))}</small></span></div>` : ''}
      ${now}
      <div class="dr-stats">
        <div><b class="num">${fmt(S.balance)}</b><span>${tx('poin')}</span></div>
        <div><b>${esc(tx(cur.n))}</b><span>${T`Level ${levelOf(S.earned).i + 1}`}</span></div>
        <div><b class="num">${sk ? '🔥 ' + sk : '–'}</b><span>${tx('hari beruntun')}</span></div>
        <div><b class="num">${open}</b><span>${tx('Tugas aktif')}</span></div>
      </div>
    </div>
    <div class="dr-r">
      ${rest.length ? `<section><h3><span>${esc(md.rt)}</span><span>${n === 1 ? tx('1 pelajaran') : T`${n} pelajaran`}</span></h3>${rest.slice(0, 6).map(row).join('')}${rest.length > 6 ? `<div class="dr-more">${T`+${rest.length - 6} lagi`}</div>` : ''}</section>` : ''}
      ${ag.length ? `<section><h3><span>${tx('Agenda terdekat')}</span></h3>${ag.map(a => `<div class="dr-ag"><span class="dr-ic ${a.tone}">${I(a.ic)}</span><span><b>${esc(a.t)}</b><small>${fdt(a.at)}</small></span>${dueChip(a.at)}</div>`).join('')}</section>` : ''}
      ${cd.length ? `<section><h3><span>${tx('Hitung mundur')}</span></h3><div class="dr-cd">${cd.map(x => { const k = dayDiff(ymdMs(x.d)); return `<div style="--h:${x.h}"><b class="num">${k <= 0 ? tx('Hari ini') : k === 1 ? tx('Besok') : k}</b><small>${k > 1 ? tx('hari lagi') : '&nbsp;'}</small><span>${esc(x.n)}</span></div>`; }).join('')}</div></section>` : ''}
      ${!rest.length && !ag.length && !cd.length ? `<section class="dr-calm"><b>${esc(greeting())}${displayName() ? ', ' + esc(displayName()) : ''} 👋</b><span>${tx('Tidak ada jadwal atau agenda dekat. Santai dulu.')}</span></section>` : ''}
    </div>
  </div>
  <div class="dr-brand"><img src="logo.svg" alt="">remind<b>+</b></div>`;
}
let DR_SHIFT = [0, 0];
function dreamDraw() {
  const root = $('#root'); if (!root) return;
  const hr = new Date().getHours();
  root.innerHTML = `<div class="dream ${hr >= 22 || hr < 5 ? 'night' : ''}">${dreamHtml()}</div>`;
  $('#drIn').style.transform = `translate(${DR_SHIFT[0]}px,${DR_SHIFT[1]}px)`;
}
function dreamStart() {
  document.documentElement.setAttribute('data-theme', 'dark');
  document.body.classList.add('dreaming');
  dreamLoad(); dreamDraw();
  // perbarui tiap 20 detik (jam & progres); geser sedikit tiap menit supaya layar tidak "terbakar"
  setInterval(dreamDraw, 20e3);
  setInterval(() => { DR_SHIFT = [Math.round(Math.random() * 36 - 18), Math.round(Math.random() * 28 - 14)]; }, 60e3);
  setInterval(() => { dreamLoad(); }, 5 * 60e3);
  // di browser: ketuk untuk kembali ke aplikasi (di Android, sentuhan menutup screensaver)
  if (!(NATIVE && NATIVE.dream)) addEventListener('click', () => { location.href = location.pathname + '?go=atur:widget'; });
}

async function boot() {
  if (DREAM) { dreamStart(); return; }
  captureImport();
  applyTheme();
  let red = null;
  if (sb) {
    sb.on(ev => {
      if (ev === 'SIGNED_OUT' && !LOGGING_OUT && USER && !USER.local) {
        USER = null;
        showAuth('login', { info: '', error: 'Sesi berakhir. Silakan masuk lagi.' });
      }
    });
    try { red = await sb.handleRedirect(); } catch (e) { red = { error: tr(e) }; }
  }
  if (red && red.type === 'recovery') { showAuth('reset'); return; }
  if (sb && sb.session && sb.user) {
    enterApp(userFromSession());
    if (red && (red.type === 'signup' || red.type === 'email')) toast('Email terkonfirmasi. Selamat datang!');
    return;
  }
  if (lsGet(LOCAL_MODE_KEY)) { enterApp({ id: 'local', email: '', name: '', local: true }); return; }
  showAuth('login', red && red.error ? { error: tr({ message: red.error }) } : {});
}
boot();
