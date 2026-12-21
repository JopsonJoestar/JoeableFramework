import type { RouteRecordRaw } from 'vue-router';

import { $t } from '@joeable/core/locales';

const reportRuntimeRoute: RouteRecordRaw = {
  name: 'ReportPreview',
  path: '/designer/report-preview',
  component: () => import('../../../views/designer/sys-report/runtime.vue'),
  meta: {
    title: $t('designer.runtime'),
    noBasicLayout: true,
    hideInMenu: true,
    hideInTab: true,
    hideInBreadcrumb: true,
  },
};

export default [reportRuntimeRoute];
