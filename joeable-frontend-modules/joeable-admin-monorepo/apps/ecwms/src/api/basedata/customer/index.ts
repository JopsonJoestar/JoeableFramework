import type { ValidationRequestConfig } from '@joeable/core/api/request';

import type { PageResult } from '@vben/types';

import type {
  ChildTab,
  CustomerChanges,
  CustomerDetail,
  CustomerQuery,
  CustomerRow,
  CustomerSave,
} from './model';

import { requestClient } from '@joeable/core/api/request';

const base = '/basedata/customer';

export function getCustomerPage(params: CustomerQuery, signal?: AbortSignal) {
  return requestClient.get<PageResult<CustomerRow>>(`${base}/page`, {
    params,
    signal,
  });
}

export function getCustomerById(customerId: string, signal?: AbortSignal) {
  return requestClient.get<CustomerDetail>(`${base}/get-by-id`, {
    params: { customerId },
    signal,
  });
}

export function getCustomerAccount(customerBankId: string) {
  return requestClient.get<string>(`${base}/account`, {
    params: { customerBankId },
  });
}

export function saveCustomer(
  data: CustomerSave,
  config?: ValidationRequestConfig,
) {
  return requestClient.post<string>(
    `${base}/${data.customerId ? 'update-by-id' : 'create'}`,
    data,
    config,
  );
}

export function setCustomerEnabled(
  { customerId, version }: CustomerRow,
  enabled: boolean,
) {
  return requestClient.post<boolean>(`${base}/enabled`, {
    customerId,
    version,
    enabled,
  });
}

export function deleteCustomerById({ customerId, version }: CustomerRow) {
  return requestClient.post<null>(`${base}/delete-by-id`, {
    customerId,
    version,
  });
}

const actions = { contacts: 'contact', banks: 'bank', relations: 'relation' };
export function saveCustomerDetails(
  tab: ChildTab,
  { customerId, version }: CustomerRow,
  changes: CustomerChanges,
  config?: ValidationRequestConfig,
) {
  return requestClient.post<string>(
    `${base}/${actions[tab]}`,
    { customerId, version, ...changes },
    config,
  );
}
