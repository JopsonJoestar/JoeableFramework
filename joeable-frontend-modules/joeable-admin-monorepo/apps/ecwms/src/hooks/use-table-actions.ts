import type { MaybeRefOrGetter, TemplateRef } from 'vue';

import { computed, toValue } from 'vue';

import { usePreferences } from '@vben/preferences';

import { useElementSize } from '@vueuse/core';

// 同步调整固定列和行内按钮数量，字典双栏及抽屉按表格实际宽度布局。
export function useTableActions(
  actionContainer: TemplateRef<HTMLElement>,
  layout: MaybeRefOrGetter<
    'compact' | 'file' | 'resource' | 'standard' | 'user' | 'view'
  > = 'standard',
) {
  const { isMobile, locale } = usePreferences();
  const { width } = useElementSize(actionContainer);
  const english = computed(() => locale.value === 'en-US');
  const maxVisible = computed(() => {
    if (toValue(layout) === 'view') return undefined;
    if (isMobile.value || (width.value > 0 && width.value < 560)) return 0;
    if (toValue(layout) === 'user') return 2;
    if (toValue(layout) === 'resource' && width.value < 1200) return 2;
    if (
      toValue(layout) !== 'compact' &&
      width.value > 0 &&
      width.value < (english.value ? 1060 : 960)
    )
      return 2;
    return undefined;
  });
  const actionWidth = computed(() => {
    const mode = toValue(layout);
    if (mode === 'view') return isMobile.value ? 80 : 96;
    if (maxVisible.value === 0) return 68;
    if (mode === 'compact') return english.value ? 226 : 204;
    if (maxVisible.value === 2) return english.value ? 280 : 236;
    if (mode === 'file') return english.value ? 288 : 222;
    return english.value ? 428 : 370;
  });
  return { actionWidth, maxVisible };
}
