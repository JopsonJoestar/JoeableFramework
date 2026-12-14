import type { SysResNode } from '../src/api/rights/sys-res/model';

import { describe, expect, it } from 'vitest';

import { ResourceType } from '../src/api/rights/sys-res/model';
import { buildSysRoleAuthGroups } from '../src/views/rights/sys-role-auth/utils/tree-util';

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
  it('变更按钮保留目录及菜单，计数和授权集合仍覆盖全部选择', () => {
    const selected = new Set(['edit', 'role', 'user', 'write']);
    const result = buildSysRoleAuthGroups(
      [folder],
      selected,
      new Set(['read', 'write']),
    );
    expect(result.map((entry) => entry.node.sysResId)).toEqual([
      'rights',
      'user',
    ]);
    expect(result[1]?.buttons.map((b) => b.sysResId)).toEqual([
      'read',
      'write',
    ]);
    expect(result[1]?.selectedButtons).toBe(2);
    expect(buildSysRoleAuthGroups([folder], selected)[1]?.buttons).toHaveLength(
      3,
    );
    expect(selected).toEqual(new Set(['edit', 'role', 'user', 'write']));
  });
  it('仅菜单变更时不显示未变更的按钮，恢复原选择后不残留空目录', () => {
    const selected = new Set<string>();
    expect(
      buildSysRoleAuthGroups([folder], selected, new Set(['user']))[1]?.buttons,
    ).toEqual([]);
    expect(buildSysRoleAuthGroups([folder], selected, new Set())).toEqual([]);
  });
});
