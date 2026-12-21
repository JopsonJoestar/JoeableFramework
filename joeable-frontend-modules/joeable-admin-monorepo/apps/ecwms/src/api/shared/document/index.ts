import type { PageQuery, PageResult } from '@vben/types';

import type { Change } from './model';

import { requestClient } from '@joeable/core/api/request';

export function documentApi<Row>(
  path: string,
  idField: keyof Row & string,
  createAction?: (data: object) => string,
) {
  return {
    page(params: PageQuery, signal: AbortSignal) {
      return requestClient.get<PageResult<Row>>(`${path}/page`, {
        params,
        signal,
      });
    },
    detail(id: string, edit = false, signal?: AbortSignal) {
      return requestClient.get<Row>(`${path}/get-by-id`, {
        params: { [idField]: id, edit },
        signal,
      });
    },
    save(editing: boolean, data: object) {
      const action = editing
        ? 'update-by-id'
        : (createAction?.(data) ?? 'create');
      return requestClient.post<string>(`${path}/${action}`, data);
    },
    change(id: string, version: number, action: Change) {
      const audit = action === 'audit' || action === 'withdraw';
      return requestClient.post<null>(`${path}/${audit ? 'audit' : action}`, {
        [idField]: id,
        version,
        audit: audit ? action === 'audit' : undefined,
      });
    },
  };
}
