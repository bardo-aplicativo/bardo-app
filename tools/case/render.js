// Renders docs/case/slides/*.svg to images with the project's fonts, to check the layout and to
// give ready-made images for Behance.   node tools/case/render.js <absolute outDir> [scale] [names...]
const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

const repo = path.resolve(__dirname, '..', '..');
const slidesDir = path.join(repo, 'docs', 'case', 'slides');
const outDir = process.argv[2];
const scale = Number(process.argv[3] || 1);
const only = process.argv.slice(4);
const font = (f) => 'file://' + path.join(repo, 'app', 'src', 'main', 'res', 'font', f);

(async () => {
  fs.mkdirSync(outDir, { recursive: true });
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1920, height: 1080 }, deviceScaleFactor: scale });
  const files = fs.readdirSync(slidesDir).filter((f) => f.endsWith('.svg') && (only.length === 0 || only.some((o) => f.startsWith(o))));
  for (const f of files.sort()) {
    const svg = fs.readFileSync(path.join(slidesDir, f), 'utf8');
    const html = `<!doctype html><html><head><style>
      @font-face{font-family:Fredoka;src:url(${font('fredoka.ttf')});font-weight:300 700}
      @font-face{font-family:Onest;src:url(${font('onest.ttf')});font-weight:100 900}
      @font-face{font-family:Inter;src:url(${font('inter.ttf')});font-weight:100 900}
      @font-face{font-family:'Roboto Mono';src:local('DejaVu Sans Mono'),local('Liberation Mono')}
      html,body{margin:0;padding:0;background:#fff}</style></head><body>${svg}</body></html>`;
    const tmp = path.join(outDir, '_page.html');
    fs.writeFileSync(tmp, html);
    await page.goto('file://' + tmp);
    await page.evaluate(() => document.fonts.ready);
    await page.waitForTimeout(150);
    const out = path.join(outDir, f.replace('.svg', '.jpg'));
    await page.screenshot({ path: out, type: 'jpeg', quality: 90, clip: { x: 0, y: 0, width: 1920, height: 1080 } });
    console.log(out);
  }
  fs.unlinkSync(path.join(outDir, '_page.html'));
  await browser.close();
})();
