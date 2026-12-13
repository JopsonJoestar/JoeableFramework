import type { HttpResponse, RequestClientConfig } from '@vben/request';

import { useAppConfig } from '@vben/hooks';
import { i18n } from '@vben/locales';
import { preferences } from '@vben/preferences';
import {
  defaultResponseInterceptor,
  errorMessageResponseInterceptor,
  RequestClient,
} from '@vben/request';
import { useAccessStore } from '@vben/stores';

import { message } from 'antdv-next';

import { $t } from '#/locales';
import { useAuthStore } from '#/store';

import { loginPath } from './system/login';

export interface ValidationError {
  field: null | string;
  message: string;
}

export interface ValidationResult {
  errors: ValidationError[];
}

export interface ValidationRequestConfig extends RequestClientConfig {
  /** 返回无法在当前表单显示的错误，由请求层合并提示。 */
  onValidationError?: (errors: ValidationError[]) => ValidationError[];
}

const { apiURL } = useAppConfig(import.meta.env, import.meta.env.PROD);

export const requestClient = new RequestClient({
  baseURL: apiURL,
  responseReturn: 'data',
});

requestClient.addRequestInterceptor({
  fulfilled(config) {
    const token = useAccessStore().accessToken;
    config.headers.Authorization =
      token && config.url !== `${loginPath}/sign-in` ? `Bearer ${token}` : null;
    config.headers['Accept-Language'] =
      i18n.global.locale.value || preferences.app.locale;
    return config;
  },
});

requestClient.addResponseInterceptor({
  fulfilled(response) {
    const authorization = response.config.headers?.Authorization;
    if (
      authorization &&
      authorization !== `Bearer ${useAccessStore().accessToken}`
    ) {
      throw new DOMException('Session changed', 'AbortError');
    }
    return response;
  },
});

requestClient.addResponseInterceptor(
  defaultResponseInterceptor({
    codeField: 'code',
    dataField: 'data',
    successCode: 0,
  }),
);

requestClient.addResponseInterceptor(
  errorMessageResponseInterceptor((fallback, error) => {
    const { config, response } = error;
    const authorization = config?.headers?.Authorization;
    if (
      error.name === 'AbortError' ||
      config?.url === `${loginPath}/sign-out` ||
      (authorization &&
        authorization !== `Bearer ${useAccessStore().accessToken}`)
    ) {
      return;
    }
    const body: HttpResponse<ValidationResult> | undefined = response?.data;
    if (
      response?.status === 400 &&
      (body?.code === 1000 || body?.code === 1001) &&
      Array.isArray(body.data?.errors)
    ) {
      const errors = body.data.errors.filter(
        (item) =>
          item &&
          (item.field === null || typeof item.field === 'string') &&
          typeof item.message === 'string' &&
          item.message.trim(),
      );
      if (errors.length > 0) {
        const options: ValidationRequestConfig | undefined = config;
        const remaining = options?.onValidationError?.(errors) ?? errors;
        if (remaining.length > 0) {
          message.error(
            [...new Set(remaining.map((item) => item.message))].join(' · '),
          );
        }
        return;
      }
    }

    message.error({
      content:
        response?.status === 503
          ? $t('login.unavailable')
          : body?.message || fallback,
      key: response?.status === 403 ? 'access-denied' : undefined,
    });
  }),
);

requestClient.addResponseInterceptor({
  async rejected(error) {
    const { config, response } = error;
    const token = useAccessStore().accessToken;
    // 登录、身份确认和登出由页面处理。上下文失效时也不递归加载。
    if (
      token &&
      config?.headers?.Authorization === `Bearer ${token}` &&
      config.url !== `${loginPath}/sign-out`
    ) {
      const auth = useAuthStore();
      if (response?.status === 401) {
        await auth.expire();
      } else if (
        response?.status === 403 &&
        config.url !== `${loginPath}/context` &&
        useAccessStore().isAccessChecked
      ) {
        await auth.initialize();
      }
    }
    throw error;
  },
});
