<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type {
  WareBinChanges,
  WareBinSelection,
} from '#/api/basedata/ware-bin/model';

import { computed, ref } from 'vue';

import { confirm } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { message, Tag } from 'antdv-next';

import { updateWareBins } from '#/api/basedata/ware-bin';

import {
  binPrefix,
  useLocationEditor,
} from '../../shared/location/warehouse-location-management';
import { selectedChanges, validateChanges } from '../ware-bin-batch';
import Capacity from './ware-bin-capacity-form.vue';

const props = defineProps<{ warehouseId: string; items: WareBinSelection[] }>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const draft = ref<WareBinChanges>({});
const { hasPermission } = useSysRights();
const status = ref<number>();
const options = [
  { label: $t('common.status.enabled'), value: 1 },
  { label: $t('common.status.disabled'), value: 0 },
];
const schema: VbenFormSchema[] = [
  {
    fieldName: 'wareBinType',
    component: 'JoeDictSelect',
    label: $t('warehouse.wareBinType'),
    componentProps: {
      dictCode: 'WARE_BIN_TYPE',
      allowClear: true,
      placeholder: $t('warehouse.unchanged'),
    },
  },
];
if (hasPermission(`${binPrefix}Enabled`)) {
  schema.push({
    fieldName: 'status',
    component: 'Select',
    label: $t('warehouse.enabled'),
    componentProps: {
      options,
      allowClear: true,
      placeholder: $t('warehouse.unchanged'),
    },
  });
}
const [Form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1 @[610px]:grid-cols-2',
  schema,
  handleValuesChange(values) {
    draft.value.wareBinType = values.wareBinType;
    status.value = values.status;
  },
});
const changes = computed(() =>
  selectedChanges({
    ...draft.value,
    enabled: typeof status.value === 'number' ? status.value === 1 : undefined,
  }),
);
const names = computed(() =>
  Object.keys(changes.value).map((key) => $t(`warehouse.${key}`)),
);
const { Drawer } = useLocationEditor({
  mode: 'edit',
  title: $t('warehouse.batchUpdate'),
  snapshot: () => changes.value,
  closed: () => emit('closed'),
  saved: () => emit('saved'),
  async save() {
    const reason = validateChanges(changes.value);
    if (reason) {
      message.warning($t(`warehouse.${reason}`));
      return false;
    }
    await confirm({
      title: $t('warehouse.confirmBatch', { count: props.items.length }),
      content: names.value.join(' · '),
      icon: 'warning',
    });
    await updateWareBins(props.warehouseId, props.items, changes.value);
    return true;
  },
});
</script>
<template>
  <Drawer>
    <div class="space-y-5">
      <div class="space-y-2 rounded-lg border bg-muted/40 p-4 text-sm">
        <div class="font-semibold text-primary">
          {{ $t('warehouse.selected', { count: items.length }) }}
        </div>
        <p class="text-muted-foreground">
          {{ $t('warehouse.changesHint') }}
        </p>
        <div class="flex flex-wrap items-center gap-2">
          <span>
            {{ $t('warehouse.changedFields') }}
          </span>
          <span v-if="!names.length" class="text-muted-foreground">—</span>
          <Tag v-for="name in names" :key="name">
            {{ name }}
          </Tag>
        </div>
      </div>
      <Form />
      <Capacity v-model="draft" />
    </div>
  </Drawer>
</template>
