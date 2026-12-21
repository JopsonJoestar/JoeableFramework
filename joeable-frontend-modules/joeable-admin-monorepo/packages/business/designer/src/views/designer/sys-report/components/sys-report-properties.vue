<script setup lang="ts">
import type {
  Merge,
  ReportDefinition,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';
import type { GwSheetCommand } from '../engine/commands';
import type {
  LayerOrder,
  ObjectDraft,
  ObjectTarget,
} from '../engine/object-commands';

import {
  computed,
  markRaw,
  nextTick,
  ref,
  shallowRef,
  toRaw,
  watch,
} from 'vue';

import { $t } from '@joeable/core/locales';
import { Button, message, Modal, Select } from 'antdv-next';

import { doUploadImage } from '../../../../api/designer/sys-report';
import { extractRequestErrorMessage } from '../../../../api/designer/sys-report/sys-report-error';
import { useCellSettings } from '../composables/use-cell-settings';
import { usePrintSettings } from '../composables/use-print-settings';
import { numberFormats, numberFormatState } from '../engine/formats';
import { address, rangeAddress } from '../engine/grid';
import { clone, defaultStyle } from '../engine/model';
import { paperReference } from '../engine/paper';
import ObjectProperties from './inspector/object-properties.vue';
import Expression from './sys-report-expression.vue';
const props = defineProps<{
  definition: ReportDefinition;
  revision?: number;
  sheet: ReportSheet;
  selection: Merge;
  target?: ObjectTarget;
  creation?: ObjectDraft;
  page?: string;

  completions: string[];
}>();
const emit = defineEmits<{
  change: [value: ReportDefinition];
  remove: [];
  arrange: [order: LayerOrder];
  interaction: [id: string];
  retainSelection: [range: Merge];
  command: [command: GwSheetCommand];
  bind: [];
  editDetail: [id: string];
  format: [];
}>();
// 只隔离当前表的可编辑元数据和关联，其他表与数据集在面板中只读。
function propertyDraft(value: ReportDefinition) {
  const owner = props.sheet.sysReportSheetId;
  return {
    ...value,
    links: clone(value.links),
    sheets: value.sheets.map((s) =>
      s.sysReportSheetId === owner
        ? {
            ...clone({ ...s, cells: [] }),
            cells: markRaw([...toRaw(s.cells)]),
          }
        : s,
    ),
  };
}
const draft = ref(propertyDraft(props.definition));
const currentSheet = computed(() => {
  const value = draft.value.sheets.find(
    (s) => s.sysReportSheetId === props.sheet.sysReportSheetId,
  );
  if (!value) throw new Error($t('designer.missingSheetInPropertiesPanel'));
  return value;
});
watch([() => props.revision, () => props.definition, () => props.sheet], () => {
  draft.value = propertyDraft(props.definition);
});
function emitChange() {
  if (props.creation) return;
  emit('change', propertyDraft(draft.value));
}
const tab = ref('cell');
const advancedOpen = ref(false);
const sections = ref({ visibility: false, rows: false, merge: false });
const host = ref<HTMLElement>();
const objectForm = ref<InstanceType<typeof ObjectProperties>>();
const pendingUpload = shallowRef<Promise<boolean>>();
const uploading = computed(() => !!pendingUpload.value);
const reference = computed(() => paperReference(currentSheet.value.print));
const rangeLabel = (range?: Merge | null) =>
  range ? rangeAddress(range) : $t('designer.unset');
// 离开对象时丢弃尚未通过校验的局部输入，避免混入下一项的提交。
watch(
  () => props.target?.id,
  (_next, previous) => {
    if (previous) draft.value = propertyDraft(props.definition);
  },
);
const editing = computed<ObjectDraft | undefined>(() => {
  if (props.creation) return props.creation;
  const target = props.target;
  if (!target) return undefined;
  if (target.kind === 'layers') {
    const value = currentSheet.value.layers.find((l) => l.id === target.id);
    if (value) return { kind: 'layers', value };
  } else if (target.kind === 'regions') {
    const value = currentSheet.value.regions.find((r) => r.id === target.id);
    if (value) return { kind: 'regions', value };
  } else {
    const value = draft.value.links.find(
      (l) => l.sysReportLinkId === target.id,
    );
    if (value) return { kind: 'links', value };
  }
  return undefined;
});
watch(
  [
    () => props.page,
    () => props.target?.id,
    () => props.creation,
    () => props.sheet.sysReportSheetId,
  ],
  () => {
    tab.value = props.page ? 'print' : (editing.value?.kind ?? 'cell');
    if (host.value) host.value.scrollTop = 0;
  },
  { immediate: true },
);
const {
  applyPrintValues,
  PrintForm,
  printFormApi,
  openSections,
  pageSections,
  toggleSection,
  noMargins,
  patchPrint,
  useHeaderSelection,
  pageBreak,
  useFooterSelection,
  token,
} = usePrintSettings(props, currentSheet, tab, emitChange);
const { cell, singleCell, applyCellForm, CellForm } = useCellSettings(
  props,
  draft,
  currentSheet,
  tab,
  rangeLabel,
  emitChange,
  (range) => emit('retainSelection', range),
);

function persistCell() {
  const cells = currentSheet.value.cells;
  const index = cells.findIndex((c) => c.id === cell.value.id);
  cells[index === -1 ? cells.length : index] = clone(cell.value);
}
const conditionsOpen = ref(false);
const conditions = ref(clone(cell.value.conditions));
function editConditions() {
  conditions.value = clone(cell.value.conditions);
  conditionsOpen.value = true;
}
function cancelConditions() {
  conditionsOpen.value = false;
  conditions.value = clone(cell.value.conditions);
}
watch(cell, cancelConditions);
function changeCell() {
  if (conditions.value.some((c) => !c.expression.trim())) {
    message.error($t('designer.enterAConditionExpression'));
    return;
  }
  conditionsOpen.value = false;
  if (
    JSON.stringify(conditions.value) === JSON.stringify(cell.value.conditions)
  )
    return;
  cell.value.conditions = clone(conditions.value);
  persistCell();
  emitChange();
}

async function upload(event: Event, background = false) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  if (!file) return;
  if (!draft.value.sysReportId) {
    message.error($t('designer.saveTheTemplateBeforeUploadingImages'));
    input.value = '';
    return;
  }
  if (pendingUpload.value) return;
  const reportId = draft.value.sysReportId;
  const sheetId = currentSheet.value.sysReportSheetId;
  const ownerLayer =
    editing.value?.kind === 'layers' ? editing.value.value : undefined;
  const layerId = ownerLayer?.id;
  const creating = props.creation;
  const original = background
    ? currentSheet.value.print.backgroundFileId
    : ownerLayer?.fileId;
  // 等待网络时可以改变选区。只更新发起上传的对象，避免覆盖已撤销或删除的图层。
  const task = doUploadImage(reportId, file)
    .then(({ sysFileId }) => {
      if (
        !host.value ||
        reportId !== draft.value.sysReportId ||
        sheetId !== props.sheet.sysReportSheetId
      )
        return false;
      const sheet = currentSheet.value;
      if (background) {
        if (sheet.print.backgroundFileId !== original) return false;
        sheet.print.backgroundFileId = sysFileId;
      } else {
        if (creating) {
          if (
            props.creation !== creating ||
            !ownerLayer ||
            ownerLayer.fileId !== original
          )
            return false;
          ownerLayer.fileId = sysFileId;
          return true;
        }
        const owner = sheet.layers.find(
          (item) => item.id === layerId && item.type === 'IMAGE',
        );
        if (!owner || owner.fileId !== original) return false;
        owner.fileId = sysFileId;
      }
      emitChange();
      return true;
    })
    .catch((error: unknown) => {
      if (host.value)
        message.error(
          extractRequestErrorMessage(
            error,
            $t('designer.imageUploadFailedTryAgain'),
          ),
        );
      return false;
    });
  pendingUpload.value = task;
  try {
    await task;
  } finally {
    pendingUpload.value = undefined;
    input.value = '';
  }
}

function clearInvalid() {
  host.value
    ?.querySelector('.report-invalid')
    ?.classList.remove('report-invalid');
}
async function openTab(key: string, section?: string, invalid = false) {
  clearInvalid();

  tab.value = key;
  if (key === 'print' && section && pageSections.some((p) => p.key === section))
    openSections.value.add(section);
  if (key === 'cell') {
    if (section === 'merge') sections.value.merge = true;
    if (section === 'diagonal') advancedOpen.value = true;
    if (section === 'hiddenExpression') sections.value.visibility = true;
    if (section === 'rowHiddenExpression') sections.value.rows = true;
  }
  await nextTick();
  if (!host.value) return;
  let target: HTMLElement | null = null;
  if (
    key === 'print' &&
    section &&
    pageSections.some((p) => p.key === section)
  ) {
    target = host.value.querySelector<HTMLElement>(
      `[data-section="${section}"]`,
    );
  } else if (key === 'cell') {
    if (section === 'conditions') {
      target = host.value.querySelector('.condition-settings');
      if (invalid) editConditions();
    } else if (
      section &&
      /^(binding|expression|value|format|merge|diagonal|hiddenExpression|rowHiddenExpression)$/.test(
        section,
      )
    ) {
      const kind = (() => {
        if (section === 'diagonal') {
          return 'advanced';
        }
        if (section === 'hiddenExpression') {
          return 'visibility';
        }
        if (section === 'rowHiddenExpression') {
          return 'rows';
        }
        return section;
      })();
      target = host.value.querySelector(`.cell-${kind}-field`);
    }
  }
  if (objectForm.value) {
    if (!invalid || objectForm.value.validate(true))
      await objectForm.value.focus();
    return;
  }
  if (!invalid && !target) return;
  target ??= host.value.querySelector('section h3');
  if (invalid) target?.classList.add('report-invalid');
  target?.scrollIntoView?.({ block: 'nearest' });
  if (invalid)
    target
      ?.querySelector<HTMLElement>(
        'input:not([disabled]),textarea,[tabindex="0"]',
      )
      ?.focus({ preventScroll: true });
}
watch([() => props.revision, tab], clearInvalid);
async function flush() {
  if (conditionsOpen.value) return false;
  if (pendingUpload.value && !(await pendingUpload.value)) return false;
  const active = document.activeElement;
  if (active instanceof HTMLElement && host.value?.contains(active))
    active.blur();
  await nextTick();
  if (tab.value === 'cell') return applyCellForm(true);
  if (tab.value === 'print') return applyPrintValues();
  return objectForm.value?.validate() ?? true;
}
function finishInput(event: KeyboardEvent) {
  const input = event.target;
  if (input instanceof HTMLInputElement && !input.closest('.ant-select')) {
    event.preventDefault();
    input.blur();
  }
}
async function validatePrint() {
  if (tab.value !== 'print') return true;
  const validation = await printFormApi.validate();
  return validation.valid;
}
defineExpose({
  openTab,
  validatePrint,
  flush,
  focusObject: () => objectForm.value?.focus(),
  uploading,
});
</script>
<template>
  <aside ref="host" class="properties" @keydown.enter="finishInput">
    <section
      v-if="tab === 'cell'"
      class="cell-fields"
      :class="{
        'advanced-open': advancedOpen,
        multi: !singleCell,
        ...sections,
      }"
      @focusout="applyCellForm()"
    >
      <p v-if="!singleCell" class="hint">
        {{ $t('designer.totalSize') }}
        {{
          Array.from(
            { length: selection.endColumn - selection.startColumn + 1 },
            (_, i) =>
              currentSheet.columnWidths[i + selection.startColumn] ?? 22,
          )
            .reduce((a, b) => a + b, 0)
            .toFixed(2)
        }}
        ×
        {{
          Array.from(
            { length: selection.endRow - selection.startRow + 1 },
            (_, i) => currentSheet.rowHeights[i + selection.startRow] ?? 7,
          )
            .reduce((a, b) => a + b, 0)
            .toFixed(2)
        }}
        mm
      </p>
      <p v-if="!singleCell" class="hint">
        {{ $t('designer.multipleSelectionAffectsFormattingSizeAndVisibility') }}
      </p>
      <CellForm>
        <template #format="slotProps">
          <div class="format-control">
            <Select
              :aria-label="$t('designer.propertyNumberFormat')"
              :value="
                slotProps.componentField.modelValue === undefined
                  ? undefined
                  : numberFormatState(
                      String(slotProps.componentField.modelValue ?? ''),
                    ).value
              "
              :placeholder="$t('designer.mixedFormats')"
              :options="numberFormats"
              @update:value="
                (v) =>
                  v === 'custom'
                    ? emit('format')
                    : slotProps.componentField.onChange(v)
              "
            />
            <Button
              size="small"
              :aria-label="$t('designer.formatProperties')"
              @click="emit('format')"
            >
              {{ $t('designer.format') }}
            </Button>
          </div>
        </template>
        <template #sourceGroup>
          <h4 class="property-group">{{ $t('designer.contentAndBinding') }}</h4>
        </template>
        <template #columnWidthGroup>
          <h4
            class="property-group"
            :title="$t('designer.sizeChangesAffectEntireRowsAndColumns')"
          >
            {{ $t('designer.rowAndColumnSize') }}
          </h4>
        </template>
        <template #hiddenGroup>
          <button
            type="button"
            class="advanced-toggle"
            :aria-expanded="sections.visibility"
            @click="sections.visibility = !sections.visibility"
          >
            {{ sections.visibility ? '▾' : '▸' }}
            {{ $t('designer.displayCondition') }}
          </button>
        </template>
        <template #rowGroup>
          <button
            type="button"
            class="advanced-toggle"
            :aria-expanded="sections.rows"
            @click="sections.rows = !sections.rows"
          >
            {{ sections.rows ? '▾' : '▸' }}
            {{ $t('designer.rowAndColumnVisibility') }}
          </button>
        </template>
        <template #mergeGroup>
          <button
            type="button"
            class="advanced-toggle"
            :aria-expanded="sections.merge"
            @click="sections.merge = !sections.merge"
          >
            {{ sections.merge ? '▾' : '▸' }} {{ $t('designer.dynamicMerge') }}
          </button>
        </template>
        <template #advancedGroup>
          <button
            type="button"
            class="advanced-toggle"
            :aria-expanded="advancedOpen"
            @click="advancedOpen = !advancedOpen"
          >
            {{
              advancedOpen
                ? $t('designer.hideAdvancedSettings')
                : $t('designer.showAdvancedSettings')
            }}
          </button>
        </template>
        <template #expression="slotProps">
          <Expression
            :model-value="String(slotProps.componentField.modelValue ?? '')"
            :completions="completions"
            :references="
              currentSheet.cells.map((c) => ({
                label: address(c.row, c.column),
                value: `cells['${c.id}']`,
              }))
            "
            @update:model-value="slotProps.componentField.onChange"
          />
        </template>
      </CellForm>
      <button
        v-if="singleCell"
        class="advanced-toggle condition-settings"
        type="button"
        @click="editConditions"
      >
        {{ $t('designer.conditionalStyles', [cell.conditions.length]) }}
      </button>
      <Modal
        v-if="conditionsOpen"
        open
        :mask-closable="false"
        :title="$t('designer.rangeStyle', [rangeLabel(selection)])"
        :ok-text="$t('designer.applyWhen')"
        :cancel-text="$t('designer.cancel')"
        @ok="changeCell"
        @cancel="cancelConditions"
      >
        <p v-if="!conditions.length">
          {{ $t('designer.addARuleToChangeTheText') }}
        </p>
        <div v-for="(condition, i) in conditions" :key="i" class="block">
          <Expression
            v-model="condition.expression"
            :completions="[...completions, 'value']"
          />
          <label>
            {{ $t('designer.textColorOnMatch') }}
            <input v-model="condition.style.color" type="color" />
          </label>
          <label>
            {{ $t('designer.background') }}
            <input v-model="condition.style.background" type="color" />
          </label>
          <Button size="small" danger @click="conditions.splice(i, 1)">
            {{ $t('designer.removeCondition') }}
          </Button>
        </div>
        <Button
          size="small"
          @click="
            conditions.push({
              expression: 'value > 0',
              style: defaultStyle(),
            })
          "
        >
          {{ $t('designer.addCondition') }}
        </Button>
      </Modal>
    </section>
    <ObjectProperties
      v-if="editing && tab !== 'print' && tab !== 'cell'"
      :key="creation ? 'new' : target?.id"
      ref="objectForm"
      :object="editing"
      :definition="draft"
      :sheet="currentSheet"
      :creating="!!creation"
      :uploading="uploading"
      :completions="completions"
      @change="emitChange"
      @upload="upload"
      @edit-detail="(id) => emit('editDetail', id)"
      @remove="emit('remove')"
      @arrange="(order) => emit('arrange', order)"
      @interaction="(id) => emit('interaction', id)"
    />
    <section v-if="tab === 'print'" @focusout="applyPrintValues()">
      <div
        class="page-sections"
        :class="[...openSections].map((key) => `show-${key}`)"
      >
        <div class="page-summary">
          {{ currentSheet.print.paper }} · {{ currentSheet.print.width }} ×
          {{ currentSheet.print.height }} mm
        </div>
        <div class="settings-nav">
          <button
            v-for="group in pageSections"
            :key="group.key"
            type="button"
            :data-section="group.key"
            :aria-expanded="openSections.has(group.key)"
            @click="toggleSection(group.key)"
          >
            {{ group.label }}
          </button>
        </div>
        <slot v-if="openSections.has('diagnostics')" name="diagnostics"></slot>
        <PrintForm>
          <template #marginActions>
            <div class="print-tools">
              <Button size="small" @click="noMargins">
                {{ $t('designer.borderless') }}
              </Button>
              <p class="hint">
                {{ $t('designer.sizesUseMmChangingPaperKeepsMargins') }}
              </p>
            </div>
          </template>

          <template #rangeActions>
            <div class="print-tools">
              <template v-if="currentSheet.print.rangeMode === 'MANUAL'">
                <p>
                  {{ rangeLabel(currentSheet.print.range) }}
                </p>
                <Button
                  size="small"
                  @click="patchPrint({ range: { ...selection } })"
                >
                  {{ $t('designer.useSelection') }}
                </Button>
              </template>
              <p v-else class="hint">
                {{ $t('designer.fromA1ToTheLastContentBlank') }}
              </p>
            </div>
          </template>

          <template #repeatActions>
            <div class="print-tools">
              <Button size="small" @click="useHeaderSelection">
                {{ $t('designer.useSelectedRowsAsHeaders') }}
              </Button>
              <p class="hint">
                {{ $t('designer.repeatedHeader') }}
                {{
                  currentSheet.print.repeatHeaderRows
                    ? $t('designer.firstRows', [
                        currentSheet.print.repeatHeaderRows,
                      ])
                    : $t('designer.unset')
                }}
              </p>
            </div>
          </template>
          <template #paginationActions>
            <div class="print-tools">
              <p class="hint">
                {{ $t('designer.fitToWidthOnlyShrinksWhenNeeded') }}
              </p>
              <p class="hint" v-if="reference">
                {{ $t('designer.paperBoundary') }}
                {{ reference.width.toFixed(2) }}
                ×
                {{ reference.height.toFixed(2) }}
                mm。
              </p>
              <div class="buttons">
                <Button size="small" @click="pageBreak(true)">
                  {{ $t('designer.breakBeforeThisRow') }}
                </Button>
                <Button size="small" @click="pageBreak(false)">
                  {{ $t('designer.removeBreakAtThisRow') }}
                </Button>
              </div>
              <p class="hint">
                {{ $t('designer.pageBreaks') }}
                {{
                  (currentSheet.print.pageBreakBeforeRows ?? [])
                    .map((r) => r + 1)
                    .join('、') || $t('designer.unset')
                }}
              </p>
            </div>
          </template>
          <template #footerActions>
            <div class="print-tools">
              <div class="buttons">
                <Button size="small" @click="useFooterSelection">
                  {{ $t('designer.useSelectionAsFinalFooter') }}
                </Button>
                <Button
                  size="small"
                  :disabled="!currentSheet.print.fixedFooter"
                  @click="patchPrint({ fixedFooter: null })"
                >
                  {{ $t('designer.removeFixedFooter') }}
                </Button>
              </div>
              <p class="hint">
                {{ $t('designer.finalFooter') }}
                {{ rangeLabel(currentSheet.print.fixedFooter) }}
                {{ $t('designer.footerHint') }}
              </p>
            </div>
          </template>

          <template #headerTokens>
            <div class="print-tools">
              <div class="buttons">
                <Button size="small" @click="token('header', '{page}')">
                  {{ $t('designer.insertPageNumber') }}
                </Button>
                <Button size="small" @click="token('header', '{pages}')">
                  {{ $t('designer.insertPageCount') }}
                </Button>
              </div>
              <p class="hint">
                {{ $t('designer.example') }}
                {{
                  (currentSheet.print.header ?? '')
                    .replaceAll('{page}', '1')
                    .replaceAll('{pages}', '3') || $t('designer.noHeader')
                }}
              </p>
            </div>
          </template>
          <template #footerTokens>
            <div class="print-tools">
              <div class="buttons">
                <Button size="small" @click="token('footer', '{page}')">
                  {{ $t('designer.insertPageNumber') }}
                </Button>
                <Button size="small" @click="token('footer', '{pages}')">
                  {{ $t('designer.insertPageCount') }}
                </Button>
              </div>
              <p class="hint">
                {{ $t('designer.example') }}
                {{
                  (currentSheet.print.footer ?? '')
                    .replaceAll('{page}', '1')
                    .replaceAll('{pages}', '3') || $t('designer.noFooter')
                }}
              </p>
            </div>
          </template>
          <template #background>
            <div class="print-tools">
              <label>
                {{ $t('designer.backgroundImage') }}
                <input
                  type="file"
                  accept="image/png,image/jpeg,image/gif"
                  :disabled="uploading"
                  @change="upload($event, true)"
                />
              </label>
              <Button
                v-if="currentSheet.print.backgroundFileId"
                size="small"
                @click="patchPrint({ backgroundFileId: null })"
              >
                {{ $t('designer.clearBackground') }}
              </Button>
            </div>
          </template>
        </PrintForm>
      </div>
      <p class="hint">
        {{ $t('designer.turnOffBackgroundPrintingToShowThe') }}
      </p>
    </section>
  </aside>
</template>
<style scoped>
.properties :deep(.report-invalid) {
  outline: 1px solid hsl(var(--destructive));
  outline-offset: -1px;
}
.properties {
  flex: 1;
  min-height: 0;
  overflow: auto;
}
.page-summary {
  font-weight: 500;
  margin: 0 0 10px;
}
.settings-nav {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 4px;
  margin-bottom: 12px;
}
.settings-nav button {
  min-height: 30px;
  font-size: 12px;
  border: 1px solid hsl(var(--border));
  border-radius: 4px;
}
.settings-nav button[aria-expanded='true'] {
  border-color: hsl(var(--primary));
  color: hsl(var(--primary));
  background: hsl(var(--primary) / 6%);
}
.page-sections:not(.show-paper) :deep(.setting-paper),
.page-sections:not(.show-margin) :deep(.setting-margin),
.page-sections:not(.show-range) :deep(.setting-range),
.page-sections:not(.show-scale) :deep(.setting-scale),
.page-sections:not(.show-pagination) :deep(.setting-pagination),
.page-sections:not(.show-repeat) :deep(.setting-repeat),
.page-sections:not(.show-fixed) :deep(.setting-fixed),
.page-sections:not(.show-decoration) :deep(.setting-decoration),
.page-sections:not(.show-background) :deep(.setting-background) {
  display: none;
}
.advanced-toggle:focus-visible,
.condition-settings summary:focus-visible {
  outline: 2px solid hsl(var(--primary, 212 100% 45%));
  outline-offset: -2px;
}
.properties h3[data-section] {
  scroll-margin-top: 52px;
}
.cell-fields {
  --vben-form-compact-padding: 0.24rem;
}
.properties .cell-fields h3,
.properties .cell-fields h4 {
  margin: 2px 0 6px;
}
.cell-fields.multi :deep(.cell-source-field),
.cell-fields.multi :deep(.cell-value-field),
.cell-fields.multi :deep(.cell-expression-field),
.cell-fields.multi :deep(.cell-binding-field),
.cell-fields.multi :deep(.cell-advanced-field),
.cell-fields.multi :deep(.cell-merge-field) {
  display: none;
}
.cell-fields:not(.visibility) :deep(.cell-visibility-field) {
  display: none;
}
.cell-fields:not(.rows) :deep(.cell-rows-field) {
  display: none;
}
.cell-fields:not(.merge) :deep(.cell-merge-field) {
  display: none;
}
.cell-fields :deep(.cell-advanced-field) {
  display: none;
}
.cell-fields.advanced-open :deep(.cell-advanced-field) {
  display: flex;
}
.property-group {
  border-bottom: 1px solid hsl(var(--border));
  padding-bottom: 8px;
}
.format-control {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  width: 100%;
}
.format-control :deep(.ant-select) {
  flex: 1;
  min-width: 76px;
}
.advanced-toggle,
.condition-settings summary {
  cursor: pointer;
  font-size: 12px;
  font-weight: 600;
  padding: 5px 0;
  color: hsl(var(--primary));
}
.condition-settings {
  border-top: 1px solid hsl(var(--border));
  margin-top: 12px;
}
.properties section {
  padding: 12px;
}
.properties h3,
.properties h4 {
  font-weight: 600;
  margin: 8px 0 12px;
}
.properties label {
  display: flex;
  flex-direction: column;
  gap: 5px;
  font-size: 12px;
  margin: 8px 0;
}
.properties label.switch-row {
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
}
.pair {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}
.pair > * {
  min-width: 0;
}
.toggles {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}
.buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.block {
  padding: 8px;
  border: 1px solid hsl(var(--border, 220 13% 91%));
  margin: 8px 0;
}
.hint,
small {
  font-size: 12px;
  color: hsl(var(--muted-foreground, 240 3.8% 46.1%));
  line-height: 1.7;
}
.hint {
  margin: 8px 0;
}
.properties :deep(.ant-input-number) {
  width: 100%;
}
.properties :deep(.paper-select) {
  width: 100%;
  margin-bottom: 8px;
}
</style>
