import type { PageQuery, PageResult } from '@vben/types';

import { requestClient } from '@joeable/core/api/request';

export function page<T>(url: string) {
  return (params: PageQuery, signal: AbortSignal) =>
    requestClient.get<PageResult<T>>(url, { params, signal });
}
