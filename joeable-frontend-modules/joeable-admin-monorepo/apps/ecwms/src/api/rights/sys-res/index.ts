import type { HttpResponse } from '@vben/request';

import type {
  ImportResult,
  ResourceImport,
  ResourceTreeCode,
  SysResDetail,
  SysResSave,
  SysResTree,
} from './model';

import type { ValidationRequestConfig } from '#/api/request';

import { requestClient } from '#/api/request';

const base = '/rights/sys-res';

export function getResourceTree(treeCode: ResourceTreeCode) {
  return requestClient.get<SysResTree>(`${base}/tree`, {
    params: { treeCode },
  });
}

export function getResource(sysResId: string) {
  return requestClient.get<SysResDetail>(`${base}/get-by-id`, {
    params: { sysResId },
  });
}

export function saveResource(
  data: SysResSave,
  config?: ValidationRequestConfig,
) {
  return requestClient.post<string>(
    `${base}/${data.sysResId ? 'update-by-id' : 'create'}`,
    data,
    config,
  );
}

export function setResourceEnabled(sysResId: string, enabled: boolean) {
  return requestClient.post<boolean>(`${base}/enabled`, { sysResId, enabled });
}

export function deleteResource(sysResId: string) {
  return requestClient.post<null>(`${base}/delete-by-id`, undefined, {
    params: { sysResId },
  });
}

export function importResources(data: ResourceImport) {
  return requestClient.post<HttpResponse<ImportResult | null>>(
    `${base}/import`,
    data,
    {
      responseReturn: 'body',
    },
  );
}
