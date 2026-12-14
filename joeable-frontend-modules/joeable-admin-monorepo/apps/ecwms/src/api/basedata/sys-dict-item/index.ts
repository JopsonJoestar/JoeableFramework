import type { SysDictItemRow, SysDictItemSave } from './model';

import type { ValidationRequestConfig } from '#/api/request';

import { requestClient } from '#/api/request';

const base = '/basedata/sys-dict-item';

export function listSysDictItems(sysDictId: string) {
  return requestClient.get<SysDictItemRow[]>(`${base}/list`, {
    params: { sysDictId },
  });
}
export function saveSysDictItem(
  data: SysDictItemSave,
  config?: ValidationRequestConfig,
) {
  return requestClient.post<string>(
    `${base}/${data.sysDictItemId ? 'update-by-id' : 'create'}`,
    data,
    config,
  );
}
export function setSysDictItemEnabled(sysDictItemId: string, enabled: boolean) {
  return requestClient.post<boolean>(`${base}/enabled`, {
    sysDictItemId,
    enabled,
  });
}
export function deleteSysDictItemById(sysDictItemId: string) {
  return requestClient.post<null>(`${base}/delete-by-id`, undefined, {
    params: { sysDictItemId },
  });
}
