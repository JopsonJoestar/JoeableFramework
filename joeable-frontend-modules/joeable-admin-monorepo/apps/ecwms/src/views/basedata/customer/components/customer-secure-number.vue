<script setup lang="ts">
import { computed, ref } from 'vue';

import { $t } from '@joeable/core/locales';
import { Button, Input } from 'antdv-next';

const props = defineProps<{
  disabled?: boolean;
  existing: boolean;
  maxlength: number;
  reveal?: () => Promise<string>;
}>();
const value = defineModel<string>('value');
const opened = ref(false);
const loading = ref(false);
const original = ref<string>();
const masked = computed(() => value.value?.includes('*'));
const locked = computed(
  () =>
    props.disabled ||
    (props.existing && (!props.reveal || (!!masked.value && !opened.value))),
);
const display = computed(() =>
  opened.value && masked.value ? original.value : value.value,
);
async function toggle() {
  if (loading.value || !props.reveal) return;
  if (opened.value) {
    opened.value = false;
    original.value = undefined;
    return;
  }
  loading.value = true;
  try {
    original.value = await props.reveal();
    opened.value = true;
  } finally {
    loading.value = false;
  }
}
</script>
<template>
  <div class="@container flex w-full min-w-0 items-center gap-2">
    <Input
      autocomplete="off"
      class="min-w-0 flex-1"
      :disabled="locked"
      :maxlength="maxlength"
      :value="display"
      @update:value="value = $event"
    />
    <Button
      v-if="existing && reveal && masked"
      :loading="loading"
      :title="$t(opened ? 'partner.mask' : 'partner.reveal')"
      type="link"
      size="small"
      @click="toggle"
    >
      <span class="hidden @[280px]:inline">
        {{ $t(opened ? 'partner.mask' : 'partner.reveal') }}
      </span>
      <span class="@[280px]:hidden">
        {{ $t(opened ? 'partner.maskShort' : 'common.action.detail') }}
      </span>
    </Button>
  </div>
</template>
