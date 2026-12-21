import type { PageLayout } from '../../../../api/designer/sys-report/model';

import { afterEach, describe, expect, it, vi } from 'vitest';

import { PrintAgent, validateBindings } from './print-agent';
import { requiredValue } from './required-value';

import '../sys-report-test-locale';

const otherSheet = 'b'.repeat(32);
const sheet = 'a'.repeat(32);
const profile = {
  profileId: 'c'.repeat(32),
  profileHash: 'd'.repeat(64),
  name: '标签',
  printerName: '现场打印机',
  width: 100,
  height: 150,
};
const binding = {
  sheetId: sheet,
  profileId: profile.profileId,
  profileHash: profile.profileHash,
  copies: 1,
};
const layout: PageLayout = {
  runId: 'e'.repeat(32),
  pages: [
    { sheetId: sheet, width: 100, height: 150, scale: 1, items: [] },
    { sheetId: sheet, width: 100, height: 150, scale: 1, items: [] },
  ],
};
afterEach(() => {
  vi.useRealTimers();
  vi.unstubAllGlobals();
  FakeSocket.instances = [];
});

describe('本机打印配置与完整分页', () => {
  it('accepts all pages without applying preview zoom or template scale again', () => {
    expect(() => validateBindings(layout, [binding], [profile])).not.toThrow();
    expect(layout.pages).toHaveLength(2);
  });
  it('rejects missing, duplicate, changed or wrong-paper bindings', () => {
    expect(() => validateBindings(layout, [], [profile])).toThrow('每个 Sheet');
    expect(() =>
      validateBindings(layout, [binding, binding], [profile]),
    ).toThrow('每个 Sheet');
    expect(() =>
      validateBindings(
        layout,
        [{ ...binding, profileHash: '0'.repeat(64) }],
        [profile],
      ),
    ).toThrow('变化');
    expect(() =>
      validateBindings(layout, [binding], [{ ...profile, width: 210 }]),
    ).toThrow('尺寸');
    expect(() =>
      validateBindings(layout, [{ ...binding, copies: 100 }], [profile]),
    ).toThrow('份数');
  });
  it('reuses the same device preset across sheets and tolerates driver rounding without changing PDF dimensions', () => {
    const allPages: PageLayout = {
      ...layout,
      pages: [
        ...layout.pages,
        { ...requiredValue(layout.pages[0]), sheetId: otherSheet },
      ],
    };
    expect(() =>
      validateBindings(
        allPages,
        [binding, { ...binding, sheetId: otherSheet }],
        [{ ...profile, width: 100.2, height: 150.2 }],
      ),
    ).not.toThrow();
    expect(allPages.pages.map((p) => p.width)).toEqual([100, 100, 100]);
  });
});

class FakeSocket extends EventTarget {
  static instances: FakeSocket[] = [];
  static OPEN = 1;
  readyState = 0;
  sent: Array<{ action: string; requestId: string; payload: unknown }> = [];
  constructor(public url: string) {
    super();
    FakeSocket.instances.push(this);
    queueMicrotask(() => {
      this.readyState = 1;
      this.dispatchEvent(new Event('open'));
    });
  }
  close() {
    this.readyState = 3;
    this.dispatchEvent(new Event('close'));
  }
  reply(requestId: string, data: unknown) {
    this.dispatchEvent(
      new MessageEvent('message', {
        data: JSON.stringify({ protocolVersion: 1, requestId, ok: true, data }),
      }),
    );
  }
  send(value: string) {
    const request = JSON.parse(value) as {
      action: string;
      requestId: string;
      payload: unknown;
    };
    this.sent.push(request);
    if (request.action === 'hello')
      queueMicrotask(() =>
        this.reply(request.requestId, {
          protocolVersion: 1,
          clientId: '1'.repeat(32),
        }),
      );
    if (request.action === 'getJob')
      queueMicrotask(() =>
        this.reply(request.requestId, {
          requestId: '2'.repeat(32),
          state: 'UNKNOWN',
          message: '待确认',
          units: [],
        }),
      );
  }
}

describe('原生 WebSocket 打印协议', () => {
  it.each([
    ['主动关闭', '打印连接已关闭，请查询原任务状态'],
    ['连接中断', '打印连接中断，请查询原任务结果，不要直接重打'],
  ])(
    'rejects every pending request and releases timers on %s',
    async (mode, message) => {
      vi.stubGlobal('WebSocket', FakeSocket);
      const client = new PrintAgent();
      await client.connect();
      vi.useFakeTimers();
      const first = client.request('submitPrint', {});
      const second = client.request('submitPrint', {});
      expect(vi.getTimerCount()).toBe(2);
      if (mode === '主动关闭') client.close();
      else requiredValue(FakeSocket.instances[0]).close();
      await Promise.all([
        expect(first).rejects.toThrow(message),
        expect(second).rejects.toThrow(message),
      ]);
      expect(vi.getTimerCount()).toBe(0);
      expect(
        requiredValue(FakeSocket.instances[0]).sent.filter(
          (r) => r.action === 'submitPrint',
        ),
      ).toHaveLength(2);
      client.close();
    },
  );
  it('ignores an old socket closing after reconnection', async () => {
    vi.stubGlobal('WebSocket', FakeSocket);
    const client = new PrintAgent();
    await client.connect();
    const old = requiredValue(FakeSocket.instances[0]);
    old.close();
    await client.connect();
    const next = requiredValue(FakeSocket.instances[1]);
    const pending = client.request('submitPrint', {});
    old.dispatchEvent(new Event('close'));
    next.reply(requiredValue(next.sent.at(-1)).requestId, {
      state: 'SUBMITTED',
    });
    await expect(pending).resolves.toEqual({ state: 'SUBMITTED' });
    expect(FakeSocket.instances).toHaveLength(2);
    client.close();
  });
  it('connects once and uses the versioned JSON protocol', async () => {
    vi.stubGlobal('WebSocket', FakeSocket);
    const client = new PrintAgent();
    const first = await client.connect();
    const second = await client.connect();
    expect(first.clientId).toBe('1'.repeat(32));
    expect(second).toEqual(first);
    expect(FakeSocket.instances).toHaveLength(1);
    expect(requiredValue(FakeSocket.instances[0]).url).toBe(
      'ws://127.0.0.1:19989/print',
    );
    client.close();
  });
  it('does not retry a submission after losing the connection and queries the same logical job', async () => {
    vi.stubGlobal('WebSocket', FakeSocket);
    const client = new PrintAgent();
    await client.connect();
    const request = client.request('submitPrint', {
      payload: 'signed-original-package',
      signature: 'signature',
      pdfBase64: 'pdf',
    });

    requiredValue(FakeSocket.instances[0]).close();
    await expect(request).rejects.toThrow('查询原任务');
    expect(
      requiredValue(FakeSocket.instances[0]).sent.filter(
        (s) => s.action === 'submitPrint',
      ),
    ).toHaveLength(1);
    await client.connect();
    await client.request('getJob', { requestId: '2'.repeat(32) });
    expect(
      requiredValue(FakeSocket.instances[1]).sent.map((s) => s.action),
    ).toEqual(['hello', 'getJob']);
    client.close();
  });
});
