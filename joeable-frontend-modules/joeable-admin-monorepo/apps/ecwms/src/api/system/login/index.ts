import type { ValidationRequestConfig } from '#/api/request';

import type { LoginContextResult, LoginParam, LoginResult } from './model';

import { requestClient } from '#/api/request';

export const loginPath = '/system/login';

export function signIn(data: LoginParam, config?: ValidationRequestConfig) {
  return requestClient.post<LoginResult>(`${loginPath}/sign-in`, data, config);
}

export function getLoginContext() {
  return requestClient.get<LoginContextResult>(`${loginPath}/context`);
}

export function signOut() {
  return requestClient.post<null>(`${loginPath}/sign-out`);
}
