import type { JoeDictItem } from '@joeable/ui';

import type { PageResult } from '@vben/types';

import type {
  SysDictQuery,
  SysDictRow,
  SysDictSave,
  SysDictSyncResult,
} from './model';

import type { ApiRequestConfig, ValidationRequestConfig } from '#/api/request';

import { requestClient } from '#/api/request';

const base = '/basedata/sys-dict';

export function getSysDictPage(params: SysDictQuery) {
  return requestClient.get<PageResult<SysDictRow>>(`${base}/page`, { params });
}
export function getSysDictOptions(dictCodes: string[]) {
  return requestClient.post<Record<string, JoeDictItem[]>>(`${base}/options`, {
    dictCodes,
  });
}
export function syncSysDicts(showConflict: (conflicts: string[]) => void) {
  const config: ApiRequestConfig = {
    onDictSyncConflict(data) {
      const conflicts = (data as null | SysDictSyncResult)?.conflicts;
      if (
        !Array.isArray(conflicts) ||
        conflicts.length === 0 ||
        !conflicts.every((item) => typeof item === 'string' && item.trim())
      ) {
        return false;
      }
      showConflict(conflicts);
      return true;
    },
  };
  return requestClient.post<SysDictSyncResult>(
    `${base}/sync`,
    undefined,
    config,
  );
}
export function saveSysDict(
  data: SysDictSave,
  config?: ValidationRequestConfig,
) {
  return requestClient.post<string>(
    `${base}/${data.sysDictId ? 'update-by-id' : 'create'}`,
    data,
    config,
  );
}
export function setSysDictEnabled(sysDictId: string, enabled: boolean) {
  return requestClient.post<boolean>(`${base}/enabled`, { sysDictId, enabled });
}
export function deleteSysDictById(sysDictId: string) {
  return requestClient.post<null>(`${base}/delete-by-id`, undefined, {
    params: { sysDictId },
  });
}
