<script setup lang="ts">
import type { JoeDictCode } from '../../dict/types';

import { computed } from 'vue';

import Tag from 'antdv-next/dist/tag/index';

import { getDictTagProps } from '../../dict/colors';
import { useJoeDict } from '../../hooks/use-joe-dict';

const props = withDefaults(
  defineProps<{
    dictCode: string;
    code?: JoeDictCode | null;
    placeholder?: string;
    text?: boolean;
  }>(),
  { code: null, placeholder: '' },
);

const dict = useJoeDict(() => props.dictCode);
const item = computed(() => dict.getItem(props.code));
const label = computed(() => dict.getLabel(props.code) || props.placeholder);
</script>

<template>
  <Tag
    v-if="code !== null && code !== '' && !text"
    v-bind="getDictTagProps(item?.color)"
    :class="{ 'opacity-60': item?.enabled === false }"
  >
    <span>{{ label }}<slot></slot></span>
  </Tag>
  <span v-else-if="label">{{ label }}</span>
</template>
