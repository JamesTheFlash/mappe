// Genera i glifi (PBF) dei font SF Pro per le etichette della mappa. Se fallisce, l'app resta con Noto Sans.
const fs = require('fs'), path = require('path');
// Usa i file COMPLETI (fonts-full/, fuori da www: non finiscono nell'APK); se mancano, ripiega sui subset di www/fonts.
const FULL = 'fonts-full';
const RANGES = new Set([0, 256, 512, 768, 1024, 1280, 7424, 7680, 7936, 8192, 8448, 8704, 8960]);
const fontnik = require('fontnik');
const F = { 'SF-Pro-Display-Semibold': 'SF-Pro-Display-Semibold', 'SF-Pro-Display-Bold': 'SF-Pro-Display-Bold', 'SF-Pro-Text-Medium': 'SF-Pro-Text-Medium', 'SF-Pro-Text-Semibold': 'SF-Pro-Text-Semibold', 'SF-Pro-Text-SemiboldItalic': 'SF-Pro-Text-SemiboldItalic', 'SF-Pro-Text-Bold': 'SF-Pro-Text-Bold' };
const range = (font, start, end) => new Promise((res, rej) => fontnik.range({ font, start, end }, (e, b) => e ? rej(e) : res(b)));
(async () => {
  for (const [name, file] of Object.entries(F)) {
    const pf = path.join(FULL, file + '.otf');
    const font = fs.readFileSync(fs.existsSync(pf) ? pf : path.join('www', 'fonts', file + '.otf'));
    const out = path.join('www', 'glyphs', name); fs.mkdirSync(out, { recursive: true });
    let real = 0;
    for (let s = 0; s < 65536; s += 256) {
      const f = path.join(out, `${s}-${s + 255}.pbf`);
      if (RANGES.has(s)) {
        try { fs.writeFileSync(f, await range(font, s, s + 255)); real++; continue; } catch (e) {}
      }
      fs.writeFileSync(f, Buffer.alloc(0));
    }
    console.log(name, 'intervalli con glifi:', real);
    if (!real) throw new Error('nessun glifo per ' + name);
  }
})().catch(e => { console.error('glifi non generati:', e.message); process.exit(1); });
