import type { SysResNode, SysResTree } from '../src/api/rights/sys-res/model';

import { describe, expect, it } from 'vitest';

import config from '../src/resources/rights.json';
import {
  filterSysResTree,
  buildSysResParentOptions,
} from '../src/views/rights/sys-res/utils/tree-util';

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
    const rows = filterSysResTree(tree.children, {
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
      filterSysResTree(tree.children, { enabled: false, keyword: '' }),
    ).toHaveLength(2);
    expect(
      filterSysResTree(tree.children, { keyword: 'inventory', type: 'MENU' })[0]
        ?.children[0]?.children,
    ).toEqual([]);
    expect(tree.children[0]?.children[0]?.children).toEqual([button]);
    expect(button).not.toHaveProperty('blocked');
  });

  it('移动排除自身和下级，按钮只能选择菜单，目录和菜单可回根节点', () => {
    expect(buildSysResParentOptions(tree, 'FOLDER', '根', 'f')).toMatchObject([
      { value: 'root', children: [{ value: 'other' }] },
    ]);
    expect(buildSysResParentOptions(tree, 'MENU', '根')).toMatchObject([
      {
        value: 'root',
        children: [{ children: [], value: 'f' }, { value: 'other' }],
      },
    ]);
    expect(buildSysResParentOptions(tree, 'BUTTON', '根')).toMatchObject([
      {
        value: 'f',
        disabled: true,
        children: [{ value: 'm', disabled: false }],
      },
    ]);
  });
});

describe('权限管理资源', () => {
  it('内置配置只包含动态业务页面和独立授权动作', () => {
    expect(config.treeCode).toBe('SYS_RES_WEB_TREE');
    const menus = config.children.flatMap((folder) => folder.children);
    expect(menus.map((menu) => menu.routeName)).toEqual([
      'SysUser',
      'SysRole',
      'SysOrg',
    ]);
    expect(menus.map((menu) => menu.permission)).toEqual([
      'Admin:Rights:SysUser:Page',
      'Admin:Rights:SysRole:Tree',
      'Admin:Rights:SysOrg:Tree',
    ]);
    const codes = menus.flatMap((menu) => [
      menu.permission,
      ...menu.children.map((btn) => btn.permission),
    ]);
    expect(new Set(codes).size).toBe(codes.length);
    expect(codes).toHaveLength(26);
    for (const code of codes)
      expect(code).toMatch(
        /^Admin:Rights:Sys(User|Org|Role|Rights|RoleAuth):[A-Z][A-Za-z0-9]*$/,
      );
    for (const menu of menus)
      expect(menu.component).toBe(`${menu.routePath}/index`);
    expect(JSON.stringify(config)).not.toMatch(
      /sysResId|parentId|\/ops|ADMINISTRATOR/,
    );
  });
});
