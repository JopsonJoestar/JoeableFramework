import type { LocinJobDetail } from '../job/model';
import type { PendingPutaway, PutInput, PutRecord } from './model';

import { requestClient } from '@joeable/core/api/request';

import { jobVersion } from '../job/locin-job-version';

const put = '/locin/job-put';
export const locinJobPutApi = {
  pending: (locinJobId: string, barcode?: string) =>
    requestClient.get<PendingPutaway[]>(`${put}/pending-putaway`, {
      params: { locinJobId, barcode },
    }),
  putaway: (data: PutInput) =>
    requestClient.post<string>(`${put}/putaway`, data),
  puts: (locinJobId: string, signal: AbortSignal) =>
    requestClient.get<PutRecord[]>(`${put}/records`, {
      params: { locinJobId },
      signal,
    }),
  cancelPutaway: (job: LocinJobDetail, stockEventId: string) =>
    requestClient.post<null>(`${put}/cancel-putaway`, {
      ...jobVersion(job),
      stockEventId,
    }),
};
