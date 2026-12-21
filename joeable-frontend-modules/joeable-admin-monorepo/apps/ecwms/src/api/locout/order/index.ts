import type { PageResult } from '@vben/types';

import type { LocoutOrderDetail } from './model';

import type { ExtFieldConfigRow } from '#/api/basedata/ext-field-config/model';
import type {
  BaseOption,
  OptionQuery,
  OptionSource,
} from '#/api/basedata/shared/options/model';
import type { SkuCatalogDetail } from '#/api/basedata/sku/model';

import { requestClient } from '@joeable/core/api/request';

import { documentApi } from '#/api/shared/document';

const orderPath = '/locout/order';
export const locoutOrderApi = documentApi<LocoutOrderDetail>(
  orderPath,
  'locoutOrderId',
);

export function availableItems(locoutOrderId: string, signal: AbortSignal) {
  return requestClient.get<LocoutOrderDetail>(`${orderPath}/available-items`, {
    params: { locoutOrderId },
    signal,
  });
}
export function getPartners(
  _source: OptionSource,
  params: OptionQuery,
  signal?: AbortSignal,
) {
  return requestClient.get<PageResult<BaseOption>>(`${orderPath}/partners`, {
    params,
    signal,
  });
}
export function getProduct(
  warehouseId: string,
  entrusterId: string,
  skuId: string,
  signal: AbortSignal,
) {
  return requestClient.get<SkuCatalogDetail>(`${orderPath}/product`, {
    params: { warehouseId, entrusterId, skuId },
    signal,
  });
}
export function getFields(
  warehouseId: string,
  entrusterId: string,
  signal: AbortSignal,
) {
  return requestClient.get<ExtFieldConfigRow[]>(`${orderPath}/fields`, {
    params: { warehouseId, entrusterId },
    signal,
  });
}

export function batchAuditOrders(
  items: { locoutOrderId: string; version: number }[],
) {
  return requestClient.post<null>(`${orderPath}/batch-audit`, { items });
}
