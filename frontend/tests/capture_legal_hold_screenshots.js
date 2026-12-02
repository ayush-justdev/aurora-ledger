/**
 * Screenshot Capture Script for AURORA LEDGER Legal Hold & Retained Data UI Refinements
 * Uses native Node 24 WebSocket and Chrome DevTools Protocol
 */
const http = require('http');
const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');
const os = require('os');

const PORT = 3456;
const BASE_DIR = path.resolve(__dirname, '..');
const CHROME_PATH = "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe";
const OUTPUT_DIR = path.join(BASE_DIR, 'screenshots');

if (!fs.existsSync(OUTPUT_DIR)) {
  fs.mkdirSync(OUTPUT_DIR, { recursive: true });
}

// 1. Lightweight HTTP Server
const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon'
};

function startServer() {
  return new Promise((resolve) => {
    const server = http.createServer((req, res) => {
      let reqUrl = req.url.split('?')[0];
      if (reqUrl === '/') reqUrl = '/index.html';
      const safePath = path.normalize(path.join(BASE_DIR, reqUrl));
      if (!safePath.startsWith(BASE_DIR)) {
        res.writeHead(403);
        res.end('Forbidden');
        return;
      }
      fs.stat(safePath, (err, stats) => {
        if (err || !stats.isFile()) {
          res.writeHead(404);
          res.end('Not Found');
          return;
        }
        const ext = path.extname(safePath).toLowerCase();
        res.writeHead(200, {
          'Content-Type': MIME_TYPES[ext] || 'application/octet-stream',
          'Access-Control-Allow-Origin': '*'
        });
        fs.createReadStream(safePath).pipe(res);
      });
    });

    server.listen(PORT, '127.0.0.1', () => {
      console.log(`[Server] Static server listening at http://127.0.0.1:${PORT}`);
      resolve(server);
    });
  });
}

function sleep(ms) {
  return new Promise(r => setTimeout(r, ms));
}

// 2. CDP Client over native WebSocket
class CdpSession {
  constructor(wsUrl) {
    this.wsUrl = wsUrl;
    this.ws = null;
    this.msgId = 0;
    this.callbacks = new Map();
  }

  async connect() {
    return new Promise((resolve, reject) => {
      this.ws = new WebSocket(this.wsUrl);
      this.ws.onopen = () => resolve();
      this.ws.onerror = (err) => reject(err);
      this.ws.onmessage = (event) => {
        const msg = JSON.parse(event.data);
        if (msg.id && this.callbacks.has(msg.id)) {
          const { resolve, reject } = this.callbacks.get(msg.id);
          this.callbacks.delete(msg.id);
          if (msg.error) {
            reject(new Error(msg.error.message));
          } else {
            resolve(msg.result);
          }
        }
      };
    });
  }

  send(method, params = {}) {
    return new Promise((resolve, reject) => {
      const id = ++this.msgId;
      this.callbacks.set(id, { resolve, reject });
      this.ws.send(JSON.stringify({ id, method, params }));
    });
  }

  close() {
    if (this.ws) {
      this.ws.close();
    }
  }
}

async function fetchJson(url) {
  return new Promise((resolve, reject) => {
    http.get(url, (res) => {
      let data = '';
      res.on('data', chunk => data += chunk);
      res.on('end', () => {
        try {
          resolve(JSON.parse(data));
        } catch (e) {
          reject(e);
        }
      });
    }).on('error', reject);
  });
}

async function main() {
  const server = await startServer();
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'chrome-cdp-'));
  const debuggingPort = 9222;

  console.log(`[Chrome] Launching headless Chrome with remote debugging on ${debuggingPort}...`);
  const chromeProc = spawn(CHROME_PATH, [
    '--headless=new',
    '--no-sandbox',
    '--disable-setuid-sandbox',
    `--remote-debugging-port=${debuggingPort}`,
    `--user-data-dir=${tmpDir}`,
    '--disable-gpu',
    '--no-first-run',
    '--no-default-browser-check',
    '--disable-background-networking',
    'about:blank'
  ]);

  chromeProc.on('error', (err) => console.error('[Chrome Error]', err));

  // Wait for remote debugging endpoint to become available
  let versionInfo = null;
  for (let i = 0; i < 20; i++) {
    try {
      versionInfo = await fetchJson(`http://127.0.0.1:${debuggingPort}/json/version`);
      if (versionInfo) break;
    } catch {
      await sleep(300);
    }
  }

  if (!versionInfo) {
    throw new Error('Could not connect to Chrome debugging port.');
  }

  console.log('[Chrome] Connected! Browser:', versionInfo.Browser);

  // Get existing page target or create one
  let targets = await fetchJson(`http://127.0.0.1:${debuggingPort}/json/list`);
  let target = targets.find(t => t.type === 'page');
  if (!target) {
    target = targets[0];
  }
  console.log('[Chrome] Target page acquired:', target.webSocketDebuggerUrl);

  const cdp = new CdpSession(target.webSocketDebuggerUrl);
  await cdp.connect();
  await cdp.send('Page.enable');
  await cdp.send('Runtime.enable');
  
  // Navigate target page to user portal
  await cdp.send('Page.navigate', { url: `http://127.0.0.1:${PORT}/user-portal/index.html` });
  await sleep(1500);

  async function capture(filename, { width, height, userId, theme, openModal, scrollTableRight }) {
    console.log(`\n--- Capturing ${filename} (${width}x${height}, User #${userId}, Theme: ${theme}, Modal: ${!!openModal}) ---`);
    
    // Set viewport
    await cdp.send('Emulation.setDeviceMetricsOverride', {
      width,
      height,
      deviceScaleFactor: 1,
      mobile: false
    });

    // Configure user and theme in localStorage & reload page
    await cdp.send('Runtime.evaluate', {
      expression: `
        localStorage.setItem('aurora_api_mode', 'mock');
        localStorage.setItem('aurora_current_user_id', '${userId}');
        localStorage.setItem('aurora_theme', '${theme}');
        sessionStorage.removeItem('aurora_inspect_user_id');
        location.reload();
      `
    });

    // Wait for page reload and data rendering
    await sleep(2000);

    // If requested, scroll table container to right to display status column
    if (scrollTableRight) {
      console.log('Scrolling .table-responsive to the right to focus on Compliance State...');
      await cdp.send('Runtime.evaluate', {
        expression: `
          const t = document.querySelector('.table-responsive');
          if (t) t.scrollLeft = 9999;
        `
      });
      await sleep(300);
    }

    // If modal open requested, find first "View details" button and click it
    if (openModal) {
      console.log('Triggering "View details" modal...');
      await cdp.send('Runtime.evaluate', {
        expression: `
          const btn = document.querySelector('.btn-link-details');
          if (btn) {
            btn.click();
          } else {
            console.error('No .btn-link-details found!');
          }
        `
      });
      await sleep(1000);
    }

    // Capture screenshot
    const res = await cdp.send('Page.captureScreenshot', {
      format: 'png',
      captureBeyondViewport: false
    });

    const outPath = path.join(OUTPUT_DIR, filename);
    fs.writeFileSync(outPath, Buffer.from(res.data, 'base64'));
    console.log(`[Saved] ${outPath} (${(fs.statSync(outPath).size / 1024).toFixed(1)} KB)`);
  }

  try {
    // 1. User 3 (Alijba Pathan - Active Hold #1 LIT-2026-081) - Light Theme 1366x768
    await capture('user_hold_light_1366.png', {
      width: 1366,
      height: 768,
      userId: 3,
      theme: 'light',
      openModal: false
    });

    // 2. User 3 - Light Theme 1920x1080
    await capture('user_hold_light_1920.png', {
      width: 1920,
      height: 1080,
      userId: 3,
      theme: 'light',
      openModal: false
    });

    // 3. User 3 - Dark Theme 1366x768
    await capture('user_hold_dark_1366.png', {
      width: 1366,
      height: 768,
      userId: 3,
      theme: 'dark',
      openModal: false
    });

    // 4. User 3 - Dark Theme 1920x1080
    await capture('user_hold_dark_1920.png', {
      width: 1920,
      height: 1080,
      userId: 3,
      theme: 'dark',
      openModal: false
    });

    // 5. User 3 - Modal Open (Light Theme 1366x768)
    await capture('user_hold_modal_light_1366.png', {
      width: 1366,
      height: 768,
      userId: 3,
      theme: 'light',
      openModal: true
    });

    // 6. User 3 - Modal Open (Dark Theme 1366x768)
    await capture('user_hold_modal_dark_1366.png', {
      width: 1366,
      height: 768,
      userId: 3,
      theme: 'dark',
      openModal: true
    });

    // 7. User 7 (Vedant Joshi - Category Hold #2 AUD-2026-90 on Purchase History) - Light Theme 1366x768
    await capture('user_cat_hold_light_1366.png', {
      width: 1366,
      height: 768,
      userId: 7,
      theme: 'light',
      openModal: false
    });

    // 8. User 1 (Abhishek Jadhav - 0 active holds, normal clean state) - Light Theme 1366x768
    await capture('user_clean_light_1366.png', {
      width: 1366,
      height: 768,
      userId: 1,
      theme: 'light',
      openModal: false
    });

    // 9. Table Compliance State Column in Light Theme 1366x768 (Showing Retained badge & View details link)
    await capture('user_table_retained_light.png', {
      width: 1366,
      height: 768,
      userId: 3,
      theme: 'light',
      openModal: false,
      scrollTableRight: true
    });

    // 10. Table Compliance State Column in Dark Theme 1366x768 (Showing Retained badge & View details link)
    await capture('user_table_retained_dark.png', {
      width: 1366,
      height: 768,
      userId: 3,
      theme: 'dark',
      openModal: false,
      scrollTableRight: true
    });

    console.log('\n[SUCCESS] All legal hold screenshots captured successfully!');
  } finally {
    cdp.close();
    chromeProc.kill('SIGKILL');
    server.close();
    try {
      fs.rmSync(tmpDir, { recursive: true, force: true });
    } catch {}
  }
}

main().catch(err => {
  console.error('[Fatal Error]', err);
  process.exit(1);
});
