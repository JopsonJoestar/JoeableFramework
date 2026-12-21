<script setup lang="ts">
import type {
  DataProvider,
  ReportDataset,
  ReportDefinition,
} from '../../../../api/designer/sys-report/model';
import type { DatasetSource } from '../engine/datasets';
import type { ReportIssue } from '../engine/issues';
import type { ReferenceTarget } from '../engine/references';

import { computed, ref } from 'vue';

import { IconifyIcon } from '@vben/icons';

import { $t } from '@joeable/core/locales';
import { useJoeDict } from '@joeable/ui';
import { Alert, Button, Dropdown, Input, Modal } from 'antdv-next';

import { datasetReferences, newDataset, sourceName } from '../engine/datasets';
import { clone } from '../engine/model';
import DatasetEditor from './sys-report-dataset-editor.vue';
const props = defineProps<{
  definition: ReportDefinition;
  currentId?: string;
  providers: DataProvider[];
  providersLoading?: boolean;
  providersError?: string;
}>();
const emit = defineEmits<{
  select: [id: string];
  locate: [target: ReferenceTarget];
  batch: [datasetId: string, ids: string[], detail: boolean];
  bind: [datasetId: string, fieldId: string];
  change: [datasets: ReportDataset[]];
  prepare: [];
  reload: [];
}>();
const typeDictionary = useJoeDict('REPORT_DATA_TYPE');
const search = ref('');
const chosen = ref<string>();
const batch = ref('');
const checked = ref<string[]>([]);
function startBatch(id = '') {
  batch.value = id;
  checked.value = [];
  if (id) {
    emit('select', id);
    expanded.value.add(id);
    search.value = '';
  }
}
function choose(id: string) {
  const i = checked.value.indexOf(id);
  if (i === -1) checked.value.push(id);
  else checked.value.splice(i, 1);
}
function pickAll(ids: string[]) {
  checked.value = [...new Set([...checked.value, ...ids])];
}
const dragging = ref<string>();
const expanded = ref(
  new Set(props.definition.datasets.map((d) => d.sysReportDatasetId)),
);
const editing = ref<ReportDataset>();
const syncOnOpen = ref(false);
const initialTab = ref<'basic' | 'fields' | 'parameters' | 'test'>('basic');
const location = ref<ReportIssue>();
function open(
  dataset: ReportDataset,
  sync = false,
  tab: 'basic' | 'test' = 'basic',
  issue?: ReportIssue,
) {
  if (
    props.definition.datasets.some(
      (d) => d.sysReportDatasetId === dataset.sysReportDatasetId,
    )
  )
    emit('select', dataset.sysReportDatasetId);
  emit('prepare');
  syncOnOpen.value = sync;
  location.value = issue;
  initialTab.value = (() => {
    if (issue?.field === 'fields') {
      return 'fields';
    }
    if (issue?.field === 'params') {
      return 'parameters';
    }
    return tab;
  })();
  editing.value = clone(dataset);
}
const visible = computed(() => {
  const query = search.value.trim().toLowerCase();
  return props.definition.datasets
    .map((dataset) => ({
      dataset,
      params: dataset.params.filter(
        (p) =>
          !query ||
          `${p.paramName} ${p.paramCode}`.toLowerCase().includes(query),
      ),
      fields: dataset.fields.filter(
        (f) =>
          !query ||
          `${dataset.datasetName} ${dataset.datasetCode} ${f.fieldName} ${f.fieldCode}`
            .toLowerCase()
            .includes(query),
      ),
    }))
    .filter(
      ({ dataset, fields, params }) =>
        !query ||
        fields.length > 0 ||
        params.length > 0 ||
        `${dataset.datasetName} ${dataset.datasetCode}`
          .toLowerCase()
          .includes(query),
    );
});
function add(source: DatasetSource) {
  if (props.definition.datasets.length >= 30) {
    Modal.error({
      title: $t('designer.cannotAddDataset'),
      content: $t('designer.eachTemplateSupportsUpTo30Datasets'),
    });
    return;
  }
  open(newDataset(props.definition, source));
}
function apply(value: ReportDataset) {
  const index = props.definition.datasets.findIndex(
    (d) => d.sysReportDatasetId === value.sysReportDatasetId,
  );
  const datasets = [...props.definition.datasets];
  if (index === -1) datasets.push(clone(value));
  else datasets[index] = clone(value);
  expanded.value.add(value.sysReportDatasetId);
  editing.value = undefined;
  emit('change', datasets);
  emit('select', value.sysReportDatasetId);
}
function remove(dataset: ReportDataset) {
  const used = datasetReferences(props.definition, dataset);
  if (used.length > 0) {
    Modal.error({
      title: $t('designer.datasetInUse'),
      content: used.join('；'),
    });
    return;
  }
  Modal.confirm({
    title: $t('designer.deleteDatasetPrompt', [dataset.datasetName]),
    content: $t('designer.undoBeforeSave'),
    okText: $t('designer.remove'),
    cancelText: $t('designer.cancel'),
    onOk: () => {
      const index = props.definition.datasets.indexOf(dataset);
      if (index !== -1) {
        emit(
          'change',
          props.definition.datasets.filter((_, position) => position !== index),
        );
      }
    },
  });
}
function drag(event: DragEvent, datasetId: string, fieldId: string) {
  if (!event.dataTransfer) return;
  event.dataTransfer.effectAllowed = 'copy';
  event.dataTransfer.setData(
    'application/x-report-field',
    JSON.stringify({ datasetId, fieldId }),
  );
  emit('select', datasetId);
  dragging.value = fieldId;
}
function toggle(id: string) {
  if (expanded.value.has(id)) expanded.value.delete(id);
  else expanded.value.add(id);
}
function openById(
  id: string,
  action: 'edit' | 'sync' | 'test',
  issue?: ReportIssue,
) {
  const dataset = props.definition.datasets.find(
    (d) => d.sysReportDatasetId === id,
  );
  if (dataset)
    open(
      dataset,
      action === 'sync',
      action === 'test' ? 'test' : 'basic',
      issue,
    );
}
defineExpose({ add, openById, startBatch, clearBatch: () => startBatch() });
</script>
<template>
  <Alert
    v-if="!typeDictionary.loading.value && !typeDictionary.options.value.length"
    type="error"
    :message="$t('designer.couldNotLoadTheDataTypeDictionary')"
    show-icon
  >
    <template #action>
      <Button
        size="small"
        :loading="typeDictionary.loading.value"
        @click="typeDictionary.refresh()"
      >
        {{ $t('designer.retry') }}
      </Button>
    </template>
  </Alert>
  <section class="data-panel" :aria-label="$t('designer.manageDatasets')">
    <div class="dataset-heading">
      <Input
        v-model:value="search"
        :aria-label="$t('designer.searchDatasetsOrFields')"
        :placeholder="$t('designer.searchDatasetsFieldsOrParameters')"
        allow-clear
      />
    </div>
    <p v-if="providersLoading" role="status" class="hint">
      {{ $t('designer.loadingBusinessDataSources') }}
    </p>
    <Alert
      v-if="providersError"
      type="error"
      :message="providersError"
      show-icon
    >
      <template #action>
        <Button size="small" @click="emit('reload')">
          {{ $t('designer.retry') }}
        </Button>
      </template>
    </Alert>
    <p v-else-if="!providersLoading && !providers.length" class="hint">
      {{ $t('designer.noBusinessSourcesAvailableUseAnExternal') }}
    </p>
    <p v-if="!batch && definition.datasets.length" class="hint">
      {{ $t('designer.selectACellThenDoubleClickA') }}
    </p>
    <article
      v-for="{ dataset, fields, params } in visible"
      :key="dataset.sysReportDatasetId"
      :class="{ current: currentId === dataset.sysReportDatasetId }"
      @click.capture="emit('select', dataset.sysReportDatasetId)"
      @focusin="emit('select', dataset.sysReportDatasetId)"
    >
      <div class="dataset-heading">
        <button
          type="button"
          class="dataset-title"
          :aria-expanded="expanded.has(dataset.sysReportDatasetId) || !!search"
          @click="toggle(dataset.sysReportDatasetId)"
        >
          <IconifyIcon
            :icon="
              expanded.has(dataset.sysReportDatasetId) || search
                ? 'lucide:chevron-down'
                : 'lucide:chevron-right'
            "
          />
          <span>
            {{ dataset.datasetName }}
            <small>{{ dataset.datasetCode }}</small>
          </span>
        </button>
        <Dropdown
          :trigger="['click']"
          :menu="{
            items: [
              { key: 'edit', label: $t('designer.editDataset') },
              { key: 'sync', label: $t('designer.syncFieldsAndParameters') },
              { key: 'test', label: $t('designer.testQuery') },
              {
                key: 'delete',
                label: $t('designer.deleteDataset'),
                danger: true,
              },
            ],
            onClick: ({ key }) =>
              key === 'delete'
                ? remove(dataset)
                : open(
                    dataset,
                    key === 'sync',
                    key === 'test' ? 'test' : 'basic',
                  ),
          }"
        >
          <Button
            type="text"
            size="small"
            :aria-label="
              $t('designer.actionsForDataset', [dataset.datasetName])
            "
          >
            {{ $t('designer.more') }}
          </Button>
        </Dropdown>
      </div>
      <div class="dataset-meta">
        <span :title="sourceName(dataset.providerCode)">
          {{ sourceName(dataset.providerCode).split(' · ')[0] }} ·
          {{ dataset.fields.length }} {{ $t('designer.fields') }}
        </span>
        <Button
          v-if="!batch && dataset.fields.length"
          size="small"
          type="link"
          @click="startBatch(dataset.sysReportDatasetId)"
        >
          {{ $t('designer.selectMultiple') }}
        </Button>
      </div>
      <div v-if="batch === dataset.sysReportDatasetId" class="pick-actions">
        <Button
          size="small"
          type="link"
          @click="pickAll(fields.map((f) => f.sysReportDatasetFieldId))"
        >
          {{
            search ? $t('designer.selectAllMatches') : $t('designer.selectAll')
          }}
        </Button>
        <Button type="text" size="small" @click="checked = []">
          {{ $t('designer.clear') }}
        </Button>
      </div>
      <ul v-if="batch === dataset.sysReportDatasetId" class="fields">
        <li v-for="field in fields" :key="field.sysReportDatasetFieldId">
          <label
            class="field"
            :class="{ chosen: checked.includes(field.sysReportDatasetFieldId) }"
          >
            <input
              type="checkbox"
              :checked="checked.includes(field.sysReportDatasetFieldId)"
              @change="choose(field.sysReportDatasetFieldId)"
              @keydown.enter.prevent.stop="
                choose(field.sysReportDatasetFieldId)
              "
            />
            <span class="field-main">
              <span class="field-name">
                {{ field.fieldName }}
              </span>
              <small class="field-code">
                {{ field.fieldCode }}
              </small>
            </span>
            <small class="field-type">{{
              typeDictionary.options.value.find(
                (t) => t.value === field.dataType,
              )?.label ?? field.dataType
            }}</small>
          </label>
        </li>
      </ul>
      <ul
        v-else-if="
          !batch && (expanded.has(dataset.sysReportDatasetId) || search)
        "
        class="fields"
        :aria-label="$t('designer.fieldsFor', [dataset.datasetName])"
      >
        <li
          v-for="field in fields"
          :key="field.sysReportDatasetFieldId"
          class="field"
          role="button"
          :aria-pressed="chosen === field.sysReportDatasetFieldId"
          :class="{
            chosen: chosen === field.sysReportDatasetFieldId,
            dragging: dragging === field.sysReportDatasetFieldId,
          }"
          draggable="true"
          tabindex="0"
          :title="$t('designer.fieldHelp', [field.fieldName, field.fieldCode])"
          @click="chosen = field.sysReportDatasetFieldId"
          @dblclick="
            emit(
              'bind',
              dataset.sysReportDatasetId,
              field.sysReportDatasetFieldId,
            )
          "
          @keydown.enter.prevent.stop="
            emit(
              'bind',
              dataset.sysReportDatasetId,
              field.sysReportDatasetFieldId,
            )
          "
          @keydown.space.prevent.stop="chosen = field.sysReportDatasetFieldId"
          @dragstart="
            drag(
              $event,
              dataset.sysReportDatasetId,
              field.sysReportDatasetFieldId,
            )
          "
          @dragend="dragging = undefined"
        >
          <IconifyIcon
            icon="lucide:grip-vertical"
            class="field-grip"
            aria-hidden="true"
          />
          <span class="field-main">
            <span class="field-name">{{ field.fieldName }}</span>
            <small class="field-code">{{ field.fieldCode }}</small>
          </span>
          <small class="field-type">
            {{
              typeDictionary.options.value.find(
                (t) => t.value === field.dataType,
              )?.label ?? field.dataType
            }}
          </small>
        </li>
        <li v-if="!fields.length" class="hint">
          {{ $t('designer.noFieldsSyncOrDeclareFieldsIn') }}
        </li>
      </ul>
      <details
        v-if="
          params.length && (expanded.has(dataset.sysReportDatasetId) || search)
        "
        :open="!!search"
        class="parameter-list"
      >
        <summary>{{ $t('designer.parameters', [params.length]) }}</summary>
        <div
          v-for="p in params"
          :key="p.sysReportDatasetParamId"
          :title="p.paramCode"
        >
          {{ p.paramName }}
          <small>
            {{ p.paramCode }}
            {{ p.required ? $t('designer.required') : '' }}
          </small>
        </div>
      </details>
    </article>
    <p v-if="!definition.datasets.length" class="hint">
      {{ $t('designer.addDatasetHint') }}
    </p>
    <p v-else-if="!visible.length" class="hint">
      {{ $t('designer.noMatchingDatasetsOrFields') }}
    </p>
    <div v-if="batch" class="batch-footer">
      <div class="dataset-heading">
        <span role="status">
          {{ $t('designer.selected') }} {{ checked.length }}
          {{ $t('designer.fields') }}
        </span>
        <Button type="text" size="small" @click="startBatch()">
          {{ $t('designer.cancel') }}
        </Button>
      </div>
      <div class="pick-actions">
        <Button
          size="small"
          :disabled="!checked.length"
          @click="emit('batch', batch, [...checked], false)"
        >
          {{ $t('designer.insertFields') }}
        </Button>
        <Button
          size="small"
          type="primary"
          :disabled="!checked.length"
          @click="emit('batch', batch, [...checked], true)"
        >
          {{ $t('designer.generateDetailTable') }}
        </Button>
      </div>
    </div>
    <DatasetEditor
      v-if="editing"
      :key="editing.sysReportDatasetId"
      :initial="editing"
      :definition="definition"
      :providers="providers"
      :sync-on-open="syncOnOpen"
      :initial-tab="initialTab"
      :issue="location"
      @locate="(target) => emit('locate', target)"
      @apply="apply"
      @close="editing = undefined"
    />
  </section>
</template>
<style scoped>
.current .dataset-title {
  color: hsl(var(--primary));
}
.pick-actions {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 4px 0;
}
.batch-footer {
  position: sticky;
  bottom: 0;
  background: hsl(var(--background));
  border-top: 1px solid hsl(var(--border));
  padding: 6px 0;
  font-size: 13px;
  z-index: 1;
}
.field input {
  accent-color: hsl(var(--primary));
}
.data-panel {
  padding: 10px 12px;
}
.dataset-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}
.dataset-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
}
.dataset-meta :deep(button) {
  padding-inline: 2px;
}
.dataset-heading > :deep(.ant-input-affix-wrapper) {
  min-width: 0;
}
.dataset-title {
  display: flex;
  align-items: flex-start;
  gap: 4px;
  padding: 6px 0;
  min-width: 0;
  text-align: left;
  font-size: 13px;
  font-weight: 600;
}
.dataset-title span {
  overflow-wrap: anywhere;
}
.dataset-title svg {
  flex: none;
  margin-top: 2px;
}
.dataset-title,
.field {
  border: 0;
  background: transparent;
}
.data-panel article {
  border-top: 1px solid hsl(var(--border, 220 13% 91%));
  padding: 8px 0;
}
.hint,
small,
.dataset-meta {
  font-size: 12px;
  color: hsl(var(--muted-foreground, 240 3.8% 46.1%));
}
.hint {
  line-height: 1.7;
  margin: 10px 0;
}
.dataset-title small {
  display: block;
  font-weight: 400;
}
.parameter-list {
  padding: 4px 8px 8px;
  font-size: 12px;
  overflow-wrap: anywhere;
}
.parameter-list summary {
  cursor: pointer;
  color: hsl(var(--muted-foreground));
  padding: 4px 0;
}
.parameter-list small {
  color: hsl(var(--muted-foreground));
}
.fields {
  display: flex;
  flex-direction: column;
  gap: 2px;
  list-style: none;
  margin: 3px 0 0;
  padding: 0;
}
.field {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 38px;
  padding: 3px 6px;
  text-align: left;
  border-radius: 6px;
  cursor: grab;
  user-select: none;
}
label.field {
  cursor: pointer;
}
.field:hover,
.field:focus-visible {
  background: hsl(var(--accent, 240 5% 96%));
}
.field:focus-visible {
  outline: 2px solid hsl(var(--primary));
  outline-offset: 1px;
}
.field:active,
.field.chosen,
.field.dragging {
  cursor: grabbing;
}
.field.dragging {
  opacity: 0.55;
}
.field-grip {
  width: 14px;
  height: 14px;
  flex: none;
  color: hsl(var(--muted-foreground));
}
.field-main {
  flex: 1;
  min-width: 0;
}
.field-name,
.field-code {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  line-height: 1.45;
}
.field-name {
  font-size: 13px;
  font-weight: 500;
}
.field-code,
.field-type {
  font-size: 11px;
}
.field-type {
  flex: none;
  border: 1px solid hsl(var(--border));
  border-radius: 4px;
  padding: 1px 5px;
  line-height: 1.5;
}
</style>
