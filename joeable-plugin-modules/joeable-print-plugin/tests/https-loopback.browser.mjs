import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { createRequire } from 'node:module';

const [fixtureFile, endpoint, root, output] = process.argv.slice(2);
const { chromium } = createRequire(path.join(root, 'joeable-frontend-modules/joeable-admin-monorepo/package.json'))('playwright');
const fixture = JSON.parse(await fs.readFile(fixtureFile, 'utf8'));
const results = [];
for (const [name, executablePath] of [
  ['Chrome', 'C:/Program Files/Google/Chrome/Application/chrome.exe'],
  ['Edge', 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'],
]) {
  const browser = await chromium.launch({ executablePath, headless: true, args: ['--enable-automation'] });
  try {
    const context = await browser.newContext();
    await context.route(`${fixture.origin}/**`, route => route.fulfill({ contentType: 'text/html', body: '<!doctype html><title>打印连接隔离验收</title>' }));
    const page = await context.newPage();
    await page.goto(`${fixture.origin}/print-test`);
    const blocked = await page.evaluate(url => new Promise(resolve => {
      const socket = new WebSocket(url);
      const timer = setTimeout(() => { socket.close(); resolve('timeout'); }, 5000);
      socket.onopen = () => { clearTimeout(timer); socket.close(); resolve('open'); };
      socket.onerror = () => { clearTimeout(timer); resolve('blocked'); };
    }), endpoint);
    assert.equal(blocked, 'blocked', `${name} 首次本机网络访问应被阻止`);
    await context.grantPermissions(['local-network-access'], { origin: fixture.origin });
    await page.reload();
    const state = await page.evaluate(async ({ url, fixture }) => {
      const connect = () => new Promise((resolve, reject) => {
        const socket = new WebSocket(url);
        const timer = setTimeout(() => { socket.close(); reject(new Error('连接超时')); }, 5000);
        socket.onopen = () => { clearTimeout(timer); resolve(socket); };
        socket.onerror = () => { clearTimeout(timer); reject(new Error('连接失败')); };
      });
      const request = (socket, action, payload) => new Promise((resolve, reject) => {
        const timer = setTimeout(() => reject(new Error(`${action} 超时`)), 5000);
        socket.onmessage = event => { clearTimeout(timer); const reply = JSON.parse(event.data); reply.ok ? resolve(reply.data) : reject(new Error(reply.error)); };
        socket.send(JSON.stringify({ protocolVersion: 1, requestId: crypto.randomUUID().replaceAll('-', ''), action, payload }));
      });
      let socket = await connect();
      const hello = await request(socket, 'hello', {});
      if (hello.clientId !== fixture.clientId) throw new Error('客户端编号不一致');
      const profiles = await request(socket, 'getProfiles', {});
      if (profiles.length !== 1 || 'sheetId' in profiles[0]) throw new Error('纸型预设不应依赖报表上下文');
      await request(socket, 'submitPrint', fixture.package);
      socket.close(); socket = await connect();
      let job;
      for (let i = 0; i < 100; i++) {
        job = await request(socket, 'getJob', { requestId: fixture.requestId });
        if (job?.state === 'SUBMITTED') break;
        await new Promise(resolve => setTimeout(resolve, 20));
      }
      await request(socket, 'submitPrint', fixture.package); socket.close();
      return job?.state;
    }, { url: endpoint, fixture });
    assert.equal(state, 'SUBMITTED');
    const session = await browser.newBrowserCDPSession();
    const { arguments: args } = await session.send('Browser.getBrowserCommandLine');
    assert.ok(!args.some(arg => /disable-web-security|allow-running-insecure-content|ignore-certificate-errors|disable-features=.*LocalNetworkAccess/i.test(arg)));
    results.push({ name, version: browser.version(), blockedWithoutPermission: true, submittedAfterPermission: true, reconnectAndDuplicateChecked: true });
  } finally { await browser.close(); }
}
await fs.writeFile(output, JSON.stringify({ endpoint, results, physicalPrint: false }, null, 2));
process.stdout.write(JSON.stringify(results));
