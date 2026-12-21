import type { ReportAuthReference } from '../../../../api/designer/sys-report/model';

import { onBeforeUnmount, ref } from 'vue';

import { $t } from '@joeable/core/locales';

import { doExternalAuthReferences } from '../../../../api/designer/sys-report';
import { extractRequestErrorMessage } from '../../../../api/designer/sys-report/sys-report-error';
export function useDatasetOptions() {
  let alive = true;
  const authReferences = ref<ReportAuthReference[]>([]);
  const servicesError = ref('');
  const servicesLoading = ref(false);
  let serviceSequence = 0;
  async function loadOptions() {
    const sequence = ++serviceSequence;
    servicesLoading.value = true;
    servicesError.value = '';
    try {
      const result = await doExternalAuthReferences();
      if (alive && sequence === serviceSequence) authReferences.value = result;
    } catch (error) {
      if (alive && sequence === serviceSequence)
        servicesError.value = extractRequestErrorMessage(
          error,
          $t('designer.couldNotLoadDataSourceOptions'),
        );
    } finally {
      if (alive && sequence === serviceSequence) servicesLoading.value = false;
    }
  }

  onBeforeUnmount(() => {
    alive = false;
    serviceSequence++;
  });
  return {
    servicesError,
    servicesLoading,
    authReferences,
    loadOptions,
  };
}
