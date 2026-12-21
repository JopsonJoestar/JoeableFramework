<script setup lang="ts">
import type { GwSheetAction, GwSheetState } from '../engine/gwsheet';
import type { InsertKind } from '../engine/object-commands';
import type { Tool } from './ribbon-actions.vue';

import {
  computed,
  nextTick,
  onBeforeUnmount,
  onMounted,
  reactive,
  ref,
  useId,
  watch,
} from 'vue';

import { $t } from '@joeable/core/locales';
import { Button, Popover } from 'antdv-next';

import { datasetSources } from '../engine/datasets';
import { charts, codes, regionLabels } from '../engine/object-commands';
import { requiredValue } from '../engine/required-value';
import RibbonActions from './ribbon-actions.vue';
import ToolbarGroup from './sys-report-toolbar-group.vue';
const props = defineProps<{
  state: GwSheetState;
  fonts: import('../../../../api/designer/sys-report/model').ReportFontInfo[];
  canUndo: boolean;
  canRedo: boolean;
  datasets: import('../../../../api/designer/sys-report/model').ReportDataset[];
  dataOpen: boolean;
  inspectorOpen: boolean;
  showHidden: boolean;
  guides?: boolean;
  objectsOpen?: boolean;
  currentId?: string;
  unsaved?: boolean;
  loading?: boolean;
}>();
const emit = defineEmits<{
  command: [action: GwSheetAction];
  panel: [tab: string];
  format: [];
  dataset: [id: string, action: 'edit' | 'sync' | 'test'];
  selectDataset: [id: string];
  toggle: [
    target: 'data' | 'guides' | 'hidden' | 'inspector' | 'objects' | 'reset',
  ];
}>();
const controlId = useId();
const tab = ref('home');
const tabs = [
  { key: 'home', label: $t('designer.home') },
  { key: 'insert', label: $t('designer.insert') },
  { key: 'data', label: $t('designer.data') },
  { key: 'page', label: $t('designer.layout') },
  { key: 'view', label: $t('designer.view') },
];
const pageTools: Tool[] = [
  { key: 'print:paper', label: $t('designer.paper'), icon: 'file' },
  { key: 'print:margin', label: $t('designer.margins'), icon: 'move' },
  {
    key: 'print:scale',
    label: $t('designer.scaleAndCenter'),
    icon: 'maximize',
  },
  { key: 'print:range', label: $t('designer.printArea'), icon: 'scan' },
  {
    key: 'print:pagination',
    label: $t('designer.pageBreaksLabel'),
    icon: 'separator-horizontal',
  },
  {
    key: 'print:repeat',
    label: $t('designer.repeatHeader'),
    icon: 'panel-top',
  },
  {
    key: 'print:fixed',
    label: $t('designer.fixedFooter'),
    icon: 'panel-bottom',
  },
  {
    key: 'print:decoration',
    label: $t('designer.headersAndFooters'),
    icon: 'panel-top',
  },
  {
    key: 'print:background',
    label: $t('designer.overlayAndBackground'),
    icon: 'image',
  },
];
type ToolGroup = Tool[];
function choices(values: Partial<Record<InsertKind, string>>) {
  return Object.entries(values).map(([key, label]) => ({ key, label }));
}
const current = computed(
  () =>
    props.datasets.find((d) => d.sysReportDatasetId === props.currentId) ??
    (props.datasets.length === 1 ? props.datasets[0] : undefined),
);
const tools = computed<ToolGroup[]>(() => {
  if (tab.value === 'insert')
    return [
      [
        { key: 'TEXT', label: $t('designer.textBox'), icon: 'type' },
        {
          key: 'IMAGE',
          label: $t('designer.image'),
          icon: 'image',
          disabled: props.unsaved ? $t('designer.saveBeforeUpload') : undefined,
        },
      ],
      [
        {
          key: 'codes',
          label: $t('designer.barcode'),
          icon: 'scan-barcode',
          choices: choices(codes),
        },
        {
          key: 'charts',
          label: $t('designer.chart'),
          icon: 'chart-column',
          choices: choices(charts),
        },
      ],
      [
        {
          key: 'regions',
          label: $t('designer.dataRegion'),
          icon: 'table-properties',
          choices: choices({
            ...regionLabels,
            DETAIL: $t('designer.repeatDetails'),
          }),
        },
        {
          key: 'links',
          label: $t('designer.interactionLinks'),
          icon: 'link',
          choices: choices({
            REPORT_DRILL: $t('designer.drillDown'),
            URL: $t('designer.externalUrl'),
          }),
        },
      ],
    ];
  if (tab.value === 'page')
    return [
      pageTools.slice(0, 2),
      pageTools.slice(2, 5),
      pageTools.slice(5, 7),
      pageTools.slice(7),
      [
        {
          key: 'print:diagnostics',
          icon: 'scan-search',
          label: $t('designer.printDiagnostics'),
        },
      ],
    ];
  if (tab.value === 'data') {
    const disabled = current.value
      ? undefined
      : $t('designer.selectCurrentDataset');
    return [
      [
        {
          key: 'add',
          label: $t('designer.addDataset'),
          icon: 'database',
          choices: datasetSources.map((s) => ({
            key: `add-${s.key}`,
            label: s.label,
          })),
        },
      ],
      [
        {
          key: 'current',
          label: current.value?.datasetName || $t('designer.chooseDataset'),
          choices: props.datasets.map((d) => ({
            key: d.sysReportDatasetId,
            label: `${d.datasetName} · ${d.datasetCode}`,
          })),
          disabled:
            props.datasets.length > 0
              ? undefined
              : $t('designer.addFirstDataset'),
        },
      ],
      [
        {
          key: 'edit',
          label: $t('designer.configure'),
          icon: 'settings-2',
          disabled,
        },
        {
          key: 'sync',
          label: $t('designer.sync'),
          icon: 'refresh-cw',
          disabled,
        },
        {
          key: 'test',
          label: $t('designer.testQuery'),
          icon: 'play',
          disabled,
        },
      ],
      [
        {
          key: 'batch',
          label: $t('designer.batchTable'),
          icon: 'table',
          disabled:
            disabled ||
            (current.value?.fields.length
              ? undefined
              : $t('designer.configureFieldsFirst')),
        },
        {
          key: 'DATASET_RELATION',
          label: $t('designer.masterDetailLabel'),
          icon: 'workflow',
          disabled:
            props.datasets.length < 2
              ? $t('designer.configureMasterDetail')
              : undefined,
        },
      ],
    ];
  }
  if (tab.value === 'view')
    return [
      [
        {
          key: 'data',
          label: $t('designer.dataPanel'),
          icon: 'database',
          active: props.dataOpen && !props.objectsOpen,
        },
        {
          key: 'objects',
          label: $t('designer.objectsPanel'),
          icon: 'layers',
          active: props.objectsOpen,
        },
        {
          key: 'inspector',
          label: $t('designer.propertiesPanel'),
          icon: 'panel-right',
          active: props.inspectorOpen,
        },
      ],
      [
        {
          key: 'hidden',
          label: $t('designer.showHiddenContent'),
          icon: 'eye',
          active: props.showHidden,
        },
        {
          key: 'guides',
          label: $t('designer.printGuides'),
          icon: 'ruler',
          active: props.guides !== false,
        },
      ],
      [{ key: 'reset', label: $t('designer.resetLayout'), icon: 'rotate-ccw' }],
    ];
  return [];
});
function runTool(tool: Tool, key = tool.key) {
  if (tool.disabled) return;
  if (tool.key === 'current') emit('selectDataset', key);
  else if (key === 'edit' || key === 'sync' || key === 'test') {
    if (current.value) emit('dataset', current.value.sysReportDatasetId, key);
  } else if (
    key === 'data' ||
    key === 'objects' ||
    key === 'inspector' ||
    key === 'hidden' ||
    key === 'guides' ||
    key === 'reset'
  )
    emit('toggle', key);
  else emit('panel', key);
}
function moveTab(event: KeyboardEvent, index: number) {
  const step = (() => {
    if (event.key === 'ArrowRight') {
      return 1;
    }
    if (event.key === 'ArrowLeft') {
      return -1;
    }
    return 0;
  })();
  if (!step && event.key !== 'Home' && event.key !== 'End') return;
  event.preventDefault();
  const next = (() => {
    if (event.key === 'Home') {
      return 0;
    }
    if (event.key === 'End') {
      return tabs.length - 1;
    }
    return (index + step + tabs.length) % tabs.length;
  })();
  tab.value = requiredValue(tabs[next]).key;
  (event.currentTarget as HTMLElement).parentElement
    ?.querySelectorAll<HTMLButtonElement>('[role="tab"]')
    .item(next)
    ?.focus();
}
const lastColors = reactive({ color: '#1f2937', background: '#ffff00' });
const recentColors = ref<string[]>([]);
function command(action: GwSheetAction) {
  if (action.type === 'style')
    for (const key of ['color', 'background'] as const) {
      const value = action.patch[key];
      if (value) {
        lastColors[key] = value;
        recentColors.value = [
          value,
          ...recentColors.value.filter((v) => v !== value),
        ].slice(0, 8);
      }
    }
  emit('command', action);
}
const host = ref<HTMLElement>();
const width = ref(0);
const groups = [
  { key: 'history', label: $t('designer.history'), width: 78 },
  { key: 'clipboard', label: $t('designer.clipboardLabel'), width: 158 },
  { key: 'font', label: $t('designer.font'), width: 270 },
  { key: 'text', label: $t('designer.textAndFill'), width: 220 },
  { key: 'alignment', label: $t('designer.alignmentAndBorders'), width: 132 },
  { key: 'format', label: $t('designer.numberFormat'), width: 338 },
  { key: 'size', label: $t('designer.sizeLabel'), width: 180 },
];
const measured = ref<number[]>([]);
const count = computed(() => {
  let n = 0;
  let used = 0;
  const sizes =
    tab.value === 'home'
      ? groups.map((g, i) => (measured.value[i] || g.width) + 3)
      : tools.value.map((_, i) => (measured.value[i] || 0) + 3);
  if (!width.value) return sizes.length;
  if (sizes.reduce((a, b) => a + b, 0) <= width.value) return sizes.length;
  for (const size of sizes) {
    if (used + size + 76 > width.value) break;
    used += size;
    n++;
  }
  return Math.max(1, n);
});
let observer: ResizeObserver | undefined;
function measure() {
  if (!host.value) return;
  width.value =
    host.value.querySelector('.ribbon-content')?.clientWidth ??
    host.value.clientWidth;
  const values = Array.from(
    host.value.querySelectorAll('.ribbon-group'),
    (el) => Math.ceil(el.getBoundingClientRect().width),
  );
  if (values.length > 0) measured.value = values;
}
function observeGroups() {
  observer?.disconnect();
  if (!host.value) return;
  observer?.observe(host.value);
  host.value
    .querySelectorAll('.ribbon-group')
    .forEach((el) => observer?.observe(el));
  measure();
}
onMounted(() => {
  observer = new ResizeObserver(measure);
  observeGroups();
});
watch([tab, () => props.loading, tools], () => nextTick(observeGroups));
onBeforeUnmount(() => observer?.disconnect());
</script>
<template>
  <div ref="host" class="sheet-toolbar">
    <header class="ribbon-header">
      <div class="ribbon-document"><slot name="document"></slot></div>
      <nav
        role="tablist"
        :aria-label="$t('designer.reportTools')"
        class="ribbon-tabs"
      >
        <button
          v-for="(item, index) in tabs"
          :id="`${controlId}-${item.key}`"
          :key="item.key"
          type="button"
          role="tab"
          :aria-selected="tab === item.key"
          :aria-controls="`${controlId}-commands`"
          :tabindex="tab === item.key ? 0 : -1"
          :disabled="loading"
          @click="tab = item.key"
          @keydown="moveTab($event, index)"
        >
          {{ item.label }}
        </button>
      </nav>
      <div class="ribbon-actions"><slot name="actions"></slot></div>
    </header>
    <div
      v-if="!loading"
      :id="`${controlId}-commands`"
      role="tabpanel"
      :aria-labelledby="`${controlId}-${tab}`"
      class="ribbon-content"
    >
      <div
        role="toolbar"
        :aria-label="
          $t('designer.toolbarFor', [
            tabs.find((item) => item.key === tab)?.label,
          ])
        "
        class="ribbon-commands"
      >
        <template v-if="tab === 'home'">
          <div
            v-for="(group, index) in groups"
            :inert="index >= count"
            :class="{ measuring: index >= count }"
            :key="group.key"
            class="ribbon-group"
            role="group"
            :aria-label="group.label"
          >
            <ToolbarGroup
              :group="group.key"
              :state="state"
              :fonts="fonts"
              :last-colors="lastColors"
              :recent-colors="recentColors"
              :can-undo="canUndo"
              :can-redo="canRedo"
              @command="command"
              @format="emit('format')"
            />
          </div>
          <Popover
            v-if="count < groups.length"
            trigger="click"
            placement="bottomRight"
          >
            <template #content>
              <div class="overflow-tools">
                <ToolbarGroup
                  v-for="group in groups.slice(count)"
                  :key="group.key"
                  :group="group.key"
                  :state="state"
                  :fonts="fonts"
                  :last-colors="lastColors"
                  :recent-colors="recentColors"
                  :can-undo="canUndo"
                  :can-redo="canRedo"
                  @command="command"
                  @format="emit('format')"
                />
              </div>
            </template>
            <Button
              type="text"
              size="small"
              :title="$t('designer.moreHomeTools')"
              :aria-label="$t('designer.moreHomeTools')"
            >
              {{ $t('designer.more') }}
            </Button>
          </Popover>
        </template>
        <template v-else>
          <div
            v-for="(group, index) in tools"
            :key="group[0]?.key"
            class="ribbon-group"
            :inert="index >= count"
            :class="{ measuring: index >= count }"
          >
            <RibbonActions :items="group" @choose="runTool" />
          </div>
          <Popover
            v-if="count < tools.length"
            trigger="click"
            placement="bottomRight"
          >
            <template #content>
              <div class="overflow-tools">
                <div v-for="group in tools.slice(count)" :key="group[0]?.key">
                  <RibbonActions :items="group" @choose="runTool" />
                </div>
              </div>
            </template>
            <Button
              type="text"
              size="small"
              :aria-label="$t('designer.moreTools')"
            >
              {{ $t('designer.more') }}
            </Button>
          </Popover>
        </template>
      </div>
    </div>
  </div>
</template>
<style scoped>
.sheet-toolbar {
  flex-shrink: 0;
  min-width: 0;
  overflow: hidden;
  background: hsl(var(--background, 0 0% 100%));
  padding: 0 4px;
}
.ribbon-header {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 40px;
  padding: 0 6px;
  border-bottom: 1px solid hsl(var(--border));
}
.ribbon-header :deep(svg) {
  width: 16px;
  height: 16px;
  flex-shrink: 0;
}
.ribbon-document {
  display: flex;
  align-items: center;
  gap: 8px;
  max-width: 360px;
  min-width: 0;
}
.ribbon-actions {
  margin-left: auto;
  flex-shrink: 0;
}
.ribbon-tabs {
  display: flex;
  flex-shrink: 0;
  gap: 2px;
}
.ribbon-tabs button {
  height: 32px;
  padding: 0 12px;
  border-bottom: 2px solid transparent;
  font-size: 12px;
  white-space: nowrap;
}
.ribbon-tabs button[aria-selected='true'] {
  color: hsl(var(--primary));
  border-color: currentColor;
  font-weight: 600;
}
.ribbon-tabs button:focus-visible {
  outline: 2px solid hsl(var(--primary));
  outline-offset: -2px;
}
.ribbon-content {
  height: 36px;
  overflow: hidden;
  min-width: 0;
  border-bottom: 1px solid hsl(var(--border));
}
.ribbon-commands {
  display: flex;
  align-items: center;
  height: 100%;
  gap: 3px;
  width: max-content;
  min-width: 100%;
}
.ribbon-group.measuring {
  position: absolute;
  visibility: hidden;
  pointer-events: none;
  left: 0;
  top: 0;
  width: max-content;
}
.ribbon-group {
  display: flex;
  align-items: center;
  flex-shrink: 0;
  border-right: 1px solid hsl(var(--border));
}
.ribbon-group :deep(.tool-group) {
  border: 0;
}
.ribbon-commands :deep(button) {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.ribbon-commands :deep(svg) {
  width: 15px;
  height: 15px;
}
.overflow-tools {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.overflow-tools :deep(.tool-group) {
  border: 0;
}
</style>
