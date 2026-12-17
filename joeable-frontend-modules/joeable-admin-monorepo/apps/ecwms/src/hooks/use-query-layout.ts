import type { Ref, TemplateRef } from 'vue';

import type { ExtendedFormApi, FormValues } from '@vben/common-ui';

import type { ComponentPropsMap, ComponentType } from '#/adapter/component';

import { computed, ref, shallowRef, watch } from 'vue';

import { useElementSize } from '@vueuse/core';

type QueryForm = Pick<
  ExtendedFormApi<FormValues, ComponentType, ComponentPropsMap>,
  'getState' | 'setState'
>;

// Vben 折叠时为操作区预留最后一格，宽表显示三个条件，窄表保留第一个。
export function useQueryLayout(
  container: TemplateRef<HTMLElement>,
  getForm: () => QueryForm,
  applied: Ref<object | undefined>,
) {
  const { width } = useElementSize(container);
  const collapsed = ref(true);
  const hiddenFields = shallowRef<string[]>([]);
  const columns = computed(() => {
    if (width.value >= 1000) return 4;
    if (width.value >= 660) return 2;
    return 1;
  });

  watch([columns, () => width.value > 0], ([count, visible]) => {
    if (!visible) return;
    const form = getForm();
    const schema = form.getState()?.schema ?? [];
    const fields = schema.flatMap((item) =>
      'fieldName' in item && item.fieldName ? [item.fieldName] : [],
    );
    hiddenFields.value = fields.slice(Math.max(1, count - 1));
    const hasRange = schema.some(
      (item) => 'component' in item && item.component === 'RangePicker',
    );
    let wrapperClass = count === 1 ? 'grid-cols-1' : 'grid-cols-2';
    if (count === 4) {
      wrapperClass = hasRange
        ? 'grid-cols-[minmax(0,1fr)_minmax(0,0.85fr)_minmax(320px,1.4fr)_minmax(238px,1fr)]'
        : 'grid-cols-4';
    }
    collapsed.value = true;
    form.setState({
      wrapperClass,
      actionWrapperClass: 'gap-2',
      collapsed: true,
      collapsedRows: 1,
      showCollapseButton: hiddenFields.value.length > 0,
      collapseTriggerResize: true,
      handleCollapsedChange(value) {
        collapsed.value = value;
      },
    });
  });

  // 只统计上一次提交的条件。停用、失败等值为 0 或 false，仍是有效筛选。
  return computed(() => {
    if (!collapsed.value || !applied.value) return 0;
    return Object.entries(applied.value).filter(
      ([key, value]) =>
        hiddenFields.value.includes(key) &&
        value !== null &&
        value !== undefined &&
        value !== '' &&
        (!Array.isArray(value) || value.length > 0),
    ).length;
  });
}
