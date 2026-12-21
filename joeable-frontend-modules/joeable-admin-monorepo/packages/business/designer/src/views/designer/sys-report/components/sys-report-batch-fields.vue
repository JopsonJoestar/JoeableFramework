<script setup lang="ts">
import type {
  ReportDataset,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';
import type { BatchRequest } from '../engine/batch';

import { computed, ref } from 'vue';

import { $t } from '@joeable/core/locales';
import { useJoeDict } from '@joeable/ui';
import {
  Alert,
  Button,
  Checkbox,
  Input,
  InputNumber,
  Modal,
  Select,
} from 'antdv-next';

import { batchRange, fieldWidth } from '../engine/batch';
import { batchEstimate, fitWidths } from '../engine/batch-layout';
import { rangeAddress } from '../engine/grid';
import { paperTitle } from '../engine/paper';
import { requiredValue } from '../engine/required-value';
const props = defineProps<{
  sheet: ReportSheet;
  dataset: ReportDataset;
  initial: BatchRequest;
  error: string;
}>();
const emit = defineEmits<{ apply: [value: BatchRequest]; close: [] }>();
const draft = ref({
  ...props.initial,
  fields: props.initial.fields.map((f) => ({ ...f })),
});
const typeDictionary = useJoeDict('REPORT_DATA_TYPE');
const fields = computed(
  () =>
    new Map(props.dataset.fields.map((f) => [f.sysReportDatasetFieldId, f])),
);
const preview = computed(() => {
  try {
    const range = batchRange(draft.value);
    return {
      address: rangeAddress(range),
      layout: batchEstimate(props.sheet, draft.value, range),
    };
  } catch (error) {
    return {
      error:
        error instanceof Error
          ? error.message
          : $t('designer.invalidStartAddress'),
    };
  }
});
const editing = !!props.initial.regionId;
const layout = computed(() => preview.value.layout);
const remaining = computed(() =>
  props.dataset.fields
    .filter(
      (f) =>
        !draft.value.fields.some(
          (item) => item.id === f.sysReportDatasetFieldId,
        ),
    )
    .map((f) => ({
      value: f.sysReportDatasetFieldId,
      label: `${f.fieldName} · ${f.fieldCode}`,
    })),
);
function addField(id: unknown) {
  if (
    typeof id !== 'string' ||
    !remaining.value.some((item) => item.value === id)
  )
    return;
  const f = requiredValue(fields.value.get(id));
  draft.value.fields.push({ id, width: fieldWidth(f), title: f.fieldName });
}
function fit() {
  const info = layout.value;
  if (!info?.canFit) return;
  const proposal = {
    ...draft.value,
    autoWidth: true,
    fields: draft.value.fields.map((f, i) => ({
      ...f,
      width: requiredValue(info.widths[i]),
    })),
  };
  const recalculated = batchEstimate(
    props.sheet,
    proposal,
    batchRange(proposal),
  );
  if (!recalculated.canFit) return;
  const widths = fitWidths(recalculated.widths, recalculated.room);
  draft.value.autoWidth = true;
  draft.value.fields.forEach((f, i) => {
    f.width = requiredValue(widths[i]);
  });
}
function move(index: number, by: number) {
  const list = draft.value.fields;
  const target = index + by;
  if (target < 0 || target >= list.length) return;
  const item = requiredValue(list[index]);
  list.splice(index, 1);
  list.splice(target, 0, item);
}
</script>
<template>
  <Modal
    open
    :title="
      editing
        ? $t('designer.editDetailFieldsAndLayout')
        : initial.detail
          ? $t('designer.generateDetailTable')
          : $t('designer.insertFields')
    "
    :width="editing ? 740 : 660"
    :mask-closable="false"
    @cancel="emit('close')"
    :ok-text="
      editing
        ? $t('designer.applyChanges')
        : initial.detail
          ? $t('designer.generate')
          : $t('designer.insert')
    "
    :cancel-text="$t('designer.cancel')"
    :ok-button-props="{ disabled: !!preview.error }"
    @ok="emit('apply', draft)"
  >
    <div class="summary">
      <strong>{{ dataset.datasetName }}</strong>
      <label>
        {{ $t('designer.startCell') }}
        <Input
          v-model:value="draft.start"
          :disabled="editing"
          :aria-label="$t('designer.startCell')"
          style="width: 94px"
        />
      </label>
      <span>
        {{ $t('designer.estimatedRange') }} <b>{{ preview.address ?? '—' }}</b>
      </span>
    </div>
    <div class="choices">
      <Checkbox :disabled="editing" v-model:checked="draft.headers">
        {{ $t('designer.generateHeaders') }}
      </Checkbox>
      <Checkbox
        :disabled="editing"
        v-model:checked="draft.detail"
        @change="draft.serial = false"
      >
        {{ $t('designer.createARepeatingDetailRegion') }}
      </Checkbox>
      <Checkbox
        v-model:checked="draft.serial"
        :disabled="editing || !draft.detail"
      >
        {{ $t('designer.addRowNumbers') }}
      </Checkbox>
      <Checkbox v-model:checked="draft.border">
        {{ $t('designer.addBasicBorders') }}
      </Checkbox>
      <Checkbox v-model:checked="draft.autoWidth">
        {{ $t('designer.fitColumnWidths') }}
      </Checkbox>
    </div>
    <section v-if="layout" class="paper-help" aria-live="polite">
      <div class="paper-line">
        <strong>
          {{ paperTitle(layout.print) }}
          {{
            layout.print.width > layout.print.height
              ? $t('designer.landscape')
              : $t('designer.portrait')
          }}
        </strong>
        <span>
          {{ $t('designer.available') }}
          {{ Number(layout.available.toFixed(2)) }} mm
        </span>

        <span>
          {{ $t('designer.detail') }}
          {{ Number(layout.detail.toFixed(2)) }} mm
        </span>

        <span>
          {{ $t('designer.estimatedPrint') }}
          <b>{{ Math.round(layout.scale * 100) }}%</b>
        </span>
      </div>
      <div v-if="layout.outside" class="warn">
        {{ $t('designer.theDetailsExtendBeyondThePrintArea') }}
      </div>
      <div v-else-if="layout.hidden" class="warn">
        {{ $t('designer.someDetailColumnsAreHiddenReviewThe') }}
      </div>
      <div v-else-if="layout.split" class="warn">
        {{ $t('designer.theTableMaySpanPagesHorizontallyAdjust') }}
      </div>
      <div v-else-if="layout.scale < 0.8" class="warn">
        {{ $t('designer.textMayPrintTooSmallFitTo') }}
      </div>
      <div class="paper-line">
        <Button size="small" :disabled="!layout.canFit" @click="fit">
          {{ $t('designer.fitToPaperWidth') }}
        </Button>
        <Button size="small" @click="draft.rotate = !draft.rotate">
          {{ $t('designer.switch')
          }}{{
            layout.print.width > layout.print.height
              ? $t('designer.portrait')
              : $t('designer.landscape')
          }}
        </Button>
        <Button size="small" @click="draft.autoWidth = false">
          {{ $t('designer.keepColumnWidths') }}
        </Button>
      </div>
    </section>
    <div v-if="editing" class="choices">
      <Select
        :aria-label="$t('designer.addField')"
        :placeholder="$t('designer.addField')"
        :disabled="!remaining.length"
        :value="undefined"
        :options="remaining"
        show-search
        style="width: 200px"
        @change="addField"
      />
      <Select
        :aria-label="$t('designer.alignment')"
        v-model:value="draft.align"
        allow-clear
        :placeholder="$t('designer.keepAlignment')"
        style="width: 130px"
        :options="[
          { label: $t('designer.alignLeft'), value: 'left' },
          { label: $t('designer.center'), value: 'center' },
          { label: $t('designer.alignRight'), value: 'right' },
        ]"
      />
      <Select
        :aria-label="$t('designer.numericFormat')"
        v-model:value="draft.numericFormat"
        allow-clear
        :placeholder="$t('designer.keepNumberFormat')"
        style="width: 150px"
        :options="[
          {
            label: $t('designer.amountWithThousandsSeparator'),
            value: '#,##0.00',
          },
          { label: $t('designer.wholeQuantity'), value: '0' },
          { label: $t('designer.percentage'), value: '0.00%' },
        ]"
      />
    </div>
    <p v-if="editing">
      {{ $t('designer.changeRegionOnly')
      }}{{
        draft.headers
          ? $t('designer.withPreviousHeader')
          : $t('designer.dataRows')
      }}{{ $t('designer.keepOtherRows') }}
    </p>
    <p v-if="draft.autoWidth">
      {{ $t('designer.widthsApplyToEntireColumnsIncludingExisting') }}
    </p>
    <div class="list">
      <table>
        <thead>
          <tr>
            <th>{{ $t('designer.fieldOrder') }}</th>
            <th v-if="editing && draft.headers">{{ $t('designer.header') }}</th>
            <th>{{ $t('designer.type') }}</th>
            <th v-if="draft.autoWidth">{{ $t('designer.widthMm') }}</th>
            <th>{{ $t('designer.sort') }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(item, i) in draft.fields" :key="item.id">
            <td :title="fields.get(item.id)?.fieldCode">
              {{ i + 1 }} {{ fields.get(item.id)?.fieldName }}
            </td>
            <td v-if="editing && draft.headers">
              <Input
                v-model:value="item.title"
                size="small"
                :aria-label="
                  $t('designer.headerName', [fields.get(item.id)?.fieldName])
                "
              />
            </td>
            <td>
              {{
                typeDictionary.options.value.find(
                  (t) => t.value === fields.get(item.id)?.dataType,
                )?.label ?? fields.get(item.id)?.dataType
              }}
            </td>
            <td v-if="draft.autoWidth">
              <InputNumber
                v-model:value="item.width"
                size="small"
                :min="2"
                :max="500"
                :aria-label="
                  $t('designer.widthFor', [fields.get(item.id)?.fieldName])
                "
              />
            </td>
            <td>
              <Button
                size="small"
                type="text"
                :aria-label="
                  $t('designer.moveUp', [fields.get(item.id)?.fieldName])
                "
                :disabled="i === 0"
                @click="move(i, -1)"
              >
                ↑
              </Button>
              <Button
                size="small"
                type="text"
                :aria-label="
                  $t('designer.moveDown', [fields.get(item.id)?.fieldName])
                "
                :disabled="i === draft.fields.length - 1"
                @click="move(i, 1)"
              >
                ↓
              </Button>
              <Button
                v-if="editing"
                type="text"
                danger
                size="small"
                :disabled="draft.fields.length === 1"
                :aria-label="
                  $t('designer.removeItem', [fields.get(item.id)?.fieldName])
                "
                @click="draft.fields.splice(i, 1)"
              >
                {{ $t('designer.removeLabel') }}
              </Button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <div class="errors" role="alert">
      <Alert
        v-if="preview.error || error"
        type="error"
        :message="preview.error || error"
        show-icon
      />
    </div>
  </Modal>
</template>
<style scoped>
.summary,
.choices {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px 18px;
  margin: 12px 0;
}
.summary span {
  margin-left: auto;
}
.summary b {
  color: hsl(var(--primary));
}
p {
  font-size: 12px;
  color: hsl(var(--muted-foreground));
}
.paper-help {
  padding: 10px 12px;
  border: 1px solid hsl(var(--border));
  border-radius: 4px;
  font-size: 13px;
}
.paper-line {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 15px;
  align-items: center;
}
.paper-line:last-child {
  margin-top: 8px;
}
.warn {
  margin-top: 6px;
  color: #a05a05;
}
html.dark .warn {
  color: #fbbf24;
}
.list {
  max-height: 32vh;
  overflow: auto;
}
table {
  width: 100%;
  font-size: 13px;
}
th,
td {
  padding: 5px 8px;
  border-bottom: 1px solid hsl(var(--border));
  text-align: left;
}
th {
  position: sticky;
  top: 0;
  background: hsl(var(--muted));
  z-index: 1;
}
td:first-child {
  max-width: 180px;
  overflow-wrap: anywhere;
}
td:last-child {
  white-space: nowrap;
}
.errors {
  max-height: 12vh;
  overflow: auto;
  margin-top: 8px;
}
</style>
