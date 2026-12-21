import type { MenuRecordRaw } from '@vben/types';

import { describe, expect, it } from 'vitest';

import { workspaceGroups } from '../src/views/dashboard/workspace/workspace-shortcuts';

describe('工作台快捷入口', () => {
  it('按授权目录分组，忽略隐藏、禁用、不可进入和重复的菜单', () => {
    const user = { name: '用户', path: '/user' };
    const menus: MenuRecordRaw[] = [
      { name: '工作台', path: '/workspace' },
      { name: '隐藏目录', path: '/hidden', show: false, children: [user] },
      {
        name: '空目录',
        path: '/empty',
        children: [{ name: '禁用', path: '/off', disabled: true }],
      },
      {
        name: '权限',
        path: '/rights',
        children: [
          user,
          { ...user, path: '/role', show: false },
          { ...user, path: '/no-access' },
          user,
        ],
      },
      { name: '外链', path: 'https://example.com' },
    ];
    const allowed = new Set(['/off', '/role', '/user']);
    expect(workspaceGroups(menus, (path) => allowed.has(path))).toEqual([
      { name: '权限', items: [user] },
    ]);
    allowed.clear();
    expect(workspaceGroups(menus, (path) => allowed.has(path))).toEqual([]);
  });
});
