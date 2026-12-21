<script setup lang="ts">
import type { WarehouseRow } from '#/api/basedata/warehouse/model';

import { ref } from 'vue';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { Button } from 'antdv-next';

import { zonePrefix } from '../../shared/location/warehouse-location-management';
import BinList from '../../ware-bin/components/ware-bin-grid.vue';
import ZoneCards from '../../ware-zone/components/ware-zone-cards.vue';

defineProps<{ warehouse: WarehouseRow }>();
defineEmits<{ back: [] }>();
const { hasPermission } = useSysRights();
const wareZoneId = ref<string>();
</script>

<template>
  <div class="flex h-full min-h-0 min-w-0 flex-col gap-3 overflow-auto">
    <div
      class="flex shrink-0 flex-wrap items-center gap-x-3 gap-y-1 rounded-lg border bg-card px-4 py-2"
    >
      <Button type="link" class="ps-0!" @click="$emit('back')">
        ← {{ $t('warehouse.back') }}
      </Button>
      <h2
        class="min-w-0 truncate text-base font-semibold"
        :title="warehouse.warehouseName"
      >
        {{ warehouse.warehouseName }}
      </h2>
      <span class="truncate text-sm text-muted-foreground">{{
        warehouse.warehouseCode
      }}</span>
      <span class="ms-auto font-medium">{{ $t('warehouse.wareBin') }}</span>
    </div>
    <div class="flex min-h-0 min-w-0 flex-1 flex-col gap-3 lg:flex-row">
      <ZoneCards
        v-if="hasPermission(`${zonePrefix}Page`)"
        v-model="wareZoneId"
        :warehouse-id="warehouse.warehouseId"
      />
      <BinList
        :warehouse-id="warehouse.warehouseId"
        :ware-zone-id="wareZoneId"
      />
    </div>
  </div>
</template>
