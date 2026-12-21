import type { ApplicationModule, ResourceImport } from '@joeable/core';

import reportPreview from './router/routes/modules/report-preview';

export const designerModule = {
  views: import.meta.glob('./views/designer/sys-report/index.vue'),
  routes: reportPreview,
  locales: import.meta.glob('./locales/langs/**/*.json'),
  resources: import.meta.glob<ResourceImport>('./resources/*.json', {
    eager: true,
    import: 'default',
  }),
  resourceLabels: { 'designer.json': 'designer.area' },
} satisfies ApplicationModule;
