import type { SysRightsDetail } from '../api/system/login/model';

import { computed } from 'vue';

import { useAccess } from '@vben/access';
import { useUserStore } from '@vben/stores';

import { ADMINISTRATOR_ROLE_CODE, ROOT_ORG_CODE } from '../utils/hierarchy';

export function useSysRights() {
  const users = useUserStore();
  const currentRights = computed(
    () => users.userInfo as null | (SysRightsDetail & typeof users.userInfo),
  );
  const { hasAccessByCodes, hasAccessByRoles } = useAccess();
  const isAdmin = computed(() => hasAccessByRoles([ADMINISTRATOR_ROLE_CODE]));
  function hasPermission(auth?: string | string[]) {
    return (
      !auth ||
      isAdmin.value ||
      hasAccessByCodes(Array.isArray(auth) ? auth : [auth])
    );
  }
  const canManageAccounts = computed(
    () =>
      isAdmin.value ||
      (currentRights.value?.sysOrgCode === ROOT_ORG_CODE &&
        hasPermission('Admin:Rights:SysUser:ManageAll')),
  );
  function canModifyAccount(userId: string) {
    const currentId = currentRights.value?.sysUserId;
    return (
      canManageAccounts.value &&
      !!currentId &&
      currentId.toLowerCase() !== userId.toLowerCase()
    );
  }
  return {
    currentRights,
    isAdmin,
    hasPermission,
    canManageAccounts,
    canModifyAccount,
  };
}
