import type { PageResult } from '@vben/types';

import type {
  Definition,
  Kind,
  RuleConfig,
  RuleQuery,
  RuleRow,
  Trial,
  TrialInput,
} from './model';

import { requestClient } from '@joeable/core/api/request';
export function ruleApi(kind: Kind) {
  const base = `/rule/${kind}-rule`;
  return {
    page: (params: RuleQuery, signal: AbortSignal) =>
      requestClient.get<PageResult<RuleRow>>(`${base}/page`, {
        params,
        signal,
      }),
    detail: (ruleId: string, signal?: AbortSignal) =>
      requestClient.get<RuleRow>(`${base}/get-by-id`, {
        params: { ruleId },
        signal,
      }),
    catalog: () => requestClient.get<Definition[]>(`${base}/catalog`),
    create: (data: RuleConfig) =>
      requestClient.post<string>(`${base}/create`, data),
    update: ({ ruleId, version }: RuleRow, config: RuleConfig) =>
      requestClient.post<string>(`${base}/update-by-id`, {
        ruleId,
        version,
        config,
      }),
    toggle: ({ ruleId, version, enabled }: RuleRow) =>
      requestClient.post<boolean>(`${base}/enabled`, {
        ruleId,
        version,
        enabled: !enabled,
      }),
    remove: ({ ruleId, version }: RuleRow) =>
      requestClient.post<null>(`${base}/delete-by-id`, { ruleId, version }),
    simulate: (data: TrialInput) =>
      requestClient.post<Trial>(`${base}/simulate`, data),
  };
}
