import type { PageResult } from '@vben/types';

import type { LocinOrderDetail } from './model';

import type { ExtFieldConfigRow } from '#/api/basedata/ext-field-config/model';
import type {
  BaseOption,
  OptionQuery,
  OptionSource,
} from '#/api/basedata/shared/options/model';
import type { SkuCatalogDetail } from '#/api/basedata/sku/model';

import { requestClient } from '@joeable/core/api/request';

import { documentApi } from '#/api/shared/document';

const orderPath = '/locin/order';
export const locinOrderApi = documentApi<LocinOrderDetail>(
  orderPath,
  'locinOrderId',
);

export function availableItems(locinOrderId: string, signal: AbortSignal) {
  return requestClient.get<LocinOrderDetail>(`${orderPath}/available-items`, {
    params: { locinOrderId },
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
