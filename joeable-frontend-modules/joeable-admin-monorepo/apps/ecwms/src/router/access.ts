import type { Router } from 'vue-router';

import type { ComponentRecordType } from '@vben/types';

import type { LoginContextResult } from '#/api/system/login/model';

import { generateAccessible } from '@vben/access';
import { preferences } from '@vben/preferences';
import { cloneDeep, resetStaticRoutes } from '@vben/utils';

import { BasicLayout } from '#/layouts';

import { toMenuRoutes } from './menu';
import { accessRoutes, coreRouteNames, routes } from './routes';

const pageMap: ComponentRecordType = import.meta.glob([
  '../views/**/*.vue',
  '!../views/system/**',
  '!../views/**/components/**',
  '!../views/rights/sys-res/**',
  '!../views/basedata/sys-dict/**',
]);

export const businessViews = Object.keys(pageMap).map((file) =>
  file.slice('../views'.length, -'.vue'.length),
);

businessViews.sort();

export function resetRoutes(router: Router) {
  resetStaticRoutes(router, routes);
  // generateAccessible 会修改根路由的 children，重新注册干净的根布局。
  const root = routes.find((route) => route.name === 'Root');
  if (root) router.addRoute(cloneDeep(root));
}

export function generateAccess(router: Router, context: LoginContextResult) {
  const reserved = new Set([
    ...coreRouteNames.map(String),
    'Dashboard',
    'FallbackNotFound',
    'Profile',
    'SuperAdminOps',
    'SysDict',
    'SysRes',
    'Workspace',
  ]);
  const menus = toMenuRoutes(context.menus, pageMap, reserved);
  return generateAccessible(preferences.app.accessMode, {
    fetchMenuListAsync: async () => menus,
    forbiddenComponent: () => import('#/views/system/fallback/forbidden.vue'),
    layoutMap: { BasicLayout },
    pageMap,
    roles: [context.currentRights.sysRoleCode],
    router,
    routes: accessRoutes,
  });
}

export function authorizedPath(router: Router, target: unknown) {
  if (
    typeof target === 'string' &&
    /^\/(?!\/)/.test(target) &&
    !target.includes('\\')
  ) {
    const route = router.resolve(target);
    if (
      route.name &&
      route.name !== 'FallbackNotFound' &&
      !coreRouteNames.includes(route.name)
    ) {
      return route.fullPath;
    }
  }
  return preferences.app.defaultHomePath;
}
