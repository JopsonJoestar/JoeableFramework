<script setup lang="ts">
import type { ResourceTreeCode } from '../../../../api/rights/sys-res/model';
import type { SysRoleAuthTree } from '../../../../api/rights/sys-role-auth/model';
import type { SysRoleRow } from '../../../../api/rights/sys-role/model';

import { computed, onMounted, ref, shallowRef } from 'vue';

import { confirm, useVbenDrawer } from '@vben/common-ui';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { Button, Empty, message, Modal, Segmented, Spin } from 'antdv-next';

import {
  getSysRoleAuthTree,
  saveSysRoleAuth,
} from '../../../../api/rights/sys-role-auth';
import { useSysResTrees } from '../../../../hooks/use-sys-res-trees';
import { buildGrantIndex } from '../sys-role-auth-grant-tree';
import PermissionGrid from './sys-role-auth-permission-grid.vue';

const props = defineProps<{ role: SysRoleRow }>();
const emit = defineEmits<{ closed: [] }>();
const { hasPermission } = useSysRights();
const canSave = computed(() => hasPermission('Admin:Rights:SysRoleAuth:Save'));
const tree = shallowRef<SysRoleAuthTree>();
const selection = ref(new Set<string>());
const code = ref<ResourceTreeCode>();
const loading = ref(false);
const { treeOptions, defaultTreeOption, loadTreeOptions } = useSysResTrees();
const permissionGrid = ref<InstanceType<typeof PermissionGrid>>();
const lastBatch = ref<{ checked: boolean; ids: Set<string> }>();
const index = computed(() => buildGrantIndex(tree.value?.children ?? []));
const failed = ref(false);
let confirmingDiscard = false;
const original = computed(() => new Set(tree.value?.grantedIds));
const selectable = computed(() => new Set(tree.value?.selectableIds));
const changes = computed(() => {
  const added = [...selection.value].filter((id) => !original.value.has(id));
  const removed = [...original.value].filter((id) => !selection.value.has(id));
  return {
    added: added.length,
    removed: removed.length,
    count: added.length + removed.length,
  };
});
function toggle(id: string) {
  if (!canSave.value || submitting.value || !index.value.resources.has(id))
    return;
  if (selection.value.has(id)) selection.value.delete(id);
  else if (selectable.value.has(id) || original.value.has(id))
    selection.value.add(id);
  // 手工修改优先，即使再次勾回，撤销批量操作也不再触碰该项。
  lastBatch.value?.ids.delete(id);
}
function applyBatch(ids: string[], checked: boolean) {
  if (!canSave.value || submitting.value || ids.length === 0) return;
  const changed = new Set<string>();
  for (const id of ids) {
    if (!index.value.resources.has(id) || selection.value.has(id) === checked)
      continue;
    if (checked) {
      if (!selectable.value.has(id)) continue;
      selection.value.add(id);
    } else selection.value.delete(id);
    changed.add(id);
  }
  if (changed.size > 0) lastBatch.value = { checked, ids: changed };
}
function undoBatch() {
  if (!canSave.value || submitting.value || !lastBatch.value) return;
  const { checked, ids } = lastBatch.value;
  for (const id of ids) {
    if (checked) selection.value.delete(id);
    else selection.value.add(id);
  }
  lastBatch.value = undefined;
}
function showChanges() {
  permissionGrid.value?.showChanges();
}
async function loadSysRoleAuthTree(value: ResourceTreeCode) {
  loading.value = true;
  tree.value = undefined;
  lastBatch.value = undefined;
  failed.value = false;
  selection.value = new Set();
  code.value = value;
  try {
    const result = await getSysRoleAuthTree(props.role.sysRoleId, value);
    tree.value = result;
    selection.value = new Set(result.grantedIds);
  } catch {
    failed.value = true;
  } finally {
    loading.value = false;
  }
}
function switchTree(value: number | string) {
  if (
    loading.value ||
    confirmingDiscard ||
    submitting.value ||
    typeof value !== 'string' ||
    value === code.value ||
    !treeOptions.value.some((option) => option.value === value)
  )
    return;
  if (changes.value.count > 0) {
    // 切换确认框处理 Esc 时，避免下层抽屉同时询问是否放弃修改。
    confirmingDiscard = true;
    Modal.confirm({
      title: $t('admin.sysRoleAuth.changeTree'),
      onOk: () => loadSysRoleAuthTree(value),
      afterClose: () => {
        confirmingDiscard = false;
      },
    });
  } else loadSysRoleAuthTree(value);
}
const [Drawer, drawer] = useVbenDrawer({
  title: [$t('admin.sysRoleAuth.title'), props.role.sysRoleName]
    .filter(Boolean)
    .join(' · '),
  titleTooltip: [props.role.sysRoleCode, $t('admin.sysRoleAuth.hint')].join(
    ' · ',
  ),
  class: 'w-full max-w-[1100px]',
  contentClass: 'flex min-h-0 flex-col overflow-hidden p-0',
  headerClass:
    'max-sm:px-2! max-sm:gap-1 [&>div:first-child]:min-w-0 [overflow-wrap:anywhere]',
  footerClass: 'flex-wrap gap-y-2',
  closeOnPressEscape: true,
  showConfirmButton: false,
  async onBeforeClose() {
    if (confirmingDiscard) return false;
    const count = changes.value.count;
    if (count === 0) return true;
    if (drawer.store.state.submitting) return false;
    confirmingDiscard = true;
    try {
      await confirm({
        title: $t('admin.sysRoleAuth.discardAuthTitle'),
        content: $t('admin.sysRoleAuth.discardAuthContent', { count }),
        cancelText: $t('common.action.continueEditing'),
        confirmText: $t('common.action.discardChanges'),
        icon: 'warning',
      });
      return true;
    } catch {
      return false;
    } finally {
      confirmingDiscard = false;
    }
  },
  onClosed: () => emit('closed'),
  async onConfirm() {
    if (
      !tree.value ||
      !code.value ||
      loading.value ||
      !canSave.value ||
      changes.value.count === 0 ||
      confirmingDiscard ||
      drawer.store.state.submitting
    )
      return;
    drawer.lock();
    try {
      const ids = [...selection.value];
      const revokeAll = ids.length === 0;
      const summary = {
        role: props.role.sysRoleName,
        tree:
          treeOptions.value.find((option) => option.value === code.value)
            ?.label ?? code.value,
        added: changes.value.added,
        removed: changes.value.removed,
      };
      await confirm({
        title: revokeAll
          ? $t('admin.sysRoleAuth.revokeAllTitle', summary)
          : $t('admin.sysRoleAuth.saveAuthTitle'),
        content: $t(
          revokeAll
            ? 'admin.sysRoleAuth.revokeAllContent'
            : 'admin.sysRoleAuth.saveAuthContent',
          summary,
        ),
        confirmText: $t(
          revokeAll
            ? 'admin.sysRoleAuth.confirmRevoke'
            : 'common.action.confirmSave',
        ),
        contentClass: '[overflow-wrap:anywhere]',
        icon: revokeAll ? 'warning' : 'question',
      });
      await saveSysRoleAuth(props.role.sysRoleId, code.value, ids);
      tree.value = { ...tree.value, grantedIds: ids };
      lastBatch.value = undefined;
      message.success($t('common.message.saved'));
      await drawer.close();
    } catch {
      drawer.unlock();
    }
  },
});
const submitting = drawer.useStore((state) => state.submitting);
async function initSysRoleAuth() {
  failed.value = false;
  loading.value = true;
  try {
    await loadTreeOptions();
    const initial = defaultTreeOption.value;
    if (initial) await loadSysRoleAuthTree(initial.value);
  } catch {
    failed.value = true;
  } finally {
    loading.value = false;
  }
}
onMounted(() => {
  drawer.open();
  void initSysRoleAuth();
});
</script>
<template>
  <Drawer>
    <template #extra>
      <Segmented
        class="me-2 max-w-[45vw] overflow-auto max-sm:me-0"
        v-if="code"
        :value="code"
        :options="treeOptions"
        :disabled="loading || submitting"
        @change="switchTree"
      />
    </template>
    <p class="text-muted-foreground mb-2 text-sm">
      {{ $t('admin.sysRoleAuth.shared') }}
    </p>
    <PermissionGrid
      v-if="tree && index.menuCount > 0"
      ref="permissionGrid"
      :index="index"
      :last-batch="lastBatch"
      :original="original"
      :selection="selection"
      :selectable="selectable"
      :can-save="canSave"
      :submitting="!!submitting"
      @toggle="toggle"
      @batch="applyBatch"
      @undo="undoBatch"
    />
    <div v-else class="grid flex-1 place-items-center">
      <Spin v-if="loading" />
      <Button
        v-else-if="failed"
        type="link"
        @click="code ? loadSysRoleAuthTree(code) : initSysRoleAuth()"
      >
        {{ $t('common.message.retryHint') }}
      </Button>
      <Empty v-else :description="$t('common.message.noItems')" />
    </div>
    <template #prepend-footer>
      <div
        v-if="tree"
        class="me-auto flex flex-wrap items-center gap-x-4 gap-y-2 text-sm tabular-nums max-sm:basis-full"
      >
        <strong>{{
          $t('admin.sysRoleAuth.selected', { count: selection.size })
        }}</strong>
        <template v-if="canSave">
          <button
            type="button"
            class="text-green-700 enabled:hover:underline dark:text-green-400"
            :disabled="submitting || changes.count === 0"
            :title="$t('admin.sysRoleAuth.reviewChanges')"
            @click="showChanges"
          >
            {{ $t('admin.sysRoleAuth.added', { count: changes.added }) }}
          </button>
          <button
            type="button"
            class="text-destructive enabled:hover:underline"
            :disabled="submitting || changes.count === 0"
            :title="$t('admin.sysRoleAuth.reviewChanges')"
            @click="showChanges"
          >
            {{ $t('admin.sysRoleAuth.removed', { count: changes.removed }) }}
          </button>
        </template>
      </div>
    </template>
    <template #append-footer>
      <Button
        v-if="canSave && tree"
        type="primary"
        :disabled="loading || changes.count === 0"
        :loading="submitting"
        @click="drawer.onConfirm()"
      >
        {{ $t('common.action.save') }}
      </Button>
    </template>
  </Drawer>
</template>
