import type { JoeTableActionItem, JoeTableActionProps } from '@joeable/ui';

import { createApp, h, nextTick, ref } from 'vue';

import { JoeCardList, JoeTableAction } from '@joeable/ui';
import { afterEach, assert, expect, it, vi } from 'vitest';

const host = document.createElement('div');
let app: ReturnType<typeof createApp>;

afterEach(() => {
  app.unmount();
  host.remove();
});

const actions: JoeTableActionItem[] = [
  { key: 'view', type: 'view', text: '查看' },
  { key: 'child', type: 'addChild', text: '新增下级' },
  { key: 'edit', type: 'edit', text: '修改' },
  { key: 'grant', type: 'grant', text: '资源授权' },
  { key: 'delete', type: 'delete', text: '删除' },
];

function mount(props: JoeTableActionProps) {
  const options = ref(props);
  app = createApp(() => h(JoeTableAction, options.value));
  document.body.append(host);
  app.mount(host);
  return options;
}

function labels() {
  return [...host.querySelectorAll('button')].map((button) =>
    button.textContent?.trim(),
  );
}

function buttonNamed(name: string) {
  const button = [...host.querySelectorAll('button')].find(
    (button) => button.textContent?.trim() === name,
  );
  assert.isDefined(button);
  return button;
}

async function openMenu() {
  buttonNamed('更多').click();
  return vi.waitUntil(() =>
    document.querySelector<HTMLElement>('[role="menu"]'),
  );
}

it('默认优先显示四个标准操作，权限和显示条件过滤后再给授权补位', async () => {
  const props = mount({ actions, hasPermission: (code) => code === 'allowed' });
  expect(labels()).toEqual(['查看', '新增下级', '修改', '删除', '更多']);
  expect(buttonNamed('更多').querySelector('svg')).toBeNull();
  props.value.actions = actions.map((item) => ({
    ...item,
    auth: item.key === 'child' ? 'denied' : 'allowed',
    ifShow: () => item.key !== 'delete',
  }));
  await nextTick();
  expect(labels()).toEqual(['查看', '修改', '资源授权']);
  props.value.hasPermission = undefined;
  await nextTick();
  expect(host.childElementCount).toBe(0);
});

it('常用名额响应变化，固定菜单不占用名额，无菜单项时隐藏更多', async () => {
  const props = mount({
    actions,
    maxVisible: 0,
    moreText: 'More',
    dropdownActions: [{ key: 'disabled', text: '停用', type: 'disable' }],
  });
  expect(labels()).toEqual(['More']);
  for (const [maxVisible, expected] of [
    [1, ['查看', 'More']],
    [2, ['查看', '新增下级', 'More']],
    [5, ['查看', '新增下级', '修改', '资源授权', '删除', 'More']],
  ] as const) {
    props.value.maxVisible = maxVisible;
    await nextTick();
    expect(labels()).toEqual(expected);
  }
  props.value.dropdownActions = [
    { key: 'hidden', text: '隐藏', ifShow: false },
  ];
  await nextTick();
  expect(labels()).toHaveLength(5);
  expect(host.textContent).not.toContain('More');
});

it('菜单过滤权限和禁用项的点击，危险操作置底分隔', async () => {
  const remove = vi.fn();
  const blocked = vi.fn();
  const allowed = vi.fn(
    (codes: string | string[]) =>
      Array.isArray(codes) && codes.includes('delete'),
  );
  mount({
    maxVisible: 0,
    hasPermission: allowed,
    actions: [
      {
        key: 'del',
        text: '删除',
        type: 'delete',
        auth: ['delete'],
        onClick: remove,
      },
      { key: 'edit', text: '修改', type: 'edit', auth: 'edit' },
    ],
    dropdownActions: [
      {
        key: 'enable',
        type: 'enable',
        text: '启用',
        disabled: true,
        onClick: blocked,
      },
      {
        key: 'download',
        type: 'download',
        text: '下载',
        loading: true,
        onClick: blocked,
      },
    ],
  });
  const menu = await openMenu();
  const entries = [...menu.querySelectorAll<HTMLElement>('[role="menuitem"]')];
  expect(entries.map((item) => item.textContent?.trim())).toEqual([
    '启用',
    '下载',
    '删除',
  ]);
  expect(menu.querySelectorAll('svg')).toHaveLength(3);
  const [enable, download, del] = entries;
  assert.isDefined(enable);
  assert.isDefined(download);
  assert.isDefined(del);
  expect(del.previousElementSibling?.getAttribute('role')).toBe('separator');
  expect(del.className).toContain('danger');
  enable.click();
  download.click();
  expect(blocked).not.toHaveBeenCalled();
  del.click();
  expect(remove).toHaveBeenCalledOnce();
});

it('预设使用彩色离线图标，禁用和加载时保留按钮并拦截操作', async () => {
  const click = vi.fn();
  mount({
    actions: [
      {
        key: 'edit',
        type: 'edit',
        text: '修改',
        disabled: true,
        tooltip: '不可修改',
        onClick: click,
      },
      {
        key: 'download',
        type: 'download',
        text: '下载',
        loading: true,
        onClick: click,
      },
      { key: 'identity', type: 'identity', text: '权限身份' },
    ],
  });
  const edit = buttonNamed('修改');
  expect(edit.disabled).toBe(true);
  expect(edit.className).toContain('blue');
  const identity = buttonNamed('权限身份');
  expect(identity.className).toContain('purple');
  expect(identity.querySelector('svg')?.getAttribute('width')).toBe('14');
  edit.click();
  buttonNamed('下载').click();
  expect(click).not.toHaveBeenCalled();
  edit.dispatchEvent(new MouseEvent('mouseenter'));
  await vi.waitFor(() =>
    expect(document.body.textContent).toContain('不可修改'),
  );
});

it('异步操作进行中防止重复提交，结束后恢复操作', async () => {
  const task = Promise.withResolvers<undefined>();
  const edit = vi.fn(() => task.promise);
  mount({
    actions: [{ key: 'edit', type: 'edit', text: '修改', onClick: edit }],
  });
  const button = buttonNamed('修改');
  button.click();
  button.click();
  expect(edit).toHaveBeenCalledOnce();
  task.resolve(undefined);
  await task.promise;
  await nextTick();
  button.click();
  expect(edit).toHaveBeenCalledTimes(2);
});

it('字典卡片的行操作不会选中当前卡片，也不会把点击交给外层行', () => {
  const edit = vi.fn();
  const select = vi.fn();
  app = createApp(() =>
    h('section', { onClick: select }, [
      h(
        JoeCardList<string, string>,
        {
          items: ['字典'],
          itemKey: (item: string) => item,
          'onUpdate:modelValue': select,
        },
        {
          item: () => '字典',
          'item-actions': () =>
            h(JoeTableAction, {
              actions: [
                { key: 'edit', type: 'edit', text: '修改', onClick: edit },
              ],
            }),
        },
      ),
    ]),
  );
  document.body.append(host);
  app.mount(host);
  buttonNamed('修改').click();
  expect(edit).toHaveBeenCalledOnce();
  expect(select).not.toHaveBeenCalled();
});

it('键盘展开时跳过禁用项，Esc 返回更多按钮', async () => {
  mount({
    maxVisible: 0,
    actions: [
      { key: 'edit', text: '修改', type: 'edit', disabled: true },
      { key: 'view', text: '查看', type: 'view' },
    ],
  });
  const more = buttonNamed('更多');
  more.focus();
  more.dispatchEvent(
    new KeyboardEvent('keydown', { key: 'ArrowDown', bubbles: true }),
  );
  await vi.waitFor(() =>
    expect(document.activeElement?.textContent?.trim()).toBe('查看'),
  );
  expect(more.getAttribute('aria-expanded')).toBe('true');
  const entry = document.activeElement;
  assert.isNotNull(entry);
  entry.dispatchEvent(
    new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }),
  );
  await nextTick();
  expect(document.activeElement).toBe(more);
  expect(more.getAttribute('aria-expanded')).toBe('false');
  await vi.waitFor(() => expect(entry.isConnected).toBe(false));
  more.dispatchEvent(
    new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }),
  );
  await vi.waitFor(() =>
    expect(document.activeElement?.textContent?.trim()).toBe('查看'),
  );
});

it('键盘确认只执行当前焦点项，方向键跳过不可用项', async () => {
  const view = vi.fn();
  const remove = vi.fn();
  mount({
    maxVisible: 0,
    actions: [
      { key: 'view', type: 'view', text: '查看', onClick: view },
      { key: 'edit', type: 'edit', text: '修改', disabled: true },
      { key: 'delete', type: 'delete', text: '删除', onClick: remove },
    ],
  });
  function press(key: string) {
    const current = document.activeElement;
    assert.isNotNull(current);
    current.dispatchEvent(new KeyboardEvent('keydown', { key, bubbles: true }));
  }
  buttonNamed('更多').focus();
  press('Enter');
  await vi.waitFor(() =>
    expect(document.activeElement?.textContent?.trim()).toBe('查看'),
  );
  press('ArrowDown');
  await nextTick();
  expect(document.activeElement?.textContent?.trim()).toBe('删除');
  press('ArrowUp');
  await nextTick();
  expect(document.activeElement?.textContent?.trim()).toBe('查看');
  press('Enter');
  expect(view).toHaveBeenCalledOnce();
  expect(remove).not.toHaveBeenCalled();
});
