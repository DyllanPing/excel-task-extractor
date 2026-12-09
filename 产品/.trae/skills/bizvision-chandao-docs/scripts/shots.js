const path = require('path');
const fs = require('fs');
const puppeteer = require('puppeteer-core');

const CHROME = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe';
const BASE = 'http://127.0.0.1:8123';
const OUT = 'C:\\Users\\Dyllan\\AppData\\Local\\Temp\\shot\\img';
fs.mkdirSync(OUT, { recursive: true });

const sleep = ms => new Promise(r => setTimeout(r, ms));

async function shot(page, name, clipH) {
  await sleep(400);
  const h = await page.evaluate(() => {
    const app = document.querySelector('.app') || document.body;
    return Math.ceil(app.getBoundingClientRect().bottom + window.scrollY);
  });
  const vp = page.viewport();
  const height = Math.min(Math.max(clipH || h, 400), 2200);
  await page.screenshot({
    path: path.join(OUT, name + '.png'),
    clip: { x: 0, y: 0, width: vp.width, height: Math.min(height, vp.height) },
    captureBeyondViewport: true
  });
  console.log('saved', name, 'h=' + Math.min(height, vp.height));
}

(async () => {
  const browser = await puppeteer.launch({
    executablePath: CHROME,
    headless: 'new',
    args: ['--no-sandbox', '--disable-gpu', '--force-device-scale-factor=1']
  });

  // ============ PC 端 ============
  const page = await browser.newPage();
  await page.setViewport({ width: 1440, height: 1000, deviceScaleFactor: 2 });
  page.on('pageerror', e => console.log('[pageerror]', String(e).slice(0, 200)));

  await page.goto(BASE + '/pc/video-device.html', { waitUntil: 'networkidle2' });
  await sleep(1400);

  // 1 管理员列表
  await shot(page, 'pc-device-admin-list');

  // 2 平台推送下拉
  await page.click('#adminTableBody tr:nth-child(1) .lnk[onclick*="togglePushMenu"]');
  await sleep(350);
  await shot(page, 'pc-device-push-menu');
  await page.keyboard.press('Escape');
  await page.evaluate(() => document.body.click());
  await sleep(200);

  // 3 更多菜单
  await page.click('#adminTableBody tr:nth-child(1) .lnk[onclick*="toggleMoreMenu"]');
  await sleep(350);
  await shot(page, 'pc-device-more-menu');

  // 4 算法配置抽屉
  await page.click('#mmAlgo');
  await sleep(700);
  await shot(page, 'pc-device-algo-drawer');
  await page.evaluate(() => { const b = document.querySelector('.drawer-foot .btn.plain, .drawer-foot .btn'); if (b) b.click(); });
  await sleep(400);

  // 5 设备二维码
  await page.evaluate(() => window.openQr('34020000001320000001'));
  await sleep(700);
  await shot(page, 'pc-device-qr');
  await page.evaluate(() => { const x = document.querySelector('.mb-close, #qrBox .mb-close'); if (x) x.click(); });
  await sleep(300);

  // 6 推送市监局弹窗（经营许可证号）
  await page.evaluate(() => window.togglePushMenu(null, '34020000001320000002'));
  await sleep(300);
  await page.evaluate(() => window.openMarketDialog('34020000001320000002'));
  await sleep(600);
  await shot(page, 'pc-device-market-dialog');
  await page.evaluate(() => { document.querySelectorAll('.mb-close').forEach(b => { if (b.offsetParent) b.click(); }); });
  await sleep(300);

  // 7 地市管理员视图
  await page.click('#roleSeg .seg[data-role="city"]');
  await sleep(700);
  await shot(page, 'pc-device-city-list');

  // 8 企业用户宫格
  await page.click('#roleSeg .seg[data-role="ent"]');
  await sleep(900);
  await shot(page, 'pc-device-ent-grid');

  // 9 企业用户列表
  await page.evaluate(() => {
    const s = document.querySelector('#viewSeg .seg[data-view="list"]');
    if (s) s.click();
  });
  await sleep(700);
  await shot(page, 'pc-device-ent-list');

  // 10 企业单路播放
  await page.evaluate(() => {
    const s = document.querySelector('#viewSeg .seg[data-view="grid"]');
    if (s) s.click();
  });
  await sleep(600);
  await page.evaluate(() => {
    const g = document.querySelector('#entGrid .ent-cam, #entGrid [onclick]');
    if (g) g.click();
  });
  await sleep(900);
  await shot(page, 'pc-device-ent-player');

  // ===== 其他 PC 页面 =====
  await page.goto(BASE + '/pc/index.html', { waitUntil: 'networkidle2' });
  await sleep(900);
  await shot(page, 'pc-home');

  await page.goto(BASE + '/pc/inspection-config.html', { waitUntil: 'networkidle2' });
  await sleep(900);
  await shot(page, 'pc-inspection-config');

  await page.goto(BASE + '/pc/resource-package.html', { waitUntil: 'networkidle2' });
  await sleep(900);
  await shot(page, 'pc-resource-package');

  // ============ APP 端 ============
  const m = await browser.newPage();
  await m.setViewport({ width: 420, height: 900, deviceScaleFactor: 2 });
  m.on('pageerror', e => console.log('[pageerror-app]', String(e).slice(0, 200)));
  await m.goto(BASE + '/app/login.html', { waitUntil: 'networkidle2' });
  await sleep(1000);
  await m.screenshot({ path: path.join(OUT, 'app-login.png') });
  console.log('saved app-login');

  await browser.close();
})().catch(e => { console.error('FATAL', e); process.exit(1); });
