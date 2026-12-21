import type { RouteRecordRaw } from 'vue-router';

import { $t } from '../../../locales';

const routes: RouteRecordRaw[] = [
  {
    name: 'Profile',
    path: '/system/profile',
    component: () => import('../../../views/system/profile/index.vue'),
    meta: {
      hideInMenu: true,
      icon: 'lucide:user-round-pen',
      title: $t('account.profile.title'),
    },
  },
];

export default routes;
