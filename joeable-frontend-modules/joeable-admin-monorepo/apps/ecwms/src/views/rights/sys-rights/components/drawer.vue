<script setup lang="ts">
import type {
  SysRightsOptions,
  SysRightsRow,
} from '#/api/rights/sys-rights/model';
import type { SysUserRow } from '#/api/rights/sys-user/model';

import { onMounted, ref, shallowRef } from 'vue';

import { useVbenDrawer, VbenTableAction } from '@vben/common-ui';
import { Plus } from '@vben/icons';

import { JoeDictTag } from '@joeable/ui';
import { Button, message, Modal, Popover, Tag } from 'antdv-next';

import { useVbenVxeGrid } from '#/adapter/vxe-table';
import { SysDictCode } from '#/api/basedata/sys-dict/model';
import {
  deleteSysRightsById,
  listSysRights,
  setSysRightsEnabled,
} from '#/api/rights/sys-rights';
import { useSysRights } from '#/hooks/use-sys-rights';
import { $t } from '#/locales';

import SysRightsEditor from './editor.vue';
const props = defineProps<{
  user: Pick<SysUserRow, 'sysUserCode' | 'sysUserId' | 'sysUserName'>;
}>();
const emit = defineEmits<{ closed: []; changed: [] }>();
const { hasPermission } = useSysRights();
const permission = 'Admin:Rights:SysRights:';
const options = shallowRef<SysRightsOptions>();
const editor = shallowRef<{ detail?: SysRightsRow }>();
const failed = ref(false);
const busy = ref(false);
const [Grid, grid] = useVbenVxeGrid<SysRightsRow>({
  tableTitle: $t('rights.assign'),
  gridOptions: {
    height: 'auto',
    pagerConfig: { enabled: false },
    rowConfig: { keyField: 'sysRightsId' },
    columns: [
      {
        field: 'sysOrgName',
        title: $t('rights.org'),
        align: 'left',
        minWidth: 124,
      },
      {
        field: 'sysRoleName',
        title: $t('rights.role'),
        align: 'left',
        minWidth: 125,
      },
      {
        field: 'dataScope',
        title: $t('rights.dataScope'),
        minWidth: 145,
        slots: { default: 'scope' },
      },
      {
        field: 'enabled',
        title: $t('resource.status'),
        width: 84,
        slots: { default: 'status' },
      },
      {
        field: 'operation',
        title: $t('resource.operation'),
        width: 142,
        fixed: 'right',
        slots: { default: 'actions' },
      },
    ],
  },
});
const [Drawer, drawer] = useVbenDrawer({
  title: `${$t('rights.assign')} · ${props.user.sysUserName}`,
  class: 'w-full sm:w-[820px]',
  contentClass: 'flex min-h-0 flex-col gap-3 p-4',
  footer: false,
  onClosed: () => emit('closed'),
  onOpened: () => loadSysRights(),
});
async function loadSysRights(changed = false) {
  if (changed) emit('changed');
  failed.value = false;
  busy.value = true;
  grid.setLoading(true);
  try {
    const data = await listSysRights(props.user.sysUserId);
    options.value = data;
    await grid.grid.loadData(data.items);
  } catch {
    failed.value = true;
  } finally {
    busy.value = false;
    grid.setLoading(false);
  }
}
function confirmChange(
  row: SysRightsRow,
  action: 'delete' | 'disable' | 'enable',
) {
  const remove = action === 'delete';
  const actionText = $t(`resource.${action}`);
  Modal.confirm({
    title: $t('rights.confirm', {
      action: actionText,
      name: `${row.sysOrgName} · ${row.sysRoleName}`,
    }),
    okText: actionText,
    okType: remove ? 'danger' : 'primary',
    async onOk() {
      await (remove
        ? deleteSysRightsById(row.sysRightsId)
        : setSysRightsEnabled(row.sysRightsId, action === 'enable'));
      message.success($t(remove ? 'resource.deleted' : 'resource.saved'));
      await loadSysRights(true);
    },
  });
}
function actionsFor(row: SysRightsRow) {
  const toggleAction = row.enabled ? 'disable' : 'enable';
  return {
    actions: [
      {
        text: $t('resource.edit'),
        auth: `${permission}UpdateById`,
        ifShow:
          options.value?.roles.some(
            (role) => role.sysRoleId === row.sysRoleId,
          ) ?? false,
        onClick: () => {
          editor.value = { detail: row };
        },
      },
    ],
    dropdownActions: [
      {
        text: $t(`resource.${toggleAction}`),
        auth: `${permission}Enabled`,
        ifShow:
          row.enabled ||
          !!options.value?.roles.some(
            (role) => role.sysRoleId === row.sysRoleId,
          ),
        onClick: () => confirmChange(row, toggleAction),
      },
      {
        text: $t('resource.delete'),
        auth: `${permission}DeleteById`,
        danger: true,
        onClick: () => confirmChange(row, 'delete'),
      },
    ],
  };
}
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <div class="flex items-center gap-2">
      <strong>{{ user.sysUserName }}</strong>
      <span class="text-muted-foreground">{{ user.sysUserCode }}</span>
    </div>
    <p class="text-muted-foreground text-sm">{{ $t('rights.fixed') }}</p>
    <div class="min-h-0 flex-1">
      <Grid>
        <template #toolbar-tools>
          <Button
            v-if="hasPermission(`${permission}Create`)"
            type="primary"
            :disabled="busy || !options"
            @click="editor = {}"
          >
            <template #icon><Plus class="size-4" /></template>
            {{ $t('rights.newIdentity') }}
          </Button>
        </template>
        <template #scope="{ row }">
          <JoeDictTag
            :dict-code="SysDictCode.DATA_SCOPE"
            :code="row.dataScope"
            text
          />
          <Popover
            v-if="row.extraOrgIds.length"
            trigger="click"
            :title="$t('rights.extra')"
          >
            <template #content>
              <ul class="max-h-52 max-w-64 space-y-1 overflow-auto">
                <li
                  v-for="org in options?.orgs.filter((o) =>
                    row.extraOrgIds.includes(o.sysOrgId),
                  )"
                  :key="org.sysOrgId"
                >
                  {{ org.sysOrgName }}
                  <span class="text-muted-foreground">{{
                    org.sysOrgCode
                  }}</span>
                </li>
              </ul>
            </template>
            <button
              type="button"
              class="ml-1 rounded bg-primary/10 px-1.5 text-primary"
              :aria-label="$t('rights.extra')"
            >
              +{{ row.extraOrgIds.length }}
            </button>
          </Popover>
        </template>
        <template #status="{ row }">
          <Tag :color="row.enabled ? 'green' : undefined">
            {{ $t(row.enabled ? 'resource.enabled' : 'resource.disabled') }}
          </Tag>
        </template>
        <template #actions="{ row }">
          <VbenTableAction
            align="center"
            :has-permission="hasPermission"
            v-bind="actionsFor(row)"
            :more-text="$t('resource.more')"
          />
        </template>
        <template #empty>
          <Button v-if="failed" type="link" @click="loadSysRights()">
            {{ $t('business.retry') }}
          </Button>
          <span v-else>{{ $t('rights.noRights') }}</span>
        </template>
      </Grid>
    </div>
    <SysRightsEditor
      v-if="editor && options"
      v-bind="editor"
      :options="options"
      :user-id="user.sysUserId"
      @closed="editor = undefined"
      @saved="loadSysRights(true)"
    />
  </Drawer>
</template>
