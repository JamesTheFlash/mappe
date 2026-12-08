// Genera i glifi (PBF) dei font SF Pro per le etichette della mappa. Se fallisce, l'app resta con Noto Sans.
const fs = require('fs'), path = require('path');
const fontnik = require('fontnik');
const F = { SFTextMedium: 'SF-Pro-Text-Medium', SFTextSemibold: 'SF-Pro-Text-Semibold', SFTextBold: 'SF-Pro-Text-Bold', SFDisplayBold: 'SF-Pro-Display-Bold' };
const range = (font, start, end) => new Promise((res, rej) => fontnik.range({ font, start, end }, (e, b) => e ? rej(e) : res(b)));
(async () => {
  for (const [name, file] of Object.entries(F)) {
    const font = fs.readFileSync(path.join('www', 'fonts', file + '.otf'));
    const out = path.join('www', 'glyphs', name); fs.mkdirSync(out, { recursive: true });
    let real = 0;
    for (let s = 0; s < 65536; s += 256) {
      const f = path.join(out, `${s}-${s + 255}.pbf`);
      if (s < 1280 || s === 7680 || s === 8192 || s === 8448) {
        try { fs.writeFileSync(f, await range(font, s, s + 255)); real++; continue; } catch (e) {}
      }
      fs.writeFileSync(f, Buffer.alloc(0));
    }
    console.log(name, 'intervalli con glifi:', real);
    if (!real) throw new Error('nessun glifo per ' + name);
  }
})().catch(e => { console.error('glifi non generati:', e.message); process.exit(1); });
