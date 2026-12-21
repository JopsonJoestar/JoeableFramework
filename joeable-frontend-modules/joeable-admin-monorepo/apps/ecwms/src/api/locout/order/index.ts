import type { PageQuery, PageResult } from '@vben/types';

import type { Change, DocumentRow, DocumentType } from './model';

import type { ExtFieldConfigRow } from '#/api/basedata/ext-field-config/model';
import type {
  BaseOption,
  OptionQuery,
  OptionSource,
} from '#/api/basedata/options/model';
import type { LocinProduct, LocoutOrderDetail } from '#/api/locout/job/model';

import { requestClient } from '@joeable/core/api/request';

import { jobPath } from '#/api/locout/job';

const orderPath = '/locout/order';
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
    params: { [type === 'job' ? 'locoutJobId' : 'locoutOrderId']: id, edit },
    signal,
  });
}
export function saveDocument(
  type: DocumentType,
  editing: boolean,
  data: object,
) {
  let op = editing ? 'update-by-id' : 'create';
  if (
    !editing &&
    type === 'job' &&
    'locoutOrderId' in data &&
    data.locoutOrderId
  )
    op = 'create-from-order';
  return requestClient.post<string>(`${documentPaths[type]}/${op}`, data);
}
export function changeDocument(
  type: DocumentType,
  row: DocumentRow,
  action: Change,
) {
  const key =
    'locoutJobId' in row
      ? { locoutJobId: row.locoutJobId }
      : { locoutOrderId: row.locoutOrderId };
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

export function batchDocuments(
  type: DocumentType,
  selected: DocumentRow[],
  assign: boolean,
) {
  const items = selected.map((row) =>
    'locoutJobId' in row
      ? { locoutJobId: row.locoutJobId, version: row.version }
      : { locoutOrderId: row.locoutOrderId, version: row.version },
  );
  return requestClient.post<null>(
    assign ? `${jobPath}/batch-create` : `${documentPaths[type]}/batch-audit`,
    { items },
  );
}
