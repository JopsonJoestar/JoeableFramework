import type {
  ApiRequestConfig,
  ValidationRequestConfig,
} from '@joeable/core/api/request';

import type {
  ImportResult,
  ResourceImport,
  ResourceTreeCode,
  SysResDetail,
  SysResSave,
  SysResTree,
} from './model';

import { ImportStatus } from '@joeable/core';
import { requestClient } from '@joeable/core/api/request';

const base = '/rights/sys-res';

export function getSysResTree(treeCode: ResourceTreeCode) {
  return requestClient.get<SysResTree>(`${base}/tree`, {
    params: { treeCode },
  });
}

export function getSysResById(sysResId: string) {
  return requestClient.get<SysResDetail>(`${base}/get-by-id`, {
    params: { sysResId },
  });
}

export function saveSysRes(data: SysResSave, config?: ValidationRequestConfig) {
  return requestClient.post<string>(
    `${base}/${data.sysResId ? 'update-by-id' : 'create'}`,
    data,
    config,
  );
}

export function setSysResEnabled(sysResId: string, enabled: boolean) {
  return requestClient.post<boolean>(`${base}/enabled`, { sysResId, enabled });
}

export function deleteSysResById(sysResId: string) {
  return requestClient.post<null>(`${base}/delete-by-id`, undefined, {
    params: { sysResId },
  });
}

export function importSysRes(
  data: ResourceImport,
  showConflict: (result: ImportResult) => void,
) {
  const config: ApiRequestConfig = {
    onImportValidationError(details) {
      const result = details as ImportResult | null;
      if (
        !result ||
        result.created !== 0 ||
        result.skipped !== 0 ||
        !Array.isArray(result.items) ||
        result.items.length === 0 ||
        result.conflicts !== result.items.length ||
        !result.items.every(
          (item) =>
            item?.action === ImportStatus.CONFLICT &&
            typeof item.path === 'string' &&
            typeof item.message === 'string',
        )
      ) {
        return false;
      }
      showConflict(result);
      return true;
    },
  };
  return requestClient.post<ImportResult>(`${base}/import`, data, config);
}
