import { traverseTreeValues } from '@vben/utils';

import { coreRoutes, fallbackNotFoundRoute } from './core';

export const routes = [...coreRoutes, fallbackNotFoundRoute];
export const coreRouteNames = traverseTreeValues(
  coreRoutes,
  (route) => route.name,
);
