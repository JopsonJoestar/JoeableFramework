import { useAccessStore, useUserStore } from '@vben/stores';

import { createPinia, setActivePinia } from 'pinia';
import { describe, expect, it } from 'vitest';

import { useSysRights } from '../src/hooks/use-sys-rights';

describe('当前身份权限', () => {
  it('总组织与账号管理资格缺一不可，不能修改本人', () => {
    setActivePinia(createPinia());
    const users = useUserStore();
    const access = useAccessStore();
    const { canManageAccounts, canModifyAccount, hasPermission } =
      useSysRights();
    const account = {
      avatar: '',
      realName: '用户',
      roles: ['001001'],
      sysUserId: 'Ab',
      sysOrgCode: '001001',
      userId: 'Ab',
      username: 'user',
    };
    users.setUserInfo(account);
    access.setAccessCodes(['Admin:Rights:SysUser:ManageAll']);
    expect(canManageAccounts.value).toBe(false);
    users.setUserInfo({ ...account, sysOrgCode: '001' });
    expect(canManageAccounts.value).toBe(true);
    expect(canModifyAccount('aB')).toBe(false);
    expect(canModifyAccount('other')).toBe(true);
    expect(hasPermission('Admin:Rights:SysUser:Delete')).toBe(false);
    access.setAccessCodes([]);
    expect(canManageAccounts.value).toBe(false);
  });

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
      roles: ['001'],
      sysOrgId: 'org-1',
      userId: '1',
      username: 'tester',
    });
    expect(currentRights.value?.sysOrgId).toBe('org-1');
    expect(isAdmin.value).toBe(true);
    expect(hasPermission(create)).toBe(true);

    users.setUserRoles(['ADMINISTRATOR']);
    expect(isAdmin.value).toBe(false);
    users.setUserRoles(['001001']);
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
