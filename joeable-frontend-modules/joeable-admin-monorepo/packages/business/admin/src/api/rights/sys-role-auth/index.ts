import type { ResourceTreeCode, SysResTreeOption } from '../sys-res/model';
import type { SysRoleAuthTree } from './model';

import { requestClient } from '@joeable/core/api/request';
const base = '/rights/sys-role-auth';

export function getSysResTreeOptions() {
  return requestClient.get<SysResTreeOption[]>(`${base}/tree-options`);
}

export function getSysRoleAuthTree(
  sysRoleId: string,
  treeCode: ResourceTreeCode,
) {
  return requestClient.get<SysRoleAuthTree>(`${base}/tree`, {
    params: { sysRoleId, treeCode },
  });
}
export function saveSysRoleAuth(
  sysRoleId: string,
  treeCode: ResourceTreeCode,
  sysResIds: string[],
) {
  return requestClient.post<null>(`${base}/save`, {
    sysRoleId,
    treeCode,
    sysResIds,
  });
}
