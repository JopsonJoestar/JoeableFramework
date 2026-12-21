import type { LocinJobDetail } from '../job/model';
import type { BinScan, ReceiptInput, ReceiptRecord, TaskScan } from './model';

import { requestClient } from '@joeable/core/api/request';

import { jobVersion } from '../job/locin-job-version';

const act = '/locin/job-act';
export const locinJobActApi = {
  scanSku: (locinJobId: string, barcode: string) =>
    requestClient.get<TaskScan[]>(`${act}/scan-sku`, {
      params: { locinJobId, barcode },
    }),
  scanPallet: (locinJobId: string, palletNo: string) =>
    requestClient.get<TaskScan[]>(`${act}/scan-pallet`, {
      params: { locinJobId, palletNo },
    }),
  scanBin: (locinJobId: string, barcode: string) =>
    requestClient.get<BinScan>(`${act}/scan-bin`, {
      params: { locinJobId, barcode },
    }),
  receive: (data: ReceiptInput) =>
    requestClient.post<string>(`${act}/receive`, data),
  receipts: (locinJobId: string, signal: AbortSignal) =>
    requestClient.get<ReceiptRecord[]>(`${act}/records`, {
      params: { locinJobId },
      signal,
    }),
  cancelReceipt: (job: LocinJobDetail, stockEventId: string) =>
    requestClient.post<null>(`${act}/cancel-receipt`, {
      ...jobVersion(job),
      stockEventId,
    }),
  forceComplete: (job: LocinJobDetail, locinJobTaskItemId?: string) =>
    requestClient.post<null>(`${act}/force-complete`, {
      ...jobVersion(job),
      locinJobTaskItemId,
    }),
};
