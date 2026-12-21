import type {
  CalculationResult,
  ContractPreview,
  ContractRequest,
  PreviewRequest,
} from './model';

import { requestClient } from '@joeable/core/api/request';

const path = '/cost/calculate';
export function previewCosts(data: PreviewRequest, signal: AbortSignal) {
  return requestClient.post<ContractPreview[]>(`${path}/preview`, data, {
    signal,
  });
}
export function generateCosts(
  warehouseId: string,
  contracts: ContractRequest[],
) {
  return requestClient.post<CalculationResult[]>(`${path}/generate`, {
    warehouseId,
    contracts,
  });
}
