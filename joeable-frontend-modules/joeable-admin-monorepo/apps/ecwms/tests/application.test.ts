import type { ApplicationModule } from '@joeable/core';

import { adminModule } from '@joeable/admin';
import { defineApplication } from '@joeable/core';
import { designerModule } from '@joeable/designer';
import { expect, it } from 'vitest';

import { application } from '../src/application';

it('公共包能单独组装，应用之间隔离页面、资源和语言', () => {
  const admin = defineApplication(application.login, [adminModule]);
  const withDesigner = defineApplication(application.login, [
    adminModule,
    designerModule,
  ]);
  expect(admin.businessViews).toContain('/rights/sys-user/index');
  expect(admin.businessViews).not.toContain('/designer/sys-report/index');
  expect(admin.businessViews).not.toContain('/locin/order/index');
  expect(Object.keys(admin.resources)).toHaveLength(3);
  expect(Object.keys(admin.locales)).not.toContain(
    './locales/langs/zh-CN/designer.json',
  );
  expect(
    withDesigner.businessViews.filter((v) => v.startsWith('/designer/')),
  ).toEqual(['/designer/sys-report/index']);
  expect(withDesigner.routes.map((r) => r.name)).toContain('ReportPreview');
  expect(Object.keys(withDesigner.resources)).toHaveLength(4);
  expect(application.businessViews).toContain('/locin/order/index');
  expect(Object.keys(application.resources)).toHaveLength(12);
  expect(JSON.stringify(admin.resources)).not.toContain('Ecwms:');
});

it.each([
  ['views', '页面路径重复'],
  ['locales', '语言文件重复'],
  ['resources', '资源配置重复'],
] as const)('重复注册 %s 时拒绝覆盖已有模块', (key, message) => {
  const conflict: ApplicationModule = {
    views: {},
    routes: [],
    locales: {},
    resources: {},
    resourceLabels: {},
    [key]: designerModule[key],
  };
  expect(() =>
    defineApplication(application.login, [designerModule, conflict]),
  ).toThrow(message);
});

it('所有网页菜单都能在资源选择器中找到，超管入口和预览运行页保持独立', () => {
  const menus: string[] = [];
  function visit(nodes: unknown[]) {
    for (const node of nodes) {
      if (!node || typeof node !== 'object') throw new Error('资源格式错误');
      if (
        'sysResType' in node &&
        node.sysResType === 'MENU' &&
        'component' in node
      )
        menus.push(String(node.component));
      if ('children' in node && Array.isArray(node.children))
        visit(node.children);
    }
  }
  for (const data of Object.values(application.resources)) {
    if (data.treeCode === 'SYS_RES_WEB_TREE') visit(data.children);
  }
  expect(menus).toContain('/rights/sys-user/index');
  expect(menus).toContain('/designer/sys-report/index');
  expect(menus).toContain('/basedata/sys-file/index');
  expect(
    menus.filter((path) => !application.businessViews.includes(path)),
  ).toEqual([]);
  // 保留历史分析入口，工作台和独立预览只通过本地路由加载。
  expect(new Set(application.businessViews)).toEqual(
    new Set([...menus, '/dashboard/analytics/index']),
  );
  expect(application.businessViews).not.toContain(
    '/designer/sys-report/runtime',
  );
  expect(application.businessViews).not.toContain('/rights/sys-res/index');
  expect(application.businessViews).not.toContain('/basedata/sys-dict/index');
});
