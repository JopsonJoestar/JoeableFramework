import type { SysResNode, SysResTree } from '../src/api/rights/sys-res/model';

import { describe, expect, it } from 'vitest';

import { filterTree, parentOptions } from '../src/views/rights/sys-res/tree';

const folder: SysResNode = {
  children: [],
  enabled: false,
  parentId: 'root',
  permission: null,
  routeName: null,
  routePath: null,
  sortNo: 0,
  sysResId: 'f',
  sysResName: '库存',
  sysResType: 'FOLDER',
};
const menu: SysResNode = {
  ...folder,
  enabled: true,
  parentId: 'f',
  routeName: 'Inventory',
  sysResId: 'm',
  sysResName: '库存管理',
  sysResType: 'MENU',
};
const button: SysResNode = {
  ...menu,
  parentId: 'm',
  permission: 'Admin:Stock:Inventory:Export',
  routeName: null,
  sysResId: 'b',
  sysResName: '导出',
  sysResType: 'BUTTON',
};
const tree: SysResTree = {
  children: [
    { ...folder, children: [{ ...menu, children: [button] }] },
    { ...folder, sysResId: 'other', sysResName: '空目录' },
  ],
  rootId: 'root',
};

describe('资源管理树', () => {
  it('按权限码过滤保留上级，区分直接停用和祖先停用，不修改原始节点', () => {
    const rows = filterTree(tree.children, {
      enabled: true,
      keyword: 'export',
      type: 'BUTTON',
    });
    expect(rows).toMatchObject([
      {
        blocked: false,
        children: [
          {
            blocked: true,
            children: [{ blocked: true, enabled: true, sysResId: 'b' }],
          },
        ],
      },
    ]);
    expect(
      filterTree(tree.children, { enabled: false, keyword: '' }),
    ).toHaveLength(2);
    expect(
      filterTree(tree.children, { keyword: 'inventory', type: 'MENU' })[0]
        ?.children[0]?.children,
    ).toEqual([]);
    expect(tree.children[0]?.children[0]?.children).toEqual([button]);
    expect(button).not.toHaveProperty('blocked');
  });

  it('移动排除自身和下级，按钮只能选择菜单，目录和菜单可回根节点', () => {
    expect(parentOptions(tree, 'FOLDER', '根', 'f')).toMatchObject([
      { value: 'root', children: [{ value: 'other' }] },
    ]);
    expect(parentOptions(tree, 'MENU', '根')).toMatchObject([
      {
        value: 'root',
        children: [{ children: [], value: 'f' }, { value: 'other' }],
      },
    ]);
    expect(parentOptions(tree, 'BUTTON', '根')).toMatchObject([
      {
        value: 'f',
        disabled: true,
        children: [{ value: 'm', disabled: false }],
      },
    ]);
  });
});
