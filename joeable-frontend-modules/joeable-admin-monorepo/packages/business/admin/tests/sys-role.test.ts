import type { SysRoleRow } from '../src/api/rights/sys-role/model';

import { createApp } from 'vue';

import { afterEach, expect, it, vi } from 'vitest';

import SysRoleEditor from '../src/views/rights/sys-role/components/sys-role-editor.vue';

const state = vi.hoisted(() => ({
  admin: true,
  confirm: async () => {},
  fields: [] as { component: string; disabled?: boolean; fieldName: string }[],
  post: vi.fn(),
}));

vi.mock('@joeable/core/api/request', () => ({
  requestClient: { post: state.post },
}));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({ isAdmin: { value: state.admin } }),
}));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
vi.mock('antdv-next', () => ({ message: { success: vi.fn() } }));
vi.mock('@vben/common-ui', () => ({
  useVbenDrawer: ({ onConfirm }: { onConfirm: () => Promise<void> }) => {
    state.confirm = onConfirm;
    return [
      'div',
      { close: vi.fn(), lock: vi.fn(), open: vi.fn(), unlock: vi.fn() },
    ];
  },
  VbenDescriptions: 'div',
  VbenDescriptionsItem: 'span',
}));
vi.mock('@joeable/core/adapter/form', () => ({
  formValidation: () => ({}),
  useVbenForm: ({
    schema,
  }: {
    schema: { children: typeof state.fields }[];
  }) => {
    state.fields = schema.flatMap(({ children }) => children);
    return [
      'form',
      {
        getValues: () => ({
          enabled: true,
          parentId: 'chosen',
          sortNo: 2,
          sysRoleCode: 'ignored',
          sysRoleName: '主管',
        }),
        validate: () => ({ valid: true }),
      },
    ];
  },
  z: {
    number: () => ({ int: vi.fn() }),
    string: () => ({ regex: () => ({ max: vi.fn() }) }),
  },
}));

const parent: SysRoleRow = {
  enabled: true,
  parentId: 'root',
  remark: null,
  sortNo: 1,
  sysRoleCode: '001002',
  sysRoleId: 'manager',
  sysRoleName: '经理',
};
const fields = { remark: null, sortNo: 2, sysRoleName: '主管' };
let app: ReturnType<typeof createApp>;

function mountEditor(admin: boolean, detail?: SysRoleRow) {
  state.admin = admin;
  app = createApp(SysRoleEditor, {
    detail,
    parent,
    rows: detail ? [parent, detail] : [parent],
  });
  app.mount(document.createElement('div'));
}

afterEach(() => {
  app.unmount();
  vi.clearAllMocks();
});

it.each([true, false])(
  '新增角色由服务端分配编码，超管可选上级 %s',
  async (admin) => {
    mountEditor(admin);
    expect(
      state.fields.some((field) => field.fieldName === 'sysRoleCode'),
    ).toBe(false);
    expect(state.fields.some((field) => field.component === 'TreeSelect')).toBe(
      admin,
    );
    await state.confirm();
    expect(state.post).toHaveBeenCalledExactlyOnceWith(
      '/rights/sys-role/create',
      {
        ...fields,
        enabled: true,
        parentId: admin ? 'chosen' : 'manager',
      },
      {},
    );
  },
);

it.each([true, false])(
  '编辑角色时上级和编码只读且不提交，超管 %s',
  async (admin) => {
    const detail = {
      ...parent,
      parentId: 'manager',
      sysRoleCode: '001002001',
      sysRoleId: 'child',
    };
    mountEditor(admin, detail);
    for (const name of ['parent', 'sysRoleCode']) {
      expect(
        state.fields.find((field) => field.fieldName === name)?.disabled,
      ).toBe(true);
    }
    expect(state.fields.some((field) => field.component === 'TreeSelect')).toBe(
      false,
    );
    await state.confirm();
    expect(state.post).toHaveBeenCalledExactlyOnceWith(
      '/rights/sys-role/update-by-id',
      {
        ...fields,
        sysRoleId: 'child',
      },
      {},
    );
  },
);
