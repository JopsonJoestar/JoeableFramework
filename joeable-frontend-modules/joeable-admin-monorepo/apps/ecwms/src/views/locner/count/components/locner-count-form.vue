<script setup lang="ts">
import type { CountRow, CountScope } from '#/api/locner/count/model';

import { onMounted, watch } from 'vue';

import { useVbenForm } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { Button } from 'antdv-next';

import { saveCount } from '#/api/locner/count';
import { useCatalogEditor } from '#/components/basedata/use-catalog-editor';

import { scopeFields, title } from '../locner-count-fields';

const props = defineProps<{ row?: CountRow; initial?: Partial<CountScope> }>();
const emit = defineEmits<{ close: [saved: boolean] }>();
const { model, canClose, submit, saving } = useCatalogEditor<
  Partial<CountScope>
>(props.row ? 'edit' : 'create', () => ({
  freezeScope: true,
  locnerCountMethod: 'OPEN',
  locnerCountType: 'MONTHLY',
  ...props.initial,
  ...props.row,
}));
let ready = false;
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  schema: scopeFields(model.value, !!props.row),
  handleValuesChange(values, fields) {
    if (!ready) return;
    const clear = new Set<string>();
    if (
      fields.includes('warehouseId') &&
      values.warehouseId !== model.value.warehouseId
    )
      for (const name of [
        'wareZoneId',
        'wareBinId',
        'entrusterId',
        'shipperId',
        'supplierId',
        'skuId',
      ])
        clear.add(name);
    if (
      fields.includes('wareZoneId') &&
      values.wareZoneId !== model.value.wareZoneId
    )
      clear.add('wareBinId');
    if (
      fields.includes('entrusterId') &&
      values.entrusterId !== model.value.entrusterId
    )
      for (const name of ['shipperId', 'supplierId', 'skuId']) clear.add(name);
    Object.assign(model.value, values);
    for (const name of clear) {
      Reflect.deleteProperty(model.value, name);
      void form.setFieldValue(name, undefined, false);
    }
  },
});
onMounted(() => {
  ready = true;
});
watch(
  () => [
    model.value.warehouseId,
    model.value.wareZoneId,
    model.value.entrusterId,
    model.value.locnerCountType,
  ],
  () => form.setState({ schema: scopeFields(model.value, !!props.row) }),
);
async function leave() {
  if (await canClose()) emit('close', false);
}
async function save() {
  const { valid } = await form.validate();
  if (!valid) return;
  const values = await form.getValues();
  if (values.locnerCountType !== 'MOVEMENT') {
    Reflect.deleteProperty(values, 'eventStartTime');
    Reflect.deleteProperty(values, 'eventEndTime');
  }
  const cleaned = Object.fromEntries(
    Object.entries(values).filter(
      ([, value]) => value !== '' && value !== null,
    ),
  );
  await submit(
    () => saveCount(cleaned, props.row),
    () => emit('close', true),
  );
}
</script>
<template>
  <div class="flex h-full min-h-0 flex-col gap-3">
    <header class="card-box flex flex-wrap items-center gap-3 px-4 py-3">
      <Button type="link" :disabled="saving" @click="leave">
        ← {{ $t('goods.back') }}
      </Button>
      <h2 class="text-base font-semibold">
        {{ title(row ? 'edit' : 'new') }} {{ row?.locnerCountNo }}
      </h2>
      <Button class="ms-auto" type="primary" :loading="saving" @click="save">
        {{ $t('common.action.save') }}
      </Button>
    </header>
    <section class="card-box @container min-h-0 flex-1 overflow-auto p-5">
      <h3 class="mb-2 font-semibold">{{ title('scope') }}</h3>
      <p class="mb-5 text-sm text-muted-foreground">
        {{ title(model.freezeScope ? 'freezeTip' : 'liveTip') }}
      </p>
      <Form />
    </section>
  </div>
</template>
