<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type {
  SysRightsOptions,
  SysRightsRow,
} from '#/api/rights/sys-rights/model';
import type { SysUserSummary } from '#/api/rights/sys-user/model';

import {
  computed,
  onMounted,
  ref,
  shallowRef,
  useTemplateRef,
  watch,
} from 'vue';

import { useVbenDrawer } from '@vben/common-ui';
import { Plus } from '@vben/icons';

import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, message, Modal, Popover, Tag } from 'antdv-next';

import { useVbenVxeGrid } from '#/adapter/vxe-table';
import { SysDictCode } from '#/api/basedata/sys-dict/model';
import {
  deleteSysRightsById,
  listSysRights,
  setSysRightsEnabled,
} from '#/api/rights/sys-rights';
import { useSysRights } from '#/hooks/use-sys-rights';
import { useTableActions } from '#/hooks/use-table-actions';
import { $t } from '#/locales';

import SysRightsEditor from './editor.vue';
const props = defineProps<{
  user: SysUserSummary;
  assignOnOpen?: boolean;
}>();
const emit = defineEmits<{ closed: []; changed: [] }>();
const { hasPermission } = useSysRights();
const actionContainer = useTemplateRef<HTMLElement>('actionContainer');
const { actionWidth, maxVisible } = useTableActions(actionContainer, 'compact');
const permission = 'Admin:Rights:SysRights:';
const options = shallowRef<SysRightsOptions>();
const editor = shallowRef<{ detail?: SysRightsRow }>();
let startAssignment = props.assignOnOpen;
let closed = false;
const awaitingAssignment = ref(props.assignOnOpen);
const canAdd = computed(() => hasPermission(`${permission}Create`));
const createHint = computed(() => {
  const data = options.value;
  if (!data) return '';
  if (!canAdd.value) return $t('admin.sysRights.cannotCreate');
  if (data.canCreate) return '';
  if (!data.orgs.some((org) => org.enabled))
    return $t('admin.sysRights.noOrgs');
  if (!data.roles.some((role) => role.enabled))
    return $t('admin.sysRights.noRoles');
  return $t('admin.sysRights.cannotCreate');
});
const failed = ref(false);
const busy = ref(false);
const columns = computed<VxeTableGridOptions<SysRightsRow>['columns']>(() => [
  {
    field: 'sysOrgName',
    title: $t('common.field.organization'),
    align: 'left',
    minWidth: 124,
  },
  {
    field: 'sysRoleName',
    title: $t('common.field.role'),
    align: 'left',
    minWidth: 125,
  },
  {
    field: 'dataScope',
    title: $t('admin.sysRights.dataScope'),
    minWidth: 145,
    slots: { default: 'scope' },
  },
  {
    field: 'enabled',
    title: $t('common.field.status'),
    width: 84,
    slots: { default: 'status' },
  },
  {
    field: 'operation',
    title: $t('common.field.operation'),
    width: actionWidth.value,
    fixed: 'right',
    slots: { default: 'actions' },
  },
]);
const [Grid, grid] = useVbenVxeGrid<SysRightsRow>({
  tableTitle: $t('admin.sysRights.title'),
  gridOptions: {
    height: 'auto',
    pagerConfig: { enabled: false },
    rowConfig: { keyField: 'sysRightsId' },
    columns: columns.value,
  },
});
watch(columns, (value) => grid.setGridOptions({ columns: value }));
const [Drawer, drawer] = useVbenDrawer({
  title: [$t('admin.sysRights.title'), props.user.sysUserName]
    .filter(Boolean)
    .join(' · '),
  class: 'w-full sm:w-[820px]',
  contentClass: 'flex min-h-0 flex-col gap-3 p-4',
  footer: false,
  closeOnPressEscape: true,
  onBeforeClose() {
    if (editor.value) return false;
    closed = true;
    return true;
  },
  onClosed: () => emit('closed'),
  onOpened: () => loadSysRights(),
});
async function loadSysRights(changed = false) {
  if (busy.value || closed) return;
  if (changed) {
    awaitingAssignment.value = false;
    emit('changed');
  }
  failed.value = false;
  busy.value = true;
  grid.setLoading(true);
  try {
    const data = await listSysRights(props.user.sysUserId);
    if (closed) return;
    options.value = data;
    await grid.grid.loadData(data.items);
    if (closed) return;
    if (startAssignment && data.canCreate && canAdd.value) editor.value = {};
    startAssignment = false;
  } catch {
    if (closed) return;
    options.value = undefined;
    await grid.grid.loadData([]);
    failed.value = true;
  } finally {
    busy.value = false;
    if (!closed) grid.setLoading(false);
  }
}
function confirmChange(
  row: SysRightsRow,
  action: 'delete' | 'disable' | 'enable',
) {
  const remove = action === 'delete';
  const actionText = $t(`common.action.${action}`);
  Modal.confirm({
    title: $t('common.message.confirmAction', {
      action: actionText,
      name: [row.sysOrgName, row.sysRoleName].filter(Boolean).join(' · '),
    }),
    okText: actionText,
    okType: remove ? 'danger' : 'primary',
    async onOk() {
      await (remove
        ? deleteSysRightsById(row.sysRightsId)
        : setSysRightsEnabled(row.sysRightsId, action === 'enable'));
      message.success(
        $t(remove ? 'common.message.deleted' : `common.message.${action}`),
      );
      await loadSysRights(true);
    },
  });
}
function actionsFor(row: SysRightsRow) {
  const toggleAction = row.enabled ? 'disable' : 'enable';
  const actions: JoeTableActionItem[] = [
    {
      key: 'edit',
      type: 'edit',
      text: $t('common.action.edit'),
      auth: `${permission}UpdateById`,
      onClick: () => {
        editor.value = { detail: row };
      },
    },
    {
      key: 'delete',
      type: 'delete',
      text: $t('common.action.delete'),
      auth: `${permission}DeleteById`,
      onClick: () => confirmChange(row, 'delete'),
    },
  ];
  const dropdownActions: JoeTableActionItem[] = [
    {
      key: toggleAction,
      type: toggleAction,
      text: $t(`common.action.${toggleAction}`),
      auth: `${permission}Enabled`,
      onClick: () => confirmChange(row, toggleAction),
    },
  ];
  return { actions, dropdownActions };
}
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <div class="flex items-center gap-2">
      <strong>{{ user.sysUserName }}</strong>
      <span class="text-muted-foreground">{{ user.sysUserCode }}</span>
    </div>
    <p class="text-muted-foreground text-sm">
      {{ $t('admin.sysRights.fixed') }}
    </p>
    <p
      v-if="awaitingAssignment && !editor"
      class="text-sm text-amber-700 dark:text-amber-400"
    >
      {{ $t('admin.sysUser.assignLater') }}
    </p>
    <p v-if="createHint && !busy" class="text-sm text-muted-foreground">
      {{ createHint }}
    </p>
    <div ref="actionContainer" class="min-h-0 flex-1">
      <Grid>
        <template #toolbar-tools>
          <Button
            v-if="options?.canCreate && canAdd"
            type="primary"
            :disabled="busy || !options"
            @click="editor = {}"
          >
            <template #icon><Plus class="size-4" /></template>
            {{ $t('admin.sysRights.add') }}
          </Button>
        </template>
        <template #scope="{ row }">
          <span
            v-if="!row.manageable && row.readOnlyReason"
            class="text-muted-foreground text-xs"
          >
            {{ $t(`admin.sysRights.reasons.${row.readOnlyReason}`) }}
          </span>
          <JoeDictTag
            v-else-if="row.manageable && row.dataScope"
            :dict-code="SysDictCode.DATA_SCOPE"
            :code="row.dataScope"
            text
          />
          <Popover
            v-if="row.manageable && row.extraOrgIds.length"
            trigger="click"
            :title="$t('admin.sysRights.extra')"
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
              :aria-label="$t('admin.sysRights.extra')"
            >
              +{{ row.extraOrgIds.length }}
            </button>
          </Popover>
        </template>
        <template #status="{ row }">
          <Tag :color="row.enabled ? 'green' : undefined">
            {{
              $t(
                row.enabled
                  ? 'common.status.enabled'
                  : 'common.status.disabled',
              )
            }}
          </Tag>
        </template>
        <template #actions="{ row }">
          <Tag v-if="!row.manageable">{{ $t('admin.sysRights.readOnly') }}</Tag>
          <JoeTableAction
            v-else
            align="center"
            :has-permission="hasPermission"
            v-bind="actionsFor(row)"
            :max-visible="maxVisible"
            :more-text="$t('common.action.more')"
          />
        </template>
        <template #empty>
          <Button v-if="failed" type="link" @click="loadSysRights()">
            {{ $t('common.message.retryHint') }}
          </Button>
          <span v-else-if="!busy">{{ $t('admin.sysRights.noRights') }}</span>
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
