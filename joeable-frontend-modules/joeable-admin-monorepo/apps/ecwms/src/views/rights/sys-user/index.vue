<script setup lang="ts">
import type { SysOrgRow } from '#/api/rights/sys-org/model';
import type { SysUserQuery, SysUserRow } from '#/api/rights/sys-user/model';

import { computed, onMounted, ref, shallowRef } from 'vue';

import { Page, VbenTableAction } from '@vben/common-ui';
import { IconifyIcon } from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { Button, Input, message, Modal, Select, Tag, Tree } from 'antdv-next';

import { useRightsAccess } from '#/adapter/rights';
import { useVbenVxeGrid } from '#/adapter/vxe-table';
import { getUserOrgOptions } from '#/api/rights/sys-org';
import {
  deleteUser,
  getUser,
  getUserPage,
  setUserEnabled,
} from '#/api/rights/sys-user';
import { $t } from '#/locales';

import { buildTree } from '../tree';
import Editor from './components/editor.vue';
import Identities from './components/identities.vue';

defineOptions({ name: 'SysUser' });
const { hasPermission } = useRightsAccess();
const { isMobile } = usePreferences();
const prefix = 'Admin:Rights:SysUser:';
const identityPermission = 'Admin:Rights:SysRights:';
const orgs = shallowRef<SysOrgRow[]>([]);
const orgTree = computed(() =>
  buildTree(
    orgs.value,
    (r) => r.sysOrgId,
    (r) => r.sysOrgName,
  ),
);
const selected = ref('all');
const code = ref('');
const name = ref('');
const status = ref<number>();
const query = shallowRef<Partial<SysUserQuery>>({});
const editor = shallowRef<{
  mode: 'create' | 'detail' | 'edit' | 'reset';
  user?: SysUserRow;
}>();
const identity = shallowRef<Pick<SysUserRow, 'sysUserId' | 'sysUserName'>>();
const states = [
  { label: $t('resource.enabled'), value: 1 },
  { label: $t('resource.disabled'), value: 0 },
];
const [Grid, grid] = useVbenVxeGrid<SysUserRow>({
  gridOptions: {
    height: 'auto',
    rowConfig: { isHover: true, keyField: 'sysUserId' },
    pagerConfig: { enabled: true, pageSize: 20, pageSizes: [10, 20, 50, 100] },
    proxyConfig: {
      ajax: {
        query: async ({
          page,
        }: {
          page: { currentPage: number; pageSize: number };
        }) =>
          getUserPage({
            ...query.value,
            page: page.currentPage,
            pageSize: page.pageSize,
          }),
      },
    },
    columns: [
      {
        field: 'sysUserCode',
        title: $t('rights.account'),
        align: 'left',
        minWidth: 140,
      },
      {
        field: 'sysUserName',
        title: $t('rights.name'),
        align: 'left',
        minWidth: 132,
      },
      { field: 'sysUserMobile', title: $t('rights.phone'), minWidth: 140 },
      {
        field: 'enabled',
        title: $t('resource.status'),
        width: 94,
        slots: { default: 'status' },
      },
      { field: 'sysUserEmail', title: $t('rights.email'), minWidth: 170 },
      { field: 'lastLoginTime', title: $t('rights.lastLogin'), minWidth: 178 },
      { field: 'createTime', title: $t('rights.createTime'), minWidth: 178 },
      {
        field: 'operation',
        title: $t('resource.operation'),
        width: isMobile.value ? 80 : 230,
        fixed: 'right',
        slots: { default: 'actions' },
      },
    ],
  },
});
function search() {
  query.value = {
    sysUserCode: code.value || undefined,
    sysUserName: name.value || undefined,
    enabled: status.value === undefined ? undefined : status.value === 1,
    unassigned: selected.value === 'unassigned' ? true : undefined,
    sysOrgId: ['all', 'unassigned'].includes(selected.value)
      ? undefined
      : selected.value,
  };
  grid.reload();
}
function choose(id: string) {
  selected.value = id;
  search();
}
function reset() {
  code.value = '';
  name.value = '';
  status.value = undefined;
  choose('all');
}
async function open(row: SysUserRow, mode: 'detail' | 'edit') {
  editor.value = { mode, user: await getUser(row.sysUserId) };
}
function confirmChange(
  row: SysUserRow,
  action: 'delete' | 'disable' | 'enable',
) {
  const remove = action === 'delete';
  const actionText = $t(`resource.${action}`);
  const disableWarning = action === 'disable' ? $t('rights.revoke') : undefined;
  Modal.confirm({
    title: $t('rights.confirm', { action: actionText, name: row.sysUserName }),
    content: remove ? $t('rights.userRemove') : disableWarning,
    okText: actionText,
    okType: remove ? 'danger' : 'primary',
    async onOk() {
      await (remove
        ? deleteUser(row.sysUserId)
        : setUserEnabled(row.sysUserId, action === 'enable'));
      message.success($t(remove ? 'resource.deleted' : 'resource.saved'));
      await grid.query();
    },
  });
}
function actionsFor(row: SysUserRow) {
  const toggleAction = row.enabled ? 'disable' : 'enable';
  const actions = [
    {
      text: $t('resource.edit'),
      auth: `${prefix}UpdateById`,
      ifShow: hasPermission(`${prefix}GetById`),
      onClick: () => open(row, 'edit'),
    },
    {
      text: $t('rights.assign'),
      auth: `${identityPermission}List`,
      onClick: () => {
        identity.value = row;
      },
    },
  ];
  const dropdownActions = [
    {
      text: $t('rights.detail'),
      auth: `${prefix}GetById`,
      onClick: () => open(row, 'detail'),
    },
    {
      text: $t(`resource.${toggleAction}`),
      auth: `${prefix}Enabled`,
      onClick: () => confirmChange(row, toggleAction),
    },
    {
      text: $t('rights.resetPwd'),
      auth: `${prefix}ResetPwd`,
      onClick: () => {
        editor.value = { mode: 'reset', user: row };
      },
    },
    {
      text: $t('resource.delete'),
      auth: `${prefix}DeleteById`,
      danger: true,
      onClick: () => confirmChange(row, 'delete'),
    },
  ];
  return isMobile.value
    ? { dropdownActions: [...actions, ...dropdownActions] }
    : { actions, dropdownActions };
}
function saved(created?: Pick<SysUserRow, 'sysUserId' | 'sysUserName'>) {
  if (created) reset();
  else grid.query();
  if (
    created &&
    hasPermission(`${identityPermission}List`) &&
    hasPermission(`${identityPermission}Create`)
  ) {
    Modal.confirm({
      title: $t('rights.assignNow'),
      okText: $t('rights.assign'),
      onOk() {
        identity.value = created;
      },
    });
  }
}
onMounted(async () => {
  orgs.value = await getUserOrgOptions();
});
</script>
<template>
  <Page auto-content-height>
    <div class="flex h-full min-h-0 flex-col gap-3 md:flex-row">
      <aside
        class="card-box max-h-44 shrink-0 overflow-auto p-3 md:max-h-full md:w-56"
      >
        <h2 class="mb-3 flex items-center gap-2 px-2 font-semibold">
          <IconifyIcon class="text-primary" icon="lucide:network" />{{
            $t('rights.orgTree')
          }}
        </h2>
        <button
          v-for="item in ['all', 'unassigned']"
          :key="item"
          type="button"
          class="hover:bg-accent flex w-full items-center gap-2 rounded-md px-2 py-2 text-sm"
          :class="{
            'bg-primary/10 text-primary font-medium': selected === item,
          }"
          @click="choose(item)"
        >
          <IconifyIcon
            :icon="item === 'all' ? 'lucide:users' : 'lucide:user-round-minus'"
          />{{ $t(item === 'all' ? 'rights.allUsers' : 'rights.unassigned') }}
        </button>
        <div class="my-3 border-t"></div>
        <Tree
          v-if="orgTree.length"
          block-node
          default-expand-all
          :tree-data="orgTree"
          :selected-keys="[selected]"
          @select="(keys) => keys.length && choose(String(keys[0]))"
        />
      </aside>
      <main class="flex min-h-0 min-w-0 flex-1 flex-col gap-3">
        <section class="card-box space-y-4 p-4">
          <h1 class="text-lg font-semibold">{{ $t('rights.users') }}</h1>
          <form class="flex flex-wrap gap-3" @submit.prevent="search">
            <Input
              v-model:value="code"
              allow-clear
              :placeholder="$t('rights.account')"
              class="min-w-36 flex-1"
            />
            <Input
              v-model:value="name"
              allow-clear
              :placeholder="$t('rights.name')"
              class="min-w-36 flex-1"
            />
            <Select
              v-model:value="status"
              :options="states"
              class="w-32"
              allow-clear
              :placeholder="$t('resource.allStatus')"
            />
            <Button type="primary" html-type="submit">
              {{ $t('resource.search') }}
            </Button>
            <Button @click="reset">{{ $t('resource.reset') }}</Button>
          </form>
        </section>
        <div class="min-h-0 flex-1">
          <Grid>
            <template #toolbar-actions>
              <Button
                v-if="hasPermission(`${prefix}Create`)"
                type="primary"
                @click="editor = { mode: 'create' }"
              >
                <template #icon><IconifyIcon icon="lucide:plus" /></template>
                {{ $t('resource.add') }}
              </Button>
            </template>
            <template #toolbar-tools>
              <Button
                type="text"
                :title="$t('resource.refresh')"
                @click="grid.query()"
              >
                <template #icon>
                  <IconifyIcon icon="lucide:refresh-cw" />
                </template>
              </Button>
            </template>
            <template #status="{ row }">
              <Tag :color="row.enabled ? 'green' : undefined">
                {{ $t(row.enabled ? 'resource.enabled' : 'resource.disabled') }}
              </Tag>
            </template>
            <template #actions="{ row }">
              <VbenTableAction
                :has-permission="hasPermission"
                v-bind="actionsFor(row)"
                align="center"
                :more-text="$t('resource.more')"
              />
            </template>
          </Grid>
        </div>
      </main>
    </div>
    <Editor
      v-if="editor"
      v-bind="editor"
      @closed="editor = undefined"
      @saved="saved"
    />
    <Identities
      v-if="identity"
      :user="identity"
      @closed="identity = undefined"
      @changed="grid.query()"
    />
  </Page>
</template>
