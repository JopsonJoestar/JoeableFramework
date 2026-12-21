import type { ResourceImport } from '@joeable/core';

import { mergeRouteModules } from '@vben/utils';

import { adminModule } from '@joeable/admin';
import adminBase from '@joeable/admin/resources/basedata.json';
import { defineApplication } from '@joeable/core';
import { designerModule } from '@joeable/designer';

import warehouse from './assets/login/warehouse.webp';
import warehouseBase from './resources/basedata.json';

// 两组菜单共用 BaseData 根节点，保持原导入分组和子项次序。
export const basedata = {
  ...warehouseBase,
  children: warehouseBase.children.map((group) => ({
    ...group,
    children: [
      ...group.children,
      ...adminBase.children
        .filter((item) => item.routeName === group.routeName)
        .flatMap((item) => item.children),
    ],
  })),
};

export const application = defineApplication(
  {
    title: 'ecwms.app.name',
    formTitle: 'ecwms.app.loginTitle',
    description: 'ecwms.app.description',
    image: warehouse,
  },
  [
    {
      ...adminModule,
      resources: {
        ...adminModule.resources,
        './resources/basedata.json': basedata,
      },
    },
    designerModule,
    {
      // 保留已导入的菜单组件路径，物理目录与接口对象对应。
      views: {
        ...import.meta.glob([
          './views/*/*/index.vue',
          '!./views/*/shared/**',
          '!./views/dashboard/workspace/**',
          '!./views/locout/job-wave/**',
          '!./views/locout/job-review/**',
        ]),
        './views/locout/wave/index.vue': () =>
          import('./views/locout/job-wave/index.vue'),
        './views/locout/review/index.vue': () =>
          import('./views/locout/job-review/index.vue'),
      },
      routes: mergeRouteModules(
        import.meta.glob('./router/routes/modules/**/*.ts', { eager: true }),
      ),
      locales: import.meta.glob('./locales/langs/**/*.json'),
      resources: import.meta.glob<ResourceImport>(
        ['./resources/**/*.json', '!./resources/basedata.json'],
        { eager: true, import: 'default' },
      ),
      resourceLabels: {
        'rule.json': 'rule.title',
        'cost.json': 'stock.cost',
        'locout.json': 'stock.outbound',
        'locner.json': 'stock.internal',
        'locin.json': 'stock.inbound',
        'pda.json': 'stock.handheld',
        'analysis.json': 'analysis.title',
        'stock.json': 'stock.title',
      },
    },
  ],
);
