<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { StandardApi } from '#/api/basedata/shared/standard-data';
import type {
  StandardKind,
  StandardRow,
} from '#/api/basedata/shared/standard-data/model';
import type { EditorMode } from '#/components/basedata/use-catalog-editor';

import { markRaw, onMounted } from 'vue';

import {
  useVbenDrawer,
  VbenDescriptions,
  VbenDescriptionsItem,
} from '@vben/common-ui';

import { formValidation, useVbenForm, z } from '@joeable/core/adapter/form';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';
import { $t } from '@joeable/core/locales';
import { JoeDictTag } from '@joeable/ui';
import { Button, message } from 'antdv-next';

import { UnitSelect } from '#/components/basedata';

const {
  kind,
  api,
  row = undefined,
  mode,
} = defineProps<{
  kind: StandardKind;
  api: StandardApi;
  mode: EditorMode;
  row?: StandardRow;
}>();
const emit = defineEmits<{ closed: [again: boolean]; saved: [] }>();
const creating = mode === 'create';
const detail = mode === 'detail';
const unit = kind === 'unit';
const country = kind === 'country';
const code = `${kind}Code` as const;
const name = `${kind}Name` as const;
const required = z
  .string({ error: $t('common.message.required') })
  .regex(/\S/, $t('common.message.required'));
type Key = keyof StandardRow;
const field = (key: Key) => ({
  fieldName: key,
  label: $t(`standard.${key}`),
  defaultValue: row?.[key] ?? undefined,
});
function input(key: Key, maxlength: number, pattern?: RegExp): VbenFormSchema {
  return {
    ...field(key),
    component: 'Input',
    componentProps: { maxlength, allowClear: true },
    rules: pattern
      ? z
          .string()
          .regex(pattern, $t('standard.isoError'))
          .or(z.literal(''))
          .nullish()
      : undefined,
  };
}
const schema: VbenFormSchema[] = [
  {
    ...field(code),
    component: 'Input',
    componentProps: {
      maxlength: 3,
      disabled: !creating,
      placeholder: $t('standard.customs'),
    },
    rules: required.regex(/^[0-9A-Za-z]{3}$/, $t('standard.format')),
  },
  {
    ...field(name),
    component: 'Input',
    componentProps: { maxlength: country ? 100 : 50 },
    rules: required,
  },
  input(`${name}En`, country ? 200 : 100),
];
const measurable = (type?: string) => ['A', 'L', 'V', 'W'].includes(type ?? '');
if (unit) {
  schema.push(
    input('unitSymbol', 30),
    {
      ...field('unitType'),
      component: 'JoeDictSelect',
      componentProps: {
        dictCode: 'UNIT_TYPE',
        allowClear: false,
      },
      rules: 'selectRequired',
    },
    {
      ...field('baseUnitId'),
      component: markRaw(UnitSelect),
      modelPropName: 'value',
      dependencies: {
        triggerFields: ['unitType'],
        resolve: ({ values }: { values: Record<string, string> }) => ({
          componentProps: {
            unitType: values.unitType,
            baseOnly: true,
            byId: true,
            allowClear: true,
            disabled: !measurable(values.unitType),
          },
        }),
      },
    },
    {
      ...field('conversionRate'),
      component: 'Input',
      componentProps: { maxlength: 31, inputmode: 'decimal' },
      dependencies: {
        triggerFields: ['unitType', 'baseUnitId'],
        resolve: ({ values }) => ({
          componentProps: { disabled: !measurable(values.unitType) },
          rules: z
            .string()
            .nullish()
            .refine(
              (value) =>
                value
                  ? /^\d{1,18}(?:\.\d{1,12})?$/.test(value) && Number(value) > 0
                  : !values.baseUnitId,
              $t('standard.factor'),
            ),
        }),
      },
    },
  );
} else if (country) {
  schema.push(
    input('isoAlpha2', 2, /^[A-Z]{2}$/),
    input('isoAlpha3', 3, /^[A-Z]{3}$/),
    input('isoNumeric', 3, /^\d{3}$/),
    input('helpCode', 100),
  );
} else {
  schema.push(
    input('isoCode', 3, /^[A-Z]{3}$/),
    input('isoNumeric', 3, /^\d{3}$/),
    input('currencySymbol', 20),
  );
}
if (!country)
  schema.push({
    ...field('decimalPlaces'),
    component: 'InputNumber',
    componentProps: { min: 0, max: 6, precision: 0, class: 'w-full' },
    defaultValue: row?.decimalPlaces ?? (unit ? 3 : 2),
    rules: z.number().int().min(0).max(6),
  });
schema.push(
  {
    ...field('sortNo'),
    component: 'InputNumber',
    componentProps: {
      precision: 0,
      min: 0,
      max: 2_147_483_647,
      class: 'w-full',
    },
  },
  {
    ...field('enabled'),
    component: 'Switch',
    componentProps: { disabled: !creating },
    defaultValue: row?.enabled ?? true,
  },
  {
    ...field('remark'),
    component: 'Textarea',
    formItemClass: 'col-span-full',
    componentProps: { maxlength: 500, rows: 3 },
  },
);
const keys = schema.flatMap((f) =>
  'fieldName' in f ? [f.fieldName as Key] : [],
);
const [Form, form] = useVbenForm({ schema });
const guard = useEditorGuard(form);
let again = false;
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[640px]',
  contentClass: '@container p-5',
  title: `${$t({ create: 'common.action.add', detail: 'common.action.detail', edit: 'common.action.edit' }[mode])} · ${$t(`standard.${kind}`)}`,
  showConfirmButton: !detail,
  confirmText: $t('common.action.save'),
  cancelText: detail ? $t('common.action.close') : undefined,
  onClosed: () => emit('closed', again),
  onBeforeClose: guard.onBeforeClose,
  onConfirm: () => save(false),
});
async function save(continuous: boolean) {
  if (detail) return;
  await guard.submit(
    drawer,
    async (values) => {
      const data: Record<string, unknown> = {};
      for (const key of keys)
        data[key] = values[key] === '' ? null : values[key];
      if (!creating) delete data.enabled;
      if (unit && !measurable(values.unitType)) {
        data.baseUnitId = null;
        data.conversionRate = null;
      }
      await api.save(data, row, formValidation(form));
      again = continuous;
    },
    () => {
      message.success($t('common.message.saved'));
      emit('saved');
    },
  );
}
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <VbenDescriptions
      v-if="detail && row"
      bordered
      :column="1"
      :content-style="{ overflowWrap: 'anywhere' }"
    >
      <VbenDescriptionsItem
        v-for="key in keys"
        :key="key"
        :label="$t(`standard.${key}`)"
      >
        <JoeDictTag
          v-if="key === 'unitType'"
          dict-code="UNIT_TYPE"
          :code="row.unitType"
        />
        <UnitSelect
          v-else-if="key === 'baseUnitId' && row.baseUnitId"
          by-id
          :value="row.baseUnitId"
          disabled
        />
        <template v-else-if="key === 'baseUnitId'">
          {{ $t(row.conversionRate ? 'standard.base' : 'standard.noRate') }}
        </template>
        <template v-else-if="key === 'enabled'">
          {{
            $t(row.enabled ? 'common.status.enabled' : 'common.status.disabled')
          }}
        </template>
        <template v-else>{{ row[key] ?? '—' }}</template>
      </VbenDescriptionsItem>
    </VbenDescriptions>
    <template v-else>
      <Form />
      <p
        v-if="unit"
        class="mt-2 rounded-md bg-muted px-3 py-2 text-sm leading-6 text-muted-foreground"
      >
        {{ $t('standard.baseHint') }}
      </p>
    </template>
    <template #prepend-footer>
      <Button v-if="creating" class="me-auto" @click="save(true)">
        {{ $t('standard.again') }}
      </Button>
    </template>
  </Drawer>
</template>
