import type { PageResult } from '@vben/types';

import type { ValidationRequestConfig } from '#/api/request';

import type { SysUserQuery, SysUserRow, SysUserSave } from './model';

import { requestClient } from '#/api/request';
const base = '/rights/sys-user';
export function getUserPage(params: SysUserQuery) {
  return requestClient.get<PageResult<SysUserRow>>(`${base}/page`, { params });
}
export function resetPassword(
  sysUserId: string,
  sysUserPwd: string,
  config?: ValidationRequestConfig,
) {
  return requestClient.post<null>(
    `${base}/reset-pwd`,
    {
      sysUserId,
      sysUserPwd,
    },
    config,
  );
}

export function getUser(sysUserId: string) {
  return requestClient.get<SysUserRow>(`${base}/get-by-id`, {
    params: { sysUserId },
  });
}
export function saveUser(data: SysUserSave, config?: ValidationRequestConfig) {
  return requestClient.post<string>(
    `${base}/${data.sysUserId ? 'update-by-id' : 'create'}`,
    data,
    config,
  );
}
export function setUserEnabled(sysUserId: string, enabled: boolean) {
  return requestClient.post<boolean>(`${base}/enabled`, { sysUserId, enabled });
}
export function deleteUser(sysUserId: string) {
  return requestClient.post<null>(`${base}/delete-by-id`, undefined, {
    params: { sysUserId },
  });
}
