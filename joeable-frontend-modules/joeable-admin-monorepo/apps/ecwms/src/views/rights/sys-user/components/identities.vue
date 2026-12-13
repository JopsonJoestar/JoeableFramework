<script setup lang="ts">
import type {
  SysRightsOptions,
  SysRightsRow,
} from '#/api/rights/sys-rights/model';
import type { SysUserRow } from '#/api/rights/sys-user/model';

import { onMounted, ref, shallowRef } from 'vue';

import { useVbenDrawer, VbenTableAction } from '@vben/common-ui';
import { IconifyIcon } from '@vben/icons';

import { Button, message, Modal, Tag } from 'antdv-next';

import { useRightsAccess } from '#/adapter/rights';
import { useVbenVxeGrid } from '#/adapter/vxe-table';
import {
  deleteRights,
  listRights,
  setRightsEnabled,
} from '#/api/rights/sys-rights';
import { $t } from '#/locales';

import IdentityEditor from './identity-editor.vue';
const props = defineProps<{
  user: Pick<SysUserRow, 'sysUserId' | 'sysUserName'>;
}>();
const emit = defineEmits<{ closed: []; changed: [] }>();
const { hasPermission } = useRightsAccess();
const permission = 'Admin:Rights:SysRights:';
const options = shallowRef<SysRightsOptions>();
const editor = shallowRef<{ detail?: SysRightsRow }>();
const busy = ref(false);
const [Grid, grid] = useVbenVxeGrid<SysRightsRow>({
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
  onOpened: () => reload(),
});
async function reload(changed = false) {
  if (changed) emit('changed');
  busy.value = true;
  grid.setLoading(true);
  try {
    const data = await listRights(props.user.sysUserId);
    options.value = data;
    await grid.grid.loadData(data.items);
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
        ? deleteRights(row.sysRightsId)
        : setRightsEnabled(row.sysRightsId, action === 'enable'));
      message.success($t(remove ? 'resource.deleted' : 'resource.saved'));
      await reload(true);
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
    <p class="text-muted-foreground text-sm">{{ $t('rights.fixed') }}</p>
    <div class="min-h-0 flex-1">
      <Grid>
        <template #toolbar-actions>
          <Button
            v-if="hasPermission(`${permission}Create`)"
            type="primary"
            :disabled="busy || !options"
            @click="editor = {}"
          >
            <template #icon><IconifyIcon icon="lucide:plus" /></template>
            {{ $t('rights.newIdentity') }}
          </Button>
        </template>
        <template #scope="{ row }">
          {{ $t(`rights.scope${row.dataScope}`)
          }}<Tag
            v-if="row.extraOrgIds.length"
            class="ml-1"
            :title="
              options?.orgs
                .filter((o) => row.extraOrgIds.includes(o.sysOrgId))
                .map((o) => o.sysOrgName)
                .join('、')
            "
          >
            +{{ row.extraOrgIds.length }}
          </Tag>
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
        <template #empty>{{ $t('rights.noRights') }}</template>
      </Grid>
    </div>
    <IdentityEditor
      v-if="editor && options"
      v-bind="editor"
      :options="options"
      :user-id="user.sysUserId"
      @closed="editor = undefined"
      @saved="reload(true)"
    />
  </Drawer>
</template>
