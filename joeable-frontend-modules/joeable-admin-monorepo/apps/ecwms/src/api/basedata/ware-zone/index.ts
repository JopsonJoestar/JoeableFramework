import type { PageResult } from '@vben/types';

import type { WareZoneQuery, WareZoneRow, WareZoneSave } from './model';

import { requestClient } from '@joeable/core/api/request';

const base = '/basedata/ware-zone';

export function getWareZonePage(params: WareZoneQuery, signal?: AbortSignal) {
  return requestClient.get<PageResult<WareZoneRow>>(`${base}/page`, {
    params,
    signal,
  });
}
export function getWareZoneById(wareZoneId: string) {
  return requestClient.get<WareZoneRow>(`${base}/get-by-id`, {
    params: { wareZoneId },
  });
}
export function saveWareZone(data: WareZoneSave) {
  return requestClient.post<string>(
    `${base}/${data.wareZoneId ? 'update-by-id' : 'create'}`,
    data,
  );
}
export function setWareZoneEnabled({
  wareZoneId,
  version,
  enabled,
}: WareZoneRow) {
  return requestClient.post<boolean>(`${base}/enabled`, {
    wareZoneId,
    version,
    enabled: !enabled,
  });
}
export function deleteWareZoneById({ wareZoneId, version }: WareZoneRow) {
  return requestClient.post<null>(`${base}/delete-by-id`, {
    wareZoneId,
    version,
  });
}
