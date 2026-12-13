import type { ValidationRequestConfig } from '#/api/request';
import type { LoginParam } from '#/api/system/login/model';

import { ref } from 'vue';
import { useRouter } from 'vue-router';

import { LOGIN_PATH } from '@vben/constants';
import { preferences } from '@vben/preferences';
import {
  resetAllStores,
  useAccessStore,
  useTabbarStore,
  useUserStore,
} from '@vben/stores';

import { message } from 'antdv-next';
import { defineStore } from 'pinia';

import { getLoginContext, signIn, signOut } from '#/api/system/login';
import { $t } from '#/locales';
import { authorizedPath, generateAccess, resetRoutes } from '#/router/access';

export const useAuthStore = defineStore('auth', () => {
  const access = useAccessStore();
  const users = useUserStore();
  const tabs = useTabbarStore();
  const router = useRouter();

  const loginLoading = ref(false);
  const contextFailed = ref(false);
  const permissionRevision = ref(0);
  let pending: Promise<boolean> | undefined;

  async function loadContext(token: string) {
    const context = await getLoginContext();
    if (access.accessToken !== token) return false;

    const identity = context.currentRights;
    const refreshing = access.isAccessChecked;
    const previous = new Set(access.accessCodes);
    const permissionsChanged =
      refreshing &&
      (previous.size !== context.permissions.length ||
        context.permissions.some((code) => !previous.has(code)));
    if (refreshing) resetRoutes(router);
    const result = await generateAccess(router, context);
    if (access.accessToken !== token) return false;

    users.setUserInfo({
      ...identity,
      avatar: preferences.app.defaultAvatar,
      realName: identity.sysUserName,
      roles: [identity.sysRoleCode],
      userId: identity.sysUserId,
      username: identity.sysUserCode,
    });
    access.setAccessCodes(context.permissions);
    access.setAccessMenus(result.accessibleMenus);
    access.setAccessRoutes(result.accessibleRoutes);
    if (refreshing) {
      const current = router.currentRoute.value;
      const target = authorizedPath(router, current.fullPath);
      if (target !== current.fullPath) await router.replace(target);
      if (access.accessToken !== token) return false;
    }
    // 先离开已撤权页面，否则重新挂载的页签栏会再次记录旧地址。
    tabs.tabs = tabs.tabs.filter(
      (tab) =>
        tab.name && router.resolve(tab.fullPath || tab.path).name === tab.name,
    );
    tabs.visitHistory.clear();
    tabs.cachedRoutes.clear();
    await tabs.updateCacheTabs();
    if (access.accessToken !== token) return false;
    // v-access 在挂载时判断权限，权限码变化后需要重新挂载。
    if (permissionsChanged) permissionRevision.value++;
    access.setIsAccessChecked(true);
    contextFailed.value = false;
    return true;
  }

  function initialize() {
    const token = access.accessToken;
    if (!token) return Promise.resolve(false);
    if (!pending) {
      if (!access.isAccessChecked) access.setAccessCodes([]);
      pending = loadContext(token)
        .catch(() => {
          if (access.accessToken === token) contextFailed.value = true;
          return false;
        })
        .finally(() => {
          if (access.accessToken === token) pending = undefined;
        });
    }
    return pending;
  }

  async function enter() {
    const redirect = router.currentRoute.value.query.redirect;
    if (await initialize()) {
      await router.replace(authorizedPath(router, redirect));
    }
  }

  async function authLogin(
    param: LoginParam,
    config?: ValidationRequestConfig,
  ) {
    if (loginLoading.value) return undefined;
    loginLoading.value = true;
    try {
      const result = await signIn(param, config);
      if (result.status === 'SELECT_RIGHTS') return result;
      access.setAccessToken(result.accessToken);
      await enter();
      return undefined;
    } finally {
      loginLoading.value = false;
    }
  }

  function clearSession() {
    resetAllStores();
    resetRoutes(router);
  }

  async function expire() {
    const current = router.currentRoute.value;
    const checked = access.isAccessChecked;
    clearSession();
    if (checked && current.path !== LOGIN_PATH) {
      await router.replace({
        path: LOGIN_PATH,
        query: { redirect: current.fullPath },
      });
    }
  }

  async function logout() {
    const token = access.accessToken;
    try {
      if (token) await signOut();
    } catch {
      if (token === access.accessToken)
        message.warning($t('login.logoutUnconfirmed'));
    } finally {
      if (token === access.accessToken) {
        clearSession();
        await router.replace(LOGIN_PATH);
      }
    }
  }

  function $reset() {
    pending = undefined;
    loginLoading.value = false;
    contextFailed.value = false;
    permissionRevision.value = 0;
  }

  return {
    $reset,
    authLogin,
    contextFailed,
    enter,
    expire,
    initialize,
    loginLoading,
    logout,
    permissionRevision,
  };
});
