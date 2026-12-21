<script setup lang="ts">
import type { ReportFormatPreview } from '../../../../api/designer/sys-report/model';

import { computed, onBeforeUnmount, ref, useId, watch } from 'vue';

import { $t } from '@joeable/core/locales';
import { Alert, Input, Modal, Select } from 'antdv-next';

import { doFormatPreview } from '../../../../api/designer/sys-report';
import { extractRequestErrorMessage } from '../../../../api/designer/sys-report/sys-report-error';
import { numberFormats, numberFormatState } from '../engine/formats';

const props = defineProps<{
  open: boolean;
  format: string;
  sampleValue: string;
  sampleType: ReportFormatPreview['sampleType'];
}>();
const emit = defineEmits<{ close: []; apply: [format: string] }>();
const controlId = useId();
const pattern = ref('');
const sample = ref('');
const selectedType = ref<ReportFormatPreview['sampleType']>('NUMBER');
const result = ref('');
const error = ref('');
const pending = ref(false);
const category = computed(() => numberFormatState(pattern.value));
let timer: ReturnType<typeof setTimeout> | undefined;
let revision = 0;

function cancelPending() {
  clearTimeout(timer);
  revision++;
}
async function preview() {
  clearTimeout(timer);
  const request = ++revision;
  pending.value = true;
  error.value = '';
  try {
    if (pattern.value.length > 100)
      throw new Error($t('designer.limitFormatCodesTo100Characters'));
    if (sample.value.length > 1000)
      throw new Error($t('designer.limitSampleValuesTo1000Characters'));
    const value = await doFormatPreview({
      format: pattern.value,
      sampleValue: sample.value,
      sampleType: selectedType.value,
    });
    if (!props.open || request !== revision) return false;
    result.value = value;
    return true;
  } catch (error_) {
    if (props.open && request === revision)
      error.value = extractRequestErrorMessage(
        error_,
        $t('designer.couldNotFormatSample'),
      );
    return false;
  } finally {
    if (request === revision) pending.value = false;
  }
}
function chooseCategory(value: unknown) {
  if (value === 'custom') return;
  pattern.value = String(value);
  if (pattern.value.startsWith('date:')) {
    selectedType.value = 'TEXT';
    sample.value =
      pattern.value === 'date:HH:mm:ss' ? '10:11:12' : '2026-10-15 10:11:12';
  } else if (pattern.value) {
    selectedType.value = 'NUMBER';
    if (!/^[+-]?\d+(?:\.\d+)?$/.test(sample.value)) sample.value = '1234.5678';
  }
}
async function apply() {
  if (pending.value || error.value) return;
  if (await preview()) emit('apply', pattern.value);
}
watch(
  () => props.open,
  (open) => {
    cancelPending();
    if (open) {
      pattern.value = props.format;
      sample.value = props.sampleValue;
      selectedType.value = props.sampleType;
      result.value = '';
      void preview();
    } else pending.value = false;
  },
  { immediate: true },
);
watch(
  [pattern, sample, selectedType],
  () => {
    if (!props.open) return;
    cancelPending();
    pending.value = true;
    error.value = '';
    timer = setTimeout(() => void preview(), 250);
  },
  { flush: 'sync' },
);
onBeforeUnmount(cancelPending);
</script>

<template>
  <Modal
    :open="open"
    :title="$t('designer.formatSettings')"
    :ok-text="$t('designer.apply')"
    :cancel-text="$t('designer.cancel')"
    :width="560"
    :confirm-loading="pending"
    :ok-button-props="{ disabled: pending || !!error }"
    @ok="apply"
    @cancel="emit('close')"
  >
    <div class="format-fields">
      <label :for="`${controlId}-category`">{{
        $t('designer.formatCategory')
      }}</label>
      <Select
        :id="`${controlId}-category`"
        :aria-label="$t('designer.formatCategory')"
        :value="category.value"
        :options="numberFormats"
        @change="chooseCategory"
      />
      <label :for="`${controlId}-pattern`">{{
        $t('designer.formatCode')
      }}</label>
      <Input
        :id="`${controlId}-pattern`"
        v-model:value="pattern"
        :aria-label="$t('designer.formatCode')"
        :maxlength="100"
        :placeholder="$t('designer.formatExample')"
      />
      <label :for="`${controlId}-type`">{{ $t('designer.sampleType') }}</label>
      <Select
        :id="`${controlId}-type`"
        v-model:value="selectedType"
        :aria-label="$t('designer.sampleType')"
        :options="[
          { value: 'NUMBER', label: $t('designer.number') },
          { value: 'TEXT', label: $t('designer.textDate') },
        ]"
      />
      <label :for="`${controlId}-sample`">{{
        $t('designer.sampleValue')
      }}</label>
      <Input
        :id="`${controlId}-sample`"
        v-model:value="sample"
        :aria-label="$t('designer.sampleValue')"
        :maxlength="1000"
      />
      <span>{{ $t('designer.display') }}</span>
      <output aria-live="polite" class="format-result">{{
        pending
          ? $t('designer.calculating')
          : error
            ? $t('designer.invalidSample')
            : result || $t('designer.emptyLabel')
      }}</output>
    </div>
    <Alert v-if="error" class="mt-3" type="error" :message="error" show-icon />
    <p class="format-help">
      {{ $t('designer.formatNote') }}
    </p>
  </Modal>
</template>

<style scoped>
.format-fields {
  display: grid;
  grid-template-columns: 80px minmax(0, 1fr);
  align-items: center;
  gap: 12px;
  padding-top: 12px;
}
.format-fields label,
.format-fields > span {
  font-size: 13px;
}
.format-result {
  padding: 12px;
  min-height: 44px;
  background: hsl(var(--muted));
  border: 1px solid hsl(var(--border));
  border-radius: 4px;
  overflow-wrap: anywhere;
  font-variant-numeric: tabular-nums;
}
.format-help {
  margin-top: 16px;
  font-size: 12px;
  line-height: 1.7;
  color: hsl(var(--muted-foreground));
}
</style>
