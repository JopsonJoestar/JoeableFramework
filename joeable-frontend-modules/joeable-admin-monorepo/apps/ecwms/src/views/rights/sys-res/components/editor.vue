<script setup lang="ts">
import type { VbenFormSchema } from '#/adapter/form';
import type {
  ResourceTreeCode,
  ResourceTypeCode,
  SysResDetail,
  SysResNode,
  SysResTree,
} from '#/api/rights/sys-res/model';

import { onMounted, ref } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { useJoeDict } from '@joeable/ui';

import { formValidation, useVbenForm, z } from '#/adapter/form';
import { SysDictCode } from '#/api/basedata/sys-dict/model';
import { saveSysRes } from '#/api/rights/sys-res';
import { ResourceType } from '#/api/rights/sys-res/model';
import { $t } from '#/locales';
import { businessViews } from '#/router/access';

import { buildSysResParentOptions } from '../utils/tree-util';

const props = defineProps<{
  detail?: SysResDetail;
  parent?: SysResNode;
  tree: SysResTree;
  treeCode: ResourceTreeCode;
  website: boolean;
}>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const { detail, parent, tree, treeCode, website } = props;
const childType =
  parent?.sysResType === ResourceType.MENU
    ? ResourceType.BUTTON
    : ResourceType.MENU;
const initialType =
  detail?.sysResType ?? (parent ? childType : ResourceType.FOLDER);
const types: ResourceTypeCode[] =
  initialType === ResourceType.BUTTON
    ? [ResourceType.BUTTON]
    : [ResourceType.FOLDER, ResourceType.MENU];
const resTypes = useJoeDict(SysDictCode.SYS_RES_TYPE);
const componentPath = ref(detail?.component ?? '');
const required = z
  .string({ error: $t('resource.required') })
  .regex(/\S/, $t('resource.required'));
const permission = z
  .string()
  .regex(
    /^[A-Z][A-Za-z0-9]*(:[A-Z][A-Za-z0-9]*){3}$/,
    $t('resource.invalidPermission'),
  );
const path = website
  ? z.string().regex(/^\/?[\w-]+(?:\/[\w-]+)*$/, $t('resource.invalidPath'))
  : required;

const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('business.basic'),
    collapsible: false,
    children: [
      {
        component: 'RadioGroup',
        componentProps: () => ({
          disabled: !!detail || types.length === 1,
          optionType: 'button',
          buttonStyle: 'solid',
          options: resTypes.options.value.filter(({ value }) =>
            types.some((type) => value === type),
          ),
        }),
        defaultValue: initialType,
        fieldName: 'sysResType',
        label: $t('resource.type'),
        formItemClass: 'col-span-full',
      },
      {
        component: 'TreeSelect',
        componentProps: { treeDefaultExpandAll: true, class: 'w-full' },
        defaultValue: detail?.parentId ?? parent?.sysResId ?? tree.rootId,
        fieldName: 'parentId',
        label: $t('resource.parent'),
        dependencies: {
          triggerFields: ['sysResType'],
          resolve: ({ values }) => ({
            componentProps: {
              treeData: buildSysResParentOptions(
                tree,
                values.sysResType,
                $t('resource.root'),
                detail?.sysResId,
              ),
            },
          }),
        },
        rules: 'selectRequired',
      },
      {
        component: 'Input',
        componentProps: { maxlength: 100 },
        defaultValue: detail?.sysResName ?? '',
        fieldName: 'sysResName',
        label: $t('resource.name'),
        rules: required.max(100),
      },
    ],
  },
  {
    type: 'group',
    title: $t('business.routing'),
    collapsible: false,
    children: [
      {
        component: 'Input',
        componentProps: { maxlength: 100, placeholder: 'StockQuery' },
        defaultValue: detail?.routeName ?? '',
        fieldName: 'routeName',
        label: $t('resource.routeName'),
        dependencies: {
          triggerFields: ['sysResType'],
          resolve: ({ values }) => ({
            if: values.sysResType !== ResourceType.BUTTON,
            rules:
              values.sysResType === ResourceType.MENU
                ? required
                : required.or(z.literal('')).optional(),
          }),
        },
      },
      {
        component: 'Input',
        componentProps: { maxlength: 500, placeholder: '/stock/query' },
        defaultValue: detail?.routePath ?? '',
        fieldName: 'routePath',
        label: $t('resource.routePath'),
        dependencies: {
          triggerFields: ['sysResType'],
          resolve: ({ values }) => ({
            if: values.sysResType !== ResourceType.BUTTON,
            rules:
              values.sysResType === ResourceType.MENU
                ? path
                : path.or(z.literal('')).optional(),
          }),
        },
      },
      {
        component: 'AutoComplete',
        componentProps: {
          class: 'w-full',
          options: website ? businessViews.map((value) => ({ value })) : [],
          placeholder: '/stock/query/index',
          onChange: (value: string) => {
            componentPath.value = value;
          },
        },
        defaultValue: detail?.component ?? '',
        fieldName: 'component',
        label: $t('resource.component'),
        formItemClass: 'col-span-full',
        description: () =>
          website &&
          componentPath.value &&
          !businessViews.includes(componentPath.value)
            ? $t('resource.componentHint')
            : '',
        dependencies: {
          triggerFields: ['sysResType'],
          resolve: ({ values }) => ({
            if: values.sysResType === ResourceType.MENU,
            rules:
              website && values.sysResType === ResourceType.MENU
                ? z
                    .string()
                    .max(500)
                    .regex(/^(\/[\w-]+)+$/, $t('resource.invalidComponent'))
                : z.string().max(500).optional(),
          }),
        },
      },
      {
        component: 'Input',
        componentProps: {
          disabled: detail?.granted,
          maxlength: 100,
          placeholder: 'Admin:Rights:SysUser:Create',
        },
        defaultValue: detail?.permission ?? '',
        fieldName: 'permission',
        label: $t('resource.permission'),
        formItemClass: 'col-span-full',
        description: detail?.granted
          ? $t('resource.permissionHint')
          : undefined,
        dependencies: {
          triggerFields: ['sysResType'],
          resolve: ({ values }) => ({
            if: values.sysResType !== ResourceType.FOLDER,
            rules:
              values.sysResType === ResourceType.BUTTON
                ? permission
                : permission.or(z.literal('')).optional(),
          }),
        },
      },
    ],
  },
  {
    type: 'group',
    title: $t('business.display'),
    collapsible: false,
    hide: initialType === ResourceType.BUTTON,
    children: [
      {
        component: 'IconPicker',
        defaultValue: detail?.routeMeta?.icon,
        fieldName: 'icon',
        label: $t('resource.icon'),
        formItemClass: 'col-span-full',
        dependencies: {
          triggerFields: ['sysResType'],
          resolve: ({ values }) => ({
            if: values.sysResType !== ResourceType.BUTTON,
          }),
        },
      },
      {
        component: 'Switch',
        defaultValue: detail?.routeMeta?.hideInMenu ?? false,
        fieldName: 'hideInMenu',
        label: $t('resource.hideInMenu'),
        dependencies: {
          triggerFields: ['sysResType'],
          resolve: ({ values }) => ({
            if: values.sysResType !== ResourceType.BUTTON,
          }),
        },
      },
      {
        component: 'Switch',
        defaultValue: detail?.routeMeta?.keepAlive ?? false,
        fieldName: 'keepAlive',
        label: $t('resource.keepAlive'),
        dependencies: {
          triggerFields: ['sysResType'],
          resolve: ({ values }) => ({
            if: values.sysResType === ResourceType.MENU,
          }),
        },
      },
    ],
  },
  {
    type: 'group',
    title: $t('business.other'),
    collapsible: false,
    children: [
      {
        component: 'InputNumber',
        componentProps: {
          class: 'w-full',
          precision: 0,
          min: -2_147_483_648,
          max: 2_147_483_647,
        },
        defaultValue: detail?.sortNo ?? 0,
        fieldName: 'sortNo',
        label: $t('resource.sort'),
        rules: 'required',
      },
      {
        component: 'Switch',
        defaultValue: detail?.enabled ?? true,
        fieldName: 'enabled',
        label: $t('resource.enabled'),
      },
      {
        component: 'Textarea',
        componentProps: { maxlength: 500, rows: 3, showCount: true },
        defaultValue: detail?.remark,
        fieldName: 'remark',
        label: $t('resource.remark'),
        formItemClass: 'col-span-full',
      },
    ],
  },
];

const [Form, formApi] = useVbenForm({
  handleValuesChange(values, fields) {
    if (
      fields.includes('sysResType') &&
      values.sysResType === ResourceType.FOLDER
    ) {
      // 切回目录时，已隐藏的菜单字段不再参与校验。
      formApi.form.clearValidation(['component', 'permission', 'keepAlive']);
    }
  },
  schema,
});

const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[660px]',
  contentClass: '@container p-5',
  title: $t(detail ? 'resource.editResource' : 'resource.addResource'),
  confirmText: $t('resource.save'),
  onClosed: () => emit('closed'),
  async onConfirm() {
    const { valid } = await formApi.validate();
    if (!valid) return;
    drawer.lock();
    try {
      const values = await formApi.getValues();
      const menu = values.sysResType === ResourceType.MENU;
      const button = values.sysResType === ResourceType.BUTTON;
      await saveSysRes(
        {
          treeCode,
          sysResId: detail?.sysResId,
          sysResType: values.sysResType,
          sysResName: values.sysResName,
          parentId: values.parentId,
          component: menu ? values.component || null : null,
          routeName: button ? null : values.routeName || null,
          routePath: button ? null : values.routePath || null,
          permission: menu || button ? values.permission || null : null,
          routeMeta: button
            ? null
            : {
                icon: values.icon || undefined,
                hideInMenu: values.hideInMenu,
                keepAlive: menu ? values.keepAlive : undefined,
              },
          sortNo: values.sortNo,
          enabled: values.enabled,
          remark: values.remark ?? null,
        },
        formValidation(formApi, {
          'routeMeta.icon': 'icon',
          'routeMeta.hideInMenu': 'hideInMenu',
          'routeMeta.keepAlive': 'keepAlive',
        }),
      );
      await drawer.close();
      emit('saved');
    } catch {
      // 请求客户端已提示错误，保留用户正在编辑的内容。
      drawer.unlock();
    }
  },
});
onMounted(() => drawer.open());
</script>

<template>
  <Drawer>
    <Form />
  </Drawer>
</template>
