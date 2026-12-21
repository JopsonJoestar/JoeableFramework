<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type {
  ResourceTreeCode,
  ResourceTypeCode,
  SysResDetail,
  SysResNode,
  SysResTree,
} from '../../../../api/rights/sys-res/model';

import { onMounted, ref } from 'vue';

import {
  confirm,
  useVbenDrawer,
  VbenDescriptions,
  VbenDescriptionsItem,
} from '@vben/common-ui';
import { IconifyIcon } from '@vben/icons';

import { useApplication } from '@joeable/core';
import { formValidation, useVbenForm, z } from '@joeable/core/adapter/form';
import { resolveAppIcon } from '@joeable/core/adapter/icons';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';
import { $t } from '@joeable/core/locales';
import { formatDateTime } from '@joeable/core/utils/date-util';
import { JoeDictTag, useJoeDict } from '@joeable/ui';

import { SysDictCode } from '../../../../api/basedata/sys-dict/model';
import { saveSysRes } from '../../../../api/rights/sys-res';
import { ResourceType } from '../../../../api/rights/sys-res/model';
import { buildSysResParentOptions } from '../utils/tree-util';

const props = defineProps<{
  detail?: SysResDetail;
  parent?: SysResNode;
  readonly?: boolean;
  treeLabel: string;
  tree: SysResTree;
  treeCode: ResourceTreeCode;
  website: boolean;
}>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const { businessViews } = useApplication();
const { detail, parent, tree, treeCode, treeLabel, website, readonly } = props;
const descriptions = {
  bordered: true,
  column: 1,
  contentStyle: { overflowWrap: 'anywhere' },
} as const;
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
const detailIcon = resolveAppIcon(detail?.routeMeta?.icon);
const componentPath = ref(detail?.component ?? '');
const required = z
  .string({ error: $t('common.message.required') })
  .regex(/\S/, $t('common.message.required'));
const permission = z
  .string()
  .regex(
    /^[A-Z][A-Za-z0-9]*(:[A-Z][A-Za-z0-9]*){3}$/,
    $t('admin.sysRes.invalidPermission'),
  );
const path = website
  ? z.string().regex(/^\/?[\w-]+(?:\/[\w-]+)*$/, $t('admin.sysRes.invalidPath'))
  : required;

const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('common.field.basic'),
    collapsible: false,
    children: [
      {
        component: 'Input',
        fieldName: 'treeLabel',
        label: $t('admin.sysRes.targetTree'),
        defaultValue: treeLabel,
        disabled: true,
        formItemClass: 'col-span-full',
      },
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
        label: $t('admin.sysRes.type'),
        formItemClass: 'col-span-full',
      },
      {
        component: 'TreeSelect',
        componentProps: { treeDefaultExpandAll: true, class: 'w-full' },
        defaultValue: detail?.parentId ?? parent?.sysResId ?? tree.rootId,
        fieldName: 'parentId',
        label: $t('admin.sysRes.parent'),
        dependencies: {
          triggerFields: ['sysResType'],
          resolve: ({ values }) => ({
            componentProps: {
              treeData: buildSysResParentOptions(
                tree,
                values.sysResType,
                $t('admin.sysRes.root'),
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
        label: $t('admin.sysRes.name'),
        rules: required.max(100),
      },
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
        label: $t('common.field.sort'),
        rules: 'required',
      },
      {
        component: 'Switch',
        defaultValue: detail?.enabled ?? true,
        fieldName: 'enabled',
        label: $t('common.status.enabled'),
      },
    ],
  },
  {
    type: 'group',
    title: $t('admin.sysRes.routing'),
    hide: initialType === ResourceType.BUTTON,
    collapsible: false,
    children: [
      {
        component: 'Input',
        componentProps: { maxlength: 100, placeholder: 'SysUser' },
        defaultValue: detail?.routeName ?? '',
        fieldName: 'routeName',
        label: $t('admin.sysRes.routeName'),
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
        componentProps: { maxlength: 500, placeholder: '/rights/sys-user' },
        defaultValue: detail?.routePath ?? '',
        fieldName: 'routePath',
        label: $t('admin.sysRes.routePath'),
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
          showSearch: { filterOption: true },
          allowClear: true,
          options: website ? businessViews.map((value) => ({ value })) : [],
          placeholder: '/rights/sys-user/index',
          onChange: (value: string) => {
            componentPath.value = value;
          },
        },
        defaultValue: detail?.component ?? '',
        fieldName: 'component',
        label: $t('admin.sysRes.component'),
        formItemClass: 'col-span-full',
        description: () =>
          website &&
          componentPath.value &&
          !businessViews.includes(componentPath.value)
            ? $t('admin.sysRes.componentHint')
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
                    .regex(/^(\/[\w-]+)+$/, $t('admin.sysRes.invalidComponent'))
                : z.string().max(500).optional(),
          }),
        },
      },
    ],
  },
  {
    type: 'group',
    name: 'permission',
    title: $t('admin.sysRes.permissions'),
    hide: initialType === ResourceType.FOLDER,
    collapsible: false,
    children: [
      {
        component: 'Input',
        componentProps: {
          maxlength: 100,
          placeholder: 'Admin:Rights:SysUser:Create',
        },
        defaultValue: detail?.permission ?? '',
        fieldName: 'permission',
        label: $t('admin.sysRes.permission'),
        formItemClass: 'col-span-full',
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
    title: $t('admin.sysRes.display'),
    collapsible: false,
    hide: initialType === ResourceType.BUTTON,
    children: [
      {
        component: 'JoeIconSelect',
        componentProps: () => ({
          allowClear: true,
          placeholder: $t('admin.sysRes.iconSelect'),
          labels: {
            clear: $t('admin.sysRes.iconClear'),
            search: $t('admin.sysRes.iconSearch'),
            total: (count: number) => $t('admin.sysRes.iconCount', { count }),
            unsupported: $t('admin.sysRes.iconUnsupported'),
          },
        }),
        defaultValue: detailIcon ?? detail?.routeMeta?.icon,
        fieldName: 'icon',
        label: $t('admin.sysRes.icon'),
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
        label: $t('admin.sysRes.hideInMenu'),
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
        label: $t('admin.sysRes.keepAlive'),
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
    title: $t('common.field.other'),
    collapsible: false,
    children: [
      {
        component: 'Textarea',
        componentProps: { maxlength: 500, rows: 3, showCount: true },
        defaultValue: detail?.remark,
        fieldName: 'remark',
        label: $t('common.field.remark'),
        formItemClass: 'col-span-full',
      },
    ],
  },
];

const [Form, formApi] = useVbenForm({
  handleValuesChange(values, fields) {
    if (!fields.includes('sysResType')) return;
    const folder = values.sysResType === ResourceType.FOLDER;
    formApi.setState({
      schema: schema.map((group) =>
        'name' in group && group.name === 'permission'
          ? { ...group, hide: folder }
          : group,
      ),
    });
    if (folder) {
      // 切回目录时，已隐藏的菜单字段不再参与校验。
      formApi.form.clearValidation(['component', 'permission', 'keepAlive']);
    }
  },
  schema,
});

const editTitle = detail
  ? 'admin.sysRes.editResource'
  : 'admin.sysRes.addResource';
const guard = useEditorGuard(formApi);
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[660px]',
  contentClass: '@container p-5',
  title: $t(readonly ? 'admin.sysRes.detail' : editTitle),
  showConfirmButton: !readonly,
  cancelText: readonly ? $t('common.action.close') : undefined,
  confirmText: $t('common.action.save'),
  onClosed: () => emit('closed'),
  closeOnPressEscape: true,
  onBeforeClose: guard.onBeforeClose,
  async onConfirm(): Promise<void> {
    if (readonly) return;
    await guard.submit(
      drawer,
      async (values) => {
        if (detail && values.enabled !== detail.enabled) {
          const action = values.enabled ? 'enable' : 'disable';
          await confirm({
            title: $t(`admin.sysRes.${action}Ask`, { name: detail.sysResName }),
            content: $t(`admin.sysRes.${action}Hint`),
            confirmText: $t(`admin.sysRes.${action}Confirm`),
            contentClass: '[overflow-wrap:anywhere]',
            icon: values.enabled ? 'question' : 'warning',
          });
        }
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
      },
      () => emit('saved'),
    );
  },
});
onMounted(() => drawer.open());
</script>

<template>
  <Drawer>
    <div v-if="readonly && detail" class="space-y-5 [&_th]:w-28 sm:[&_th]:w-36">
      <VbenDescriptions v-bind="descriptions" :title="$t('common.field.basic')">
        <VbenDescriptionsItem :label="$t('admin.sysRes.targetTree')">
          {{ treeLabel }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysRes.parent')">
          {{
            parent?.sysResName ??
            (detail.parentId === tree.rootId
              ? $t('admin.sysRes.root')
              : detail.parentId)
          }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysRes.name')">
          {{ detail.sysResName }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysRes.type')">
          <JoeDictTag
            :dict-code="SysDictCode.SYS_RES_TYPE"
            :code="detail.sysResType"
          />
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('common.field.sort')">
          {{ detail.sortNo }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('common.field.status')">
          {{
            $t(
              detail.enabled
                ? 'common.status.enabled'
                : 'common.status.disabled',
            )
          }}
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <VbenDescriptions
        v-if="detail.sysResType !== ResourceType.BUTTON"
        v-bind="descriptions"
        :title="$t('admin.sysRes.routing')"
      >
        <VbenDescriptionsItem :label="$t('admin.sysRes.routeName')">
          {{ detail.routeName }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysRes.routePath')">
          {{ detail.routePath }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem
          v-if="detail.sysResType === ResourceType.MENU"
          :label="$t('admin.sysRes.component')"
        >
          {{ detail.component }}
          <p
            v-if="
              website &&
              detail.component &&
              !businessViews.includes(detail.component)
            "
            class="text-xs text-orange-500"
          >
            {{ $t('admin.sysRes.componentHint') }}
          </p>
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <VbenDescriptions
        v-if="detail.sysResType !== ResourceType.FOLDER"
        v-bind="descriptions"
        :title="$t('admin.sysRes.permissions')"
      >
        <VbenDescriptionsItem :label="$t('admin.sysRes.permission')">
          <span class="font-mono">{{ detail.permission }}</span>
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <VbenDescriptions
        v-if="detail.sysResType !== ResourceType.BUTTON"
        v-bind="descriptions"
        :title="$t('admin.sysRes.display')"
      >
        <VbenDescriptionsItem :label="$t('admin.sysRes.icon')">
          <span v-if="detailIcon" class="inline-flex items-center gap-2">
            <IconifyIcon :icon="detailIcon" class="size-4 shrink-0" />{{
              detailIcon
            }}
          </span>
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysRes.hideInMenu')">
          {{
            $t(
              detail.routeMeta?.hideInMenu
                ? 'common.status.yes'
                : 'common.status.no',
            )
          }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem
          v-if="detail.sysResType === ResourceType.MENU"
          :label="$t('admin.sysRes.keepAlive')"
        >
          {{
            $t(
              detail.routeMeta?.keepAlive
                ? 'common.status.yes'
                : 'common.status.no',
            )
          }}
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <VbenDescriptions v-bind="descriptions" :title="$t('common.field.other')">
        <VbenDescriptionsItem :label="$t('common.field.remark')">
          {{ detail.remark }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('common.field.createTime')">
          <span class="whitespace-nowrap">{{
            formatDateTime(detail.createTime)
          }}</span>
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('common.field.updateTime')">
          <span class="whitespace-nowrap">{{
            formatDateTime(detail.updateTime)
          }}</span>
        </VbenDescriptionsItem>
      </VbenDescriptions>
    </div>
    <Form v-else />
  </Drawer>
</template>
