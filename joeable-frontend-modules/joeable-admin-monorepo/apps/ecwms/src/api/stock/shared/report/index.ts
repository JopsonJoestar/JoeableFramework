import type { Filters, Report, ReportResult, View } from './model';

import { requestClient } from '@joeable/core/api/request';

export function queryReport(
  report: Report,
  view: View,
  params: Filters,
  signal: AbortSignal,
) {
  return requestClient.get<ReportResult>(
    `/stock/${report.toLowerCase()}/${view}`,
    { params, signal },
  );
}
