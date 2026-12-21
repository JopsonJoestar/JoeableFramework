import type { PageResult } from '@vben/types';

import type {
  WareBinCapacity,
  WareBinCapacityQuery,
  WareBinChanges,
  WareBinQuery,
  WareBinRow,
  WareBinSave,
  WareBinSelection,
} from './model';

import { requestClient } from '@joeable/core/api/request';

const base = '/basedata/ware-bin';

export function getWareBinPage(params: WareBinQuery, signal?: AbortSignal) {
  return requestClient.get<PageResult<WareBinRow>>(`${base}/page`, {
    params,
    signal,
  });
}
export function getWareBinById(wareBinId: string) {
  return requestClient.get<WareBinRow>(`${base}/get-by-id`, {
    params: { wareBinId },
  });
}
export function saveWareBin(data: WareBinSave) {
  return requestClient.post<string>(
    `${base}/${data.wareBinId ? 'update-by-id' : 'create'}`,
    data,
  );
}
export function setWareBinEnabled({ wareBinId, version, enabled }: WareBinRow) {
  return requestClient.post<boolean>(`${base}/enabled`, {
    wareBinId,
    version,
    enabled: !enabled,
  });
}
export function deleteWareBinById({ wareBinId, version }: WareBinRow) {
  return requestClient.post<null>(`${base}/delete-by-id`, {
    wareBinId,
    version,
  });
}

export function createWareBins(warehouseId: string, items: WareBinSave[]) {
  return requestClient.post<number>(`${base}/batch-create`, {
    warehouseId,
    items,
  });
}
export function updateWareBins(
  warehouseId: string,
  items: WareBinSelection[],
  changes: WareBinChanges,
) {
  return requestClient.post<number>(`${base}/batch-update`, {
    warehouseId,
    items,
    ...changes,
  });
}
export function getWareBinCapacity(
  params: WareBinCapacityQuery,
  signal: AbortSignal,
) {
  return requestClient.get<WareBinCapacity>(`${base}/capacity`, {
    params,
    signal,
  });
}
