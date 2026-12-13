import type { SysRightsDetail } from '#/api/system/login/model';

import { computed } from 'vue';

import { useAccess } from '@vben/access';
import { useUserStore } from '@vben/stores';

export function useRightsAccess() {
  const users = useUserStore();
  const loginUser = computed(
    () => users.userInfo as null | (SysRightsDetail & typeof users.userInfo),
  );
  const { hasAccessByCodes, hasAccessByRoles } = useAccess();
  const admin = computed(() => hasAccessByRoles(['ADMINISTRATOR']));
  function hasPermission(auth?: string | string[]) {
    return (
      !auth ||
      admin.value ||
      hasAccessByCodes(Array.isArray(auth) ? auth : [auth])
    );
  }
  return { loginUser, admin, hasPermission };
}
