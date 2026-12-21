import { requestClient } from '@joeable/core/api/request';

import { standardApi } from '../shared/standard-data';

export const unitApi = standardApi('unit');

export function convertUnit(
  sourceCode: string,
  targetCode: string,
  quantity: string,
) {
  return requestClient.post<string>('/basedata/unit/convert', {
    sourceCode,
    targetCode,
    quantity,
  });
}
