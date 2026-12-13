import { describe, expect, it } from 'vitest';

import config from '../src/resources/rights.json';
import { buildTree } from '../src/views/rights/tree';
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
  it('保留命中节点的可见祖先以及服务端排序，允许从非根组织开始', () => {
    const items = [
      { id: 'a', parentId: 'outside' },
      { id: 'd', parentId: 'a' },
      { id: 'c', parentId: 'a' },
      { id: 'b', parentId: 'c' },
    ];
    const all = buildTree(
      items,
      (row) => row.id,
      (row) => row.id,
    );
    expect(all[0]?.children.map((node) => node.key)).toEqual(['d', 'c']);
    const result = buildTree(
      items,
      (r) => r.id,
      (r) => r.id,
      (r) => r.id === 'b',
    );
    const parents = buildTree(
      items,
      (r) => r.id,
      (r) => r.id,
      undefined,
      'c',
    );
    expect(parents[0]?.children.map((node) => node.key)).toEqual(['d']);
    expect(result).toMatchObject([
      { key: 'a', children: [{ key: 'c', children: [{ key: 'b' }] }] },
    ]);
  });
});
