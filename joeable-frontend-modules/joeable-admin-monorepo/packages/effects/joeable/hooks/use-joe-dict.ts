import type { MaybeRefOrGetter } from 'vue';

import type { JoeDictCode } from '../dict/types';

import { computed, inject, toValue, watch } from 'vue';

import { joeDictKey } from '../dict/provider';

export function useJoeDict(dictCode: MaybeRefOrGetter<string>) {
  const source = inject(joeDictKey);
  if (!source) throw new Error('Missing JoeDict provider');

  const key = computed(() => toValue(dictCode));
  const items = computed(() => source.items.get(key.value) ?? []);
  const loading = computed(() => source.loading.has(key.value));
  const options = computed(() =>
    items.value
      .filter((item) => item.enabled)
      .map(({ code, label }) => ({ value: code, label })),
  );
  function getItem(code?: JoeDictCode | null) {
    return items.value.find((item) => item.code === code);
  }

  watch(
    key,
    (code) => {
      if (code) void source.load(code);
    },
    { immediate: true },
  );

  return {
    getColor: (code?: JoeDictCode | null) => getItem(code)?.color,
    getItem,
    getLabel: (code?: JoeDictCode | null) =>
      getItem(code)?.label ?? String(code ?? ''),
    items,
    loading,
    options,
    refresh: () => source.load(key.value, true),
  };
}
