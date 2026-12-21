import type { ValidationRequestConfig } from '@joeable/core/api/request';

import type { SysRightsOptions, SysRightsSave } from './model';

import { requestClient } from '@joeable/core/api/request';
const base = '/rights/sys-rights';
export function listSysRights(sysUserId: string) {
  return requestClient.get<SysRightsOptions>(`${base}/list`, {
    params: { sysUserId },
  });
}
export function saveSysRights(
  data: SysRightsSave,
  config?: ValidationRequestConfig,
) {
  return requestClient.post<string>(
    `${base}/${'sysRightsId' in data ? 'update-by-id' : 'create'}`,
    data,
    config,
  );
}
export function setSysRightsEnabled(sysRightsId: string, enabled: boolean) {
  return requestClient.post<boolean>(`${base}/enabled`, {
    sysRightsId,
    enabled,
  });
}
export function deleteSysRightsById(sysRightsId: string) {
  return requestClient.post<null>(`${base}/delete-by-id`, undefined, {
    params: { sysRightsId },
  });
}
