import type { InternalAxiosRequestConfig } from '@vben/request';

import type { ValidationRequestConfig } from '../src/api/request';
import type {
  LoginContextResult,
  SysResMenu,
} from '../src/api/system/login/model';

import { createApp } from 'vue';
import { createMemoryHistory, createRouter } from 'vue-router';

import { useAccessStore, useTabbarStore, useUserStore } from '@vben/stores';

import { message } from 'antdv-next';
import { createPinia, setActivePinia } from 'pinia';
import { beforeEach, describe, expect, it, vi } from 'vitest';

import { syncSysDicts } from '../src/api/basedata/sys-dict';
import { requestClient } from '../src/api/request';
import BasicLayout from '../src/layouts/basic.vue';
import {
  authorizedPath,
  businessViews,
  resetRoutes,
} from '../src/router/access';
import { toMenuRoutes } from '../src/router/menu';
import { useAuthStore } from '../src/store/auth';

vi.mock('../src/views/dashboard/workspace/index.vue', () => ({ default: {} }));
vi.mock('../src/views/dashboard/analytics/index.vue', () => ({ default: {} }));
vi.mock('../src/views/basedata/sys-dict/index.vue', () => ({ default: {} }));
vi.mock('../src/views/rights/sys-res/index.vue', () => ({ default: {} }));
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
      defaultAvatar: '',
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
vi.mock('#/locales', () => ({ $t: (key: string) => key }));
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
  currentRights: {
    sysOrgCode: 'SZ',
    sysOrgId: '1',
    sysOrgName: '深圳仓库',
    sysRightsId: 'r',
    sysRoleCode: 'STAFF',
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
    setActivePinia(createPinia());
    vi.mocked(message.error).mockClear();
    resetRoutes(router);
    await router.replace('/auth/login');
  });

  it('业务页面选择保留权限管理入口，排除内部组件和超管页面', () => {
    expect(businessViews).toEqual(
      expect.arrayContaining([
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
  });

  it('超管入口不依赖资源表，切到普通身份后路由、菜单和页签都被移除', async () => {
    const auth = useAuthStore();
    const access = useAccessStore();
    access.setAccessToken('current');
    const tabs = useTabbarStore();
    let data: LoginContextResult = {
      currentRights: { ...context.currentRights, sysRoleCode: 'ADMINISTRATOR' },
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
      roles: ['STAFF'],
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
    const conflicts = ['手工字典占用固定编码：DATA_SCOPE'];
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
          content: code === 5003 ? 'login.unavailable' : '顶层提示',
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
    expect(message.warning).toHaveBeenCalledWith('login.logoutUnconfirmed');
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
    { field: 'sysUserCode', message: '账号不能为空' },
    { field: 'sysUserPwd', message: '密码不能为空' },
  ];
  beforeEach(() => {
    setActivePinia(createPinia());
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
      '账号不能为空 · 密码不能为空',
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
