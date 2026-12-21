import { ref } from 'vue';
import { useRouter } from 'vue-router';

import { $t } from '@joeable/core/locales';
import { message } from 'antdv-next';

import { doRunByCode } from './api/designer/sys-report';

export function useReportPreview() {
  const router = useRouter();
  const printing = ref(false);

  async function previewReport(
    reportCode: string,
    parameters: Record<string, unknown>,
  ) {
    if (printing.value) return;
    const preview = window.open('about:blank', '_blank');
    if (!preview) {
      message.warning($t('designer.allowPopup'));
      return;
    }
    preview.opener = null;
    printing.value = true;
    try {
      const { runId } = await doRunByCode(reportCode, parameters);
      preview.location.replace(
        router.resolve({ name: 'ReportPreview', query: { runId } }).href,
      );
    } catch {
      preview.close();
    } finally {
      printing.value = false;
    }
  }

  return { printing, previewReport };
}
