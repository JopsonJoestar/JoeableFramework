import type { ApplicationModule, ResourceImport } from '@joeable/core';

import ops from './router/routes/static/ops';

export const adminModule = {
  views: import.meta.glob([
    './views/**/*.vue',
    '!./views/**/components/**',
    '!./views/rights/sys-res/**',
    '!./views/basedata/sys-dict/**',
  ]),
  routes: [ops],
  locales: import.meta.glob('./locales/langs/**/*.json'),
  resources: import.meta.glob<ResourceImport>('./resources/*.json', {
    eager: true,
    import: 'default',
  }),
  resourceLabels: {
    'basedata.json': 'admin.sysRes.importGroups.baseData',
    'logging.json': 'admin.sysRes.importGroups.logging',
    'rights.json': 'admin.sysRes.importGroups.rights',
  },
} satisfies ApplicationModule;
