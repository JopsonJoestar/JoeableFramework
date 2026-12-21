<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { SkuBarcode, SkuPack, SkuSave } from '#/api/basedata/sku/model';
import type { BaseOption } from '#/components/basedata';

import { computed } from 'vue';

import { useVbenForm } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { JoeDictSelect } from '@joeable/ui';
import { Radio, Select, Switch } from 'antdv-next';

import { PackSelect } from '#/components/basedata';

import { packLevels } from '../sku-form';

const props = defineProps<{ row: SkuBarcode | SkuPack; readonly: boolean }>();
const emit = defineEmits<{ choose: [item: SkuPack, option: BaseOption] }>();
const model = defineModel<SkuSave>({ required: true });
const { row } = props;
const selected = computed(
  () => !!row.packId && row.packId === model.value.packId,
);
const options = computed(() =>
  model.value.packs
    .filter((item) => item.packId)
    .map((item) => ({
      value: item.packId,
      label: item.pack?.packName,
      disabled: !item.enabled || !item.pack?.enabled,
    })),
);
const schema: VbenFormSchema[] = [
  { component: 'Select', fieldName: 'packId', label: $t('goods.packName') },
];
if ('barcode' in row) {
  schema.unshift({
    component: 'Input',
    fieldName: 'barcode',
    label: $t('goods.barcode'),
    componentProps: { maxlength: 100 },
    defaultValue: row.barcode,
    rules: 'required',
  });
  schema.push({
    component: 'JoeDictSelect',
    fieldName: 'packLevel',
    label: $t('goods.packLevel'),
  });
} else {
  schema.push(
    {
      component: 'Radio',
      fieldName: 'defaultPack',
      label: $t('goods.defaultPack'),
    },
    {
      component: 'Input',
      fieldName: 'palletDesc',
      label: $t('goods.palletDesc'),
      componentProps: { maxlength: 255 },
      defaultValue: row.palletDesc,
    },
  );
}
schema.push(
  {
    component: 'Switch',
    fieldName: 'enabled',
    label: $t('common.status.enabled'),
  },
  {
    component: 'Input',
    fieldName: 'remark',
    label: $t('common.field.remark'),
    formItemClass: 'col-span-full',
    componentProps: { maxlength: 500 },
    defaultValue: row.remark,
  },
);
const [Form] = useVbenForm({
  layout: 'horizontal',
  commonConfig: { disabled: props.readonly },
  schema,
  handleValuesChange(values, changed) {
    if (props.readonly) return;
    if (changed.includes('remark')) row.remark = values.remark;
    if ('barcode' in row) {
      if (changed.includes('barcode')) row.barcode = values.barcode ?? '';
    } else if (changed.includes('palletDesc'))
      row.palletDesc = values.palletDesc;
  },
});
</script>
<template>
  <Form>
    <template #packId>
      <Select
        v-if="'barcode' in row"
        v-model:value="row.packId"
        :disabled="readonly"
        :options="options"
        class="w-full"
        @change="row.packLevel = 'MAIN'"
      />
      <PackSelect
        v-else
        :value="row.packId"
        :main-unit="model.qtyUnit"
        :allow-clear="false"
        :disabled="readonly || !!row.skuPackId || selected"
        @select="(option) => emit('choose', row as SkuPack, option)"
      />
    </template>
    <template #defaultPack>
      <Radio
        v-if="!('barcode' in row)"
        :checked="selected"
        :aria-label="$t('goods.defaultPack')"
        :disabled="
          readonly || !row.packId || !row.enabled || !row.pack?.enabled
        "
        @change="model.packId = row.packId"
      />
    </template>
    <template #packLevel>
      <JoeDictSelect
        v-if="'barcode' in row"
        v-model="row.packLevel"
        dict-code="PACK_LEVEL"
        :allowed-codes="
          packLevels(model.packs.find((p) => p.packId === row.packId))
        "
        :disabled="readonly"
      />
    </template>
    <template #enabled>
      <Switch
        v-model:checked="row.enabled"
        :disabled="readonly || (!('barcode' in row) && selected)"
      />
    </template>
  </Form>
</template>
