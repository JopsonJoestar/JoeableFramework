import type { InjectionKey } from 'vue';
import type { RouteRecordRaw } from 'vue-router';

import type { ComponentRecordType } from '@vben/types';

import { inject } from 'vue';

export const ImportStatus = {
  CREATE: 'CREATE',
  UPDATE: 'UPDATE',
  SKIP: 'SKIP',
  CONFLICT: 'CONFLICT',
  RESTRICTED: 'RESTRICTED',
} as const;
export type ImportStatusCode = (typeof ImportStatus)[keyof typeof ImportStatus];

export interface ResourceImport {
  treeCode: string;
  children: unknown[];
}

export interface ApplicationModule {
  views: ComponentRecordType;
  routes: RouteRecordRaw[];
  locales: Record<string, () => Promise<unknown>>;
  resources: Record<string, ResourceImport>;
  resourceLabels: Record<string, string>;
}

// 路由和资源编辑器共用同一份可公开访问的页面清单。
export function defineApplication(
  login: {
    title: string;
    formTitle: string;
    description: string;
    image: string;
  },
  modules: ApplicationModule[],
) {
  const pageMap: ComponentRecordType = {};
  const routes: RouteRecordRaw[] = [];
  const locales = import.meta.glob('./locales/langs/**/*.json');
  const resources: Record<string, ResourceImport> = {};
  const resourceLabels: Record<string, string> = {};

  for (const mod of modules) {
    for (const [file, load] of Object.entries(mod.views)) {
      const key = file.replace(/^\.\/views\//, '../views/');
      if (Object.hasOwn(pageMap, key)) throw new Error(`页面路径重复 ${key}`);
      pageMap[key] = load;
    }
    routes.push(...mod.routes);
    for (const key of Object.keys(mod.locales)) {
      if (Object.hasOwn(locales, key)) throw new Error(`语言文件重复 ${key}`);
    }
    Object.assign(locales, mod.locales);
    for (const key of Object.keys(mod.resources)) {
      if (Object.hasOwn(resources, key)) throw new Error(`资源配置重复 ${key}`);
    }
    Object.assign(resources, mod.resources);
    Object.assign(resourceLabels, mod.resourceLabels);
  }

  const businessViews = Object.keys(pageMap)
    .map((file) => file.slice('../views'.length, -'.vue'.length))
    .toSorted();

  return {
    businessViews,
    locales,
    login,
    pageMap,
    resourceLabels,
    resources,
    routes,
  };
}

export type Application = ReturnType<typeof defineApplication>;
export const applicationKey: InjectionKey<Application> = Symbol(
  'joeable-application',
);

export function useApplication() {
  const application = inject(applicationKey);
  if (!application) throw new Error('未注册 Joeable 应用');
  return application;
}
