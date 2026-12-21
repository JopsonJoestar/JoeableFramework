import type { VbenFormSchema } from '@joeable/core/adapter/form';

import { $t } from '@joeable/core/locales';

export function pendingField(
  stages: string[],
  fieldName = 'pending',
  selected?: string,
): Extract<VbenFormSchema, { fieldName: string }> {
  return {
    fieldName,
    label: $t('analysis.tasks'),
    component: 'Select',
    defaultValue: selected,
    componentProps: {
      allowClear: true,
      options: stages.map((stage) => ({
        label: $t(`analysis.task${stage}`),
        value: fieldName === 'pending' && stage !== 'MOVE' ? stage : true,
      })),
    },
  };
}
