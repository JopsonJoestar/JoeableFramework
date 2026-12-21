<script setup lang="ts">
import type { EditorData } from '../../shared/location/warehouse-location-management';

import type { WareZoneRow } from '#/api/basedata/ware-zone/model';

import { nextTick, onMounted, onScopeDispose, ref, shallowRef } from 'vue';

import { Plus, RotateCw } from '@vben/icons';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeCardList, JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, Tag } from 'antdv-next';

import {
  deleteWareZoneById,
  getWareZoneById,
  getWareZonePage,
  setWareZoneEnabled,
} from '#/api/basedata/ware-zone';

import {
  useLocationActions,
  zonePrefix,
} from '../../shared/location/warehouse-location-management';
import ZoneEditor from './ware-zone-editor.vue';

const props = defineProps<{ warehouseId: string }>();
const model = defineModel<string>();
const { hasPermission } = useSysRights();
const hasActions = ['GetById', 'Enabled', 'DeleteById'].some((action) =>
  hasPermission(zonePrefix + action),
);
const zones = shallowRef<WareZoneRow[]>([]);
const total = ref(0);
const page = ref(0);
const busy = ref(false);
const editor = shallowRef<EditorData<WareZoneRow>>();
const keyword = ref('');
let timer: ReturnType<typeof setTimeout> | undefined;
const [SearchForm] = useVbenForm({
  compact: true,
  wrapperClass: 'grid-cols-1',
  schema: [
    {
      component: 'Input',
      fieldName: 'keyword',
      componentProps: {
        allowClear: true,
        maxlength: 100,
        placeholder: $t('warehouse.zoneKeyword'),
        'aria-label': $t('warehouse.searchZone'),
      },
    },
  ],
  handleValuesChange(values) {
    const next = values.keyword ?? '';
    if (next === keyword.value) return;
    keyword.value = next;
    clearTimeout(timer);
    request?.abort();
    timer = setTimeout(() => void load(), 250);
  },
});
let again = false;
let request: AbortController | undefined;
async function load(append = false) {
  clearTimeout(timer);
  request?.abort();
  request = new AbortController();
  const { signal } = request;
  busy.value = true;
  try {
    const next = append ? page.value + 1 : 1;
    const data = await getWareZonePage(
      {
        warehouseId: props.warehouseId,
        page: next,
        pageSize: 50,
        keyword: keyword.value || undefined,
      },
      signal,
    );
    if (signal.aborted) return;
    total.value = data.total;
    page.value = next;
    const nextItems = data.items ?? [];
    zones.value = append ? [...zones.value, ...nextItems] : nextItems;
    if (
      !append &&
      model.value &&
      !nextItems.some((row) => row.wareZoneId === model.value)
    )
      model.value = undefined;
  } catch {
    if (!append && !signal.aborted) {
      model.value = undefined;
      zones.value = [];
      total.value = 0;
    }
  } finally {
    if (!signal.aborted) busy.value = false;
  }
}
onMounted(() => load());
onScopeDispose(() => {
  clearTimeout(timer);
  request?.abort();
});
const actions = useLocationActions<WareZoneRow>(
  zonePrefix,
  (row) => row.wareZoneName,
  async (row, mode) => {
    editor.value = { mode, row: await getWareZoneById(row.wareZoneId) };
  },
  deleteWareZoneById,
  setWareZoneEnabled,
  () => void load(),
);
function saved(continueAdding: boolean) {
  again = continueAdding;
  void load();
}
async function closed() {
  editor.value = undefined;
  await nextTick();
  if (again) editor.value = { mode: 'create' };
  again = false;
}
</script>
<template>
  <JoeCardList
    role="region"
    class="h-[300px] shrink-0 lg:h-auto lg:w-72 xl:w-80"
    :aria-label="$t('warehouse.zones')"
    :items="zones"
    :item-key="(zone) => zone.wareZoneId"
    v-model="model"
    :loading="busy"
  >
    <template #header>
      <div class="flex items-center gap-1">
        <h2 class="me-auto min-w-0 truncate text-base font-semibold">
          {{ $t('warehouse.zones') }}
          <span class="text-sm text-muted-foreground">({{ total }})</span>
        </h2>
        <Button
          type="text"
          :loading="busy"
          :title="$t('common.action.refresh')"
          :aria-label="$t('common.action.refresh')"
          @click="load()"
        >
          <template #icon><RotateCw class="size-4" /></template>
        </Button>
        <Button
          v-if="hasPermission(`${zonePrefix}Create`)"
          type="primary"
          :disabled="busy"
          :title="$t('warehouse.newZone')"
          :aria-label="$t('warehouse.newZone')"
          @click="editor = { mode: 'create' }"
        >
          <template #icon><Plus class="size-4" /></template>
        </Button>
      </div>
    </template>
    <template #filters>
      <SearchForm class="[--vben-form-compact-padding:0px]" />
      <Button
        block
        class="mt-2"
        :type="model ? 'text' : 'primary'"
        :aria-pressed="!model"
        @click="model = undefined"
      >
        {{ $t('warehouse.allZones') }}
      </Button>
    </template>
    <template #item="{ item }">
      <span class="flex min-w-0 items-center justify-between gap-2">
        <span class="truncate font-semibold" :title="item.wareZoneName">{{
          item.wareZoneName
        }}</span>
        <Tag :color="item.enabled ? 'green' : undefined">{{
          $t(item.enabled ? 'common.status.enabled' : 'common.status.disabled')
        }}</Tag>
      </span>
      <span
        class="my-1 block truncate text-xs text-muted-foreground"
        :title="item.wareZoneCode"
      >
        {{ item.wareZoneCode }}
      </span>
      <span class="flex flex-wrap items-center gap-1">
        <JoeDictTag dict-code="WARE_ZONE_TYPE" :code="item.wareZoneType" />
        <JoeDictTag dict-code="WARE_ZONE_MODE" :code="item.wareZoneMode" />
      </span>
      <span
        v-if="item.remark"
        class="mt-1 block truncate text-xs text-muted-foreground"
        :title="item.remark"
      >
        {{ item.remark }}
      </span>
    </template>
    <template v-if="hasActions" #item-actions="{ item }">
      <JoeTableAction
        :has-permission="hasPermission"
        :actions="actions(item)"
        :max-visible="2"
        :more-text="$t('common.action.more')"
      />
    </template>
    <template #empty>
      <p class="py-3 text-center text-sm text-muted-foreground">
        {{ $t('warehouse.noZones') }}
      </p>
    </template>
    <template v-if="zones.length < total" #footer>
      <Button block type="link" :loading="busy" @click="load(true)">
        {{ $t('warehouse.more') }}
      </Button>
    </template>
  </JoeCardList>
  <ZoneEditor
    v-if="editor"
    :warehouse-id="warehouseId"
    v-bind="editor"
    @closed="closed"
    @saved="saved"
  />
</template>
