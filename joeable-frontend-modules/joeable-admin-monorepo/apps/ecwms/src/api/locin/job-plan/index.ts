import type { LocinJobDetail } from '../job/model';
import type { PlanAdvice, PlanInput, PlanRecord } from './model';

import { requestClient } from '@joeable/core/api/request';

import { jobVersion } from '../job/locin-job-version';

const plan = '/locin/job-plan';
export const locinJobPlanApi = {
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
};
