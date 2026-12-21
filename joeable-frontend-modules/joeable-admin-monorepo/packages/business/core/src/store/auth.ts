import type { ValidationRequestConfig } from '../api/request';
import type { LoginParam } from '../api/system/login/model';

import { onScopeDispose, ref } from 'vue';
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

import { getLoginContext, signIn, signOut } from '../api/system/login';
import { getAvatar } from '../api/system/profile';
import { useApplication } from '../index';
import { $t } from '../locales';
import { authorizedPath, generateAccess, resetRoutes } from '../router/access';

export const useAuthStore = defineStore('auth', () => {
  const access = useAccessStore();
  const users = useUserStore();
  const tabs = useTabbarStore();
  const router = useRouter();
  const application = useApplication();

  const loginLoading = ref(false);
  const contextFailed = ref(false);
  const permissionRevision = ref(0);
  let pending: Promise<boolean> | undefined;
  const avatarFileId = ref<null | string>(null);
  const avatarFailed = ref(false);
  let avatarUrl: string | undefined;
  let avatarRequest: AbortController | undefined;
  let profileRevision = 0;

  function releaseAvatar() {
    avatarRequest?.abort();
    avatarRequest = undefined;
    if (avatarUrl) URL.revokeObjectURL(avatarUrl);
    avatarUrl = undefined;
  }

  onScopeDispose(releaseAvatar);

  async function loadAvatar(fileId: null | string) {
    if (fileId === avatarFileId.value && (avatarRequest || avatarUrl)) return;
    releaseAvatar();
    avatarFailed.value = false;
    avatarFileId.value = fileId;
    if (!users.userInfo) return;
    users.userInfo.avatar = preferences.app.defaultAvatar;
    const token = access.accessToken;
    if (!token || !fileId) return;
    const controller = new AbortController();
    avatarRequest = controller;
    const isCurrent = () =>
      !controller.signal.aborted && token === access.accessToken;
    let pendingUrl: string | undefined;
    try {
      const image = await getAvatar(controller.signal);
      if (!isCurrent() || !users.userInfo) return;
      if (!image.type.startsWith('image/') || image.size === 0) {
        avatarFailed.value = true;
        return;
      }
      // 图片损坏时保留默认头像，解码期间也可能发生账号切换或头像重置。
      pendingUrl = URL.createObjectURL(image);
      const preview = new Image();
      preview.src = pendingUrl;
      await preview.decode();
      if (!isCurrent() || !users.userInfo) return;
      avatarUrl = pendingUrl;
      users.userInfo.avatar = avatarUrl;
    } catch {
      if (isCurrent()) avatarFailed.value = true;
    } finally {
      if (pendingUrl && pendingUrl !== avatarUrl)
        URL.revokeObjectURL(pendingUrl);
      if (avatarRequest === controller) avatarRequest = undefined;
    }
  }

  function onAvatarFileDeleted(fileId: string) {
    if (avatarFileId.value !== fileId) return;
    profileRevision++;
    void loadAvatar(null);
  }

  function updateProfile(name: string, fileId: null | string) {
    if (!users.userInfo) return;
    profileRevision++;
    users.userInfo.realName = name;
    users.userInfo.sysUserName = name;
    void loadAvatar(fileId);
  }

  async function loadContext(token: string) {
    const revision = profileRevision;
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
    const result = await generateAccess(router, context, application);
    if (access.accessToken !== token) return false;

    // 个人中心保存后，忽略较早发起的权限刷新携带的旧姓名和头像。
    const name =
      revision === profileRevision
        ? identity.sysUserName
        : (users.userInfo?.realName ?? identity.sysUserName);
    if (users.userInfo?.userId !== identity.sysUserId) releaseAvatar();
    users.setUserInfo({
      ...identity,
      avatar: avatarUrl || preferences.app.defaultAvatar,
      realName: name,
      roles: [identity.sysRoleCode],
      sysUserName: name,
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
    tabs.tabs = tabs.tabs.flatMap((tab) => {
      if (!tab.name) return [];
      const route = router.resolve(tab.fullPath || tab.path);
      if (route.name !== tab.name) return [];
      // 已打开的页签保存了旧的路由快照。清空图标时也要同步，不能沿用父目录图标。
      const icon = route.matched.at(-1)?.meta.icon;
      return [{ ...tab, meta: { ...tab.meta, icon } }];
    });
    tabs.visitHistory.clear();
    tabs.cachedRoutes.clear();
    await tabs.updateCacheTabs();
    if (access.accessToken !== token) return false;
    // v-access 在挂载时判断权限，权限码变化后需要重新挂载。
    if (permissionsChanged) permissionRevision.value++;
    access.setIsAccessChecked(true);
    contextFailed.value = false;
    if (revision === profileRevision) void loadAvatar(context.avatarFileId);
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
        message.warning($t('account.login.logoutUnconfirmed'));
    } finally {
      if (token === access.accessToken) {
        clearSession();
        await router.replace(LOGIN_PATH);
      }
    }
  }

  function $reset() {
    releaseAvatar();
    avatarFileId.value = null;
    avatarFailed.value = false;
    profileRevision++;
    pending = undefined;
    loginLoading.value = false;
    contextFailed.value = false;
    permissionRevision.value = 0;
  }

  return {
    $reset,
    authLogin,
    avatarFailed,
    avatarFileId,
    contextFailed,
    enter,
    expire,
    initialize,
    loadAvatar,
    loginLoading,
    logout,
    onAvatarFileDeleted,
    permissionRevision,
    updateProfile,
  };
});
