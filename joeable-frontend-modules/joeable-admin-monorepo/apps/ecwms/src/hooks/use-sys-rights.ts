import type { SysRightsDetail } from '#/api/system/login/model';

import { computed } from 'vue';

import { useAccess } from '@vben/access';
import { useUserStore } from '@vben/stores';

export function useSysRights() {
  const users = useUserStore();
  const currentRights = computed(
    () => users.userInfo as null | (SysRightsDetail & typeof users.userInfo),
  );
  const { hasAccessByCodes, hasAccessByRoles } = useAccess();
  const isAdmin = computed(() => hasAccessByRoles(['ADMINISTRATOR']));
  function hasPermission(auth?: string | string[]) {
    return (
      !auth ||
      isAdmin.value ||
      hasAccessByCodes(Array.isArray(auth) ? auth : [auth])
    );
  }
  return { currentRights, isAdmin, hasPermission };
}
