import type { AnalysisResult, Filters, Module, View } from './model';

import { requestClient } from '@joeable/core/api/request';

export function queryAnalysis(
  module: Module,
  view: View,
  params: Filters,
  signal: AbortSignal,
) {
  return requestClient.get<AnalysisResult>(`/analysis/${module}/${view}`, {
    params,
    signal,
  });
}
