import type { RouteRecordRaw } from 'vue-router';

import { $t } from '@joeable/core/locales';

const routes: RouteRecordRaw[] = [
  {
    meta: {
      icon: 'lucide:layout-dashboard',
      order: -1,
      title: $t('ecwms.workspace.overview'),
    },
    name: 'Dashboard',
    path: '/dashboard',
    redirect: '/dashboard/workspace',
    children: [
      {
        name: 'Workspace',
        path: 'workspace',
        component: () => import('#/views/dashboard/workspace/index.vue'),
        meta: {
          affixTab: true,
          icon: 'lucide:panels-top-left',
          title: $t('ecwms.workspace.title'),
        },
      },
    ],
  },
];

export default routes;
