import type { ValidationRequestConfig } from '@joeable/core/api/request';

import type { SysRoleRow, SysRoleSave } from './model';

import { requestClient } from '@joeable/core/api/request';
const base = '/rights/sys-role';
export function getSysRoleTree() {
  return requestClient.get<SysRoleRow[]>(`${base}/tree`);
}

export function getSysRoleById(sysRoleId: string) {
  return requestClient.get<SysRoleRow>(`${base}/get-by-id`, {
    params: { sysRoleId },
  });
}
export function saveSysRole(
  data: SysRoleSave,
  config?: ValidationRequestConfig,
) {
  return requestClient.post<string>(
    `${base}/${data.sysRoleId ? 'update-by-id' : 'create'}`,
    data,
    config,
  );
}
export function setSysRoleEnabled(sysRoleId: string, enabled: boolean) {
  return requestClient.post<boolean>(`${base}/enabled`, { sysRoleId, enabled });
}
export function deleteSysRoleById(sysRoleId: string) {
  return requestClient.post<null>(`${base}/delete-by-id`, undefined, {
    params: { sysRoleId },
  });
}
