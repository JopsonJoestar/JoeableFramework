<script setup lang="ts">
import type { SkuPack, SkuSave } from '#/api/basedata/sku/model';
import type { BaseOption } from '#/components/basedata';

import { computed } from 'vue';

import { Plus } from '@vben/icons';

import { $t } from '@joeable/core/locales';
import { JoeTableAction } from '@joeable/ui';
import { Button, Empty, message } from 'antdv-next';

import PackagingForm from './sku-packaging-form.vue';

const props = defineProps<{
  readonly: boolean;
  tab: string;
  invalid?: number;
}>();
const model = defineModel<SkuSave>({ required: true });
const rows = computed(() =>
  props.tab === 'packs' ? model.value.packs : model.value.barcodes,
);
const keys = new WeakMap<object, number>();
let sequence = 0;
function rowKey(row: object) {
  const key = keys.get(row);
  if (key !== undefined) return key;
  keys.set(row, ++sequence);
  return sequence;
}
function choosePack(item: SkuPack, option: BaseOption) {
  if (
    model.value.packs.some(
      (other) => other !== item && other.packId === option.value,
    )
  ) {
    message.warning($t('goods.packInvalid'));
    return;
  }
  item.packId = option.value;
  item.pack = {
    packId: option.value,
    packName: option.label,
    enabled: option.enabled,
    mainUnit: option.mainUnit,
    innerUnit: option.innerUnit,
    innerQty: option.innerQty,
    outerUnit: option.outerUnit,
    outerQty: option.outerQty,
    palletUnit: option.palletUnit,
    palletQty: option.palletQty,
  };
  if (!model.value.packId && item.enabled) model.value.packId = item.packId;
}
function remove(index: number) {
  if (props.tab === 'barcodes') {
    model.value.barcodes.splice(index, 1);
    return;
  }
  const pack = model.value.packs[index];
  if (!pack) return;
  if (
    pack.packId &&
    model.value.barcodes.some((b) => b.packId === pack.packId)
  ) {
    message.warning($t('goods.linkedBarcode'));
    return;
  }
  model.value.packs.splice(index, 1);
  if (model.value.packId === pack.packId) model.value.packId = undefined;
}
function add() {
  if (props.tab === 'packs') {
    model.value.packs.push({ enabled: true });
    return;
  }
  model.value.barcodes.push({
    packId: model.value.packId,
    barcode: '',
    packLevel: 'MAIN',
    enabled: true,
  });
}
function ratio(item?: SkuPack) {
  const pack = item?.pack;
  if (!pack) return '';
  return [
    `1 ${pack.mainUnit}`,
    ...(['inner', 'outer', 'pallet'] as const)
      .filter((level) => pack[`${level}Unit`])
      .map(
        (level) =>
          `1 ${pack[`${level}Unit`]} = ${pack[`${level}Qty`]} ${pack.mainUnit}`,
      ),
  ].join(' · ');
}
</script>
<template>
  <div class="space-y-3">
    <div class="flex flex-wrap items-center gap-3">
      <Button
        v-if="!readonly"
        type="dashed"
        :disabled="tab === 'packs' ? !model.qtyUnit : !model.packId"
        @click="add"
      >
        <template #icon><Plus class="size-4" /></template>
        {{ $t(tab === 'packs' ? 'goods.addPack' : 'goods.addBarcode') }}
      </Button>
      <span class="text-xs text-muted-foreground">{{
        $t(tab === 'packs' ? 'goods.defaultHelp' : 'goods.barcodeHelp')
      }}</span>
    </div>
    <Empty v-if="!rows.length" :description="$t('common.message.noItems')" />
    <section
      v-for="(item, i) in rows"
      :key="rowKey(item)"
      :data-index="i"
      class="rounded-lg border p-3"
      :class="{ 'border-destructive': invalid === i }"
    >
      <div class="mb-3 flex items-center justify-between gap-2">
        <span class="font-medium"> {{ $t(`goods.${tab}`) }} {{ i + 1 }} </span>
        <JoeTableAction
          v-if="!readonly"
          :actions="[
            {
              type: 'delete',
              key: 'remove',
              text: $t('goods.remove'),
              disabled:
                !('barcode' in item) &&
                !!item.skuPackId &&
                model.packId === item.packId,
              onClick: () => remove(i),
            },
          ]"
        />
      </div>
      <PackagingForm
        v-model="model"
        :row="item"
        :readonly="readonly"
        @choose="choosePack"
      />
      <div
        v-if="!('barcode' in item) && item.pack"
        class="text-sm text-primary tabular-nums"
      >
        {{ ratio(item) }}
      </div>
    </section>
  </div>
</template>
