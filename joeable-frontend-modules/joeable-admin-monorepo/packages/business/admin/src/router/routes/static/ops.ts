import type { RouteRecordRaw } from 'vue-router';

import { $t } from '@joeable/core/locales';
import { ADMINISTRATOR_ROLE_CODE } from '@joeable/core/utils/hierarchy';

export default {
  name: 'SuperAdminOps',
  path: '/ops',
  redirect: '/ops/sys-res',
  meta: {
    authority: [ADMINISTRATOR_ROLE_CODE],
    icon: 'lucide:shield-check',
    title: $t('admin.sysRes.ops'),
  },
  children: [
    {
      name: 'SysRes',
      path: 'sys-res',
      component: () => import('../../../views/rights/sys-res/index.vue'),
      meta: {
        authority: [ADMINISTRATOR_ROLE_CODE],
        fullPathKey: false,
        icon: 'lucide:network',
        title: $t('admin.sysRes.title'),
      },
    },
    {
      name: 'SysDict',
      path: 'sys-dict',
      component: () => import('../../../views/basedata/sys-dict/index.vue'),
      meta: {
        authority: [ADMINISTRATOR_ROLE_CODE],
        fullPathKey: false,
        icon: 'lucide:book-open',
        title: $t('admin.sysDict.title'),
      },
    },
  ],
} satisfies RouteRecordRaw;
