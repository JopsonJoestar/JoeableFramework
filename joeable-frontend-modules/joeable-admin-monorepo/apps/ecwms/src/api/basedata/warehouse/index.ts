import type { PageResult } from '@vben/types';

import type { WarehouseQuery, WarehouseRow, WarehouseSave } from './model';

import { requestClient } from '@joeable/core/api/request';

const base = '/basedata/warehouse';

export function getWarehousePage(params: WarehouseQuery, signal?: AbortSignal) {
  return requestClient.get<PageResult<WarehouseRow>>(`${base}/page`, {
    params,
    signal,
  });
}
export function getWarehouseById(warehouseId: string) {
  return requestClient.get<WarehouseRow>(`${base}/get-by-id`, {
    params: { warehouseId },
  });
}
export function saveWarehouse(data: WarehouseSave) {
  return requestClient.post<string>(
    `${base}/${data.warehouseId ? 'update-by-id' : 'create'}`,
    data,
  );
}
export function setWarehouseEnabled({
  warehouseId,
  version,
  enabled,
}: WarehouseRow) {
  return requestClient.post<boolean>(`${base}/enabled`, {
    warehouseId,
    version,
    enabled: !enabled,
  });
}
export function deleteWarehouseById({ warehouseId, version }: WarehouseRow) {
  return requestClient.post<null>(`${base}/delete-by-id`, {
    warehouseId,
    version,
  });
}
