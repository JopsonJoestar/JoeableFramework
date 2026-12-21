import { initPreferences, updatePreferences } from '@vben/preferences';
import { unmountGlobalLoading } from '@vben/utils';

import { brandPreferences, overridesPreferences } from './preferences';

/**
 * 应用初始化完成之后再进行页面加载渲染
 */
async function initApplication() {
  // name用于指定项目唯一标识
  // 用于区分不同项目的偏好设置以及存储数据的key前缀以及其他一些需要隔离的数据
  const env = import.meta.env.PROD ? 'prod' : 'dev';
  const appVersion = import.meta.env.VITE_APP_VERSION;
  const namespace = `${import.meta.env.VITE_APP_NAMESPACE}-${appVersion}-${env}`;

  // app偏好设置初始化
  await initPreferences({
    namespace,
    overrides: overridesPreferences,
  });
  // 历史缓存优先于默认配置，挂载前只同步应用的品牌图片。
  updatePreferences(brandPreferences);

  // 初始化偏好后再加载业务模块和路由
  const [{ bootstrap }, { application }] = await Promise.all([
    import('@joeable/core/bootstrap'),
    import('./application'),
    import('./services/warehouse-revision'),
  ]);
  await bootstrap(namespace, application);

  // 移除并销毁loading
  unmountGlobalLoading();
}

void initApplication();
