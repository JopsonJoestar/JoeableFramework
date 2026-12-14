<script setup lang="ts">
import type { SysOrgRow } from '#/api/rights/sys-org/model';
import type { SysUserRow } from '#/api/rights/sys-user/model';

import { computed, onMounted, ref, shallowRef } from 'vue';

import { Page, VbenTableAction } from '@vben/common-ui';
import {
  LayoutGrid,
  List,
  Plus,
  RotateCw,
  Search,
  SquareMinus,
  UserRoundPen,
} from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { Button, Input, message, Modal, Tag, Tree } from 'antdv-next';

import { getEnabledFilterSchema } from '#/adapter/form';
import { useVbenVxeGrid } from '#/adapter/vxe-table';
import { getSysOrgOptions } from '#/api/rights/sys-org';
import { OrgType } from '#/api/rights/sys-org/model';
import {
  deleteSysUserById,
  getSysUserById,
  getSysUserPage,
  setSysUserEnabled,
} from '#/api/rights/sys-user';
import { useSysRights } from '#/hooks/use-sys-rights';
import { $t } from '#/locales';
import { buildTreeNodes } from '#/utils/tree-util';
import SysRightsDrawer from '#/views/rights/sys-rights/components/drawer.vue';

import SysUserEditor from './components/editor.vue';

defineOptions({ name: 'SysUser' });
const { hasPermission } = useSysRights();
const { isMobile } = usePreferences();
const prefix = 'Admin:Rights:SysUser:';
const identityPermission = 'Admin:Rights:SysRights:';
const orgs = shallowRef<SysOrgRow[]>([]);
const orgKeyword = ref('');
const orgFailed = ref(false);
const orgLoading = ref(false);
const failed = ref(false);
const orgTree = computed(() => {
  const keyword = orgKeyword.value.toLowerCase();
  return buildTreeNodes(orgs.value, {
    getId: (row) => row.sysOrgId,
    getTitle: (row) => row.sysOrgName,
    matches: (row) =>
      [row.sysOrgName, row.sysOrgCode].some((value) =>
        value.toLowerCase().includes(keyword),
      ),
  });
});
const selected = ref('all');
const editor = shallowRef<{
  mode: 'create' | 'detail' | 'edit' | 'reset';
  user?: SysUserRow;
}>();
const identity =
  shallowRef<Pick<SysUserRow, 'sysUserCode' | 'sysUserId' | 'sysUserName'>>();
const [Grid, grid] = useVbenVxeGrid<SysUserRow>({
  tableTitle: $t('rights.users'),
  formOptions: {
    handleReset: reset,
    schema: [
      {
        fieldName: 'sysUserCode',
        label: $t('rights.account'),
        component: 'Input',
        componentProps: {
          allowClear: true,
          placeholder: $t('business.accountSearch'),
        },
      },
      {
        fieldName: 'sysUserName',
        label: $t('rights.name'),
        component: 'Input',
        componentProps: {
          allowClear: true,
          placeholder: $t('business.nameSearch'),
        },
      },
      getEnabledFilterSchema(),
    ],
  },
  gridOptions: {
    cellConfig: { height: 58 },
    height: 'auto',
    rowConfig: { isHover: true, keyField: 'sysUserId' },
    pagerConfig: { enabled: true, pageSize: 20, pageSizes: [10, 20, 50, 100] },
    proxyConfig: {
      ajax: {
        query: async (
          {
            page,
          }: {
            page: { currentPage: number; pageSize: number };
          },
          values: {
            sysUserCode?: string;
            sysUserName?: string;
            enabled?: number;
          },
        ) => {
          failed.value = false;
          try {
            return await getSysUserPage({
              sysUserCode: values.sysUserCode || undefined,
              sysUserName: values.sysUserName || undefined,
              enabled:
                typeof values.enabled === 'number'
                  ? values.enabled === 1
                  : undefined,
              unassigned: selected.value === 'unassigned' || undefined,
              sysOrgId: ['all', 'unassigned'].includes(selected.value)
                ? undefined
                : selected.value,
              page: page.currentPage,
              pageSize: page.pageSize,
            });
          } catch (error) {
            failed.value = true;
            throw error;
          }
        },
      },
    },
    columns: [
      {
        field: 'sysUserName',
        title: $t('business.profile'),
        align: 'left',
        minWidth: 152,
        slots: { default: 'profile' },
      },
      {
        field: 'sysUserMobile',
        title: $t('business.contacts'),
        align: 'left',
        minWidth: 180,
        slots: { default: 'contact' },
      },
      {
        field: 'enabled',
        title: $t('resource.status'),
        width: 94,
        slots: { default: 'status' },
      },
      {
        field: 'lastLoginTime',
        title: $t('rights.lastLogin'),
        minWidth: 128,
        slots: { default: 'lastLogin' },
      },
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
function choose(id: string) {
  selected.value = id;
  void grid.formApi.validateAndSubmit();
}
async function reset(): Promise<void> {
  selected.value = 'all';
  orgKeyword.value = '';
  await grid.formApi.reset();
  await grid.formApi.validateAndSubmit();
}
async function open(row: SysUserRow, mode: 'detail' | 'edit') {
  editor.value = { mode, user: await getSysUserById(row.sysUserId) };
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
        ? deleteSysUserById(row.sysUserId)
        : setSysUserEnabled(row.sysUserId, action === 'enable'));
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
function saved(
  created?: Pick<SysUserRow, 'sysUserCode' | 'sysUserId' | 'sysUserName'>,
) {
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
async function loadSysOrgOptions() {
  orgFailed.value = false;
  orgLoading.value = true;
  try {
    orgs.value = await getSysOrgOptions();
  } catch {
    orgFailed.value = true;
  } finally {
    orgLoading.value = false;
  }
}
onMounted(loadSysOrgOptions);
</script>
<template>
  <Page auto-content-height>
    <div class="flex h-full min-h-0 flex-col gap-3 md:flex-row">
      <aside
        class="card-box max-h-44 shrink-0 overflow-auto p-3 md:max-h-full md:w-56"
      >
        <h2 class="mb-3 flex items-center gap-2 px-2 font-semibold">
          <LayoutGrid class="size-4 text-primary" />{{ $t('rights.orgTree') }}
        </h2>
        <Input
          v-model:value="orgKeyword"
          class="mb-2"
          :placeholder="$t('rights.orgSearch')"
          allow-clear
        >
          <template #prefix>
            <Search class="size-4 text-muted-foreground" />
          </template>
        </Input>
        <div v-if="!orgKeyword" class="flex md:block">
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
            <component
              :is="item === 'all' ? UserRoundPen : SquareMinus"
              class="size-4"
            />{{ $t(item === 'all' ? 'rights.allUsers' : 'rights.unassigned') }}
          </button>
        </div>
        <div class="my-2 border-t"></div>
        <Button v-if="orgFailed" type="link" @click="loadSysOrgOptions">
          {{ $t('business.retry') }}
        </Button>
        <span v-else-if="orgLoading" class="text-muted-foreground text-sm">{{
          $t('business.loading')
        }}</span>
        <Tree
          v-else-if="orgTree.length"
          :key="orgKeyword"
          block-node
          default-expand-all
          :tree-data="orgTree"
          :selected-keys="[selected]"
          @select="(keys) => keys.length && choose(String(keys[0]))"
        >
          <template #titleRender="{ row, title }">
            <span
              class="inline-flex items-center gap-1.5"
              :title="row.sysOrgCode"
            >
              <component
                :is="row.sysOrgType === OrgType.COMPANY ? LayoutGrid : List"
                class="size-4 shrink-0 text-muted-foreground"
              />
              {{ title }}
            </span>
          </template>
        </Tree>
        <span v-else class="text-muted-foreground text-sm">{{
          $t(orgKeyword ? 'business.noMatches' : 'rights.noItems')
        }}</span>
      </aside>
      <main class="@container min-h-0 min-w-0 flex-1">
        <div class="h-full">
          <Grid>
            <template #toolbar-tools>
              <Button
                v-if="hasPermission(`${prefix}Create`)"
                type="primary"
                @click="editor = { mode: 'create' }"
              >
                <template #icon><Plus class="size-4" /></template>
                {{ $t('rights.addUser') }}
              </Button>
              <Button
                type="text"
                :title="$t('resource.refresh')"
                @click="grid.query()"
              >
                <template #icon>
                  <RotateCw class="size-4" />
                </template>
              </Button>
            </template>
            <template #profile="{ row }">
              <div class="truncate font-medium" :title="row.sysUserName">
                {{ row.sysUserName }}
              </div>
              <div
                class="text-muted-foreground truncate text-xs"
                :title="row.sysUserCode"
              >
                {{ row.sysUserCode }}
              </div>
            </template>
            <template #contact="{ row }">
              <div>{{ row.sysUserMobile || '—' }}</div>
              <div
                class="text-muted-foreground truncate text-xs"
                :title="row.sysUserEmail ?? undefined"
              >
                {{ row.sysUserEmail || '—' }}
              </div>
            </template>
            <template #lastLogin="{ row }">
              <span v-if="!row.lastLoginTime" class="text-muted-foreground">{{
                $t('business.never')
              }}</span>
              <template v-else>
                <div>{{ row.lastLoginTime.slice(0, 10) }}</div>
                <div class="text-muted-foreground text-xs">
                  {{ row.lastLoginTime.slice(11) }}
                </div>
              </template>
            </template>
            <template #empty>
              <Button v-if="failed" type="link" @click="grid.query()">
                {{ $t('business.retry') }}
              </Button>
              <span v-else>{{ $t('business.noMatches') }}</span>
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
    <SysUserEditor
      v-if="editor"
      v-bind="editor"
      @closed="editor = undefined"
      @saved="saved"
    />
    <SysRightsDrawer
      v-if="identity"
      :user="identity"
      @closed="identity = undefined"
      @changed="grid.query()"
    />
  </Page>
</template>
