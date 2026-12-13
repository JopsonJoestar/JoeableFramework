import type { ValidationRequestConfig } from '#/api/request';

import type { SysOrgRow, SysOrgSave } from './model';

import { requestClient } from '#/api/request';
const base = '/rights/sys-org';
export function getOrgTree() {
  return requestClient.get<SysOrgRow[]>(`${base}/tree`);
}
export function getUserOrgOptions() {
  return requestClient.get<SysOrgRow[]>(`${base}/options`);
}
export function getOrg(sysOrgId: string) {
  return requestClient.get<SysOrgRow>(`${base}/get-by-id`, {
    params: { sysOrgId },
  });
}
export function saveOrg(data: SysOrgSave, config?: ValidationRequestConfig) {
  return requestClient.post<string>(
    `${base}/${data.sysOrgId ? 'update-by-id' : 'create'}`,
    data,
    config,
  );
}
export function setOrgEnabled(sysOrgId: string, enabled: boolean) {
  return requestClient.post<boolean>(`${base}/enabled`, { sysOrgId, enabled });
}
export function deleteOrg(sysOrgId: string) {
  return requestClient.post<null>(`${base}/delete-by-id`, undefined, {
    params: { sysOrgId },
  });
}
