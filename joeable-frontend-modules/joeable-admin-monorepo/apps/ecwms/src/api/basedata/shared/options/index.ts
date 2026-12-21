import type { PageResult } from '@vben/types';

import type { BaseOption, OptionQuery, OptionSource } from './model';

import { requestClient } from '@joeable/core/api/request';

export function getBaseOptions(
  source: OptionSource,
  params: OptionQuery,
  signal?: AbortSignal,
) {
  return requestClient.get<PageResult<BaseOption>>(
    `/basedata/${source}/options`,
    {
      params,
      signal,
    },
  );
}
