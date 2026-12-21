import type {
  SysResManageNode,
  SysResTree,
} from '../src/api/rights/sys-res/model';

import { formatDateTime } from '@joeable/core/utils/date-util';
import { describe, expect, it } from 'vitest';

import config from '../src/resources/rights.json';
import {
  buildSysResParentOptions,
  filterSysResTree,
  prepareSysResIcons,
} from '../src/views/rights/sys-res/utils/tree-util';

const folder: SysResManageNode = {
  children: [],
  component: null,
  routeMeta: { icon: 'lucide:warehouse' },
  updateTime: null,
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
const menu: SysResManageNode = {
  ...folder,
  enabled: true,
  parentId: 'f',
  routeName: 'Inventory',
  routePath: '/stock/query',
  component: '/stock/search/index',
  routeMeta: { icon: 'lucide:search', keepAlive: true },
  sysResId: 'm',
  sysResName: '库存管理',
  sysResType: 'MENU',
};
const button: SysResManageNode = {
  ...menu,
  parentId: 'm',
  permission: 'Admin:Stock:Inventory:Export',
  routeName: null,
  routePath: null,
  component: null,
  routeMeta: null,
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

  it.each(['/STOCK/QUERY', 'search/index'])(
    '按路径或组件 %s 筛选仍保留完整树的删除限制及展示设置',
    (keyword) => {
      const rows = filterSysResTree(tree.children, { keyword });
      expect(rows).toMatchObject([
        {
          sysResId: 'f',
          children: [
            {
              sysResId: 'm',
              routeMeta: { icon: 'lucide:search', keepAlive: true },
              children: [],
              hasChildren: true,
            },
          ],
        },
      ]);
    },
  );

  it('列表日期时间单行显示到秒，保留原时间，空值留白', () => {
    expect(formatDateTime('2026-12-14T17:32:58.123')).toBe(
      '2026-12-14 17:32:58',
    );
    expect(formatDateTime('2026-12-14 17:32:58')).toBe('2026-12-14 17:32:58');
    expect([null, undefined, ''].map((value) => formatDateTime(value))).toEqual(
      ['', '', ''],
    );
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
  it('所有内置资源的图标均为本地支持的 Lucide 图标', () => {
    const definitions = import.meta.glob<{ children: unknown[] }>(
      '../src/resources/**/*.json',
      { eager: true, import: 'default' },
    );
    expect(Object.keys(definitions).length).toBeGreaterThan(0);
    for (const data of Object.values(definitions)) {
      const nodes = structuredClone(data.children);
      expect(prepareSysResIcons(nodes)).toBeUndefined();
      expect(nodes).toEqual(data.children);
    }
  });

  it('导入时映射已知旧图标，并指出嵌套的无效图标路径', () => {
    const root = {
      ...folder,
      routeMeta: { icon: 'mdi:home-outline' },
      children: [menu],
    };
    expect(prepareSysResIcons([root])).toBeUndefined();
    expect(root.routeMeta.icon).toBe('lucide:house');
    for (const icon of [
      'lucide:nonexistent',
      'https://example.invalid/icon.png',
      123,
    ]) {
      const child = { ...menu, routeMeta: { icon } };
      expect(prepareSysResIcons([{ ...root, children: [child] }])).toBe(
        '库存 / 库存管理',
      );
    }
  });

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
    expect(codes).toHaveLength(27);
    expect(codes).toContain('Admin:Rights:SysUser:ManageAll');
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
