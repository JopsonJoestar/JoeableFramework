import type { DocumentRow } from '#/views/locin/shared/document/locin-document';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useReportPreview } from '@joeable/designer/preview';

export function useLocinOrderPrint() {
  const { hasPermission } = useSysRights();
  const { printing, previewReport } = useReportPreview();

  function canPrintOrder(row: DocumentRow) {
    return (
      !('locinJobId' in row) &&
      row.locinStatus >= 10 &&
      hasPermission('Ecwms:Locin:Order:GetById') &&
      hasPermission('Ecwms:Locin:Order:Print')
    );
  }

  async function printOrder(row: DocumentRow) {
    if ('locinJobId' in row || !canPrintOrder(row)) return;
    await previewReport('ECWMS_LOCIN_ORDER', {
      locinOrderId: row.locinOrderId,
    });
  }

  return { canPrintOrder, printing, printOrder };
}
