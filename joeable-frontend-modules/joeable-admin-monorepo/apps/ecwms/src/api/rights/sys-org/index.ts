import type { ValidationRequestConfig } from '#/api/request';

import type { SysOrgRow, SysOrgSave } from './model';

import { requestClient } from '#/api/request';
const base = '/rights/sys-org';
export function getSysOrgTree() {
  return requestClient.get<SysOrgRow[]>(`${base}/tree`);
}
export function getSysOrgOptions() {
  return requestClient.get<SysOrgRow[]>(`${base}/options`);
}
export function getSysOrgById(sysOrgId: string) {
  return requestClient.get<SysOrgRow>(`${base}/get-by-id`, {
    params: { sysOrgId },
  });
}
export function saveSysOrg(data: SysOrgSave, config?: ValidationRequestConfig) {
  return requestClient.post<string>(
    `${base}/${data.sysOrgId ? 'update-by-id' : 'create'}`,
    data,
    config,
  );
}
export function setSysOrgEnabled(sysOrgId: string, enabled: boolean) {
  return requestClient.post<boolean>(`${base}/enabled`, { sysOrgId, enabled });
}
export function deleteSysOrgById(sysOrgId: string) {
  return requestClient.post<null>(`${base}/delete-by-id`, undefined, {
    params: { sysOrgId },
  });
}
