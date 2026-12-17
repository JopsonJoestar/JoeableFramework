import type {
  ProfileChangePwdParam,
  ProfileDetail,
  ProfileUpdateParam,
} from './model';

import type { ValidationRequestConfig } from '#/api/request';

import { requestClient } from '#/api/request';

const base = '/system/profile';

export function getProfileDetail() {
  return requestClient.get<ProfileDetail>(`${base}/detail`);
}

export function updateProfile(
  param: ProfileUpdateParam,
  config?: ValidationRequestConfig,
) {
  return requestClient.post<null>(`${base}/update`, param, config);
}

export function changePassword(
  param: ProfileChangePwdParam,
  config?: ValidationRequestConfig,
) {
  return requestClient.post<null>(`${base}/change-pwd`, param, config);
}

export function uploadAvatar(file: Blob) {
  return requestClient.upload<string>(`${base}/upload-avatar`, { file });
}

export function getAvatar(signal: AbortSignal) {
  return requestClient.download(`${base}/avatar`, { signal });
}

export function resetAvatar() {
  return requestClient.post<null>(`${base}/reset-avatar`);
}
