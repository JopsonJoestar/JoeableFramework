<script setup lang="ts">
import type {
  ReportDefinition,
  ReportSheet,
} from '../../../../../api/designer/sys-report/model';
import type { LayerOrder, ObjectDraft } from '../../engine/object-commands';

import { computed, nextTick, ref, watch } from 'vue';

import { $t } from '@joeable/core/locales';
import { Button, Input, InputNumber, Select, Switch } from 'antdv-next';

import { address, locateRange, rangeAddress } from '../../engine/grid';
import {
  arrangeLabels,
  codes,
  draftTitle,
  layerInfo,
  millimeters,
  objectIssue,
  objectTarget,
  regionLabels,
} from '../../engine/object-commands';
import Expression from '../sys-report-expression.vue';
const props = defineProps<{
  object: ObjectDraft;
  creating: boolean;
  definition: ReportDefinition;
  sheet: ReportSheet;
  uploading: boolean;
  completions: string[];
}>();
const emit = defineEmits<{
  change: [];
  upload: [event: Event];
  remove: [];
  editDetail: [id: string];
  arrange: [order: LayerOrder];
  interaction: [id: string];
}>();
const currentSheet = computed(() => props.sheet);
const draft = computed(() => props.definition);
const layer = computed(() =>
  props.object.kind === 'layers' ? props.object.value : undefined,
);
const link = computed(() =>
  props.object.kind === 'links' ? props.object.value : undefined,
);
const region = computed(() =>
  props.object.kind === 'regions' ? props.object.value : undefined,
);
const interactions = computed(() =>
  draft.value.links.filter(
    (l) =>
      l.linkType !== 'DATASET_RELATION' &&
      l.sourceKey === objectTarget(props.object).id,
  ),
);
const root = ref<HTMLElement>();
const submitted = ref(false);
const edited = ref(false);
const localError = ref<{ field: string; message: string }>();
const issue = computed(
  () =>
    localError.value ??
    (submitted.value
      ? objectIssue(props.object, draft.value, currentSheet.value)
      : undefined),
);
const numbers = {
  offsetX: $t('designer.horizontalOffset'),
  offsetY: $t('designer.verticalOffset'),
  width: $t('designer.width'),
  height: $t('designer.height'),
};
const anchor = ref('');
const range = ref('');
watch(
  () => layer.value && address(layer.value.anchorRow, layer.value.anchorColumn),
  (v) => {
    anchor.value = v ?? '';
  },
  { immediate: true },
);
watch(
  () => region.value && rangeAddress(region.value),
  (v) => {
    range.value = v ?? '';
  },
  { immediate: true },
);
function applyAddress() {
  const l = layer.value;
  const r = region.value;
  if (!l && !r) return true;
  try {
    const raw = (l ? anchor.value : range.value).trim();
    if (l && raw.includes(':')) throw new Error($t('designer.anchorNeedsCell'));
    const target = locateRange(currentSheet.value, raw);
    if (l) {
      l.anchorRow = target.startRow;
      l.anchorColumn = target.startColumn;
      anchor.value = address(l.anchorRow, l.anchorColumn);
    }
    if (r) {
      Object.assign(r, target);
      range.value = rangeAddress(r);
    }
    if (
      localError.value?.field === 'anchor' ||
      localError.value?.field === 'range'
    )
      localError.value = undefined;
    emitChange();
    return true;
  } catch (error) {
    localError.value = {
      field: l ? 'anchor' : 'range',
      message:
        error instanceof Error ? error.message : $t('designer.outsideSheet'),
    };
    return false;
  }
}
function updateSize(key: keyof typeof numbers, value: null | number) {
  if (!layer.value) return;
  const min = key === 'width' || key === 'height' ? 1 : -1000;
  if (
    value === null ||
    !Number.isFinite(value) ||
    value < min ||
    value > 1000
  ) {
    localError.value = {
      field: key,
      message: $t('designer.sizeBounds', [numbers[key], min]),
    };
    return;
  }
  if (localError.value?.field === key) localError.value = undefined;
  if (value !== Number(layer.value[key].toFixed(2)))
    layer.value[key] = millimeters(value);
}
const parameterNames = computed(() => {
  const names = Object.keys(link.value?.config.parameterMappings ?? {});
  return names.length > 0 ? names : [''];
});
function renameParameter(previous: string, event: FocusEvent) {
  const config = link.value?.config;
  if (!config) return;
  const name = (event.target as HTMLInputElement).value.trim();
  if (localError.value?.field === 'parameters') localError.value = undefined;
  if (name === previous) return;
  if (name && parameterNames.value.includes(name)) {
    localError.value = {
      field: 'parameters',
      message: $t('designer.duplicateParameterName'),
    };
    return;
  }
  const entries = Object.entries(config.parameterMappings ?? {});
  config.parameterMappings = Object.fromEntries([
    ...entries.filter(([key]) => key !== previous),
    ...(name ? [[name, '$value']] : []),
  ]);
  emitChange();
}
function emitChange() {
  if (props.creating) return;
  edited.value = true;
  submitted.value = true;
  if (!issue.value) {
    edited.value = false;
    emit('change');
  }
}
async function focus(field?: string) {
  await nextTick();
  const container = field
    ? root.value?.querySelector<HTMLElement>(`[data-field="${field}"]`)
    : root.value;
  const details = container?.closest('details');
  if (details) details.open = true;
  container?.scrollIntoView?.({ block: 'nearest' });
  container
    ?.querySelector<HTMLElement>(
      'input:not(:disabled),textarea,select,[tabindex="0"]',
    )
    ?.focus({ preventScroll: true });
}
function validate(force = false) {
  if (!force && !props.creating && !edited.value && !localError.value)
    return true;
  if (props.creating && layer.value?.type === 'IMAGE' && props.uploading)
    return false;
  submitted.value = true;
  if (issue.value) {
    void focus(issue.value.field);
    return false;
  }
  return true;
}
defineExpose({ validate, focus });
function resetFields() {
  if (layer.value) {
    layer.value.categoryFieldId = null;
    layer.value.valueFieldId = null;
  }
  if (region.value) {
    region.value.groupFieldIds = [];
    region.value.rowFieldId = null;
    region.value.columnFieldId = null;
    region.value.valueFieldId = null;
  }
  emitChange();
}
const sources = computed(() => {
  const sheet = currentSheet.value;
  const cell = props.object.kind === 'links' ? props.object.cell : undefined;
  return [
    ...(cell ? [cell, ...sheet.cells] : sheet.cells).map((c) => ({
      value: c.id,
      label: `${$t('designer.cell')} ${address(c.row, c.column)}`,
    })),
    ...sheet.layers.map((l) => ({
      value: l.id,
      label: `${
        layerInfo(l, draft.value.datasets).label
      } · ${address(l.anchorRow, l.anchorColumn)}`,
    })),
    ...sheet.regions.map((r) => ({
      value: r.id,
      label: `${regionLabels[r.type]} · ${rangeAddress(r)}`,
    })),
  ];
});
const paddingCount = computed({
  get: () => region.value?.paddingCount ?? 10,
  set: (value: null | number) => {
    if (
      region.value &&
      typeof value === 'number' &&
      Number.isInteger(value) &&
      value >= 1 &&
      value <= 10_000
    )
      region.value.paddingCount = value;
  },
});
const datasets = computed(() =>
  draft.value.datasets.map((d) => ({
    value: d.sysReportDatasetId,
    label: d.datasetName,
  })),
);
const fields = (id?: null | string, numeric = false) =>
  draft.value.datasets
    .find((d) => d.sysReportDatasetId === id)
    ?.fields.filter(
      (f) =>
        !numeric ||
        ['DECIMAL', 'INTEGER'].includes(f.dataType) ||
        layer.value?.valueFieldId === f.sysReportDatasetFieldId,
    )
    .map((f) => ({
      value: f.sysReportDatasetFieldId,
      label: f.fieldName,
    })) ?? [];
</script>
<template>
  <section ref="root" class="object-fields">
    <p v-if="issue" role="alert" class="error">{{ issue.message }}</p>
    <p
      v-if="!datasets.length && (region || layer?.type === 'CHART')"
      class="hint"
    >
      {{ $t('designer.addInData') }}
    </p>
    <template v-if="region">
      <label data-field="range" :class="{ invalid: issue?.field === 'range' }">
        {{ $t('designer.regionRange') }}
        <Input
          v-model:value="range"
          :aria-label="$t('designer.regionRange')"
          @blur="applyAddress"
        />
      </label>
      <Button
        v-if="!creating && region.type === 'DETAIL'"
        size="small"
        block
        @click="emit('editDetail', region.id)"
      >
        {{ $t('designer.editDetailFieldsAndLayout') }}
      </Button>
      <label
        data-field="dataset"
        :class="{ invalid: issue?.field === 'dataset' }"
      >
        {{ $t('designer.dataset') }}
        <Select
          v-model:value="region.datasetId"
          :options="datasets"
          :placeholder="$t('designer.datasetRequired')"
          @change="resetFields"
        />
      </label>
      <label
        data-field="direction"
        :class="{ invalid: issue?.field === 'direction' }"
      >
        {{ $t('designer.direction') }}
        <Select
          v-model:value="region.direction"
          :disabled="region.type === 'GROUP'"
          :options="[
            { value: 'ROWS', label: $t('designer.portrait') },
            { value: 'COLUMNS', label: $t('designer.landscape') },
          ]"
          @change="emitChange()"
        />
      </label>
      <label
        data-field="parent"
        :class="{ invalid: issue?.field === 'parent' }"
      >
        {{ $t('designer.parentRegion') }}
        <Select
          v-model:value="region.parentId"
          allow-clear
          :options="
            currentSheet.regions
              .filter((r) => r.id !== region?.id)
              .map((r) => ({
                value: r.id,
                label: `${regionLabels[r.type]} ${address(r.startRow, r.startColumn)}`,
              }))
          "
          @change="emitChange()"
        />
      </label>
      <label
        data-field="relation"
        :class="{ invalid: issue?.field === 'relation' }"
        v-if="region.parentId"
      >
        {{ $t('designer.masterDetailLink') }}
        <Select
          v-model:value="region.relationId"
          :options="
            draft.links
              .filter((l) => l.linkType === 'DATASET_RELATION')
              .map((l) => ({ value: l.sysReportLinkId, label: l.linkName }))
          "
          @change="emitChange()"
        />
      </label>
      <template v-if="region.type === 'GROUP'">
        <label
          data-field="group"
          :class="{ invalid: issue?.field === 'group' }"
        >
          {{ $t('designer.groupBy') }}
          <Select
            v-model:value="region.groupFieldIds"
            mode="multiple"
            :options="fields(region.datasetId)"
            @change="emitChange()"
          />
        </label>
        <div class="pair">
          <label
            data-field="header"
            :class="{ invalid: issue?.field === 'header' }"
          >
            {{ $t('designer.groupHeaderRows') }}
            <InputNumber
              v-model:value="region.headerRows"
              :min="0"
              @blur="emitChange()"
            />
          </label>
          <label>
            {{ $t('designer.groupFooterRows') }}
            <InputNumber
              v-model:value="region.footerRows"
              :min="0"
              @blur="emitChange()"
            />
          </label>
        </div>
        <p class="hint">
          {{ $t('designer.groupLayout') }}
        </p>
      </template>
      <template v-if="region.type === 'CROSSTAB'">
        <label data-field="row" :class="{ invalid: issue?.field === 'row' }">
          {{ $t('designer.rowDimension') }}
          <Select
            v-model:value="region.rowFieldId"
            :options="fields(region.datasetId)"
            @change="emitChange()"
          />
        </label>
        <label
          data-field="column"
          :class="{ invalid: issue?.field === 'column' }"
        >
          {{ $t('designer.columnDimension') }}
          <Select
            v-model:value="region.columnFieldId"
            :options="fields(region.datasetId)"
            @change="emitChange()"
          />
        </label>
        <label
          data-field="value"
          :class="{ invalid: issue?.field === 'value' }"
        >
          {{ $t('designer.valueField') }}
          <Select
            v-model:value="region.valueFieldId"
            :options="fields(region.datasetId)"
            @change="emitChange()"
          />
        </label>
        <label>
          {{ $t('designer.aggregation') }}
          <Select
            v-model:value="region.aggregate"
            :options="
              ['SUM', 'COUNT', 'AVG', 'MIN', 'MAX'].map((value) => ({
                value,
                label: value,
              }))
            "
            @change="emitChange()"
          />
        </label>
      </template>
    </template>
    <p v-if="region" class="hint">
      {{ $t('designer.siblingRegionsExpandInTheSameDirection') }}
    </p>
    <template
      v-if="
        region?.type === 'DETAIL' &&
        region.direction === 'ROWS' &&
        !currentSheet.regions.some((r) => r.parentId === region?.id)
      "
    >
      <label>
        {{ $t('designer.blankRows') }}
        <Select
          :value="region.paddingMode ?? 'NONE'"
          :options="[
            { value: 'NONE', label: $t('designer.off') },
            { value: 'MINIMUM', label: $t('designer.minimumRows') },
            { value: 'MULTIPLE', label: $t('designer.rowMultiple') },
          ]"
          @change="
            (value) => {
              Object.assign(region!, { paddingMode: value });
              emitChange();
            }
          "
        />
      </label>
      <label v-if="region.paddingMode && region.paddingMode !== 'NONE'">
        {{ $t('designer.rowsLabel') }}
        <InputNumber
          v-model:value="paddingCount"
          :min="1"
          :max="10000"
          :precision="0"
          @blur="emitChange()"
        />
      </label>
      <p class="hint">{{ $t('designer.emptyPadding') }}</p>
    </template>
    <label
      v-if="region?.type === 'GROUP' && region.direction === 'ROWS'"
      class="switch-row"
    >
      {{ $t('designer.startEachGroupOnANewPage') }}
      <Switch
        class="w-fit"
        :checked="region.pageBreakPerGroup ?? false"
        @change="
          (value) => {
            Object.assign(region!, { pageBreakPerGroup: value });
            emitChange();
          }
        "
      />
    </label>
    <template v-if="layer">
      <h3>
        {{
          layer.type === 'CHART'
            ? $t('designer.chartConfig')
            : layer.type === 'IMAGE'
              ? $t('designer.imageSource')
              : $t('designer.contentSettings')
        }}
      </h3>
      <template v-if="layer.type === 'TEXT' || layer.type === 'BARCODE'">
        <label data-field="text" :class="{ invalid: issue?.field === 'text' }">
          {{ $t('designer.content') }}
          <Input v-model:value="layer.text" @blur="emitChange()" />
        </label>
        <label>
          {{ $t('designer.contentExpression') }}
          <Expression
            :model-value="layer.expression ?? ''"
            :completions="completions"
            @update:model-value="
              (v) => {
                if (!layer) return;
                layer.expression = v || null;
                emitChange();
              }
            "
          />
        </label>
      </template>
      <label v-if="layer.type === 'BARCODE'">
        {{ $t('designer.encoding') }}
        <Select
          v-model:value="layer.barcodeFormat"
          :options="
            Object.entries(codes).map(([value, label]) => ({ value, label }))
          "
        />
      </label>
      <label v-if="layer.type === 'IMAGE'">
        {{ $t('designer.imageFit') }}
        <Select
          v-model:value="layer.imageFit"
          :options="[
            { value: 'CONTAIN', label: $t('designer.contain') },
            { value: 'COVER', label: $t('designer.cover') },
            { value: 'STRETCH', label: $t('designer.stretch') },
          ]"
          @change="emitChange"
        />
      </label>
      <label
        data-field="image"
        :class="{ invalid: issue?.field === 'image' }"
        v-if="layer.type === 'IMAGE'"
      >
        {{ $t('designer.uploadImage') }}
        <input
          type="file"
          accept="image/png,image/jpeg,image/gif"
          :disabled="uploading"
          @change="emit('upload', $event)"
        />
        <small>
          {{
            uploading
              ? $t('designer.uploading')
              : layer.fileId
                ? $t('designer.imageUploaded')
                : $t('designer.noUploadYet')
          }}
        </small>
      </label>
      <template v-if="layer.type === 'CHART'">
        <label>
          {{ $t('designer.chartType') }}
          <Select
            v-model:value="layer.chartType"
            :options="[
              { value: 'bar', label: $t('designer.barChart') },
              { value: 'line', label: $t('designer.lineChart') },
              { value: 'pie', label: $t('designer.pieChart') },
            ]"
            @change="emitChange()"
          />
        </label>
        <label
          data-field="dataset"
          :class="{ invalid: issue?.field === 'dataset' }"
        >
          {{ $t('designer.dataset') }}
          <Select
            v-model:value="layer.datasetId"
            :options="datasets"
            :placeholder="$t('designer.datasetRequired')"
            @change="resetFields"
          />
        </label>
        <label
          data-field="category"
          :class="{ invalid: issue?.field === 'category' }"
        >
          {{ $t('designer.categoryFieldLabel') }}
          <Select
            v-model:value="layer.categoryFieldId"
            :placeholder="$t('designer.chooseCategory')"
            :options="fields(layer.datasetId)"
            @change="emitChange()"
          />
        </label>
        <label
          data-field="value"
          :class="{ invalid: issue?.field === 'value' }"
        >
          {{ $t('designer.numericField') }}
          <Select
            v-model:value="layer.valueFieldId"
            :options="fields(layer.datasetId, true)"
            :placeholder="$t('designer.chooseValue')"
            @change="emitChange()"
          />
        </label>
      </template>
      <details>
        <summary>{{ $t('designer.dimensionsPosition') }}</summary>
        <label
          data-field="anchor"
          :class="{ invalid: issue?.field === 'anchor' }"
          >{{ $t('designer.anchorCell') }}
          <Input
            :aria-label="$t('designer.anchorCell')"
            v-model:value="anchor"
            @blur="applyAddress"
          />
        </label>
        <div class="pair">
          <label
            v-for="(label, key) in numbers"
            :key="key"
            :data-field="key"
            :class="{ invalid: issue?.field === key }"
          >
            {{ label }}（mm）
            <InputNumber
              :value="Number(layer[key].toFixed(2))"
              :precision="2"
              :step="0.1"
              :min="key === 'width' || key === 'height' ? 1 : -1000"
              :max="1000"
              @update:value="(v) => updateSize(key, v)"
              @blur="emitChange()"
            />
          </label>
        </div>
      </details>
      <details v-if="!creating">
        <summary>{{ $t('designer.layerStack') }}</summary>
        <div class="pair">
          <Button
            v-for="(label, key) in arrangeLabels"
            :key="key"
            size="small"
            @click="emit('arrange', key)"
          >
            {{ label }}
          </Button>
        </div>
      </details>
    </template>
    <template v-if="link">
      <label data-field="name" :class="{ invalid: issue?.field === 'name' }">
        {{ $t('designer.name') }}
        <Input v-model:value="link.linkName" @blur="emitChange()" />
      </label>
      <template v-if="link.linkType === 'DATASET_RELATION'">
        <label
          data-field="sourceDataset"
          :class="{ invalid: issue?.field === 'sourceDataset' }"
        >
          {{ $t('designer.masterDataset') }}
          <Select
            v-model:value="link.config.sourceDatasetId"
            :options="datasets"
            @change="
              link.config.sourceFieldId = undefined;
              emitChange();
            "
          />
        </label>
        <label
          data-field="sourceField"
          :class="{ invalid: issue?.field === 'sourceField' }"
        >
          {{ $t('designer.masterKey') }}
          <Select
            v-model:value="link.config.sourceFieldId"
            :options="fields(String(link.config.sourceDatasetId ?? ''))"
            @change="emitChange()"
          />
        </label>
        <label
          data-field="targetDataset"
          :class="{ invalid: issue?.field === 'targetDataset' }"
        >
          {{ $t('designer.detailDataset') }}
          <Select
            v-model:value="link.config.targetDatasetId"
            :options="datasets"
            @change="
              link.config.targetFieldId = undefined;
              emitChange();
            "
          />
        </label>
        <label
          data-field="targetField"
          :class="{ invalid: issue?.field === 'targetField' }"
        >
          {{ $t('designer.detailKey') }}
          <Select
            v-model:value="link.config.targetFieldId"
            :options="fields(String(link.config.targetDatasetId ?? ''))"
            @change="emitChange()"
          />
        </label>
      </template>
      <template v-else>
        <label
          data-field="source"
          :class="{ invalid: issue?.field === 'source' }"
        >
          {{ $t('designer.sourceElement') }}
          <Select
            v-model:value="link.sourceKey"
            :options="sources"
            @change="
              link.sysReportSheetId = currentSheet.sysReportSheetId;
              emitChange();
            "
          />
        </label>
        <label
          data-field="url"
          :class="{ invalid: issue?.field === 'url' }"
          v-if="link.linkType === 'URL'"
        >
          {{ $t('designer.url') }}
          <Input
            :value="String(link.config.url ?? '')"
            placeholder="https://"
            @blur="
              (e) => {
                if (!link) return;
                link.config.url = (e.target as HTMLInputElement).value;
                emitChange();
              }
            "
          />
        </label>
        <template v-else>
          <label
            data-field="target"
            :class="{ invalid: issue?.field === 'target' }"
          >
            {{ $t('designer.targetTemplateId') }}
            <Input
              :value="String(link.config.targetReportId ?? '')"
              @blur="
                (e) => {
                  if (!link) return;
                  link.config.targetReportId = (
                    e.target as HTMLInputElement
                  ).value;
                  emitChange();
                }
              "
            />
          </label>
          <label>
            {{ $t('designer.targetSheetId') }}
            <Input
              :value="String(link.config.targetSheetId ?? '')"
              @blur="
                (e) => {
                  if (!link) return;
                  link.config.targetSheetId =
                    (e.target as HTMLInputElement).value || null;
                  emitChange();
                }
              "
            />
          </label>
        </template>

        <label
          v-for="name in parameterNames"
          :key="name"
          data-field="parameters"
          :class="{ invalid: issue?.field === 'parameters' }"
        >
          {{ $t('designer.parameterForCurrentValue') }}
          <Input
            :value="name"
            :placeholder="$t('designer.linkParameterExample')"
            @blur="(event) => renameParameter(name, event)"
          />
        </label>
        <p class="hint">
          {{ $t('designer.doubleClickTheSourceInPreviewThe') }}
        </p>
      </template>
    </template>
    <details v-if="!creating && !link">
      <summary>
        {{ $t('designer.clickActions', [interactions.length]) }}
      </summary>
      <Button
        v-for="interaction in interactions"
        :key="interaction.sysReportLinkId"
        type="link"
        size="small"
        @click="emit('interaction', interaction.sysReportLinkId)"
      >
        {{ interaction.linkName }}
      </Button>
      <p v-if="!interactions.length" class="hint">
        {{ $t('designer.linkHint') }}
      </p>
    </details>
    <Button
      v-if="!creating"
      danger
      size="small"
      class="remove"
      @click="emit('remove')"
    >
      {{ $t('designer.removeObjectLabel', [draftTitle(object)]) }}
    </Button>
  </section>
</template>
<style scoped>
.object-fields {
  padding: 12px;
  font-size: 12px;
}
h3,
summary {
  font-weight: 600;
  margin-bottom: 8px;
}
details {
  padding: 10px 0 2px;
  border-top: 1px solid hsl(var(--border));
}
summary {
  cursor: pointer;
}
label {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin: 0 0 10px;
  min-width: 0;
}
.switch-row {
  flex-direction: row;
  justify-content: space-between;
}
.pair {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}
.hint,
small {
  color: hsl(var(--muted-foreground));
  line-height: 1.65;
  margin-bottom: 8px;
}
.remove {
  margin-top: 14px;
}
.error,
.invalid {
  color: hsl(var(--destructive));
}
.error {
  padding: 6px 0;
  position: sticky;
  top: 0;
  background: hsl(var(--background));
  z-index: 1;
}
.invalid :deep(input),
.invalid :deep(.ant-select) {
  outline: 1px solid hsl(var(--destructive));
}
</style>
