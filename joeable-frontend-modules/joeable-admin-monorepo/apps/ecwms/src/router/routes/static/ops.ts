import type { RouteRecordRaw } from 'vue-router';

import { $t } from '#/locales';

export default {
  name: 'SuperAdminOps',
  path: '/ops',
  redirect: '/ops/sys-res',
  meta: {
    authority: ['ADMINISTRATOR'],
    icon: 'lucide:shield-check',
    title: $t('resource.ops'),
  },
  children: [
    {
      name: 'SysRes',
      path: 'sys-res',
      component: () => import('#/views/rights/sys-res/index.vue'),
      meta: {
        authority: ['ADMINISTRATOR'],
        fullPathKey: false,
        icon: 'lucide:network',
        title: $t('resource.title'),
      },
    },
    {
      name: 'SysDict',
      path: 'sys-dict',
      component: () => import('#/views/basedata/sys-dict/index.vue'),
      meta: {
        authority: ['ADMINISTRATOR'],
        fullPathKey: false,
        icon: 'lucide:book-open',
        title: $t('dict.title'),
      },
    },
  ],
} satisfies RouteRecordRaw;
