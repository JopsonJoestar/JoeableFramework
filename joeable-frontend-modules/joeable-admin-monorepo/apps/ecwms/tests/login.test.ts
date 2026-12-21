import type { ValidationRequestConfig } from '@joeable/core/api/request';
import type {
  LoginContextResult,
  SysResMenu,
} from '@joeable/core/api/system/login/model';

import type { InternalAxiosRequestConfig } from '@vben/request';

import { createApp } from 'vue';
import { createMemoryHistory, createRouter } from 'vue-router';

import { useAccessStore, useTabbarStore, useUserStore } from '@vben/stores';

import { syncSysDicts } from '@joeable/admin/api/basedata/sys-dict';
import { applicationKey } from '@joeable/core';
import { requestClient } from '@joeable/core/api/request';
import { authorizedPath, resetRoutes } from '@joeable/core/router/access';
import { toMenuRoutes } from '@joeable/core/router/menu';
import { useAuthStore } from '@joeable/core/store';
import { message } from 'antdv-next';
import { createPinia, setActivePinia } from 'pinia';
import { beforeEach, describe, expect, it, vi } from 'vitest';

import BasicLayout from '../../../packages/business/core/src/layouts/basic.vue';
import { application } from '../src/application';
import { warehouseRevision } from '../src/services/warehouse-revision';

vi.mock('../src/views/dashboard/workspace/index.vue', () => ({ default: {} }));
vi.mock('../src/views/dashboard/analytics/index.vue', () => ({ default: {} }));
vi.mock(
  '../../../packages/business/admin/src/views/basedata/sys-dict/index.vue',
  () => ({ default: {} }),
);
vi.mock(
  '../../../packages/business/admin/src/views/rights/sys-res/index.vue',
  () => ({ default: {} }),
);
vi.mock('@vben/hooks', () => ({
  useAppConfig: () => ({ apiURL: '/api' }),
  useWatermark: () => ({ destroyWatermark: vi.fn() }),
}));
vi.mock('@vben/preferences', () => ({
  usePreferences: () => ({ isDark: false }),
  preferences: {
    app: {
      watermark: false,
      accessMode: 'mixed',
      defaultAvatar: '/default-avatar.png',
      defaultHomePath: '/dashboard/workspace',
    },
  },
}));
vi.mock('@vben/locales', () => ({
  $t: (key: string) => key,
  i18n: { global: { locale: { value: 'zh-CN' } } },
}));
vi.mock('antdv-next', () => ({
  message: { error: vi.fn(), warning: vi.fn() },
}));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
vi.mock('vue-router', async (original) => ({
  ...(await original<typeof import('vue-router')>()),
  useRouter: () => router,
}));
vi.mock('@vben/layouts', () => ({
  BasicLayout: 'section',
  LockScreen: 'div',
  UserDropdown: 'div',
}));
vi.mock('@vben/stores', async (original) => ({
  ...(await original<typeof import('@vben/stores')>()),
  resetAllStores() {
    useAccessStore().$reset();
    useUserStore().$reset();
    useTabbarStore().$reset();
    useAuthStore().$reset();
  },
}));

const router = createRouter({
  history: createMemoryHistory(),
  routes: [
    { children: [], component: {}, name: 'Root', path: '/' },
    { component: {}, name: 'Login', path: '/auth/login' },
    { component: {}, name: 'FallbackNotFound', path: '/:path(.*)*' },
  ],
});

const { businessViews } = application;
function setupPinia() {
  const pinia = createPinia();
  createApp({}).provide(applicationKey, application).use(pinia);
  setActivePinia(pinia);
}

const page: SysResMenu = {
  children: [],
  component: '/dashboard/analytics/index',
  routeMeta: { icon: 'lucide:box' },
  routeName: 'Stock',
  routePath: '/stock',
  sysResId: 'stock',
  sysResName: '库存',
  sysResType: 'MENU',
};

const context: LoginContextResult = {
  avatarFileId: null,
  currentRights: {
    sysOrgCode: 'SZ',
    sysOrgId: '1',
    sysOrgName: '深圳仓库',
    sysRightsId: 'r',
    sysRoleCode: '001001',
    sysRoleId: '2',
    sysRoleName: '仓管员',
    sysUserCode: 'tester',
    sysUserId: '3',
    sysUserName: '测试',
  },
  menus: [page],
  permissions: ['Admin:Rights:SysUser:Page'],
};

function failure(
  config: InternalAxiosRequestConfig,
  code: number,
  data: unknown = null,
) {
  return {
    config,
    status: 200,
    statusText: 'OK',
    headers: {},
    data: { code, message: '顶层提示', data },
  };
}

describe('登录与路由', () => {
  beforeEach(async () => {
    setupPinia();
    vi.mocked(message.error).mockClear();
    resetRoutes(router);
    await router.replace('/auth/login');
  });

  it('业务页面选择包含权限、文件和日志入口，排除内部组件和超管页面', () => {
    expect(businessViews).toEqual(
      expect.arrayContaining([
        '/basedata/sys-file/index',
        '/logging/sys-log/index',
        '/logging/sys-login-log/index',
        '/rights/sys-org/index',
        '/rights/sys-role/index',
        '/rights/sys-user/index',
      ]),
    );
    expect(
      businessViews.some(
        (path) =>
          path.includes('/components/') ||
          path.startsWith('/system/') ||
          path.startsWith('/rights/sys-res/') ||
          path.startsWith('/basedata/sys-dict/'),
      ),
    ).toBe(false);
  });

  it('只有当前会话的仓储业务写入成功才通知工作台刷新', async () => {
    const initial = warehouseRevision.value;
    const access = useAccessStore();
    access.setAccessToken('current');
    requestClient.instance.defaults.adapter = async (config) =>
      failure(config, 0, null);
    await requestClient.get('/locin/order/page');
    await requestClient.post('/rights/sys-user/create');
    expect(warehouseRevision.value).toBe(initial);
    await requestClient.post('/locin/order/audit');
    expect(warehouseRevision.value).toBe(initial + 1);
    requestClient.instance.defaults.adapter = async (config) =>
      failure(config, 4000, null);
    await expect(
      requestClient.post('/locin/order/audit'),
    ).rejects.toBeDefined();
    requestClient.instance.defaults.adapter = async (config) => {
      access.setAccessToken('next');
      return failure(config, 0, null);
    };
    await expect(
      requestClient.post('/locin/order/audit'),
    ).rejects.toBeDefined();
    expect(warehouseRevision.value).toBe(initial + 1);
  });

  it('个人中心对普通身份开放，头像只带登录头读取，刷新复用并在退出时释放', async () => {
    const auth = useAuthStore();
    const access = useAccessStore();
    const users = useUserStore();
    access.setAccessToken('mine');
    const avatars: string[] = [];
    const decode = vi.spyOn(Image.prototype, 'decode').mockResolvedValue();
    const create = vi
      .spyOn(URL, 'createObjectURL')
      .mockReturnValue('blob:avatar');
    const revoke = vi
      .spyOn(URL, 'revokeObjectURL')
      .mockImplementation(() => {});
    try {
      requestClient.instance.defaults.adapter = async (config) => {
        const avatar = config.url === '/system/profile/avatar';
        if (avatar) avatars.push(String(config.headers.Authorization));
        return {
          config,
          data: avatar
            ? new Blob(['png'], { type: 'image/png' })
            : { code: 0, data: { ...context, avatarFileId: 'file-id' } },
          headers: {},
          status: 200,
          statusText: 'OK',
        };
      };
      expect(await auth.initialize()).toBe(true);
      expect(router.resolve('/system/profile').name).toBe('Profile');
      expect(router.resolve('/system/profile').meta.hideInMenu).toBe(true);
      await vi.waitFor(() =>
        expect(users.userInfo?.avatar).toBe('blob:avatar'),
      );
      await auth.initialize();
      expect(avatars).toEqual(['Bearer mine']);
      auth.updateProfile('新名称', 'file-id');
      expect(users.userInfo).toMatchObject({
        realName: '新名称',
        sysUserName: '新名称',
        roles: ['001001'],
      });
      expect(create).toHaveBeenCalledTimes(1);
      await auth.expire();
      expect(revoke).toHaveBeenCalledWith('blob:avatar');
      expect(auth.avatarFileId).toBeNull();
    } finally {
      decode.mockRestore();
      create.mockRestore();
      revoke.mockRestore();
    }
  });

  it('删除历史文件不影响当前头像，删除正在使用的文件立即恢复默认头像', async () => {
    const auth = useAuthStore();
    const users = useUserStore();
    useAccessStore().setAccessToken('mine');
    requestClient.instance.defaults.adapter = async (config) => ({
      config,
      data:
        config.url === '/system/profile/avatar'
          ? new Blob(['image'], { type: 'image/png' })
          : { code: 0, data: { ...context, avatarFileId: 'active' } },
      headers: {},
      status: 200,
      statusText: 'OK',
    });
    const decode = vi
      .spyOn(HTMLImageElement.prototype, 'decode')
      .mockResolvedValue();
    const create = vi
      .spyOn(URL, 'createObjectURL')
      .mockReturnValue('blob:current');
    const revoke = vi
      .spyOn(URL, 'revokeObjectURL')
      .mockImplementation(() => {});
    try {
      await auth.initialize();
      await vi.waitFor(() =>
        expect(users.userInfo?.avatar).toBe('blob:current'),
      );
      auth.onAvatarFileDeleted('history');
      expect(users.userInfo?.avatar).toBe('blob:current');
      auth.onAvatarFileDeleted('active');
      expect(auth.avatarFileId).toBeNull();
      expect(users.userInfo?.avatar).toBe('/default-avatar.png');
      expect(revoke).toHaveBeenCalledWith('blob:current');
    } finally {
      decode.mockRestore();
      create.mockRestore();
      revoke.mockRestore();
    }
  });

  it('头像解码失败保留默认图，重试期间恢复默认也不能回填旧图', async () => {
    const auth = useAuthStore();
    const users = useUserStore();
    useAccessStore().setAccessToken('mine');
    requestClient.instance.defaults.adapter = async (config) => ({
      config,
      data: { code: 0, data: context },
      headers: {},
      status: 200,
      statusText: 'OK',
    });
    await auth.initialize();
    const pending = Promise.withResolvers<undefined>();
    const download = vi
      .spyOn(requestClient, 'download')
      .mockResolvedValue(new Blob(['png'], { type: 'image/png' }));
    const decode = vi
      .spyOn(Image.prototype, 'decode')
      .mockRejectedValueOnce(new Error('invalid image'))
      .mockReturnValueOnce(pending.promise);
    const revoke = vi.spyOn(URL, 'revokeObjectURL');
    try {
      await auth.loadAvatar('file-id');
      expect(users.userInfo?.avatar).toBe('/default-avatar.png');
      expect(auth.avatarFailed).toBe(true);
      expect(revoke).toHaveBeenCalledTimes(1);
      const retry = auth.loadAvatar('file-id');
      await vi.waitFor(() => expect(decode).toHaveBeenCalledTimes(2));
      await auth.loadAvatar(null);
      pending.resolve(undefined);
      await retry;
      expect(users.userInfo?.avatar).toBe('/default-avatar.png');
      expect(auth.avatarFailed).toBe(false);
      expect(revoke).toHaveBeenCalledTimes(2);
    } finally {
      download.mockRestore();
      decode.mockRestore();
      revoke.mockRestore();
    }
  });

  it('恢复默认头像后忽略旧的图片请求，切换账号后不回填旧头像', async () => {
    const auth = useAuthStore();
    const access = useAccessStore();
    access.setAccessToken('first');
    requestClient.instance.defaults.adapter = async (config) => ({
      config,
      data: { code: 0, data: context },
      headers: {},
      status: 200,
      statusText: 'OK',
    });
    await auth.initialize();
    const pending = Promise.withResolvers<Blob>();
    const download = vi
      .spyOn(requestClient, 'download')
      .mockReturnValue(pending.promise);
    try {
      const stale = auth.loadAvatar('old');
      await auth.loadAvatar(null);
      access.setAccessToken('second');
      pending.resolve(new Blob(['old'], { type: 'image/png' }));
      await stale;
      expect(useUserStore().userInfo?.avatar).toBe('/default-avatar.png');
      expect(auth.avatarFailed).toBe(false);
    } finally {
      download.mockRestore();
    }
  });

  it('静态入口不被同名目录、相对路径或大小写不同的菜单覆盖', async () => {
    const auth = useAuthStore();
    useAccessStore().setAccessToken('current');
    const folder: SysResMenu = {
      ...page,
      component: null,
      routeName: 'Profile',
      routePath: '/other',
      sysResType: 'FOLDER',
      children: [{ ...page, routeName: 'HiddenChild' }],
    };
    const menus: SysResMenu[] = [
      folder,
      {
        ...folder,
        routeName: 'BusinessSystem',
        routePath: 'system',
        children: [
          { ...page, routeName: 'ProfileAlias', routePath: 'PROFILE' },
          { ...page, routeName: 'ProfileList', routePath: 'profile-list' },
        ],
      },
      { ...page, routeName: 'DashboardAlias', routePath: '/DASHBOARD' },
      {
        ...page,
        routeName: 'WorkspaceAlias',
        routePath: '/dashboard/workspace',
      },
      { ...page, routeName: 'AuthAlias', routePath: '/AUTH/other' },
      { ...page, routeName: 'ReportPreview', routePath: '/alias-preview' },
      {
        ...page,
        routeName: 'ReportAlias',
        routePath: '/DESIGNER/report-preview',
      },
      { ...page, routeName: 'profile', routePath: '/business/profile' },
    ];
    requestClient.instance.defaults.adapter = async (config) => ({
      config,
      data: { code: 0, data: { ...context, menus } },
      headers: {},
      status: 200,
      statusText: 'OK',
    });

    expect(await auth.initialize()).toBe(true);
    expect(router.resolve('/system/profile').name).toBe('Profile');
    expect(router.resolve('/designer/report-preview').name).toBe(
      'ReportPreview',
    );
    expect(router.resolve('/alias-preview').name).toBe('FallbackNotFound');
    expect(router.resolve('/system/profile-list').name).toBe('ProfileList');
    expect(router.resolve('/business/profile').name).toBe('profile');
    for (const name of [
      'HiddenChild',
      'ProfileAlias',
      'DashboardAlias',
      'WorkspaceAlias',
      'AuthAlias',
      'ReportAlias',
    ]) {
      expect(router.hasRoute(name)).toBe(false);
    }
  });

  it('只注册可解析的本地组件，目录可省略路由，配置不能放宽访问控制', () => {
    const folder: SysResMenu = {
      ...page,
      children: [page],
      component: null,
      routeName: null,
      routePath: null,
      sysResId: 'f',
      sysResType: 'FOLDER',
    };
    const routes = toMenuRoutes(
      [
        { ...page, routeName: 'Login' },
        { ...page, routePath: '/auth/login' },
        { ...page, component: '/missing' },
        { ...page, routePath: '//outside' },
        { ...folder, children: [], sysResId: 'empty' },
        {
          ...folder,
          routeMeta: { icon: 'lucide:box', ...{ ignoreAccess: true } },
        },
      ],
      { '../views/dashboard/analytics/index.vue': async () => ({}) },
      new Set(['Login']),
    );
    expect(routes).toHaveLength(1);
    expect(routes[0]).toMatchObject({
      children: [{ component: page.component, name: 'Stock' }],
      name: 'SysResFolderf',
      path: '/_menu/f',
      redirect: '/stock',
    });
    expect(routes[0]?.meta).not.toHaveProperty('ignoreAccess');
    expect(routes[0]?.meta?.icon).toBe('lucide:box');
  });

  it.each([
    ['mdi:home-outline', 'lucide:house'],
    ['https://example.invalid/image.svg', undefined],
    ['lucide:no-such-icon', undefined],
    ['', undefined],
  ])('菜单图标 %s 只使用已注册的本地编码', (icon, expected) => {
    const [route] = toMenuRoutes(
      [{ ...page, routeMeta: { icon } }],
      { '../views/dashboard/analytics/index.vue': async () => ({}) },
      new Set(),
    );
    expect(route).toBeDefined();
    expect(route?.meta?.icon).toBe(expected);
  });

  it('刷新资源后，已打开的页签与菜单同步更新和清空图标', async () => {
    const auth = useAuthStore();
    const tabs = useTabbarStore();
    const access = useAccessStore();
    access.setAccessToken('current');
    const menu = { ...page, component: '/rights/sys-user/index' };
    requestClient.instance.defaults.adapter = async (config) => ({
      config,
      data: { code: 0, data: { ...context, menus: [menu] } },
      headers: {},
      status: 200,
      statusText: 'OK',
    });
    expect(await auth.initialize()).toBe(true);
    tabs.addTab({ ...router.resolve('/stock') });
    expect(tabs.tabs[0]?.meta.icon).toBe('lucide:box');
    for (const icon of ['lucide:warehouse', undefined]) {
      menu.routeMeta = { icon };
      expect(await auth.initialize()).toBe(true);
      expect(tabs.tabs).toHaveLength(1);
      expect(tabs.tabs[0]?.meta.icon).toBe(icon);
      expect(
        access.accessMenus.find((item) => item.path === '/stock')?.icon,
      ).toBe(icon);
    }
  });

  it('超管入口不依赖资源表，切到普通身份后路由、菜单和页签都被移除', async () => {
    const auth = useAuthStore();
    const access = useAccessStore();
    access.setAccessToken('current');
    const tabs = useTabbarStore();
    let data: LoginContextResult = {
      avatarFileId: null,
      currentRights: { ...context.currentRights, sysRoleCode: '001' },
      menus: [],
      permissions: [],
    };
    requestClient.instance.defaults.adapter = async (config) => ({
      config,
      data: { code: 0, data },
      headers: {},
      status: 200,
      statusText: '',
    });
    expect(await auth.initialize()).toBe(true);
    expect(router.resolve('/ops/sys-res').name).toBe('SysRes');
    expect(router.resolve('/ops/sys-dict').name).toBe('SysDict');
    expect(access.accessMenus).toEqual(
      expect.arrayContaining([
        expect.objectContaining({
          path: '/ops',
          children: [
            expect.objectContaining({ path: '/ops/sys-res' }),
            expect.objectContaining({ path: '/ops/sys-dict' }),
          ],
        }),
      ]),
    );
    await router.replace('/ops/sys-res');
    tabs.addTab({ ...router.currentRoute.value });
    data = {
      ...context,
      permissions: ['Admin:Rights:SysRes:Tree'],
      menus: [
        { ...page, routeName: 'SysRes', routePath: '/alias' },
        { ...page, routeName: 'SysDict', routePath: '/alias-dict' },
        {
          ...page,
          routeName: 'DictAlias',
          component: '/basedata/sys-dict/index',
        },
        { ...page, routeName: 'SuperAdminOps', routePath: '/manager' },
        { ...page, routeName: 'PathAlias', routePath: '/OPS/sys-res' },
        { ...page, routeName: 'ViewAlias', component: '/rights/sys-res/index' },
        {
          ...page,
          routeName: 'EditorAlias',
          component: '/rights/sys-res/components/editor',
        },
      ],
    };
    expect(await auth.initialize()).toBe(true);
    expect(router.currentRoute.value.path).toBe('/dashboard/workspace');
    for (const name of [
      'SysRes',
      'SysDict',
      'DictAlias',
      'SuperAdminOps',
      'PathAlias',
      'ViewAlias',
      'EditorAlias',
    ]) {
      expect(router.hasRoute(name)).toBe(false);
    }
    expect(access.accessMenus.some((menu) => menu.path === '/ops')).toBe(false);
    expect(tabs.tabs).toHaveLength(0);
    expect(authorizedPath(router, '/ops/sys-res')).toBe('/dashboard/workspace');
    expect(authorizedPath(router, '/ops/sys-dict')).toBe(
      '/dashboard/workspace',
    );
  });

  it('验密和选身份分别提交，只有正式令牌能加载上下文', async () => {
    const auth = useAuthStore();
    const access = useAccessStore();
    const requests: unknown[] = [];
    const results = [
      {
        loginTicket: 'ticket',
        rightsOptions: [context.currentRights],
        status: 'SELECT_RIGHTS',
      },
      { accessToken: 'token', expiresIn: 28_800, status: 'AUTHENTICATED' },
      context,
    ];
    requestClient.instance.defaults.adapter = async (config) => {
      requests.push([
        config.url,
        config.headers.Authorization,
        config.data && JSON.parse(config.data),
      ]);
      return {
        config,
        data: { code: 0, data: results.shift() },
        headers: {},
        status: 200,
        statusText: '',
      };
    };
    const password = { sysUserCode: '  Account  ', sysUserPwd: ' 密码 ' };
    const choice = { loginTicket: 'ticket', sysRightsId: 'r' };
    const pending = await auth.authLogin(password);
    expect(pending?.status).toBe('SELECT_RIGHTS');
    expect(access.accessToken).toBeNull();
    expect(access.isAccessChecked).toBe(false);
    await auth.authLogin(choice);
    expect(requests).toEqual([
      ['/system/login/sign-in', null, password],
      ['/system/login/sign-in', null, choice],
      ['/system/login/context', 'Bearer token', undefined],
    ]);
    expect(access.isAccessChecked).toBe(true);
    expect(access.accessCodes).toEqual(context.permissions);
    expect(useUserStore().userInfo).toMatchObject({
      roles: ['001001'],
      username: 'tester',
    });
    expect(authorizedPath(router, '/stock?key=1')).toBe('/stock?key=1');
    for (const url of [
      '//other.com',
      '/auth/login',
      '/missing',
      'https://other.com',
    ]) {
      expect(authorizedPath(router, url)).toBe('/dashboard/workspace');
    }
  });

  it('相同会话并发初始化只请求一次，过期响应不能覆盖新会话', async () => {
    const auth = useAuthStore();
    const access = useAccessStore();
    access.setAccessToken('old');
    access.setAccessCodes(['old']);
    const gate = Promise.withResolvers<undefined>();
    const request = vi.fn(async (config) => {
      await gate.promise;
      return {
        config,
        data: { code: 0, data: context },
        headers: {},
        status: 200,
        statusText: '',
      };
    });
    requestClient.instance.defaults.adapter = request;
    const first = auth.initialize();
    const second = auth.initialize();
    await vi.waitFor(() => expect(request).toHaveBeenCalledTimes(1));
    expect(access.accessCodes).toEqual([]);
    await auth.expire();
    access.setAccessToken('new');
    gate.resolve(undefined);
    expect(await Promise.all([first, second])).toEqual([false, false]);
    expect(access.accessToken).toBe('new');
    expect(useUserStore().userInfo).toBeNull();
  });

  it('并发 4003 同步一次，删除失效路由和页签，不重放写请求', async () => {
    const auth = useAuthStore();
    const access = useAccessStore();
    access.setAccessToken('current');
    let reads = 0;
    let writes = 0;
    requestClient.instance.defaults.adapter = async (config) => {
      if (config.url === '/system/login/context') {
        const data =
          reads++ === 0 ? context : { ...context, menus: [], permissions: [] };
        return {
          config,
          data: { code: 0, data },
          headers: {},
          status: 200,
          statusText: '',
        };
      }
      writes++;
      return failure(config, 4003);
    };
    expect(await auth.initialize()).toBe(true);
    await router.replace('/stock');
    const tabs = useTabbarStore();
    tabs.addTab({ ...router.currentRoute.value });
    await Promise.allSettled([
      requestClient.post('/business'),
      requestClient.post('/business'),
    ]);
    expect([reads, writes]).toEqual([2, 2]);
    expect(message.error).toHaveBeenCalledWith({
      content: '顶层提示',
      key: 'access-denied',
    });
    expect(access.accessToken).toBe('current');
    expect(access.accessCodes).toEqual([]);
    expect(router.hasRoute('Stock')).toBe(false);
    expect(router.currentRoute.value.path).toBe('/dashboard/workspace');
    expect(tabs.tabs).toHaveLength(0);
    expect(auth.permissionRevision).toBe(1);
  });

  it('同步字典只接管有效的冲突明细，其他失败保留统一提示', async () => {
    useAccessStore().setAccessToken('current');
    const showConflict = vi.fn();
    const conflicts = ['自定义字典占用内置字典编码：DATA_SCOPE'];
    requestClient.instance.defaults.adapter = async (config) =>
      failure(config, 5104, { conflicts });
    await expect(syncSysDicts(showConflict)).rejects.toBeDefined();
    expect(showConflict).toHaveBeenCalledExactlyOnceWith(conflicts);
    expect(message.error).not.toHaveBeenCalled();
    requestClient.instance.defaults.adapter = async (config) =>
      failure(config, 5104, { conflicts: [] });
    await expect(syncSysDicts(showConflict)).rejects.toBeDefined();
    expect(showConflict).toHaveBeenCalledOnce();
    expect(message.error).toHaveBeenCalledOnce();
  });

  it.each([4001, 4003, 5003])(
    '上下文 %i 不循环，只有未认证会清除令牌',
    async (code) => {
      const auth = useAuthStore();
      const access = useAccessStore();
      access.setAccessToken('current');
      const request = vi.fn(async (config) => failure(config, code));
      requestClient.instance.defaults.adapter = request;
      expect(await auth.initialize()).toBe(false);
      expect(request).toHaveBeenCalledTimes(1);
      expect(access.accessToken).toBe(code === 4001 ? null : 'current');
      expect(auth.contextFailed).toBe(code !== 4001);
      expect(message.error).toHaveBeenCalledExactlyOnceWith(
        expect.objectContaining({
          content: code === 5003 ? 'account.login.unavailable' : '顶层提示',
        }),
      );
      expect(access.isAccessChecked).toBe(false);
    },
  );

  it.each([4001, 4003, 4103, 4109])(
    '登录失败 %i 不触发登出或重新加载',
    async (code) => {
      const request = vi.fn(async (config) => failure(config, code));
      requestClient.instance.defaults.adapter = request;
      const auth = useAuthStore();
      await expect(
        auth.authLogin({ sysUserCode: 'tester', sysUserPwd: 'invalid' }),
      ).rejects.toMatchObject({ data: { code } });
      expect(message.error).toHaveBeenCalledExactlyOnceWith(
        expect.objectContaining({ content: '顶层提示' }),
      );
      expect(request).toHaveBeenCalledTimes(1);
      expect(auth.loginLoading).toBe(false);
      expect(useAccessStore().accessToken).toBeNull();
      expect(router.currentRoute.value.fullPath).toBe('/auth/login');
    },
  );

  it('业务请求 4001 清除会话并保留站内目标，不再请求登出', async () => {
    const access = useAccessStore();
    access.setAccessToken('expired');
    access.setIsAccessChecked(true);
    await router.replace('/dashboard/workspace?tab=1');
    const request = vi.fn(async (config) => failure(config, 4001));
    requestClient.instance.defaults.adapter = request;
    await expect(requestClient.get('/business')).rejects.toMatchObject({
      data: { code: 4001 },
    });
    expect(request).toHaveBeenCalledTimes(1);
    expect(access.accessToken).toBeNull();
    expect(router.currentRoute.value.path).toBe('/auth/login');
    expect(router.currentRoute.value.query.redirect).toBe(
      '/dashboard/workspace?tab=1',
    );
  });

  it.each([
    4004, 4005, 4008, 4009, 4010, 4013, 4015, 4022, 4029, 4102, 4103, 4104,
    4109, 4110, 4111, 4114, 4124, 5001, 5002, 5004, 5007, 5101, 5109, 5199,
  ])('业务错误 %i 只显示提示，保留当前会话且不重放请求', async (code) => {
    const access = useAccessStore();
    access.setAccessToken('current');
    access.setIsAccessChecked(true);
    const request = vi.fn(async (config) => failure(config, code));
    requestClient.instance.defaults.adapter = request;
    await expect(requestClient.post('/business')).rejects.toMatchObject({
      data: { code },
    });
    expect(request).toHaveBeenCalledOnce();
    expect(message.error).toHaveBeenCalledExactlyOnceWith(
      expect.objectContaining({ content: '顶层提示' }),
    );
    expect(access.accessToken).toBe('current');
    expect(access.isAccessChecked).toBe(true);
  });

  it.each([401, 403, 502, 503])(
    '网关 HTTP %i 不改变登录状态或重新加载权限',
    async (status) => {
      const access = useAccessStore();
      access.setAccessToken('current');
      access.setIsAccessChecked(true);
      const request = vi.fn(async (config) => {
        throw Object.assign(new Error('gateway'), {
          config,
          response: { status, data: '<html>gateway</html>' },
        });
      });
      requestClient.instance.defaults.adapter = request;
      await expect(requestClient.post('/business')).rejects.toThrow('gateway');
      expect(request).toHaveBeenCalledOnce();
      expect(message.error).toHaveBeenCalledOnce();
      expect(access.accessToken).toBe('current');
      expect(access.isAccessChecked).toBe(true);
    },
  );

  it('清除会话时卸载业务布局，权限版本重置不会重新挂载旧页面', async () => {
    const auth = useAuthStore();
    useAccessStore().setAccessToken('current');
    requestClient.instance.defaults.adapter = async (config) => ({
      config,
      data: { code: 0, data: context },
      headers: {},
      status: 200,
      statusText: 'OK',
    });
    expect(await auth.initialize()).toBe(true);
    auth.permissionRevision = 1;
    const root = document.createElement('div');
    const app = createApp(BasicLayout);
    app.mount(root);
    try {
      expect(root.querySelector('section')).not.toBeNull();
      await auth.expire();
      expect(root.querySelector('section')).toBeNull();
    } finally {
      app.unmount();
    }
  });

  it('登出携带原令牌，服务端故障仍清空本地身份', async () => {
    const access = useAccessStore();
    access.setAccessToken('current');
    access.setAccessCodes(['old']);
    const request = vi.fn(async (config) => failure(config, 5003));
    requestClient.instance.defaults.adapter = request;
    await useAuthStore().logout();
    expect(message.error).not.toHaveBeenCalled();
    expect(message.warning).toHaveBeenCalledWith(
      'account.login.logoutUnconfirmed',
    );
    expect(request).toHaveBeenCalledTimes(1);
    expect(request.mock.calls[0]?.[0].headers.Authorization).toBe(
      'Bearer current',
    );
    expect(access.accessToken).toBeNull();
    expect(access.accessCodes).toEqual([]);
    expect(router.currentRoute.value.path).toBe('/auth/login');
  });
});

describe('请求校验错误提示', () => {
  const errors = [
    { field: 'sysUserCode', message: '用户代码不能为空' },
    { field: 'sysUserPwd', message: '密码不能为空' },
  ];
  beforeEach(() => {
    setupPinia();
    vi.mocked(message.error).mockClear();
  });

  function respond(code: number, details: unknown) {
    requestClient.instance.defaults.adapter = async (config) =>
      failure(config, code, { errors: details });
  }

  it('登录请求透传字段处理器，全部显示后仍拒绝请求且不弹窗', async () => {
    respond(4000, errors);
    const onValidationError = vi.fn(() => []);
    const auth = useAuthStore();
    await expect(
      auth.authLogin(
        { sysUserCode: 'tester', sysUserPwd: 'invalid' },
        { onValidationError },
      ),
    ).rejects.toMatchObject({ data: { code: 4000 } });
    expect(onValidationError).toHaveBeenCalledExactlyOnceWith(errors);
    expect(message.error).not.toHaveBeenCalled();
    expect(auth.loginLoading).toBe(false);
    expect(useAccessStore().accessToken).toBeNull();
  });

  it('未绑定的明细合并提示一次，非表单请求直接展示明细', async () => {
    const formError = { field: null, message: '两项不能同时提交' };
    respond(4101, [...errors, formError, formError]);
    const config: ValidationRequestConfig = {
      onValidationError: (items) => items.slice(1),
    };
    await expect(requestClient.post('/save', {}, config)).rejects.toBeDefined();
    expect(message.error).toHaveBeenCalledExactlyOnceWith(
      '密码不能为空 · 两项不能同时提交',
    );
    respond(4000, [null, {}, ...errors]);
    await expect(requestClient.post('/enabled')).rejects.toBeDefined();
    expect(message.error).toHaveBeenLastCalledWith(
      '用户代码不能为空 · 密码不能为空',
    );
    expect(message.error).toHaveBeenCalledTimes(2);
  });

  it.each([
    [4000, [{ field: 'name', message: '  ' }, { message: '缺少字段名' }]],
    [4101, []],
    [4009, errors],
    [5000, errors],
    [5199, errors],
  ] as const)(
    '业务码 %i 且无匹配明细时仍使用顶层提示',
    async (code, details) => {
      respond(code, details);
      const onValidationError = vi.fn();
      const config: ValidationRequestConfig = { onValidationError };
      await expect(
        requestClient.post('/save', {}, config),
      ).rejects.toBeDefined();
      expect(onValidationError).not.toHaveBeenCalled();
      expect(message.error).toHaveBeenCalledExactlyOnceWith(
        expect.objectContaining({ content: '顶层提示' }),
      );
    },
  );

  it('切换账号后不处理旧令牌请求的字段错误和全局提示', async () => {
    const access = useAccessStore();
    access.setAccessToken('old-session');
    requestClient.instance.defaults.adapter = async (config) => {
      access.setAccessToken('new-session');
      return failure(config, 4000, { errors });
    };
    const onValidationError = vi.fn();
    const config: ValidationRequestConfig = { onValidationError };
    await expect(requestClient.post('/save', {}, config)).rejects.toMatchObject(
      { name: 'AbortError' },
    );
    expect(onValidationError).not.toHaveBeenCalled();
    expect(message.error).not.toHaveBeenCalled();
  });
});
