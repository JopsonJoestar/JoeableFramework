import type { MaybeRefOrGetter } from 'vue';

import { computed, toValue } from 'vue';

import { usePreferences } from '@vben/preferences';

import { useResponsive } from 'antdv-next';

export function useTableActions(
  layout: MaybeRefOrGetter<
    'compact' | 'file' | 'resource' | 'single' | 'standard' | 'user' | 'view'
  > = 'standard',
) {
  const { isMobile, locale } = usePreferences();
  const { laptop } = useResponsive();
  const english = computed(() => locale.value === 'en-US');
  const maxVisible = computed(() => {
    const mode = toValue(layout);
    if (mode === 'view') return undefined;
    // 平板横向空间有限，固定操作列只保留「更多」入口。
    if (isMobile.value || !laptop.value) return 0;
    if (mode === 'single') return 1;
    if (mode === 'user' || mode === 'resource') return 2;
    return undefined;
  });
  const actionWidth = computed(() => {
    const mode = toValue(layout);
    if (mode === 'view') return isMobile.value ? 80 : 96;
    if (maxVisible.value === 0) return 68;
    if (mode === 'single') return english.value ? 204 : 162;
    if (mode === 'compact') return english.value ? 226 : 204;
    if (maxVisible.value === 2) return english.value ? 280 : 236;
    if (mode === 'file') return english.value ? 288 : 222;
    return english.value ? 428 : 370;
  });
  return { actionWidth, maxVisible };
}
