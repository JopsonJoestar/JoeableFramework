import type { ValidationRequestConfig } from '#/api/request';

import type { SysRoleRow, SysRoleSave } from './model';

import { requestClient } from '#/api/request';
const base = '/rights/sys-role';
export function getRoleTree() {
  return requestClient.get<SysRoleRow[]>(`${base}/tree`);
}

export function getRole(sysRoleId: string) {
  return requestClient.get<SysRoleRow>(`${base}/get-by-id`, {
    params: { sysRoleId },
  });
}
export function saveRole(data: SysRoleSave, config?: ValidationRequestConfig) {
  return requestClient.post<string>(
    `${base}/${data.sysRoleId ? 'update-by-id' : 'create'}`,
    data,
    config,
  );
}
export function setRoleEnabled(sysRoleId: string, enabled: boolean) {
  return requestClient.post<boolean>(`${base}/enabled`, { sysRoleId, enabled });
}
export function deleteRole(sysRoleId: string) {
  return requestClient.post<null>(`${base}/delete-by-id`, undefined, {
    params: { sysRoleId },
  });
}
