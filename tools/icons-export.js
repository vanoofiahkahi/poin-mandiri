// Ekspor ikon SVG (garis 24×24) dari js/app.js ke Kotlin, termasuk <circle>/<rect> yang diubah jadi path
const fs = require('fs'), path = require('path');
const src = fs.readFileSync(path.join(__dirname, '../js/app.js'), 'utf8');
const block = src.slice(src.indexOf('const P = {') + 10, src.indexOf('};', src.indexOf('const P = {')) + 1);
const P = eval('(' + block + ')');
const num = v => +v;
function circle(cx, cy, r) { return `M${cx - r} ${cy}a${r} ${r} 0 1 0 ${2 * r} 0a${r} ${r} 0 1 0 ${-2 * r} 0z`; }
function rect(x, y, w, h, rx) {
  rx = Math.min(rx || 0, w / 2, h / 2);
  if (!rx) return `M${x} ${y}h${w}v${h}h${-w}z`;
  return `M${x + rx} ${y}h${w - 2 * rx}a${rx} ${rx} 0 0 1 ${rx} ${rx}v${h - 2 * rx}a${rx} ${rx} 0 0 1 ${-rx} ${rx}h${-(w - 2 * rx)}a${rx} ${rx} 0 0 1 ${-rx} ${-rx}v${-(h - 2 * rx)}a${rx} ${rx} 0 0 1 ${rx} ${-rx}z`;
}
const attrs = s => { const o = {}; s.replace(/(\w+)="([^"]*)"/g, (m, k, v) => (o[k] = v)); return o; };
let out = '';
for (const [k, svg] of Object.entries(P)) {
  const parts = [];
  svg.replace(/<(path|circle|rect)\s([^>]*)\/>/g, (m, tag, a) => {
    const o = attrs(a);
    if (tag === 'path') parts.push(o.d);
    else if (tag === 'circle') parts.push(circle(num(o.cx), num(o.cy), num(o.r)));
    else parts.push(rect(num(o.x), num(o.y), num(o.width), num(o.height), num(o.rx || 0)));
  });
  out += `        "${k}" to "${parts.join(' ').replace(/"/g, '')}",\n`;
}
const kt = `package io.github.vanoofiahkahi.remindplus.ui

/** Ikon garis remind+ (sama dengan versi web), dibuat oleh tools/icons-export.js. */
val ICON_PATHS: Map<String, String> = mapOf(
${out.replace(/,\n$/, '\n')})
`;
fs.mkdirSync(path.join(__dirname, '../android/app/src/main/java/io/github/vanoofiahkahi/remindplus/ui'), { recursive: true });
fs.writeFileSync(path.join(__dirname, '../android/app/src/main/java/io/github/vanoofiahkahi/remindplus/ui/IconPaths.kt'), kt);
console.log(Object.keys(P).length, 'icons');
