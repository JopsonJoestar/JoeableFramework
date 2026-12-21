import { createApp, nextTick } from 'vue';

import { useAccessStore, useUserStore } from '@vben/stores';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { createPinia, setActivePinia } from 'pinia';
import {
  afterEach,
  assert,
  beforeEach,
  describe,
  expect,
  it,
  vi,
} from 'vitest';

import { getSysLogPage } from '../src/api/logging/sys-log';
import logging from '../src/resources/logging.json';
import {
  formatLogTime,
  recentLogDates,
} from '../src/views/logging/shared/detail/log-time';
import SysLogDetailDrawer from '../src/views/logging/sys-log/components/sys-log-detail-drawer.vue';
import {
  buildLogQuery,
  formatDuration,
  logResult,
} from '../src/views/logging/sys-log/sys-log-query';

const { get, copy, success, error } = vi.hoisted(() => ({
  get: vi.fn(),
  copy: vi.fn(),
  success: vi.fn(),
  error: vi.fn(),
}));
vi.mock('@joeable/core/api/request', () => ({ requestClient: { get } }));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
vi.mock('@vben/icons', () => ({ Copy: 'span' }));
vi.mock('@vben/common-ui', () => ({
  useVbenDrawer: () => ['aside', { open: vi.fn() }],
  VbenDescriptions: 'section',
  VbenDescriptionsItem: 'div',
}));
vi.mock('antdv-next', () => ({
  Button: 'button',
  Empty: 'div',
  Spin: 'div',
  Tag: 'span',
  message: { success, error },
}));
vi.mock('@vueuse/core', async (original) => ({
  ...(await original<typeof import('@vueuse/core')>()),
  useClipboard: () => ({ copy }),
}));

const page = { currentPage: 3, pageSize: 20 };
const zone = 'Asia/Shanghai';

beforeEach(() => {
  vi.clearAllMocks();
  setActivePinia(createPinia());
});
afterEach(() => vi.useRealTimers());

describe('操作日志列表', () => {
  it('只读页面与详情独立授权，超管可查看全部', () => {
    const menu = logging.children[0].children[0];
    const detail = menu.children[0].permission;
    expect(menu.component).toBe('/logging/sys-log/index');
    expect(menu.permission).toBe('Admin:Logging:SysLog:Page');
    expect(menu.children.map((c) => c.permission)).toEqual([
      'Admin:Logging:SysLog:GetById',
    ]);
    const { hasPermission } = useSysRights();
    useAccessStore().setAccessCodes([menu.permission]);
    expect(hasPermission(menu.permission)).toBe(true);
    expect(hasPermission(detail)).toBe(false);
    useUserStore().setUserRoles(['001']);
    expect(hasPermission(detail)).toBe(true);
  });

  it('最近七天按所选时区计算，包含今天', () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date('2026-02-01T17:10:00Z'));
    expect(recentLogDates(zone)).toEqual(['2026-01-27', '2026-02-02']);
    expect(recentLogDates('UTC')).toEqual(['2026-01-26', '2026-02-01']);
    expect(formatLogTime('2026-02-01 17:10:00', zone)).toBe(
      '2026-02-02 01:10:00',
    );
    expect(
      [null, undefined, ''].map((value) => formatLogTime(value, zone)),
    ).toEqual(['', '', '']);
  });

  it('组合筛选保留失败状态，操作时间按 UTC 左闭右开传递', async () => {
    const filters = {
      moduleName: '用户',
      operationName: '修改',
      businessId: '1',
      traceId: 'abc',
    };
    const params = buildLogQuery(
      page,
      { ...filters, success: 0, operationDates: ['2026-02-01', '2026-02-02'] },
      zone,
    );
    await getSysLogPage(params);
    expect(get).toHaveBeenCalledWith('/logging/sys-log/page', {
      params: {
        ...filters,
        page: 3,
        pageSize: 20,
        success: false,
        startTime: '2026-01-31 16:00:00',
        endTime: '2026-02-02 16:00:00',
      },
    });
    expect(buildLogQuery(page, {}, zone)).toEqual({ page: 3, pageSize: 20 });
    expect(buildLogQuery(page, { success: 1 }, zone).success).toBe(true);
  });

  it.each([
    ['2026-03-08', '2026-03-08 05:00:00', '2026-03-09 04:00:00'],
    ['2026-11-01', '2026-11-01 04:00:00', '2026-11-02 05:00:00'],
  ])('夏令时切换日 %s 取次日当地零点', (date, startTime, endTime) => {
    expect(
      buildLogQuery(page, { operationDates: [date, date] }, 'America/New_York'),
    ).toMatchObject({ startTime, endTime });
  });

  it('耗时缺失时留白，保留零耗时与失败结果', () => {
    expect(
      [0, 999, 1000, 1012, null, undefined].map((duration) =>
        formatDuration(duration),
      ),
    ).toEqual(['0 ms', '999 ms', '1 s', '1.012 s', '', '']);
    expect([true, false].map((success) => logResult(success))).toEqual([
      { color: 'success', label: 'admin.sysLog.ok' },
      { color: 'error', label: 'admin.sysLog.fail' },
    ]);
  });
});

describe('操作日志详情', () => {
  let app: ReturnType<typeof createApp>;
  const container = document.createElement('div');
  async function openDrawer(data: object) {
    get.mockResolvedValueOnce(data);
    app = createApp(SysLogDetailDrawer, { sysLogId: 'log-1' });
    app.mount(container);
    await nextTick();
    await nextTick();
  }
  afterEach(() => app.unmount());

  it('按 ID 查询，保留原始阶段报告、结果码 0 并复制链路 ID', async () => {
    await openDrawer({
      success: true,
      resultCode: 0,
      traceId: 'trace-1',
      durationReport: 'stage 1\nstage 2',
      durationMs: 1,
    });
    expect(get).toHaveBeenCalledWith('/logging/sys-log/get-by-id', {
      params: { sysLogId: 'log-1' },
    });
    expect(container.querySelector('pre')?.textContent).toBe(
      'stage 1\nstage 2',
    );
    expect(container.textContent).toContain('0');
    const copyButton = container.querySelector('button');
    assert.isNotNull(copyButton);
    copyButton.click();
    await nextTick();
    expect(copy).toHaveBeenCalledWith('trace-1');
    expect(success).toHaveBeenCalledWith('admin.sysLog.copied');
  });

  it('缺失的执行结果留白，不显示空标签或默认失败状态', async () => {
    await openDrawer({ success: null, durationMs: null, traceId: '' });
    expect(container.textContent?.trim()).toBe('');
    expect(container.querySelector('[color], button')).toBeNull();
  });

  it('异常文本安全展示，已删除用户回退 ID，空链路和阶段报告隐藏', async () => {
    await openDrawer({
      success: false,
      operatorId: 'removed',
      exceptionType: '<script>failure</script>',
      durationMs: null,
    });
    expect(container.textContent).toContain('admin.sysLog.fail');
    expect(container.textContent).toContain('removed');
    expect(container.textContent).toContain('<script>failure</script>');
    expect(container.querySelector('button, pre, script')).toBeNull();
  });
});
