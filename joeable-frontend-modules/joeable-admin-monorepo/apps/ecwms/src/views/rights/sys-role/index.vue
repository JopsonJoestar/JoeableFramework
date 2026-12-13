<script setup lang="ts">
import type { SysRoleRow } from '#/api/rights/sys-role/model';

import { ref, shallowRef } from 'vue';

import { VbenTableAction } from '@vben/common-ui';
import { IconifyIcon } from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { Button, message, Modal } from 'antdv-next';

import { useRightsAccess } from '#/adapter/rights';
import {
  deleteRole,
  getRole,
  getRoleTree,
  setRoleEnabled,
} from '#/api/rights/sys-role';
import { $t } from '#/locales';

import ManagementTree from '../components/management-tree.vue';
import Editor from './components/editor.vue';
import Grants from './components/grants.vue';
defineOptions({ name: 'SysRole' });
const { loginUser, admin, hasPermission } = useRightsAccess();
const { isMobile } = usePreferences();
const rows = shallowRef<SysRoleRow[]>([]);
const editor = shallowRef<{
  parent?: SysRoleRow;
  detail?: SysRoleRow;
  readonly?: boolean;
}>();
const grants = shallowRef<SysRoleRow>();
const loading = ref(false);
const permission = 'Admin:Rights:SysRole:';
async function load() {
  loading.value = true;
  try {
    rows.value = await getRoleTree();
  } finally {
    loading.value = false;
  }
}
async function edit(item: SysRoleRow, readonly = false) {
  const detail = await getRole(item.sysRoleId);
  editor.value = {
    detail,
    readonly,
    parent: rows.value.find((row) => row.sysRoleId === detail.parentId),
  };
}
function confirmChange(
  item: SysRoleRow,
  action: 'delete' | 'disable' | 'enable',
) {
  const remove = action === 'delete';
  const actionText = $t(`resource.${action}`);
  Modal.confirm({
    title: $t('rights.confirm', { action: actionText, name: item.sysRoleName }),
    content: remove ? undefined : $t('rights.independent'),
    okText: actionText,
    okType: remove ? 'danger' : 'primary',
    async onOk() {
      await (remove
        ? deleteRole(item.sysRoleId)
        : setRoleEnabled(item.sysRoleId, action === 'enable'));
      message.success($t(remove ? 'resource.deleted' : 'resource.saved'));
      await load();
    },
  });
}
function actionsFor(item: SysRoleRow) {
  const toggleAction = item.enabled ? 'disable' : 'enable';
  const current = item.sysRoleId === loginUser.value?.sysRoleId;
  const changeable =
    item.sysRoleCode !== 'ADMINISTRATOR' &&
    (admin.value || item.parentId === loginUser.value?.sysRoleId);
  const actions = [
    {
      text: $t('rights.addChild'),
      auth: `${permission}Create`,
      ifShow: admin.value || current,
      onClick: () => {
        editor.value = { parent: item };
      },
    },
    {
      text: $t('resource.edit'),
      auth: `${permission}UpdateById`,
      ifShow: changeable && hasPermission(`${permission}GetById`),
      onClick: () => edit(item),
    },
    {
      text: $t('rights.auth'),
      auth: 'Admin:Rights:SysRoleAuth:Tree',
      ifShow: item.parentId === loginUser.value?.sysRoleId,
      onClick: () => {
        grants.value = item;
      },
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
    :items="rows"
    :loading="loading"
    :identify="(row) => row.sysRoleId"
    :name="(row) => row.sysRoleName"
    :code="(row) => row.sysRoleCode"
    @refresh="load"
  >
    <template #add>
      <Button
        v-if="hasPermission(`${permission}Create`)"
        type="primary"
        @click="
          editor = {
            parent: rows.find((row) => row.sysRoleId === loginUser?.sysRoleId),
          }
        "
      >
        <template #icon><IconifyIcon icon="lucide:plus" /></template>
        {{ $t('resource.add') }}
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
      :rows="rows"
      @closed="editor = undefined"
      @saved="load"
    />
    <Grants v-if="grants" :role="grants" @closed="grants = undefined" />
  </ManagementTree>
</template>
