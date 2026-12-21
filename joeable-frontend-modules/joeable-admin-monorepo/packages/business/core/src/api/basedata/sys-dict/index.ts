import type { JoeDictItem } from '@joeable/ui';

import { requestClient } from '../../request';

export function getSysDictOptions(dictCodes: string[]) {
  return requestClient.post<Record<string, JoeDictItem[]>>(
    '/basedata/sys-dict/options',
    {
      dictCodes,
    },
  );
}
