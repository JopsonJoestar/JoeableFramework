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

import { $t } from '../locales';
import { useAuthStore } from '../store';
import { loginPath } from './system/login';

const ResultCode = {
  SUCCESS: 0,
  INVALID_ARGUMENT: 4000,
  UNAUTHENTICATED: 4001,
  FORBIDDEN: 4003,
  REQUIRED_ARGUMENT_MISSING: 4101,
  IMPORT_VALIDATION_FAILED: 4124,
  SERVICE_UNAVAILABLE: 5003,
  CONFIGURATION_ERROR: 5104,
} as const;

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

export interface ApiRequestConfig extends ValidationRequestConfig {
  /** 仅在当前页面已展示导入校验明细时返回 true，请求仍然失败。 */
  onImportValidationError?: (data: unknown) => boolean;
  onDictSyncConflict?: (data: unknown) => boolean;
  /** 调用方提供失败回退时关闭提示，仍保留统一会话处理。 */
  silent?: boolean;
  /** 仅当当前会话收到成功业务响应时执行。 */
  onSuccess?: () => void;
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
  async fulfilled(response) {
    // 文件流请求的业务失败仍是 HTTP 200 JSON，交给统一错误和会话处理。
    if (
      response.config.responseType === 'blob' &&
      response.data instanceof Blob &&
      response.data.type.startsWith('application/json')
    ) {
      response.data = JSON.parse(await response.data.text());
      response.config.responseReturn = 'data';
    }
    const authorization = response.config.headers?.Authorization;
    if (
      authorization &&
      authorization !== `Bearer ${useAccessStore().accessToken}`
    ) {
      throw new DOMException('Session changed', 'AbortError');
    }
    if (response.data?.code === ResultCode.SUCCESS) {
      const options: ApiRequestConfig = response.config;
      options.onSuccess?.();
    }
    return response;
  },
});

requestClient.addResponseInterceptor(
  defaultResponseInterceptor({
    codeField: 'code',
    dataField: 'data',
    successCode: ResultCode.SUCCESS,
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
    const options: ApiRequestConfig | undefined = config;
    if (options?.silent) return;
    const body: HttpResponse<ValidationResult> | undefined =
      response?.status === 200 ? response.data : undefined;
    if (
      (body?.code === ResultCode.INVALID_ARGUMENT ||
        body?.code === ResultCode.REQUIRED_ARGUMENT_MISSING) &&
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
        const remaining = options?.onValidationError?.(errors) ?? errors;
        if (remaining.length > 0) {
          message.error(
            [...new Set(remaining.map((item) => item.message))].join(' · '),
          );
        }
        return;
      }
    }

    if (
      body?.code === ResultCode.IMPORT_VALIDATION_FAILED &&
      options?.onImportValidationError?.(body.data)
    ) {
      return;
    }

    if (
      body?.code === ResultCode.CONFIGURATION_ERROR &&
      options?.onDictSyncConflict?.(body.data)
    ) {
      return;
    }

    const detail = typeof body?.message === 'string' && body.message;
    message.error({
      content:
        body?.code === ResultCode.SERVICE_UNAVAILABLE ||
        response?.status === 503
          ? $t('account.login.unavailable')
          : detail || fallback,
      key: body?.code === ResultCode.FORBIDDEN ? 'access-denied' : undefined,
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
      const code = response?.status === 200 ? response.data?.code : undefined;
      const auth = useAuthStore();
      if (code === ResultCode.UNAUTHENTICATED) {
        await auth.expire();
      } else if (
        code === ResultCode.FORBIDDEN &&
        config.url !== `${loginPath}/context` &&
        useAccessStore().isAccessChecked
      ) {
        await auth.initialize();
      }
    }
    throw error;
  },
});
