<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { JoeTableActionItem } from '@joeable/ui';

import type { EditorData } from '../../shared/location/warehouse-location-management';

import type {
  WarehouseEntruster,
  WarehouseRow,
  WarehouseSave,
} from '#/api/basedata/warehouse/model';

import { computed, markRaw, reactive } from 'vue';

import { Plus } from '@vben/icons';

import { useVbenForm, z } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeTableAction } from '@joeable/ui';
import { Button, Input, message, Switch } from 'antdv-next';

import { saveWarehouse } from '#/api/basedata/warehouse';
import { CustomerSelect, OrgSelect, SkuSelect } from '#/components/basedata';

import {
  useLocationEditor,
  warehousePrefix,
} from '../../shared/location/warehouse-location-management';

const props = defineProps<EditorData<WarehouseRow>>();
const emit = defineEmits<{ closed: []; saved: [again: boolean] }>();
const { hasPermission } = useSysRights();
const readOnly = props.mode === 'detail';
const creating = props.mode === 'create';
const canLink = !readOnly && hasPermission(`${warehousePrefix}Entruster`);
const warehouse = props.row;
const draft = reactive<WarehouseSave>({
  warehouseId: warehouse?.warehouseId,
  version: warehouse?.version,
  warehouseCode: warehouse?.warehouseCode ?? '',
  warehouseName: warehouse?.warehouseName ?? '',
  sysOrgId: warehouse?.sysOrgId ?? '',
  recordCode: warehouse?.recordCode,
  customsEmsNo: warehouse?.customsEmsNo,
  timeZone: warehouse?.timeZone ?? 'Asia/Shanghai',
  enabled: warehouse?.enabled ?? true,
  remark: warehouse?.remark,
});
const links = reactive<WarehouseEntruster[]>(
  (warehouse?.entrusters ?? []).map((row) => ({ ...row })),
);
const count = computed(() => links.filter((row) => !row.removed).length);
// 表格行单独持有位置与业务对象，组件生成的行标识不会进入关系保存参数。
const linkRows = computed(() => links.map((link, index) => ({ link, index })));
const [LinkGrid] = useVbenVxeGrid<{ link: WarehouseEntruster; index: number }>({
  gridClass: 'p-0',
  gridOptions: {
    height: 'auto',
    minHeight: 100,
    border: true,
    showOverflow: false,
    cellConfig: { height: 54 },
    pagerConfig: { enabled: false },
    columns: [
      {
        field: 'link.entrusterId',
        title: $t('warehouse.client'),
        minWidth: 222,
        align: 'left',
        slots: { default: 'client' },
      },
      {
        field: 'link.remark',
        title: $t('common.field.remark'),
        minWidth: 166,
        slots: { default: 'remark' },
      },
      {
        field: 'link.enabled',
        title: $t('common.status.enabled'),
        width: 90,
        slots: { default: 'enabled' },
      },
      {
        field: 'operation',
        title: $t('common.field.operation'),
        width: 106,
        visible: canLink,
        fixed: 'right',
        slots: { default: 'actions' },
      },
    ],
  },
});
const zones = [
  ...new Set([
    'Asia/Shanghai',
    'UTC',
    ...Intl.supportedValuesOf('timeZone'),
    ...(draft.timeZone ? [draft.timeZone] : []),
  ]),
].map((value) => ({ value, label: value }));
const required = z
  .string({ error: $t('common.message.required') })
  .regex(/\S/, $t('common.message.required'));
const field = (key: keyof WarehouseSave) => ({
  fieldName: key,
  label: $t(`warehouse.${key}`),
  defaultValue: draft[key] ?? undefined,
});
const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('common.field.basic'),
    collapsible: false,
    children: [
      {
        ...field('warehouseCode'),
        component: 'Input',
        componentProps: { maxlength: 50, disabled: !creating },
        rules: required.max(50),
      },
      {
        ...field('warehouseName'),
        component: 'Input',
        componentProps: { maxlength: 100, disabled: readOnly },
        rules: required.max(100),
      },
      {
        ...field('sysOrgId'),
        component: markRaw(OrgSelect),
        modelPropName: 'value',
        componentProps: { disabled: readOnly },
        rules: required,
      },
      {
        ...field('timeZone'),
        component: 'Select',
        componentProps: {
          showSearch: true,
          options: zones,
          disabled: readOnly,
          placeholder: $t('warehouse.timeZoneHint'),
        },
        rules: required,
      },
      {
        ...field('enabled'),
        component: 'Switch',
        componentProps: { disabled: !creating },
      },
      {
        ...field('remark'),
        component: 'Textarea',
        label: $t('common.field.remark'),
        componentProps: { maxlength: 500, rows: 2, disabled: readOnly },
        formItemClass: 'col-span-full',
      },
    ],
  },
  {
    type: 'group',
    title: $t('warehouse.regulation'),
    collapsible: false,
    children: [
      {
        ...field('recordCode'),
        component: 'Input',
        componentProps: { maxlength: 50, disabled: readOnly },
      },
      {
        ...field('customsEmsNo'),
        component: 'Input',
        componentProps: { maxlength: 100, disabled: readOnly },
      },
    ],
  },
];
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1 @[610px]:grid-cols-2',
  schema,
  handleValuesChange(values) {
    Object.assign(draft, values);
  },
});
const catalogSchema: VbenFormSchema[] = [
  {
    fieldName: 'entrusterId',
    component: markRaw(CustomerSelect),
    modelPropName: 'value',
    label: $t('warehouse.client'),
    componentProps: {
      warehouseId: warehouse?.warehouseId,
      customerType: 'ENTRUSTER',
      placeholder: $t('warehouse.client'),
    },
  },
  {
    fieldName: 'skuId',
    component: markRaw(SkuSelect),
    modelPropName: 'value',
    label: $t('warehouse.sku'),
    dependencies: {
      triggerFields: ['entrusterId'],
      resolve: ({ values }: { values: Record<string, string> }) => ({
        componentProps: {
          warehouseId: warehouse?.warehouseId,
          entrusterId: values.entrusterId,
          disabled: !values.entrusterId,
          placeholder: $t('warehouse.findSku'),
        },
      }),
    },
  },
];
const [CatalogForm, catalog] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1 @[610px]:grid-cols-2',
  schema: catalogSchema,
  handleValuesChange(_, fields) {
    if (fields.includes('entrusterId'))
      void catalog.setFieldValue('skuId', undefined);
  },
});
const titles = {
  create: 'warehouse.newWarehouse',
  edit: 'warehouse.editWarehouse',
  detail: 'warehouse.viewWarehouse',
};
const { Drawer, submit, busy } = useLocationEditor({
  mode: props.mode,
  title: $t(titles[props.mode]),
  snapshot: () => [draft, links],
  closed: () => emit('closed'),
  saved: (again) => emit('saved', again),
  async save() {
    const validation = await form.validate();
    if (!validation.valid) return false;
    if (links.some((row) => !row.entrusterId)) {
      message.warning($t('warehouse.required'));
      return false;
    }
    if (new Set(links.map((row) => row.entrusterId)).size !== links.length) {
      message.warning($t('warehouse.repeatClient'));
      return false;
    }
    const entrusters = canLink
      ? links
          .filter((row, index) => {
            const source = warehouse?.entrusters?.[index];
            return (
              !source ||
              row.removed ||
              source.enabled !== row.enabled ||
              source.remark !== row.remark
            );
          })
          .map(
            ({
              warehouseEntrusterId,
              entrusterId,
              enabled,
              remark,
              removed,
              version,
            }) => ({
              warehouseEntrusterId,
              entrusterId,
              enabled,
              remark,
              removed,
              version,
            }),
          )
      : undefined;
    await saveWarehouse({
      ...draft,
      enabled: creating ? draft.enabled : undefined,
      entrusters,
    });
    return true;
  },
});
function linkActions(
  row: WarehouseEntruster,
  index: number,
): JoeTableActionItem[] {
  return [
    {
      key: 'remove',
      type: row.removed ? 'edit' : 'delete',
      text: $t(row.removed ? 'common.action.undo' : 'common.action.delete'),
      onClick: () => {
        if (row.warehouseEntrusterId) {
          row.removed = !row.removed;
        } else {
          links.splice(index, 1);
        }
      },
    },
  ];
}
</script>
<template>
  <Drawer>
    <div class="space-y-6">
      <Form />
      <section class="border-t pt-4">
        <div class="mb-3 flex flex-wrap items-center justify-between gap-2">
          <h3 class="font-semibold">
            {{ $t('warehouse.entrusters') }}
            <span class="text-muted-foreground">({{ count }})</span>
          </h3>
          <Button
            v-if="canLink"
            @click="links.push({ entrusterId: '', enabled: true })"
          >
            <template #icon>
              <Plus class="size-4" />
            </template>
            {{ $t('warehouse.addClient') }}
          </Button>
        </div>
        <p class="mb-2 text-xs text-muted-foreground">
          {{ $t('warehouse.readClient') }}
        </p>
        <div
          v-if="links.length === 0"
          class="rounded-md border border-dashed p-5 text-center text-muted-foreground"
        >
          {{ $t('warehouse.noClient') }}
        </div>
        <div
          v-else
          class="min-w-0"
          :style="{ height: `${Math.min(370, 62 + links.length * 54)}px` }"
        >
          <LinkGrid :table-data="linkRows">
            <template #client="{ row: { link } }">
              <div
                v-if="link.warehouseEntrusterId"
                class="truncate"
                :class="{ 'line-through opacity-50': link.removed }"
                :title="link.customerName"
              >
                {{ link.customerName }} · {{ link.customerCode }}
              </div>
              <CustomerSelect
                v-else
                v-model:value="link.entrusterId"
                customer-type="ENTRUSTER"
                :placeholder="$t('warehouse.client')"
              />
            </template>
            <template #remark="{ row: { link } }">
              <Input
                v-model:value="link.remark"
                :placeholder="$t('common.field.remark')"
                :disabled="!canLink || link.editable === false || link.removed"
                :maxlength="500"
              />
            </template>
            <template #enabled="{ row: { link } }">
              <Switch
                v-model:checked="link.enabled"
                :aria-label="$t('common.status.enabled')"
                :disabled="!canLink || link.editable === false || link.removed"
              />
            </template>
            <template #actions="{ row: { link, index } }">
              <JoeTableAction
                v-if="canLink && link.editable !== false"
                :actions="linkActions(link, index)"
                :more-text="$t('common.action.more')"
                align="center"
              />
            </template>
          </LinkGrid>
        </div>
      </section>
      <section
        v-if="
          readOnly && warehouse?.enabled && links.some((link) => link.enabled)
        "
        class="border-t pt-4"
      >
        <h3 class="mb-3 font-semibold">{{ $t('warehouse.catalog') }}</h3>
        <CatalogForm />
      </section>
    </div>
    <template v-if="creating" #prepend-footer>
      <Button :disabled="busy" @click="submit(true)">
        {{ $t('warehouse.continue') }}
      </Button>
    </template>
  </Drawer>
</template>
