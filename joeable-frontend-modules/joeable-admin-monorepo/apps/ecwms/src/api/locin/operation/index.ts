import type { LocinJobDetail } from '../job/model';
import type {
  BinScan,
  PendingPutaway,
  PlanAdvice,
  PlanInput,
  PlanRecord,
  PutInput,
  PutRecord,
  ReceiptInput,
  ReceiptRecord,
  TaskScan,
} from './model';

import { requestClient } from '@joeable/core/api/request';

const act = '/locin/job-act';
const plan = '/locin/job-plan';
const put = '/locin/job-put';

export function jobVersion({ locinJobId, version }: LocinJobDetail) {
  return { locinJobId, version };
}

export const operationApi = {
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
  pending: (locinJobId: string, barcode?: string) =>
    requestClient.get<PendingPutaway[]>(`${put}/pending-putaway`, {
      params: { locinJobId, barcode },
    }),
  recommend: (locinJobId: string, stockItemId: string) =>
    requestClient.post<PlanAdvice>(`${plan}/recommend`, {
      locinJobId,
      stockItemId,
    }),
  createPlan: (data: PlanInput) =>
    requestClient.post<null>(`${plan}/create`, data),
  plans: (locinJobId: string, signal: AbortSignal) =>
    requestClient.get<PlanRecord[]>(`${plan}/list`, {
      params: { locinJobId },
      signal,
    }),
  cancelPlan: (job: LocinJobDetail, locinJobPlanItemId: string) =>
    requestClient.post<null>(`${plan}/cancel`, {
      ...jobVersion(job),
      locinJobPlanItemId,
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
