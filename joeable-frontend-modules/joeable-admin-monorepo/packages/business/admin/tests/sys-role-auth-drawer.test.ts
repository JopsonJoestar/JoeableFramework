import type { SetupContext } from 'vue';

import type { GrantTreeRow } from '../src/views/rights/sys-role-auth/sys-role-auth-grant-tree';

import { createApp, h, nextTick, ref, shallowRef } from 'vue';

import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import SysRoleAuthDrawer from '../src/views/rights/sys-role-auth/components/sys-role-auth-drawer.vue';

const { confirm, save, translate } = vi.hoisted(() => ({
  confirm: vi.fn(),
  save: vi.fn(),
  translate: vi.fn((key: string) => key),
}));

vi.mock('@vben/common-ui', async (original) => ({
  ...(await original<typeof import('@vben/common-ui')>()),
  confirm,
}));
vi.mock('antdv-next', () => ({
  Button: 'button',
  Checkbox: (props: Record<string, unknown>) =>
    h('input', { ...props, type: 'checkbox' }),
  Empty: 'div',
  Popover: {
    props: ['open'],
    emits: ['update:open'],
    setup(props: { open: boolean }, { slots, emit }: SetupContext) {
      return () =>
        h('div', [
          h(
            'div',
            { onClick: () => emit('update:open', !props.open) },
            slots.default?.(),
          ),
          props.open ? slots.content?.() : null,
        ]);
    },
  },
  Input: 'input',
  message: { success: vi.fn() },
  Modal: { confirm: vi.fn() },
  Segmented: 'div',
  Spin: 'div',
}));
vi.mock('@joeable/core/adapter/vxe-table', () => ({
  useVbenVxeGrid: () => {
    const rows = shallowRef<GrantTreeRow[]>([]);
    const expanded = ref(false);
    return [
      (_: unknown, { slots }: SetupContext) =>
        h(
          'table',
          rows.value.flatMap((folder) => {
            const visible = expanded.value
              ? [folder, ...folder.children]
              : [folder];
            return visible.map((row) =>
              h(
                'tr',
                { key: row.sysResId },
                ['sysResName', 'buttons', 'operation'].map((field) =>
                  h('td', slots.cell?.({ row, column: { field } })),
                ),
              ),
            );
          }),
        ),
      {
        grid: {
          loadData(data: GrantTreeRow[]) {
            rows.value = data;
          },
          setAllTreeExpand(value: boolean) {
            expanded.value = value;
          },
        },
        setGridOptions: vi.fn(),
      },
    ];
  },
}));
vi.mock('@joeable/core/locales', () => ({ $t: translate }));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({ hasPermission: () => true }),
}));
vi.mock('../src/hooks/use-sys-res-trees', () => ({
  useSysResTrees: () => {
    const option = { label: '网页后台', value: 'WEB' };
    return {
      defaultTreeOption: { value: option },
      treeOptions: { value: [option] },
      loadTreeOptions: vi.fn(),
    };
  },
}));
vi.mock('../src/api/rights/sys-role-auth', () => ({
  getSysRoleAuthTree: async () => ({
    children: [
      {
        sysResId: 'folder',
        sysResType: 'FOLDER',
        sysResName: '目录',
        children: ['read', 'write', 'edit'].map((id) => ({
          sysResId: id,
          sysResType: 'MENU',
          sysResName: id,
          children: [],
        })),
      },
    ],
    grantedIds: ['read', 'write'],
    selectableIds: ['read', 'write', 'edit'],
  }),
  saveSysRoleAuth: save,
}));

describe('角色授权确认', () => {
  const host = document.createElement('div');
  let app: ReturnType<typeof createApp>;

  function action(key: string) {
    const button = [...document.querySelectorAll('button')].find(
      (b) => b.textContent?.trim() === key,
    );
    if (!button) throw new Error(`未显示按钮 ${key}`);
    return button;
  }
  async function batch(key: string) {
    action('admin.sysRoleAuth.batch').click();
    await nextTick();
    const label = [...document.querySelectorAll('button > span')].find(
      (span) => span.textContent === key,
    );
    const button = label?.closest('button');
    if (!button) throw new Error(`未显示批量操作 ${key}`);
    expect(button.disabled).toBe(false);
    button.click();
    await nextTick();
  }
  function saveButton() {
    return action('common.action.save');
  }

  beforeEach(async () => {
    vi.resetAllMocks();
    document.body.append(host);
    app = createApp(SysRoleAuthDrawer, {
      role: {
        sysRoleId: 'manager',
        sysRoleName: '仓库主管',
        sysRoleCode: 'MANAGER',
      },
    });
    app.mount(host);
    await vi.waitUntil(
      () =>
        document.querySelectorAll('[role="dialog"] input[type="checkbox"]')
          .length === 3,
    );
  });

  afterEach(() => {
    app.unmount();
    host.remove();
  });

  function toggle(index: number) {
    document
      .querySelectorAll<HTMLInputElement>(
        '[role="dialog"] input[type="checkbox"]',
      )
      .item(index)
      .click();
  }

  it('取消时保持勾选，重试时仅提交一次完整授权，成功关闭不再询问', async () => {
    expect(saveButton().disabled).toBe(true);
    toggle(1);
    toggle(2);
    await nextTick();
    confirm.mockRejectedValueOnce(new Error('cancel'));
    saveButton().click();
    saveButton().click();
    await nextTick();
    expect(confirm).toHaveBeenCalledTimes(1);
    expect(confirm).toHaveBeenCalledWith(
      expect.objectContaining({
        title: 'admin.sysRoleAuth.saveAuthTitle',
        content: 'admin.sysRoleAuth.saveAuthContent',
      }),
    );
    expect(translate).toHaveBeenCalledWith(
      'admin.sysRoleAuth.saveAuthContent',
      {
        role: '仓库主管',
        tree: '网页后台',
        added: 1,
        removed: 1,
      },
    );
    expect(save).not.toHaveBeenCalled();
    saveButton().click();
    await vi.waitFor(() =>
      expect(save).toHaveBeenCalledExactlyOnceWith('manager', 'WEB', [
        'read',
        'edit',
      ]),
    );
    expect(confirm).toHaveBeenCalledTimes(2);
  });

  it('目录批量操作按类型显示实际数量，空按钮范围不可操作', async () => {
    expect(document.querySelectorAll('tr:first-child input')).toHaveLength(0);
    const trigger = document.querySelector<HTMLButtonElement>(
      'tr:first-child button',
    );
    if (!trigger) throw new Error('未显示目录批量操作');
    trigger.click();
    await nextTick();
    const actions = [
      ...document.querySelectorAll<HTMLButtonElement>(
        'tr:first-child section button',
      ),
    ];
    expect(
      actions.map((button) => [button.textContent?.trim(), button.disabled]),
    ).toEqual([
      ['admin.sysRoleAuth.grantMenus1', false],
      ['admin.sysRoleAuth.grantButtons0', true],
      ['admin.sysRoleAuth.grantBoth1', false],
      ['admin.sysRoleAuth.clearMenus2', false],
      ['admin.sysRoleAuth.clearActions0', true],
      ['admin.sysRoleAuth.clearBoth2', false],
    ]);
    const grantMenus = actions[0];
    if (!grantMenus) throw new Error('未显示勾选全部菜单');
    grantMenus.click();
    await nextTick();
    expect(document.querySelectorAll('tr input:checked')).toHaveLength(3);
    expect(save).not.toHaveBeenCalled();
    action('common.action.undo').click();
    await nextTick();
    expect(saveButton().disabled).toBe(true);
  });

  it('批量操作覆盖折叠项，撤销保留后来手工调整的选择', async () => {
    action('common.action.collapse').click();
    await nextTick();
    expect(
      document.querySelectorAll('[role="dialog"] input[type="checkbox"]'),
    ).toHaveLength(0);
    await batch('admin.sysRoleAuth.clearBoth');
    action('common.action.expand').click();
    await nextTick();
    toggle(0);
    await nextTick();
    toggle(0);
    toggle(2);
    await nextTick();
    action('common.action.undo').click();
    await nextTick();
    expect(translate).toHaveBeenCalledWith('admin.sysRoleAuth.selected', {
      count: 2,
    });
    saveButton().click();
    await vi.waitFor(() =>
      expect(save).toHaveBeenCalledExactlyOnceWith('manager', 'WEB', [
        'edit',
        'write',
      ]),
    );
  });

  it('仅保留最近一次批量撤销，撤销后无变化时不允许保存', async () => {
    await batch('admin.sysRoleAuth.grantBoth');
    expect(translate).toHaveBeenCalledWith('admin.sysRoleAuth.undoGrant', {
      count: 1,
    });
    action('common.action.undo').click();
    await nextTick();
    expect(saveButton().disabled).toBe(true);
    await batch('admin.sysRoleAuth.clearBoth');
    await batch('admin.sysRoleAuth.grantBoth');
    action('common.action.undo').click();
    await nextTick();
    expect(translate).toHaveBeenCalledWith('admin.sysRoleAuth.selected', {
      count: 0,
    });
    expect(action('common.action.undo').disabled).toBe(true);
    expect(action('common.action.undo').title).not.toBe(
      'admin.sysRoleAuth.undoClear',
    );
  });

  it('全部撤回需单独确认，保存失败后保留选择并保护未保存的变更', async () => {
    toggle(0);
    toggle(1);
    await nextTick();
    save.mockRejectedValueOnce(new Error('conflict'));
    saveButton().click();
    await vi.waitFor(() =>
      expect(save).toHaveBeenCalledExactlyOnceWith('manager', 'WEB', []),
    );
    expect(confirm).toHaveBeenCalledWith(
      expect.objectContaining({
        confirmText: 'admin.sysRoleAuth.confirmRevoke',
        icon: 'warning',
      }),
    );
    confirm.mockRejectedValueOnce(new Error('cancel'));
    document.dispatchEvent(
      new KeyboardEvent('keydown', { bubbles: true, key: 'Escape' }),
    );
    await vi.waitFor(() =>
      expect(confirm).toHaveBeenLastCalledWith(
        expect.objectContaining({
          title: 'admin.sysRoleAuth.discardAuthTitle',
          content: 'admin.sysRoleAuth.discardAuthContent',
        }),
      ),
    );
    expect(translate).toHaveBeenCalledWith(
      'admin.sysRoleAuth.discardAuthContent',
      {
        count: 2,
      },
    );
    expect(saveButton().disabled).toBe(false);
    expect(save).toHaveBeenCalledTimes(1);
  });
});
