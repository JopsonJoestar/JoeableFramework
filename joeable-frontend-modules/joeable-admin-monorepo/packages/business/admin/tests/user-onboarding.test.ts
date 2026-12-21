import type { SetupContext } from 'vue';

import { createApp, h, nextTick, ref } from 'vue';

import {
  afterEach,
  assert,
  beforeEach,
  describe,
  expect,
  it,
  vi,
} from 'vitest';

import Identities from '../src/views/rights/sys-rights/components/sys-rights-drawer.vue';
import Users from '../src/views/rights/sys-user/index.vue';

type Values = Record<string, unknown>;
interface Panel {
  title: string;
  onOpened?: () => void;
  onConfirm: () => Promise<void>;
  onClosed: () => void;
  onBeforeClose: () => Promise<boolean>;
}
const data = vi.hoisted(() => ({
  denied: '',
  full: true,
  fields: [] as string[],
  list: vi.fn(),
  create: vi.fn(),
  assign: vi.fn(),
  ask: vi.fn(),
  notice: vi.fn(),
  dialogs: new Map<string, Panel>(),
  changed: (_values: Values, _fields: string[]) => {},
  setField: vi.fn(),
  values: {} as Values,
}));
vi.mock('@vben/common-ui', async (original) => {
  function panel(options: Panel) {
    data.dialogs.set(options.title, options);
    return [
      'section',
      {
        open: () => options.onOpened?.(),
        lock: vi.fn(),
        unlock: vi.fn(),
        close: async () => {
          if (await options.onBeforeClose()) setTimeout(options.onClosed, 0);
        },
      },
    ];
  }
  return {
    ...(await original<typeof import('@vben/common-ui')>()),
    Page: 'main',
    useVbenDrawer: panel,
    useVbenModal: panel,
  };
});
vi.mock('@vben/icons', () => ({ Plus: 'i', RotateCw: 'i' }));
vi.mock('@joeable/ui', () => ({ JoeDictTag: 'span', JoeTableAction: 'span' }));
vi.mock('antdv-next', () => ({
  Button: 'button',
  Modal: { confirm: data.ask },
  message: { success: data.notice },
  Tag: 'span',
  Popover: 'div',
}));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({
    canManageAccounts: ref(data.full),
    canModifyAccount: () => true,
    hasPermission: (key: string) => key !== data.denied,
    currentRights: ref({ sysOrgCode: '001' }),
    isAdmin: ref(false),
  }),
}));
vi.mock('@joeable/core/hooks/use-table-actions', () => ({
  useTableActions: () => ({ actionWidth: ref(200), maxVisible: ref(2) }),
}));
vi.mock('@joeable/core/adapter/form', async () => {
  const { z } = await import('@vben/common-ui');
  return {
    z,
    formValidation: vi.fn(),
    getEnabledFilterSchema: vi.fn(),
    useVbenForm: ({
      handleValuesChange,
    }: {
      handleValuesChange: () => void;
    }) => {
      data.changed = handleValuesChange;
      return [
        'form',
        {
          validate: async () => ({ valid: true }),
          getValues: async () => data.values,
          setFieldValue: data.setField,
        },
      ];
    },
  };
});
vi.mock('@joeable/core/adapter/vxe-table', () => ({
  useVbenVxeGrid: ({
    gridOptions,
  }: {
    gridOptions: { columns: { field: string; visible?: boolean }[] };
  }) => {
    data.fields = gridOptions.columns
      .filter((column) => column.visible !== false)
      .map((column) => column.field);
    return [
      (_: unknown, { slots }: SetupContext) =>
        h('div', [slots['toolbar-tools']?.(), slots.empty?.()]),
      {
        grid: { loadData: vi.fn() },
        formApi: { reset: vi.fn(), validateAndSubmit: vi.fn() },
        query: vi.fn(),
        setLoading: vi.fn(),
        setGridOptions: vi.fn(),
      },
    ];
  },
}));
vi.mock('../src/api/rights/sys-user', () => ({ saveSysUser: data.create }));
vi.mock('../src/api/rights/sys-rights', () => ({
  listSysRights: data.list,
  saveSysRights: data.assign,
}));

const user = { sysUserCode: 'staff', sysUserName: '员工', sysUserId: 'u' };
const choices = {
  canCreate: true,
  items: [],
  extraOrgCodes: [],
  dataScope: '2',
  orgs: [
    { sysOrgId: 'a', sysOrgName: '总组织', sysOrgCode: '001', enabled: true },
    { sysOrgId: 'b', sysOrgCode: '001001', sysOrgName: '仓库', enabled: true },
  ],
  roles: [
    { sysRoleId: 'admin', sysRoleCode: '001', enabled: true },
    { sysRoleId: 'clerk', sysRoleCode: '001001', enabled: true },
  ],
};
const host = document.createElement('div');
let app: ReturnType<typeof createApp>;
function click(text: string) {
  const el = [...host.querySelectorAll('button')].find((button) =>
    button.textContent?.includes(text),
  );
  assert.isDefined(el);
  el.click();
}
function dialog(title: string) {
  const panel = data.dialogs.get(title);
  assert.isDefined(panel);
  return panel;
}
async function createUser() {
  app = createApp(Users);
  app.mount(host);
  click('admin.sysUser.add');
  await nextTick();
  await dialog('admin.sysUser.add').onConfirm();
  expect(data.create).toHaveBeenCalledTimes(1);
}
async function chooseNow() {
  await createUser();
  expect(data.ask).toHaveBeenCalledOnce();
  const prompt = data.ask.mock.calls[0];
  assert.isDefined(prompt);
  prompt[0].onOk();
  await vi.waitFor(() =>
    expect(data.list).toHaveBeenCalledExactlyOnceWith('u'),
  );
}
beforeEach(() => {
  data.dialogs.clear();
  vi.clearAllMocks();
  data.denied = '';
  data.full = true;
  data.create.mockResolvedValue('u');
  data.list.mockResolvedValue(choices);
  data.values = { ...user, enabled: true };
});
afterEach(() => {
  app.unmount();
});
it.each([
  { full: false, contacts: [] },
  { full: true, contacts: ['sysUserMobile', 'sysUserEmail', 'lastLoginTime'] },
])(
  '用户列表按账号管理范围显示联系方式和最近登录，完整权限 $full',
  ({ full, contacts }) => {
    data.full = full;
    app = createApp(Users);
    app.mount(host);
    expect(data.fields).toEqual([
      'sysUserName',
      'sysUserCode',
      'enabled',
      ...contacts,
      'createTime',
      'operation',
    ]);
  },
);

describe('开通账号和权限身份', () => {
  it('稍后配置不发起身份查询；保留原来的询问', async () => {
    await createUser();
    expect(data.ask).toHaveBeenCalledWith(
      expect.objectContaining({ cancelText: 'admin.sysUser.later' }),
    );
    expect(data.list).not.toHaveBeenCalled();
  });
  it.each(['Create', 'List'])('缺少 %s 时不弹出询问', async (action) => {
    data.denied = `Admin:Rights:SysRights:${action}`;
    await createUser();
    expect(data.ask).not.toHaveBeenCalled();
    expect(data.notice).toHaveBeenCalledWith('admin.sysUser.assignLater');
  });
  it('打开普通身份抽屉只展示列表', async () => {
    app = createApp(Identities, { user });
    app.mount(host);
    await vi.waitFor(() =>
      expect(host.textContent).toContain('admin.sysRights.add'),
    );
    expect(data.dialogs.has('admin.sysRights.add')).toBe(false);
  });
  it('首轮加载失败保留新增意图，重试成功只打开一次，保存仅刷新列表', async () => {
    data.list.mockRejectedValueOnce(new Error('offline'));
    await chooseNow();
    await vi.waitFor(() =>
      expect(host.textContent).toContain('common.message.retryHint'),
    );
    expect(data.dialogs.has('admin.sysRights.add')).toBe(false);
    click('common.message.retryHint');
    await vi.waitFor(() =>
      expect(data.dialogs.has('admin.sysRights.add')).toBe(true),
    );
    data.values = {
      sysOrgId: 'b',
      sysRoleId: 'clerk',
      enabled: true,
      dataScope: '1',
    };
    await dialog('admin.sysRights.add').onConfirm();
    expect(data.assign).toHaveBeenCalledWith(
      { ...data.values, sysUserId: 'u', extraOrgIds: [] },
      undefined,
    );
    expect(data.list).toHaveBeenCalledTimes(3);
    expect(data.create).toHaveBeenCalledTimes(1);
    await vi.waitFor(() => expect(host.querySelector('form')).toBeNull());
  });
  it('不可新增时展示具体原因', async () => {
    data.list.mockResolvedValueOnce({
      ...choices,
      canCreate: false,
      roles: [],
    });
    await chooseNow();
    await vi.waitFor(() =>
      expect(host.textContent).toContain('admin.sysRights.noRoles'),
    );
    expect(data.dialogs.has('admin.sysRights.add')).toBe(false);
  });
  it('切换组织清除不可授予的角色和数据范围，保留有效选择', async () => {
    await chooseNow();
    await vi.waitFor(() =>
      expect(data.dialogs.has('admin.sysRights.add')).toBe(true),
    );
    data.changed({ sysOrgId: 'b', sysRoleId: 'admin', dataScope: '2' }, [
      'sysOrgId',
    ]);
    expect(data.setField).toHaveBeenCalledWith('sysRoleId', undefined);
    expect(data.setField).toHaveBeenCalledWith('dataScope', undefined);
    data.changed({ sysOrgId: 'b', sysRoleId: 'clerk', dataScope: '1' }, [
      'sysOrgId',
    ]);
    expect(data.setField).toHaveBeenCalledTimes(2);
  });
});
