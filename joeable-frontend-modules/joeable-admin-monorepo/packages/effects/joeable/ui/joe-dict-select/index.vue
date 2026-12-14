<script setup lang="ts">
import type { JoeDictSelectProps } from '../../dict/types';

import { computed, ref } from 'vue';

import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@vben-core/shadcn-ui';

import { useJoeDict } from '../../hooks/use-joe-dict';

defineOptions({ inheritAttrs: false });
const props = defineProps<JoeDictSelectProps>();
const emit = defineEmits<{ blur: [event: FocusEvent] }>();
const model = defineModel<string | string[]>();
const open = ref(false);
const dict = useJoeDict(() => props.dictCode);
const { loading } = dict;
const selected = computed(() => {
  if (Array.isArray(model.value)) return model.value;
  return model.value ? [model.value] : [];
});
const display = computed(() => selected.value.map(dict.getLabel).join(', '));
const choices = computed(() =>
  dict.items.value.filter(
    ({ code, enabled }) =>
      (enabled && (!props.allowedCodes || props.allowedCodes.includes(code))) ||
      selected.value.includes(code),
  ),
);

function update(value: unknown) {
  if (typeof value === 'string' || Array.isArray(value)) model.value = value;
}

function onBlur(event: FocusEvent) {
  if (!open.value) emit('blur', event);
}
</script>

<template>
  <div class="relative flex min-w-0 items-center" :class="$attrs.class">
    <Select
      v-model:open="open"
      :model-value="model"
      :multiple="multiple"
      :disabled="disabled || loading"
      @update:model-value="update"
    >
      <SelectTrigger
        v-bind="{ ...$attrs, class: undefined }"
        :aria-busy="loading"
        class="data-[size=default]:h-8 w-full min-w-0 rounded-md"
        :class="{ 'pe-12': allowClear && display }"
        @blur="onBlur"
      >
        <SelectValue
          :placeholder="placeholder"
          class="min-w-0 flex-1 truncate text-start"
        >
          <span class="truncate">{{ display || placeholder }}</span>
        </SelectValue>
      </SelectTrigger>
      <SelectContent>
        <SelectItem
          v-for="item in choices"
          :key="item.code"
          :value="item.code"
          :disabled="
            !item.enabled ||
            disabledCodes?.includes(item.code) ||
            (!!allowedCodes && !allowedCodes.includes(item.code))
          "
        >
          {{ item.label }}
        </SelectItem>
      </SelectContent>
    </Select>
    <button
      v-if="allowClear && display && !disabled && !loading"
      class="text-muted-foreground hover:text-foreground absolute end-7 size-6 rounded-sm text-base"
      type="button"
      aria-label="Clear"
      @click.stop="model = multiple ? [] : undefined"
    >
      ×
    </button>
  </div>
</template>
