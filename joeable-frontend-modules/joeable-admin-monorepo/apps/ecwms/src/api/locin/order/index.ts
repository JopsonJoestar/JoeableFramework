import type { PageQuery, PageResult } from '@vben/types';

import type { Change, DocumentRow, DocumentType } from './model';

import type { ExtFieldConfigRow } from '#/api/basedata/ext-field-config/model';
import type {
  BaseOption,
  OptionQuery,
  OptionSource,
} from '#/api/basedata/options/model';
import type { LocinOrderDetail, LocinProduct } from '#/api/locin/job/model';

import { requestClient } from '@joeable/core/api/request';

import { jobPath } from '#/api/locin/job';

const orderPath = '/locin/order';
const documentPaths = { job: jobPath, order: orderPath };

export function getDocuments(
  type: DocumentType,
  params: PageQuery,
  signal: AbortSignal,
) {
  return requestClient.get<PageResult<DocumentRow>>(
    `${documentPaths[type]}/page`,
    {
      params,
      signal,
    },
  );
}
export function getDocument(
  type: DocumentType,
  id: string,
  edit = false,
  signal?: AbortSignal,
) {
  return requestClient.get<DocumentRow>(`${documentPaths[type]}/get-by-id`, {
    params: { [type === 'job' ? 'locinJobId' : 'locinOrderId']: id, edit },
    signal,
  });
}
export function saveDocument(
  type: DocumentType,
  editing: boolean,
  data: object,
) {
  return requestClient.post<string>(
    `${documentPaths[type]}/${editing ? 'update-by-id' : 'create'}`,
    data,
  );
}
export function changeDocument(
  type: DocumentType,
  row: DocumentRow,
  action: Change,
) {
  const key =
    'locinJobId' in row
      ? { locinJobId: row.locinJobId }
      : { locinOrderId: row.locinOrderId };
  return requestClient.post<null>(
    `${documentPaths[type]}/${action === 'withdraw' ? 'audit' : action}`,
    {
      ...key,
      version: row.version,
      audit:
        action === 'audit' || action === 'withdraw'
          ? action === 'audit'
          : undefined,
    },
  );
}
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
  return requestClient.get<LocinProduct>(`${orderPath}/product`, {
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
