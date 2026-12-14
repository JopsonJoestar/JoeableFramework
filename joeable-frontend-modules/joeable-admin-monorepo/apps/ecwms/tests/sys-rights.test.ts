import { useAccessStore, useUserStore } from '@vben/stores';

import { createPinia, setActivePinia } from 'pinia';
import { describe, expect, it } from 'vitest';

import { useSysRights } from '../src/hooks/use-sys-rights';

describe('当前身份权限', () => {
  it('跟随身份和权限码变化，普通角色按任一匹配的权限码判断', () => {
    setActivePinia(createPinia());
    const users = useUserStore();
    const access = useAccessStore();
    const { currentRights, isAdmin, hasPermission } = useSysRights();
    const read = 'Admin:Rights:SysUser:Page';
    const create = 'Admin:Rights:SysUser:Create';

    users.setUserInfo({
      avatar: '',
      realName: '测试用户',
      roles: ['ADMINISTRATOR'],
      sysOrgId: 'org-1',
      userId: '1',
      username: 'tester',
    });
    expect(currentRights.value?.sysOrgId).toBe('org-1');
    expect(isAdmin.value).toBe(true);
    expect(hasPermission(create)).toBe(true);

    users.setUserRoles(['STAFF']);
    access.setAccessCodes([read]);
    expect(isAdmin.value).toBe(false);
    expect(hasPermission()).toBe(true);
    expect(hasPermission(create)).toBe(false);
    expect(hasPermission([create, read])).toBe(true);
    access.setAccessCodes([]);
    expect(hasPermission(read)).toBe(false);
    users.setUserInfo(null);
    expect(currentRights.value).toBeNull();
  });
});
