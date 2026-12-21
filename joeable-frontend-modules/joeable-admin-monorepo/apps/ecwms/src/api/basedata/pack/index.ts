import type { PageResult } from '@vben/types';

import type { PackQuery, PackRow, PackSave, PackTrial } from './model';

import { requestClient } from '@joeable/core/api/request';
const base = '/basedata/pack';

export function getPackPage(params: PackQuery, signal: AbortSignal) {
  return requestClient.get<PageResult<PackRow>>(`${base}/page`, {
    params,
    signal,
  });
}
export function getPackById(packId: string, signal?: AbortSignal) {
  return requestClient.get<PackRow>(`${base}/get-by-id`, {
    params: { packId },
    signal,
  });
}
export function savePack(data: PackSave) {
  return requestClient.post<string>(
    `${base}/${data.packId ? 'update-by-id' : 'create'}`,
    data,
  );
}
export function setPackEnabled({ packId, version }: PackRow, enabled: boolean) {
  return requestClient.post<boolean>(`${base}/enabled`, {
    packId,
    version,
    enabled,
  });
}
export function deletePackById({ packId, version }: PackRow) {
  return requestClient.post<null>(`${base}/delete-by-id`, { packId, version });
}
export function convertPack(data: PackTrial) {
  return requestClient.post<number | string>(`${base}/convert`, data);
}
