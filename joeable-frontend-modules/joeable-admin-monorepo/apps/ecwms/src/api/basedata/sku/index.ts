import type { PageResult } from '@vben/types';

import type {
  SkuDetail,
  SkuQuery,
  SkuRow,
  SkuSave,
  SkuScanResult,
} from './model';

import { requestClient } from '@joeable/core/api/request';
const base = '/basedata/sku';

export function getSkuPage(params: SkuQuery, signal: AbortSignal) {
  return requestClient.get<PageResult<SkuRow>>(`${base}/page`, {
    params,
    signal,
  });
}
export function getSkuById(skuId: string, signal?: AbortSignal) {
  return requestClient.get<SkuDetail>(`${base}/get-by-id`, {
    params: { skuId },
    signal,
  });
}
export function saveSku(data: SkuSave) {
  return requestClient.post<string>(
    `${base}/${data.skuId ? 'update-by-id' : 'create'}`,
    data,
  );
}
export function setSkuEnabled({ skuId, version }: SkuRow, enabled: boolean) {
  return requestClient.post<boolean>(`${base}/enabled`, {
    skuId,
    version,
    enabled,
  });
}
export function deleteSkuById({ skuId, version }: SkuRow) {
  return requestClient.post<null>(`${base}/delete-by-id`, { skuId, version });
}
export function getSkuByBarcode(
  entrusterId: string,
  barcode: string,
  warehouseId?: string,
) {
  return requestClient.get<SkuScanResult>(`${base}/get-by-barcode`, {
    params: { entrusterId, barcode, warehouseId },
  });
}
