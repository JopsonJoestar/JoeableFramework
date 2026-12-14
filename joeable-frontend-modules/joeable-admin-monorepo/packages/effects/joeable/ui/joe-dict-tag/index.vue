<script setup lang="ts">
import { computed } from 'vue';

import { Badge } from '@vben-core/shadcn-ui';

import { dictColorClass } from '../../dict/colors';
import { useJoeDict } from '../../hooks/use-joe-dict';

const props = withDefaults(
  defineProps<{
    dictCode: string;
    code?: null | string;
    placeholder?: string;
    text?: boolean;
  }>(),
  { code: null, placeholder: '—' },
);

const dict = useJoeDict(() => props.dictCode);
const item = computed(() => dict.getItem(props.code));
const label = computed(() => dict.getLabel(props.code) || props.placeholder);
</script>

<template>
  <span v-if="text || !code">{{ label }}</span>
  <Badge
    v-else
    variant="outline"
    :class="[
      dictColorClass(item?.color),
      { 'opacity-60': item?.enabled === false },
    ]"
  >
    {{ label }}<slot></slot>
  </Badge>
</template>
