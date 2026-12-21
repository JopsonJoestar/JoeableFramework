<script setup lang="ts">
import type { ImportStatusCode } from '@joeable/core';
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';

import type { StandardApi } from '#/api/basedata/shared/standard-data';
import type {
  StandardImportResult,
  StandardImportRow,
  StandardKind,
  StandardPreview,
} from '#/api/basedata/shared/standard-data/model';

import {
  computed,
  onMounted,
  onScopeDispose,
  ref,
  shallowRef,
  watch,
} from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { SysDictCode } from '@joeable/admin/api/basedata/sys-dict/model';
import { ImportStatus } from '@joeable/core';
import { useVbenForm } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag } from '@joeable/ui';
import { Button, Checkbox, Pagination, Popover, Tag } from 'antdv-next';

import { refreshBaseOptions } from '#/components/basedata';

import {
  disposition,
  importStatuses,
  selectWithBases,
} from '../standard-data-import-selection';

const { kind, api, prefix } = defineProps<{
  kind: StandardKind;
  api: StandardApi;
  prefix: string;
}>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const { hasPermission } = useSysRights();
const mayImport = hasPermission(`${prefix}Import`);
const mayOverwrite = mayImport && hasPermission(`${prefix}UpdateById`);
const preview = shallowRef<StandardPreview>();
const chosen = ref(new Set<string>());
const commonOnly = ref(false);
const changedOnly = ref(false);
const overwrite = ref(false);
const keyword = ref('');
const unitType = ref<string>();
const loading = ref(false);
const failed = ref(false);
const page = ref(1);
const pageSize = 20;
const report = shallowRef<StandardImportResult>();
const outcomes = Object.keys(importStatuses) as (keyof StandardImportResult)[];
const schema: VbenFormSchema[] = [
  {
    component: 'Input',
    fieldName: 'keyword',
    label: $t('standard.keyword'),
    componentProps: { allowClear: true, placeholder: $t('standard.hint') },
  },
];
if (kind === 'unit')
  schema.push({
    component: 'JoeDictSelect',
    fieldName: 'unitType',
    label: $t('standard.unitType'),
    componentProps: { dictCode: 'UNIT_TYPE', allowClear: true },
  });
const [Form] = useVbenForm({
  schema,
  compact: true,
  wrapperClass: 'grid-cols-1 @[520px]:grid-cols-2',
  handleValuesChange(values) {
    keyword.value = values.keyword ?? '';
    unitType.value = values.unitType;
  },
});
const items = computed(() => preview.value?.items ?? []);
const selection = computed(() => selectWithBases(items.value, chosen.value));
const statusByCode = computed(() => {
  const result = new Map<string, ImportStatusCode>();
  const data = report.value;
  if (data) {
    for (const outcome of outcomes)
      for (const code of data[outcome])
        result.set(code, importStatuses[outcome]);
  } else {
    for (const row of items.value)
      result.set(row.code, importStatuses[disposition(row, overwrite.value)]);
  }
  return result;
});
const counts = computed(() => {
  const totals = { created: 0, updated: 0, skipped: 0, restricted: 0 };
  for (const row of items.value)
    if (selection.value.codes.has(row.code))
      totals[disposition(row, overwrite.value)]++;
  return totals;
});
const filtered = computed(() => {
  const needle = keyword.value.toLowerCase();
  return items.value.filter((row) => {
    if (report.value) return statusByCode.value.has(row.code);
    if (commonOnly.value && !row.common) return false;
    if (changedOnly.value && row.changes.length === 0) return false;
    if (unitType.value && row.standard.unitType !== unitType.value)
      return false;
    return (
      !needle ||
      Object.values(row.standard).some((value) =>
        value.toLowerCase().includes(needle),
      )
    );
  });
});
watch([keyword, unitType, commonOnly, changedOnly, report], () => {
  page.value = 1;
});
const visible = computed(() =>
  filtered.value.slice((page.value - 1) * pageSize, page.value * pageSize),
);
const checked = computed(
  () =>
    visible.value.filter((row) => selection.value.codes.has(row.code)).length,
);
function toggle(rows: StandardImportRow[], on: boolean) {
  for (const row of rows) {
    if (on) chosen.value.add(row.code);
    else chosen.value.delete(row.code);
  }
}
function chooseCommon() {
  chosen.value = new Set(
    items.value.filter((row) => row.common).map((row) => row.code),
  );
}
let request: AbortController | undefined;
async function load() {
  request?.abort();
  request = new AbortController();
  const { signal } = request;
  failed.value = false;
  loading.value = true;
  overwrite.value = false;
  try {
    const data = await api.preview(signal);
    if (signal.aborted) return;
    preview.value = data;
    chooseCommon();
  } catch {
    if (!signal.aborted) failed.value = true;
  } finally {
    if (!signal.aborted) loading.value = false;
  }
}
const attrs = {
  unit: [
    'unitType',
    'unitSymbol',
    'baseUnitCode',
    'conversionRate',
    'decimalPlaces',
  ],
  country: ['isoAlpha2', 'isoAlpha3', 'isoNumeric'],
  currency: ['isoCode', 'isoNumeric', 'currencySymbol', 'decimalPlaces'],
};
const columns: NonNullable<VxeTableGridOptions<StandardImportRow>['columns']> =
  [
    {
      field: 'select',
      width: 46,
      fixed: 'left',
      slots: { header: 'checkAll', default: 'choose' },
    },
    { field: 'code', title: $t('standard.code'), width: 96 },
    {
      field: 'name',
      title: $t('standard.name'),
      minWidth: 190,
      slots: { default: 'identity' },
    },
    {
      field: 'status',
      title: $t('standard.status'),
      minWidth: 195,
      slots: { default: 'state' },
    },
    ...attrs[kind].map((attr) => ({
      field: `standard.${attr}`,
      title: $t(`standard.${attr}`),
      minWidth: attr === 'conversionRate' ? 145 : 108,
      ...(attr === 'unitType' ? { slots: { default: 'type' } } : {}),
    })),
  ];
const [Grid] = useVbenVxeGrid<StandardImportRow>({
  gridClass: 'p-0',
  gridOptions: {
    height: 'auto',
    columns,
    border: true,
    cellConfig: { height: 55 },
    pagerConfig: { enabled: false },
    virtualYConfig: { enabled: false },
    rowConfig: { keyField: 'code', isHover: true },
  },
});
const [Dialog, modal] = useVbenModal({
  class: 'w-[1140px] max-w-[96vw]',
  contentClass: '@container',
  title: $t('standard.preview', { name: $t(`standard.${kind}`) }),
  showConfirmButton: mayImport,
  confirmText: $t('standard.execute'),
  cancelText: $t('common.action.close'),
  onClosed: () => emit('closed'),
  async onConfirm() {
    if (
      !mayImport ||
      !preview.value ||
      selection.value.codes.size === 0 ||
      loading.value ||
      failed.value ||
      report.value
    )
      return;
    loading.value = true;
    modal.lock();
    try {
      report.value = await api.importSelected({
        codes: [...selection.value.codes],
        previewVersion: preview.value.previewVersion,
        overwrite: overwrite.value,
      });
      modal.setState({
        title: $t('standard.report'),
        showConfirmButton: false,
      });
      if (report.value.created.length > 0 || report.value.updated.length > 0) {
        refreshBaseOptions(kind);
      }
      emit('saved');
    } catch {
      failed.value = true;
    } finally {
      loading.value = false;
      modal.unlock();
    }
  },
});
onMounted(() => {
  modal.open();
  void load();
});
onScopeDispose(() => request?.abort());
</script>
<template>
  <Dialog :confirm-disabled="loading || failed || selection.codes.size === 0">
    <div class="flex min-w-0 flex-col gap-3 p-1">
      <div
        class="flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-muted-foreground"
      >
        <span v-if="preview">{{
          $t('standard.version', {
            version: preview.version,
            date: preview.verifiedOn,
          })
        }}</span>
        <span v-if="!mayImport">{{ $t('standard.perms') }}</span>
        <span v-else-if="!report">{{ $t('standard.info') }}</span>
      </div>
      <div v-if="failed" class="flex items-center gap-2">
        <div>{{ $t('standard.retryImport') }}</div>
        <Button :loading="loading" @click="load()">
          {{ $t('standard.previewAgain') }}
        </Button>
      </div>
      <template v-if="!report">
        <Form />
        <div class="flex flex-wrap items-center gap-2">
          <Button size="small" @click="chooseCommon">
            {{ $t('standard.chooseCommon') }}
          </Button>
          <Button size="small" @click="toggle(filtered, true)">
            {{ $t('standard.chooseAll') }}
          </Button>
          <Button size="small" @click="chosen.clear()">
            {{ $t('standard.clearSelected') }}
          </Button>
          <Checkbox v-model:checked="commonOnly">
            {{ $t('standard.onlyCommon') }}
          </Checkbox>
          <Checkbox v-model:checked="changedOnly">
            {{ $t('standard.onlyChanged') }}
          </Checkbox>
          <Checkbox
            v-if="mayOverwrite"
            v-model:checked="overwrite"
            class="ms-auto!"
          >
            {{ $t('standard.overwrite') }}
          </Checkbox>
        </div>
      </template>
      <div class="h-[30dvh] min-w-0 sm:h-[min(45vh,510px)]">
        <Grid :table-data="visible" :loading="loading">
          <template #checkAll>
            <Checkbox
              v-if="!report"
              :aria-label="$t('standard.choosePage')"
              :checked="!!visible.length && checked === visible.length"
              :indeterminate="checked > 0 && checked < visible.length"
              @update:checked="(on) => toggle(visible, on)"
            />
          </template>
          <template #choose="{ row, rowIndex }">
            <Checkbox
              v-if="!report"
              :aria-label="row.code"
              :checked="selection.codes.has(row.code)"
              :disabled="selection.required.has(row.code)"
              :title="
                selection.required.has(row.code)
                  ? $t('standard.requiredBase')
                  : undefined
              "
              @update:checked="(on) => toggle([row], on)"
            />
            <span v-else>{{ pageSize * (page - 1) + rowIndex + 1 }}</span>
          </template>
          <template #identity="{ row }">
            <div class="flex min-w-0 items-center gap-1">
              <span class="truncate" :title="row.standard[`${kind}Name`]">{{
                row.standard[`${kind}Name`]
              }}</span>
              <Tag v-if="row.common" color="blue">
                {{ $t('standard.common') }}
              </Tag>
            </div>
            <div
              class="truncate text-start text-xs text-muted-foreground"
              :title="row.standard[`${kind}NameEn`]"
            >
              {{ row.standard[`${kind}NameEn`] }}
            </div>
          </template>
          <template #type="{ row }">
            <JoeDictTag dict-code="UNIT_TYPE" :code="row.standard.unitType" />
          </template>
          <template #state="{ row }">
            <Tag
              v-if="!report && statusByCode.get(row.code) === ImportStatus.SKIP"
              :color="row.changes.length ? 'orange' : undefined"
            >
              {{
                $t(
                  row.changes.length
                    ? 'standard.different'
                    : 'standard.matching',
                )
              }}
            </Tag>
            <JoeDictTag
              v-else
              :dict-code="SysDictCode.IMPORT_STATUS"
              :code="statusByCode.get(row.code)"
            />
            <Popover
              v-if="row.changes.length || row.referenced || row.invalidBase"
              trigger="click"
              :title="$t('standard.diffHint')"
            >
              <template #content>
                <div class="max-w-[76vw] space-y-1 break-words text-sm">
                  <p v-if="row.referenced" class="text-destructive">
                    {{ $t('standard.reference') }}
                  </p>
                  <p v-if="row.invalidBase" class="text-destructive">
                    {{ $t('standard.badBase') }}
                  </p>
                  <p v-for="key in row.changes" :key="key">
                    {{ $t(`standard.${key}`) }} {{ row.current[key] || '—' }} →
                    {{ row.standard[key] || '—' }}
                  </p>
                </div>
              </template>
              <Button type="link" size="small">
                {{ $t('standard.compare') }}
              </Button>
            </Popover>
          </template>
        </Grid>
      </div>
      <div class="flex flex-wrap items-center justify-between gap-2">
        <div class="flex flex-wrap items-center gap-2 text-sm">
          <strong>{{
            $t('standard.selected', { count: selection.codes.size })
          }}</strong>
          <div v-for="key in outcomes" :key="key">
            {{ $t(`standard.${key}`) }}
            {{ report ? report[key].length : counts[key] }}
          </div>
        </div>
        <div class="flex flex-wrap items-center gap-2 text-sm">
          {{ $t('standard.total', { count: filtered.length }) }}
          <Pagination
            v-model:current="page"
            :total="filtered.length"
            :page-size="pageSize"
            size="small"
            :show-size-changer="false"
            :show-less-items="true"
          />
        </div>
      </div>
    </div>
  </Dialog>
</template>
