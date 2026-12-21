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

import { getSysLoginLogPage } from '../src/api/logging/sys-login-log';
import logging from '../src/resources/logging.json';
import SysLoginLogDetailDrawer from '../src/views/logging/sys-login-log/components/sys-login-log-detail-drawer.vue';
import {
  buildLoginLogQuery,
  eventColors,
} from '../src/views/logging/sys-login-log/sys-login-log-query';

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

describe('登录日志', () => {
  it('登录日志与操作日志、详情分别授权', () => {
    const [operations, login] = logging.children[0].children;
    expect(login.component).toBe('/logging/sys-login-log/index');
    expect(login.permission).toBe('Admin:Logging:SysLoginLog:Page');
    const detail = login.children[0].permission;
    expect(detail).toBe('Admin:Logging:SysLoginLog:GetById');
    const { hasPermission } = useSysRights();
    useAccessStore().setAccessCodes([operations.permission]);
    expect(hasPermission(login.permission)).toBe(false);
    useAccessStore().setAccessCodes([login.permission]);
    expect(hasPermission(detail)).toBe(false);
    useUserStore().setUserRoles(['001']);
    expect(hasPermission(detail)).toBe(true);
  });

  it('传递事件编码、组合筛选和 UTC 半开时间范围，支持清空日期', async () => {
    const fields = {
      userKeyword: '张三',
      eventType: 'LOGIN_FAILURE' as const,
      loginIp: '::1',
      sysOrgName: '仓库',
      sysRoleName: '库管',
      traceId: 'abc',
    };
    await getSysLoginLogPage(
      buildLoginLogQuery(
        page,
        {
          ...fields,
          loginDates: ['2026-01-31', '2026-01-31'],
        },
        zone,
      ),
    );
    expect(get).toHaveBeenCalledWith('/logging/sys-login-log/page', {
      params: {
        ...fields,
        page: 3,
        pageSize: 20,
        startTime: '2026-01-30 16:00:00',
        endTime: '2026-01-31 16:00:00',
      },
    });
    expect(buildLoginLogQuery(page, {}, zone)).toEqual({
      page: 3,
      pageSize: 20,
    });
    expect(eventColors).toEqual({
      LOGIN_SUCCESS: 'success',
      LOGIN_FAILURE: 'error',
      LOGOUT: 'blue',
    });
  });
});

describe('登录日志详情', () => {
  let app: ReturnType<typeof createApp>;

  async function openDrawer(sysLoginLogId: string, data: object) {
    const container = document.createElement('div');
    get.mockResolvedValueOnce(data);
    app = createApp(SysLoginLogDetailDrawer, { sysLoginLogId });
    app.mount(container);
    await nextTick();
    await nextTick();
    return container;
  }

  afterEach(() => app.unmount());

  it('历史详情的缺失字段留白，保留返回码 0，空链路不提供复制', async () => {
    const container = await openDrawer('old', {
      loginEventType: null,
      resultCode: 0,
      traceId: '',
      reason: null,
    });
    expect(container.textContent?.trim()).toBe('0');
    expect(container.querySelector('[color], button')).toBeNull();
  });

  it('详情展示身份快照、失败原因并复制链路 ID', async () => {
    const container = await openDrawer('id', {
      loginEventType: 'LOGIN_FAILURE',
      sysOrgName: '历史组织',
      reason: 'ACCOUNT_LOCKED',
      traceId: 'abc',
    });
    expect(get).toHaveBeenCalledWith('/logging/sys-login-log/get-by-id', {
      params: { sysLoginLogId: 'id' },
    });
    expect(container.textContent).toContain('历史组织');
    expect(container.textContent).toContain(
      'admin.sysLoginLog.reasons.ACCOUNT_LOCKED',
    );
    const copyButton = container.querySelector('button');
    assert.isNotNull(copyButton);
    copyButton.click();
    await nextTick();
    expect(copy).toHaveBeenCalledWith('abc');
  });
});
