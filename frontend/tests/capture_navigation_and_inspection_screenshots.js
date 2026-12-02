/**
 * Screenshot Capture Script for AURORA LEDGER
 * Navigation Cleanup, Admin Inspection Read-Only Mode & Admin Panel Layout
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
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'chrome-nav-'));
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

  // Wait for debugging endpoint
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

  const targets = await fetchJson(`http://127.0.0.1:${debuggingPort}/json/list`);
  const target = targets.find(t => t.type === 'page') || targets[0];
  console.log('[Chrome] Target page acquired:', target.webSocketDebuggerUrl);

  const cdp = new CdpSession(target.webSocketDebuggerUrl);
  await cdp.connect();
  await cdp.send('Page.enable');
  await cdp.send('Runtime.enable');

  async function capture(filename, { url, width, height, setupScript }) {
    console.log(`\n--- Capturing ${filename} (${width}x${height}) ---`);

    await cdp.send('Emulation.setDeviceMetricsOverride', {
      width,
      height,
      deviceScaleFactor: 1,
      mobile: false
    });

    if (setupScript) {
      await cdp.send('Runtime.evaluate', { expression: setupScript });
      await sleep(300);
    }

    await cdp.send('Page.navigate', { url });
    await sleep(2200);

    const res = await cdp.send('Page.captureScreenshot', {
      format: 'png',
      captureBeyondViewport: false
    });

    const outPath = path.join(OUTPUT_DIR, filename);
    fs.writeFileSync(outPath, Buffer.from(res.data, 'base64'));
    console.log(`[Saved] ${outPath} (${(fs.statSync(outPath).size / 1024).toFixed(1)} KB)`);
  }

  try {
    // 1. Normal User Portal (User 1 - Abhishek Jadhav, Light 1366x768)
    await capture('user_normal_light_1366.png', {
      url: `http://127.0.0.1:${PORT}/user-portal/index.html`,
      width: 1366,
      height: 768,
      setupScript: `
        localStorage.setItem('aurora_api_mode', 'mock');
        localStorage.setItem('aurora_current_user_id', '1');
        localStorage.setItem('aurora_theme', 'light');
        sessionStorage.removeItem('aurora_inspect_user_id');
      `
    });

    // 2. Normal User Portal (Light 1920x1080)
    await capture('user_normal_light_1920.png', {
      url: `http://127.0.0.1:${PORT}/user-portal/index.html`,
      width: 1920,
      height: 1080,
      setupScript: `
        localStorage.setItem('aurora_api_mode', 'mock');
        localStorage.setItem('aurora_current_user_id', '1');
        localStorage.setItem('aurora_theme', 'light');
        sessionStorage.removeItem('aurora_inspect_user_id');
      `
    });

    // 3. Normal User Portal (Dark 1366x768)
    await capture('user_normal_dark_1366.png', {
      url: `http://127.0.0.1:${PORT}/user-portal/index.html`,
      width: 1366,
      height: 768,
      setupScript: `
        localStorage.setItem('aurora_api_mode', 'mock');
        localStorage.setItem('aurora_current_user_id', '1');
        localStorage.setItem('aurora_theme', 'dark');
        sessionStorage.removeItem('aurora_inspect_user_id');
      `
    });

    // 4. Normal User Portal (Dark 1920x1080)
    await capture('user_normal_dark_1920.png', {
      url: `http://127.0.0.1:${PORT}/user-portal/index.html`,
      width: 1920,
      height: 1080,
      setupScript: `
        localStorage.setItem('aurora_api_mode', 'mock');
        localStorage.setItem('aurora_current_user_id', '1');
        localStorage.setItem('aurora_theme', 'dark');
        sessionStorage.removeItem('aurora_inspect_user_id');
      `
    });

    // 5. Admin Inspection of User 7 (Vedant Joshi) - Light 1366x768
    await capture('user_inspection_light_1366.png', {
      url: `http://127.0.0.1:${PORT}/user-portal/index.html?inspectUserId=7`,
      width: 1366,
      height: 768,
      setupScript: `
        localStorage.setItem('aurora_api_mode', 'mock');
        localStorage.setItem('aurora_current_user_id', '9');
        localStorage.setItem('aurora_theme', 'light');
        sessionStorage.setItem('aurora_inspect_user_id', '7');
      `
    });

    // 6. Admin Inspection of User 7 (Light 1920x1080)
    await capture('user_inspection_light_1920.png', {
      url: `http://127.0.0.1:${PORT}/user-portal/index.html?inspectUserId=7`,
      width: 1920,
      height: 1080,
      setupScript: `
        localStorage.setItem('aurora_api_mode', 'mock');
        localStorage.setItem('aurora_current_user_id', '9');
        localStorage.setItem('aurora_theme', 'light');
        sessionStorage.setItem('aurora_inspect_user_id', '7');
      `
    });

    // 7. Admin Inspection of User 7 - Dark 1366x768
    await capture('user_inspection_dark_1366.png', {
      url: `http://127.0.0.1:${PORT}/user-portal/index.html?inspectUserId=7`,
      width: 1366,
      height: 768,
      setupScript: `
        localStorage.setItem('aurora_api_mode', 'mock');
        localStorage.setItem('aurora_current_user_id', '9');
        localStorage.setItem('aurora_theme', 'dark');
        sessionStorage.setItem('aurora_inspect_user_id', '7');
      `
    });

    // 8. Admin Inspection of User 7 - Dark 1920x1080
    await capture('user_inspection_dark_1920.png', {
      url: `http://127.0.0.1:${PORT}/user-portal/index.html?inspectUserId=7`,
      width: 1920,
      height: 1080,
      setupScript: `
        localStorage.setItem('aurora_api_mode', 'mock');
        localStorage.setItem('aurora_current_user_id', '9');
        localStorage.setItem('aurora_theme', 'dark');
        sessionStorage.setItem('aurora_inspect_user_id', '7');
      `
    });

    // 9. Admin Panel Preserved Layout (Light 1366x768)
    await capture('admin_panel_light_1366.png', {
      url: `http://127.0.0.1:${PORT}/admin-panel/index.html`,
      width: 1366,
      height: 768,
      setupScript: `
        localStorage.setItem('aurora_api_mode', 'mock');
        localStorage.setItem('aurora_current_user_id', '9');
        localStorage.setItem('aurora_theme', 'light');
      `
    });

    // 10. Admin Panel Preserved Layout (Light 1920x1080)
    await capture('admin_panel_light_1920.png', {
      url: `http://127.0.0.1:${PORT}/admin-panel/index.html`,
      width: 1920,
      height: 1080,
      setupScript: `
        localStorage.setItem('aurora_api_mode', 'mock');
        localStorage.setItem('aurora_current_user_id', '9');
        localStorage.setItem('aurora_theme', 'light');
      `
    });

    // 11. Admin Panel Preserved Layout (Dark 1366x768)
    await capture('admin_panel_dark_1366.png', {
      url: `http://127.0.0.1:${PORT}/admin-panel/index.html`,
      width: 1366,
      height: 768,
      setupScript: `
        localStorage.setItem('aurora_api_mode', 'mock');
        localStorage.setItem('aurora_current_user_id', '9');
        localStorage.setItem('aurora_theme', 'dark');
      `
    });

    // 12. Admin Panel Preserved Layout (Dark 1920x1080)
    await capture('admin_panel_dark_1920.png', {
      url: `http://127.0.0.1:${PORT}/admin-panel/index.html`,
      width: 1920,
      height: 1080,
      setupScript: `
        localStorage.setItem('aurora_api_mode', 'mock');
        localStorage.setItem('aurora_current_user_id', '9');
        localStorage.setItem('aurora_theme', 'dark');
      `
    });

    console.log('\n[SUCCESS] All screenshots captured successfully!');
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
