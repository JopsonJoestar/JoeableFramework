<script setup lang="ts">
import type {
  BaseOption,
  OptionFilters,
  OptionSource,
} from '#/api/basedata/shared/options/model';

import { computed, onScopeDispose, ref, shallowRef, watch } from 'vue';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { Select } from 'antdv-next';

import { getBaseOptions } from '#/api/basedata/shared/options';

const props = withDefaults(
  defineProps<
    OptionFilters & {
      source: OptionSource;
      loadOptions?: typeof getBaseOptions;
      optionAuth?: string;
      value?: null | string;
      placeholder?: string;
      disabled?: boolean;
      allowClear?: boolean;
      params?: OptionFilters;
    }
  >(),
  {
    allowClear: true,
    loadOptions: undefined,
    optionAuth: undefined,
    params: undefined,
    placeholder: undefined,
    value: undefined,
  },
);
const emit = defineEmits<{
  'update:value': [value: string | undefined];
  change: [value: string | undefined, option?: BaseOption];
  select: [option: BaseOption];
}>();

const { hasPermission } = useSysRights();
const allowed = computed(() => {
  if (props.optionAuth) return hasPermission(props.optionAuth);
  const name = props.source
    .split('-')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join('');
  return hasPermission(`Ecwms:BaseData:${name}:Options`);
});
const filters = computed(() => ({
  customerType: props.customerType,
  unitType: props.unitType,
  warehouseId: props.warehouseId,
  sysOrgId: props.sysOrgId,
  wareZoneId: props.wareZoneId,
  entrusterId: props.entrusterId,
  mainUnit: props.mainUnit,
  baseOnly: props.baseOnly,
  byId: props.byId,
  ...props.params,
}));
const selected = shallowRef<BaseOption>();
const rows = shallowRef<BaseOption[]>([]);
const loading = ref(false);
const open = ref(false);
const keyword = ref('');
const total = ref(0);
const options = computed(() => {
  const current = selected.value;
  const list =
    current &&
    !keyword.value &&
    !rows.value.some((item) => item.value === current.value)
      ? [current, ...rows.value]
      : rows.value;
  return list.map((item) => ({
    ...item,
    disabled: !item.enabled,
    label: item.enabled
      ? item.label
      : `${item.label} · ${$t('common.status.disabled')}`,
  }));
});
let page = 0;
let controller: AbortController | undefined;
let timer: ReturnType<typeof setTimeout> | undefined;
function reset() {
  clearTimeout(timer);
  controller?.abort();
  page = 0;
  total.value = 0;
  rows.value = [];
  loading.value = false;
}

async function fetchNext() {
  if (
    !allowed.value ||
    loading.value ||
    (page && rows.value.length >= total.value)
  )
    return;
  loading.value = true;
  controller = new AbortController();
  const { signal } = controller;
  try {
    const data = await (props.loadOptions ?? getBaseOptions)(
      props.source,
      {
        ...filters.value,
        keyword: keyword.value || undefined,
        page: page + 1,
        pageSize: 30,
      },
      signal,
    );
    if (signal.aborted) return;
    rows.value = [...rows.value, ...(data.items ?? [])];
    total.value = data.total;
    page++;
  } catch {
    // 统一请求层展示错误，保留已经加载的候选项。
  } finally {
    if (!signal.aborted) loading.value = false;
  }
}

function search(value: string) {
  reset();
  keyword.value = value;
  if (open.value) timer = setTimeout(fetchNext, 240);
}
function toggle(visible: boolean) {
  open.value = visible;
  reset();
  keyword.value = '';
  if (visible) void fetchNext();
}
function scroll(event: Event) {
  const target = event.target;
  if (
    target instanceof HTMLElement &&
    target.scrollHeight - target.scrollTop - target.clientHeight < 50
  )
    void fetchNext();
}
function change(value: unknown) {
  const id = typeof value === 'string' ? value : undefined;
  const item =
    rows.value.find((row) => row.value === id) ??
    (selected.value?.value === id ? selected.value : undefined);
  if (id && !item?.enabled) return;
  selected.value = item;
  emit('update:value', id);
  emit('change', id, item);
  if (item) emit('select', item);
}

watch(
  () => JSON.stringify(filters.value),
  () => {
    reset();
    keyword.value = '';
    selected.value = undefined;
    if (props.value && !props.disabled) change(undefined);
    if (open.value) void fetchNext();
  },
);
watch(
  [
    () => props.value,
    () => props.source,
    () => JSON.stringify(filters.value),
    allowed,
  ],
  async ([value, source], _, cleanup) => {
    if (!value || !allowed.value) {
      selected.value = undefined;
      return;
    }
    if (selected.value?.value === value) return;
    const request = new AbortController();
    cleanup(() => request.abort());
    selected.value = undefined;
    try {
      const data = await (props.loadOptions ?? getBaseOptions)(
        source,
        { ...filters.value, value, page: 1, pageSize: 1 },
        request.signal,
      );
      if (!request.signal.aborted) selected.value = data.items?.[0];
    } catch {
      // 回显失败时保留绑定值，避免修改无关字段时丢失原关联。
    }
  },
  { immediate: true },
);
onScopeDispose(reset);
</script>

<template>
  <Select
    class="w-full min-w-0"
    :allow-clear="allowClear"
    :disabled="disabled || !allowed"
    :loading="loading"
    :options="options"
    :placeholder="placeholder"
    :show-search="{ filterOption: false, onSearch: search }"
    :value="value ?? undefined"
    @change="change"
    @open-change="toggle"
    @popup-scroll="scroll"
  />
</template>
