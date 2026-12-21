import type { Router } from 'vue-router';

import { LOGIN_PATH } from '@vben/constants';
import { preferences } from '@vben/preferences';
import { useAccessStore } from '@vben/stores';
import { startProgress, stopProgress } from '@vben/utils';

import { useAuthStore } from '../store';
import { authorizedPath } from './access';

/**
 * 通用守卫配置
 * @param router
 */
function setupCommonGuard(router: Router) {
  // 记录已经加载的页面
  const loadedPaths = new Set<string>();

  router.beforeEach((to) => {
    to.meta.loaded = loadedPaths.has(to.path);

    // 页面加载进度条
    if (!to.meta.loaded && preferences.transition.progress) {
      void startProgress();
    }
    return true;
  });

  router.afterEach((to) => {
    // 记录页面是否加载,如果已经加载，后续的页面切换动画等效果不在重复执行

    loadedPaths.add(to.path);

    // 关闭页面加载进度条
    if (preferences.transition.progress) {
      void stopProgress();
    }
  });
}

/**
 * 权限访问守卫配置
 * @param router
 */
function setupAccessGuard(router: Router) {
  router.beforeEach(async (to) => {
    const access = useAccessStore();
    const auth = useAuthStore();
    const login = to.path === LOGIN_PATH;
    const loginRoute = {
      path: LOGIN_PATH,
      query:
        to.fullPath === preferences.app.defaultHomePath
          ? {}
          : { redirect: to.fullPath },
      replace: true,
    };

    if (!access.accessToken) return login || loginRoute;
    if (login && auth.contextFailed) return true;

    if (!access.isAccessChecked) {
      if (!(await auth.initialize())) return login || loginRoute;
      // 初次打开授权页面时，原始匹配可能是 404，需要在注册路由后重新解析。
      const target = authorizedPath(
        router,
        login ? to.query.redirect : to.fullPath,
      );
      return { ...router.resolve(target), replace: true };
    }
    if (login) return authorizedPath(router, to.query.redirect);
    return true;
  });
}

/**
 * 项目守卫配置
 * @param router
 */
function createRouterGuard(router: Router) {
  /** 通用 */
  setupCommonGuard(router);
  /** 权限访问 */
  setupAccessGuard(router);
}

export { createRouterGuard };
