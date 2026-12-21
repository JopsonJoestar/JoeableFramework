import type { Application } from './index';

import { createApp, watch, watchEffect } from 'vue';

import { registerAccessDirective } from '@vben/access';
import { registerLoadingDirective } from '@vben/common-ui/es/loading';
import { preferences } from '@vben/preferences';
import { initStores, useAccessStore } from '@vben/stores';
import '@vben/styles';
import '@vben/styles/antdv-next';

import { joeDictKey } from '@joeable/ui';
import { useTitle } from '@vueuse/core';

import { initComponentAdapter } from './adapter/component';
import { initSetupVbenForm } from './adapter/form';
import { getSysDictOptions } from './api/basedata/sys-dict';
import App from './app.vue';
import { applicationKey } from './index';
import { $t, setupI18n } from './locales';
import { router } from './router';
import { createSysDictSource } from './services/sys-dict-source';

import './adapter/icons';

async function bootstrap(namespace: string, application: Application) {
  // 初始化组件适配器
  await initComponentAdapter();

  // 初始化表单组件
  await initSetupVbenForm();

  const app = createApp(App);
  app.provide(applicationKey, application);

  // 注册v-loading指令
  registerLoadingDirective(app, {
    loading: 'loading', // 在这里可以自定义指令名称，也可以明确提供false表示不注册这个指令
    spinning: 'spinning',
  });

  // 国际化 i18n 配置
  await setupI18n(app, application.locales);

  // 初始化应用状态
  await initStores(app, { namespace });

  const dictSource = createSysDictSource(getSysDictOptions);
  const access = useAccessStore();
  watch(() => access.accessToken, dictSource.clear, { flush: 'sync' });
  app.provide(joeDictKey, dictSource);

  // 安装权限指令
  registerAccessDirective(app);

  // 初始化 tippy
  const { initTippy } = await import('@vben/common-ui/es/tippy');
  initTippy(app);

  // 配置路由及路由守卫
  app.use(router);

  // 配置Motion插件
  const { MotionPlugin } = await import('@vben/plugins/motion');
  app.use(MotionPlugin);

  // 动态更新标题
  watchEffect(() => {
    if (preferences.app.dynamicTitle) {
      const routeTitle = router.currentRoute.value.meta?.title;
      const pageTitle =
        (routeTitle ? `${$t(routeTitle)} - ` : '') + preferences.app.name;
      useTitle(pageTitle);
    }
  });

  app.mount('#app');
}

export { bootstrap };
