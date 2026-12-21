import type { PageResult } from '@vben/types';

import type {
  ContractId,
  ContractOption,
  ContractPeriod,
  ContractRow,
  ContractWrite,
} from './model';

import type {
  BaseOption,
  OptionQuery,
  OptionSource,
} from '#/api/basedata/shared/options/model';
import type { TermAction, TermsPage } from '#/api/cost/shared/terms/model';

import { requestClient } from '@joeable/core/api/request';

const path = '/cost/contract';

export function contractOptions(warehouseId: string) {
  return requestClient.get<ContractOption[]>(`${path}/options`, {
    params: { warehouseId },
  });
}
export function contractPeriods(costContractId: string, date: string) {
  return requestClient.get<ContractPeriod>(`${path}/periods`, {
    params: { costContractId, date },
  });
}
export function contractPartners(
  _source: OptionSource,
  params: OptionQuery,
  signal?: AbortSignal,
) {
  return requestClient.get<PageResult<BaseOption>>(`${path}/partners`, {
    params,
    signal,
  });
}
export function contractPage(params: TermsPage, signal: AbortSignal) {
  return requestClient.get<PageResult<ContractRow>>(`${path}/page`, {
    params,
    signal,
  });
}
export function getContract(costContractId: string, signal?: AbortSignal) {
  return requestClient.get<ContractRow>(`${path}/get-by-id`, {
    params: { costContractId },
    signal,
  });
}
export function saveContract(data: ContractWrite, id?: ContractId) {
  return requestClient.post<string>(
    `${path}/${id ? 'update-by-id' : 'create'}`,
    { ...data, ...id },
  );
}
export function changeContract(
  action: TermAction,
  data: ContractId & { enabled?: boolean; audit?: boolean },
) {
  return requestClient.post<null>(`${path}/${action}`, data);
}
export function reviseContract(data: ContractId) {
  return requestClient.post<string>(`${path}/revise`, data);
}
