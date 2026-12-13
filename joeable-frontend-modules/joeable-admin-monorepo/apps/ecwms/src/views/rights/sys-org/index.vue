<script setup lang="ts">
import type { SysOrgRow } from '#/api/rights/sys-org/model';

import { ref, shallowRef } from 'vue';

import { VbenTableAction } from '@vben/common-ui';
import { IconifyIcon } from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { Button, message, Modal } from 'antdv-next';

import { useRightsAccess } from '#/adapter/rights';
import {
  deleteOrg,
  getOrg,
  getOrgTree,
  setOrgEnabled,
} from '#/api/rights/sys-org';
import { $t } from '#/locales';

import ManagementTree from '../components/management-tree.vue';
import Editor from './components/editor.vue';

defineOptions({ name: 'SysOrg' });
const { loginUser, admin, hasPermission } = useRightsAccess();
const { isMobile } = usePreferences();
const rows = shallowRef<SysOrgRow[]>([]);
const editor = shallowRef<{
  parent?: SysOrgRow;
  detail?: SysOrgRow;
  readonly?: boolean;
}>();

const loading = ref(false);
const permission = 'Admin:Rights:SysOrg:';
async function load() {
  loading.value = true;
  try {
    rows.value = await getOrgTree();
  } finally {
    loading.value = false;
  }
}
async function edit(item: SysOrgRow, readonly = false) {
  const detail = await getOrg(item.sysOrgId);
  editor.value = {
    detail,
    readonly,
    parent: rows.value.find((row) => row.sysOrgId === detail.parentId),
  };
}
function confirmChange(
  item: SysOrgRow,
  action: 'delete' | 'disable' | 'enable',
) {
  const remove = action === 'delete';
  const actionText = $t(`resource.${action}`);
  const disablingCurrent =
    action === 'disable' && item.sysOrgId === loginUser.value?.sysOrgId;
  Modal.confirm({
    title: $t('rights.confirm', { action: actionText, name: item.sysOrgName }),
    content: remove
      ? undefined
      : $t(
          disablingCurrent ? 'rights.currentOrgWarning' : 'rights.independent',
        ),
    okText: actionText,
    okType: remove ? 'danger' : 'primary',
    async onOk() {
      await (remove
        ? deleteOrg(item.sysOrgId)
        : setOrgEnabled(item.sysOrgId, action === 'enable'));
      message.success($t(remove ? 'resource.deleted' : 'resource.saved'));
      await load();
    },
  });
}
function actionsFor(item: SysOrgRow) {
  const toggleAction = item.enabled ? 'disable' : 'enable';
  const current = item.sysOrgId === loginUser.value?.sysOrgId;
  const changeable = admin.value || !current;
  const actions = [
    {
      text: $t('rights.addChild'),
      auth: `${permission}Create`,
      onClick: () => {
        editor.value = { parent: item };
      },
    },
    {
      text: $t('resource.edit'),
      auth: `${permission}UpdateById`,
      ifShow: hasPermission(`${permission}GetById`),
      onClick: () => edit(item),
    },
  ];
  const dropdownActions = [
    {
      text: $t('rights.detail'),
      auth: `${permission}GetById`,
      onClick: () => edit(item, true),
    },
    {
      text: $t(`resource.${toggleAction}`),
      auth: `${permission}Enabled`,
      ifShow: changeable,
      onClick: () => confirmChange(item, toggleAction),
    },
    {
      text: $t('resource.delete'),
      auth: `${permission}DeleteById`,
      danger: true,
      ifShow: changeable,
      onClick: () => confirmChange(item, 'delete'),
    },
  ];
  return isMobile.value
    ? { dropdownActions: [...actions, ...dropdownActions] }
    : { actions, dropdownActions };
}
</script>
<template>
  <ManagementTree
    org
    :type="(row) => row.sysOrgType"
    :items="rows"
    :loading="loading"
    :identify="(row) => row.sysOrgId"
    :name="(row) => row.sysOrgName"
    :code="(row) => row.sysOrgCode"
    @refresh="load"
  >
    <template #add>
      <Button
        v-if="admin && hasPermission(`${permission}Create`)"
        type="primary"
        @click="editor = {}"
      >
        <template #icon><IconifyIcon icon="lucide:plus" /></template>
        {{ $t('rights.addCompany') }}
      </Button>
    </template>
    <template #actions="{ item }">
      <VbenTableAction
        align="center"
        :has-permission="hasPermission"
        :more-text="$t('resource.more')"
        v-bind="actionsFor(item)"
      />
    </template>
    <Editor
      v-if="editor"
      v-bind="editor"
      @closed="editor = undefined"
      @saved="load"
    />
  </ManagementTree>
</template>
