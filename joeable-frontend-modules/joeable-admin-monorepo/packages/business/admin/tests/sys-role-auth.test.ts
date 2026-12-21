import type { SysResNode } from '../src/api/rights/sys-res/model';

import { describe, expect, it } from 'vitest';

import { ResourceType } from '../src/api/rights/sys-res/model';
import {
  batchTargets,
  buildGrantIndex,
  filterGrantTree,
  grantTargets,
} from '../src/views/rights/sys-role-auth/sys-role-auth-grant-tree';

describe('授权变更视图', () => {
  const base = {
    enabled: true,
    parentId: 'root',
    sortNo: 0,
    permission: null,
    routeName: null,
    routePath: null,
  };
  const buttons: SysResNode[] = ['read', 'write', 'edit'].map((id) => ({
    ...base,
    sysResType: ResourceType.BUTTON,
    sysResName: id,
    sysResId: id,
    children: [],
  }));
  const menu: SysResNode = {
    ...base,
    sysResName: '用户',
    sysResId: 'user',
    sysResType: ResourceType.MENU,
    children: buttons,
  };
  const folder: SysResNode = {
    ...base,
    sysResName: '权限',
    sysResId: 'rights',
    sysResType: ResourceType.FOLDER,
    children: [menu, { ...menu, sysResId: 'role', children: [] }],
  };
  const index = buildGrantIndex([folder]);
  const baseQuery = {
    filter: 'all' as const,
    keyword: '',
    original: new Set(['edit', 'read', 'role', 'user']),
    selection: new Set(['edit', 'role', 'user', 'write']),
    selectable: index.resources,
  };
  it('变更按钮保留目录及菜单，计数和授权集合仍覆盖全部选择', () => {
    const result = filterGrantTree(index.rows, {
      ...baseQuery,
      filter: 'changed',
    });
    expect(result.map((group) => group.sysResId)).toEqual(['rights']);
    const rows = result[0]?.children;
    expect(rows?.map((row) => row.sysResId)).toEqual(['user']);
    expect(rows?.[0]?.includeMenu).toBe(false);
    expect(rows?.[0]?.buttons.map((b) => b.sysResId)).toEqual([
      'read',
      'write',
    ]);
    expect(
      rows?.[0]?.allButtons.filter((button) =>
        baseQuery.selection.has(button.sysResId),
      ),
    ).toHaveLength(2);
    expect(
      batchTargets(result, baseQuery.selection, baseQuery.selectable),
    ).toEqual({
      menus: { add: [], remove: [] },
      buttons: { add: ['read'], remove: ['write'] },
    });
    expect(
      filterGrantTree(index.rows, baseQuery)[0]?.children[0]?.buttons,
    ).toHaveLength(3);
    expect(baseQuery.selection).toEqual(
      new Set(['edit', 'role', 'user', 'write']),
    );
  });
  it('仅菜单变更时不显示未变更的按钮，恢复原选择后不残留空目录', () => {
    const query = {
      ...baseQuery,
      filter: 'changed' as const,
      original: new Set(['user']),
      selection: new Set<string>(),
    };
    expect(filterGrantTree(index.rows, query)[0]?.children[0]?.buttons).toEqual(
      [],
    );
    expect(
      filterGrantTree(index.rows, { ...query, selection: query.original }),
    ).toEqual([]);
  });
  it('按后端顺序索引多级目录，父目录包含下级，根菜单可独立定位', () => {
    const tree = buildGrantIndex([
      {
        ...folder,
        sysResId: 'outer',
        sysResName: '系统',
        children: [folder],
      },
      { ...menu, sysResId: 'account', children: [] },
    ]);
    expect(tree.rows.map((row) => row.sysResName)).toEqual(['系统', '用户']);
    expect(tree.rows[0]?.children[0]?.sysResName).toBe('权限');
    expect(tree.rows[1]?.sysResId).toBe('account');
    expect(tree.menuCount).toBe(3);
    expect(tree.resources.has('outer')).toBe(false);
    expect(tree.firstBranch).toEqual(['outer', 'rights']);
    const nested = tree.rows[0]?.children ?? [];
    expect(batchTargets(nested, baseQuery.selection, tree.resources)).toEqual({
      menus: { add: [], remove: ['user', 'role'] },
      buttons: { add: ['read'], remove: ['write', 'edit'] },
    });
    expect(
      batchTargets(tree.rows, baseQuery.selection, tree.resources).menus.add,
    ).toEqual(['account']);
  });

  it('大量菜单首个目录分支忽略根菜单及空目录，普通勾选复用原树', () => {
    const tree = buildGrantIndex([
      { ...menu, sysResId: 'rootMenu', children: [] },
      { ...folder, sysResId: 'empty', children: [] },
      {
        ...folder,
        children: Array.from({ length: 100 }, (_, i) => ({
          ...menu,
          sysResId: `menu-${i}`,
          children: [],
        })),
      },
    ]);
    expect(tree.menuCount).toBe(101);
    expect(tree.firstBranch).toEqual(['rights']);
    expect(filterGrantTree(tree.rows, baseQuery)).toBe(tree.rows);
  });

  it('菜单或路由匹配显示子按钮，按钮或权限码匹配时只操作命中项', () => {
    const tree = buildGrantIndex([
      {
        ...menu,
        routeName: 'SysUser',
        permission: 'Admin:User:Page',
        children: [
          {
            ...base,
            sysResId: 'read',
            sysResType: ResourceType.BUTTON,
            children: [],
            sysResName: '查看',
            permission: 'Admin:User:Read',
          },
          ...buttons.slice(1),
        ],
      },
    ]);
    for (const keyword of ['用户', 'sysUSER']) {
      const row = filterGrantTree(tree.rows, { ...baseQuery, keyword })[0];
      expect(row?.includeMenu).toBe(true);
      expect(row?.buttons).toHaveLength(3);
    }
    for (const keyword of ['查看', 'admin:user:READ']) {
      const row = filterGrantTree(tree.rows, { ...baseQuery, keyword })[0];
      expect(row?.includeMenu).toBe(false);
      expect(
        grantTargets(row?.buttons ?? [], baseQuery.selection, tree.resources),
      ).toEqual({ add: ['read'], remove: [] });
    }
    expect(
      filterGrantTree(tree.rows, {
        ...baseQuery,
        keyword: 'Admin:User:Page',
      })[0]?.buttons,
    ).toEqual([]);
  });
  it('状态筛选与可新增范围交叉，停用项只允许撤回，筛选前后输入不变', () => {
    const query = {
      ...baseQuery,
      selectable: new Set(['read', 'write']),
      selection: new Set(['edit']),
    };
    const selected = filterGrantTree(index.rows, {
      ...query,
      filter: 'selected',
    })[0]?.children[0];
    expect(
      grantTargets(selected?.buttons ?? [], query.selection, query.selectable),
    ).toEqual({ add: [], remove: ['edit'] });
    expect(selected?.includeMenu).toBe(false);
    const unselected = filterGrantTree(index.rows, {
      ...query,
      filter: 'unselected',
    })[0]?.children[0];
    expect(
      grantTargets(
        unselected?.buttons ?? [],
        query.selection,
        query.selectable,
      ),
    ).toEqual({
      add: ['read', 'write'],
      remove: [],
    });
    expect(unselected?.includeMenu).toBe(false);
    expect(grantTargets(buttons, new Set(), query.selectable)).toEqual({
      add: ['read', 'write'],
      remove: [],
    });
    expect(menu.children).toHaveLength(3);
  });
});
