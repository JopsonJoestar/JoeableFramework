<script setup lang="ts">
import type { WaveJobRow, WavePreview } from '#/api/locout/job-wave/model';

import { onScopeDispose, ref, shallowRef } from 'vue';

import { useVbenForm } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { Button, message } from 'antdv-next';

import { createWave, previewWave, waveCandidates } from '#/api/locout/job-wave';
import { useOperationDrawer } from '#/hooks/use-operation-drawer';

import {
  col,
  label,
  useLocoutExecutionGrid,
} from '../../shared/execution/use-locout-execution-grid';

const props = defineProps<{ warehouseId: string }>();
const emit = defineEmits<{ closed: []; success: [] }>();
const previews = shallowRef<WavePreview[]>([]);
const loading = ref(false);
let previewKey = '';
let revision = 0;
function invalidatePreview() {
  revision++;
  previews.value = [];
  previewKey = '';
}
onScopeDispose(invalidatePreview);
const { Grid, selected, selections, failed, loadingRows, refresh } =
  useLocoutExecutionGrid<WaveJobRow>({
    title: 'candidates',
    keyField: 'locoutJobId',
    query: waveCandidates,
    fixedWarehouseId: props.warehouseId,
    select: true,
    onSelectionChange: invalidatePreview,
    height: 334,
    columns: [
      { type: 'checkbox', width: 45, fixed: 'left' },
      col('locoutJobNo', 238),
      col('entrusterName', 154),
      col('carrierName'),
      col('bonded', 110, 'bonded'),
      col('locoutOrderNo', 229),
      col('platformCode'),
      col('sendingTime', 190),
    ],
  });
const [Form, form] = useVbenForm({
  handleValuesChange: invalidatePreview,
  wrapperClass: 'grid-cols-1 @[560px]:grid-cols-2',
  schema: [
    {
      fieldName: 'automatic',
      label: label('groupMode'),
      component: 'Select',
      defaultValue: 'manual',
      componentProps: {
        options: [
          { value: 'manual', label: label('manual') },
          { value: 'auto', label: label('automatic') },
        ],
        allowClear: false,
      },
    },
    {
      fieldName: 'remark',
      label: label('remark'),
      component: 'Input',
      componentProps: { maxlength: 500 },
    },
  ],
});
async function payload() {
  const values = await form.getValues();
  const items = selections().map((row) => ({
    id: row.locoutJobId,
    version: row.version,
  }));
  return {
    warehouseId: props.warehouseId,
    automatic: values.automatic === 'auto',
    items,
    remark: values.remark,
  };
}
async function preview() {
  if (loading.value || loadingRows.value || failed.value) return;
  invalidatePreview();
  const request = revision;
  loading.value = true;
  try {
    const data = await payload();
    if (data.items.length === 0) {
      message.warning(label('chooseRows'));
      return;
    }
    const key = JSON.stringify(data);
    const result = await previewWave(data);
    if (request !== revision || key !== JSON.stringify(await payload())) return;
    previewKey = key;
    previews.value = result;
  } finally {
    loading.value = false;
  }
}
const { Drawer, busy } = useOperationDrawer({
  title: label('newWave'),
  confirmText: label('createWave'),
  closed: () => emit('closed'),
  saved: () => emit('success'),
  changed: () => selected.value > 0,
  async submit() {
    const data = await payload();
    if (
      failed.value ||
      loadingRows.value ||
      previews.value.length === 0 ||
      JSON.stringify(data) !== previewKey
    ) {
      invalidatePreview();
      message.warning(label('previewFirst'));
      return false;
    }
    await createWave(data);
    return true;
  },
});
</script>
<template>
  <Drawer :show-confirm-button="previews.length > 0 && !failed && !loadingRows">
    <Form />
    <Grid>
      <template #empty>
        <Button v-if="failed" type="link" @click="refresh">
          {{ $t('common.message.retryHint') }}
        </Button>
        <span v-else-if="!loadingRows">{{
          $t('common.message.noMatches')
        }}</span>
      </template>
      <template #bonded="{ row }">
        {{ label(row.bonded ? 'bonded' : 'normal') }}
      </template>
      <template #toolbar-tools>
        <span>{{ label('selected') }} {{ selected }}</span>
        <Button
          type="primary"
          :loading="loading"
          :disabled="busy || !selected || loadingRows || failed"
          @click="preview"
        >
          {{ label('preview') }}
        </Button>
      </template>
    </Grid>
    <div class="my-4 rounded-md border bg-muted/40 p-4">
      <p v-if="!previews.length" class="text-muted-foreground">
        {{ label('waveHint') }}
      </p>
      <div v-for="(group, index) in previews" :key="index" class="mb-2">
        <strong>
          {{ label('wave') }} {{ index + 1 }} ·
          {{ group.ruleName || label('manual') }} · {{ group.orderCount }}
          {{ label('orderCount') }}
        </strong>
        <p class="break-words">{{ group.jobs.join(' / ') }}</p>
      </div>
    </div>
  </Drawer>
</template>
