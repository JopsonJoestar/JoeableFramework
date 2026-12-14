<script setup lang="ts">
import type { ResourceTreeCode } from '#/api/rights/sys-res/model';
import type { SysRoleAuthTree } from '#/api/rights/sys-role-auth/model';
import type { SysRoleRow } from '#/api/rights/sys-role/model';

import { computed, onMounted, ref, shallowRef } from 'vue';

import { useVbenDrawer, VbenCheckbox } from '@vben/common-ui';

import {
  Button,
  Checkbox,
  Empty,
  message,
  Modal,
  Segmented,
  Spin,
  Tag,
} from 'antdv-next';

import { ResourceType } from '#/api/rights/sys-res/model';
import {
  getSysRoleAuthTree,
  saveSysRoleAuth,
} from '#/api/rights/sys-role-auth';
import { useSysResTrees } from '#/hooks/use-sys-res-trees';
import { useSysRights } from '#/hooks/use-sys-rights';
import { $t } from '#/locales';

import { buildSysRoleAuthGroups } from '../utils/tree-util';

const props = defineProps<{ role: SysRoleRow }>();
const emit = defineEmits<{ closed: [] }>();
const { hasPermission } = useSysRights();
const canSave = computed(() => hasPermission('Admin:Rights:SysRoleAuth:Save'));
const tree = shallowRef<SysRoleAuthTree>();
const selection = ref(new Set<string>());
const code = ref<ResourceTreeCode>();
const loading = ref(false);
const { treeOptions, defaultTreeOption, loadTreeOptions } = useSysResTrees();
const changedOnly = ref(false);
const failed = ref(false);
const original = computed(() => new Set(tree.value?.grantedIds));
const selectable = computed(() => new Set(tree.value?.selectableIds));
const changes = computed(() => {
  const added = [...selection.value].filter((id) => !original.value.has(id));
  const removed = [...original.value].filter((id) => !selection.value.has(id));
  return {
    added: added.length,
    removed: removed.length,
    ids: new Set([...added, ...removed]),
  };
});
const groups = computed(() =>
  buildSysRoleAuthGroups(
    tree.value?.children ?? [],
    selection.value,
    changedOnly.value ? changes.value.ids : undefined,
  ),
);
function disabled(id: string) {
  return (
    !canSave.value || !(selectable.value.has(id) || original.value.has(id))
  );
}
function select(id: string) {
  if (selection.value.has(id)) selection.value.delete(id);
  else selection.value.add(id);
}
async function loadSysRoleAuthTree(value: ResourceTreeCode) {
  loading.value = true;
  drawer.setState({ showConfirmButton: false });
  tree.value = undefined;
  changedOnly.value = false;
  failed.value = false;
  selection.value = new Set();
  code.value = value;
  try {
    const result = await getSysRoleAuthTree(props.role.sysRoleId, value);
    tree.value = result;
    selection.value = new Set(result.grantedIds);
    drawer.setState({ showConfirmButton: canSave.value });
  } catch {
    failed.value = true;
  } finally {
    loading.value = false;
  }
}
function switchTree(value: number | string) {
  if (
    typeof value !== 'string' ||
    value === code.value ||
    !treeOptions.value.some((option) => option.value === value)
  )
    return;
  if (changes.value.ids.size > 0) {
    Modal.confirm({
      title: $t('rights.changeTree'),
      onOk: () => loadSysRoleAuthTree(value),
    });
  } else loadSysRoleAuthTree(value);
}
const [Drawer, drawer] = useVbenDrawer({
  title: `${$t('rights.auth')} · ${props.role.sysRoleName}`,
  class: 'w-full sm:w-[660px]',
  contentClass: 'p-5',
  showConfirmButton: false,
  confirmText: $t('resource.save'),
  onClosed: () => emit('closed'),
  async onConfirm() {
    if (!tree.value || !code.value || loading.value || !canSave.value) return;
    drawer.lock();
    try {
      await saveSysRoleAuth(props.role.sysRoleId, code.value, [
        ...selection.value,
      ]);
      message.success($t('resource.saved'));
      await drawer.close();
    } catch {
      drawer.unlock();
    }
  },
});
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
    <div class="flex flex-wrap items-center justify-between gap-2">
      <span class="font-mono text-sm text-muted-foreground">{{
        role.sysRoleCode
      }}</span>
      <Segmented
        v-if="code"
        :value="code"
        :options="treeOptions"
        :disabled="loading"
        @change="switchTree"
      />
    </div>
    <p class="my-3 text-sm text-muted-foreground">
      {{ $t('rights.authHint') }}
    </p>
    <div
      v-if="tree"
      class="bg-muted/50 mb-3 flex flex-wrap items-center gap-3 rounded-md px-3 py-2 text-sm tabular-nums"
    >
      <strong>{{ $t('business.selected', { count: selection.size }) }}</strong>
      <span class="text-green-700 dark:text-green-400">{{
        $t('business.added', { count: changes.added })
      }}</span>
      <span class="text-destructive">{{
        $t('business.removed', { count: changes.removed })
      }}</span>
      <VbenCheckbox v-model="changedOnly" class="ms-auto">
        {{ $t('business.changedOnly') }}
      </VbenCheckbox>
    </div>
    <Spin :spinning="loading">
      <div v-if="tree && groups.length" class="divide-y rounded-lg border">
        <div
          v-for="{ node, depth, buttons, selectedButtons } in groups"
          :key="node.sysResId"
          class="px-4 py-3"
          :class="{
            'bg-muted/50 font-semibold':
              node.sysResType === ResourceType.FOLDER,
          }"
        >
          <div :style="{ paddingLeft: `${Math.min(4, depth) * 12}px` }">
            <span v-if="node.sysResType === ResourceType.FOLDER">{{
              node.sysResName
            }}</span>
            <template v-else>
              <Checkbox
                :checked="selection.has(node.sysResId)"
                :disabled="disabled(node.sysResId)"
                @change="select(node.sysResId)"
              >
                <span class="font-medium">{{ node.sysResName }}</span>
              </Checkbox>
              <Tag
                v-if="
                  original.has(node.sysResId) && !selectable.has(node.sysResId)
                "
              >
                {{ $t('resource.disabled') }}
              </Tag>
              <Tag
                v-if="changes.ids.has(node.sysResId)"
                :color="selection.has(node.sysResId) ? 'green' : 'red'"
              >
                {{
                  $t(
                    selection.has(node.sysResId)
                      ? 'business.grant'
                      : 'business.revoke',
                  )
                }}
              </Tag>
              <span
                v-if="node.children.length"
                class="ml-2 text-xs text-muted-foreground"
              >
                {{ $t('business.buttons') }} {{ selectedButtons }} /
                {{ node.children.length }}
              </span>
              <div
                v-if="buttons.length"
                class="mt-3 grid grid-cols-2 gap-3 pl-6 sm:grid-cols-3"
              >
                <Checkbox
                  v-for="btn in buttons"
                  :key="btn.sysResId"
                  :checked="selection.has(btn.sysResId)"
                  :disabled="disabled(btn.sysResId)"
                  :title="btn.permission || ''"
                  @change="select(btn.sysResId)"
                >
                  {{ btn.sysResName
                  }}<span
                    v-if="changes.ids.has(btn.sysResId)"
                    :class="
                      selection.has(btn.sysResId)
                        ? 'text-green-600'
                        : 'text-destructive'
                    "
                    class="ml-1 text-xs"
                  >
                    {{
                      $t(
                        selection.has(btn.sysResId)
                          ? 'business.grant'
                          : 'business.revoke',
                      )
                    }}
                  </span>
                  <span
                    v-if="!selectable.has(btn.sysResId)"
                    class="text-xs text-muted-foreground"
                  >
                    ({{ $t('resource.disabled') }})
                  </span>
                </Checkbox>
              </div>
            </template>
          </div>
        </div>
      </div>
      <Button
        v-else-if="failed"
        type="link"
        @click="code ? loadSysRoleAuthTree(code) : initSysRoleAuth()"
      >
        {{ $t('business.retry') }}
      </Button>
      <Empty
        v-else-if="!loading"
        :description="$t(changedOnly ? 'business.unchanged' : 'rights.noItems')"
      />
    </Spin>
  </Drawer>
</template>
