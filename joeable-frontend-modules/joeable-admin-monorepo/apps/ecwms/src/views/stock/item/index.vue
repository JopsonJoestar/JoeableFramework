<script setup lang="ts">
import type { StockFilter } from '#/api/stock/item/model';
import type { StockTab } from '#/views/stock/item/stock-item-tabs';

import { ref, shallowRef, watch } from 'vue';
import { useRoute } from 'vue-router';

import { Page } from '@vben/common-ui';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { Tabs } from 'antdv-next';

import { stockTabs } from '#/views/stock/item/stock-item-tabs';

import StockGrid from './components/stock-item-grid.vue';

defineOptions({ name: 'StockItem' });
const { hasPermission } = useSysRights();
const tab = ref<StockTab>('summary');
const tabs = (Object.keys(stockTabs) as StockTab[])
  .filter((key) => hasPermission(`Ecwms:Stock:${stockTabs[key].permission}`))
  .map((key) => ({ key, label: $t(`stock.${key}`) }));
const trace = shallowRef<StockFilter>();
const route = useRoute();
watch(
  () => route.fullPath,
  () => {
    const { stockOriginId, warehouseId, tab: target } = route.query;
    if (
      route.path === '/stock/item' &&
      (target === 'origins' || target === 'events') &&
      tabs.some((item) => item.key === target) &&
      typeof stockOriginId === 'string' &&
      typeof warehouseId === 'string'
    ) {
      switchTab(target, { warehouseId, stockOriginId });
    } else if (
      route.path === '/stock/item' &&
      typeof warehouseId === 'string'
    ) {
      switchTab('summary', { warehouseId });
    }
  },
  { immediate: true },
);
function switchTab(key: StockTab, condition?: StockFilter) {
  trace.value = condition;
  tab.value = key;
}
</script>

<template>
  <Page auto-content-height>
    <div class="flex h-full min-h-0 flex-col gap-2">
      <Tabs
        class="bg-card px-4 [&_.ant-tabs-nav]:mb-0!"
        :active-key="tab"
        :items="tabs"
        @change="(key) => switchTab(key as StockTab)"
      />
      <KeepAlive :max="8">
        <StockGrid
          :key="tab + JSON.stringify(trace)"
          :tab="tab"
          :trace="trace"
          @open="switchTab"
        />
      </KeepAlive>
    </div>
  </Page>
</template>
