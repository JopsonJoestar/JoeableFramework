<script setup lang="ts">
import type { ResourceTreeCode, SysResNode } from '#/api/rights/sys-res/model';
import type { SysRoleAuthTree } from '#/api/rights/sys-role-auth/model';
import type { SysRoleRow } from '#/api/rights/sys-role/model';

import { computed, onMounted, ref, shallowRef } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import {
  Checkbox,
  Empty,
  message,
  Modal,
  Segmented,
  Spin,
  Tag,
} from 'antdv-next';

import { useRightsAccess } from '#/adapter/rights';
import { ResourceType } from '#/api/rights/sys-res/model';
import { getGrantTree, saveGrants } from '#/api/rights/sys-role-auth';
import { $t } from '#/locales';

import { loadResourceTrees } from '../../resource-trees';

const props = defineProps<{ role: SysRoleRow }>();
const emit = defineEmits<{ closed: [] }>();
const { hasPermission } = useRightsAccess();
const canSave = computed(() => hasPermission('Admin:Rights:SysRoleAuth:Save'));
const tree = shallowRef<SysRoleAuthTree>();
const selection = ref(new Set<string>());
const code = ref<ResourceTreeCode>();
const loading = ref(false);
const types = shallowRef<Awaited<ReturnType<typeof loadResourceTrees>>>([]);
const groups = computed(() => {
  const result: { node: SysResNode; depth: number }[] = [];
  function visit(nodes: SysResNode[], depth: number) {
    for (const node of nodes) {
      if (node.sysResType === ResourceType.BUTTON) continue;
      result.push({ node, depth });
      visit(node.children, depth + 1);
    }
  }
  visit(tree.value?.children ?? [], 0);
  return result;
});
function select(id: string) {
  if (selection.value.has(id)) selection.value.delete(id);
  else selection.value.add(id);
}
async function load(value: ResourceTreeCode) {
  loading.value = true;
  drawer.setState({ showConfirmButton: false });
  tree.value = undefined;
  code.value = value;
  try {
    const result = await getGrantTree(props.role.sysRoleId, value);
    tree.value = result;
    selection.value = new Set(result.grantedIds);
    drawer.setState({ showConfirmButton: canSave.value });
  } finally {
    loading.value = false;
  }
}
function switchTree(value: number | string) {
  if (
    typeof value !== 'string' ||
    value === code.value ||
    !types.value.some((option) => option.value === value)
  )
    return;
  const ids = tree.value?.grantedIds ?? [];
  if (
    ids.length !== selection.value.size ||
    ids.some((id) => !selection.value.has(id))
  ) {
    Modal.confirm({ title: $t('rights.changeTree'), onOk: () => load(value) });
  } else load(value);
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
      await saveGrants(props.role.sysRoleId, code.value, [...selection.value]);
      message.success($t('resource.saved'));
      await drawer.close();
    } catch {
      drawer.unlock();
    }
  },
});
onMounted(async () => {
  drawer.open();
  loading.value = true;
  try {
    types.value = await loadResourceTrees();
    const initial =
      types.value.find((option) => option.website) ?? types.value[0];
    if (initial) await load(initial.value);
  } finally {
    loading.value = false;
  }
});
</script>
<template>
  <Drawer>
    <Segmented
      v-if="code"
      :value="code"
      :options="types"
      :disabled="loading"
      @change="switchTree"
    />
    <p class="my-4 text-sm text-muted-foreground">
      {{ $t('rights.authHint') }}
    </p>
    <Spin :spinning="loading">
      <div v-if="tree && groups.length" class="divide-y rounded-lg border">
        <div
          v-for="{ node, depth } in groups"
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
                :disabled="
                  !canSave ||
                  (!tree.selectableIds.includes(node.sysResId) &&
                    !tree.grantedIds.includes(node.sysResId))
                "
                @change="select(node.sysResId)"
              >
                <span class="font-medium">{{ node.sysResName }}</span>
              </Checkbox>
              <Tag
                v-if="
                  tree.grantedIds.includes(node.sysResId) &&
                  !tree.selectableIds.includes(node.sysResId)
                "
              >
                {{ $t('resource.disabled') }}
              </Tag>
              <div class="mt-3 grid grid-cols-2 gap-3 pl-6 sm:grid-cols-3">
                <Checkbox
                  v-for="btn in node.children"
                  :key="btn.sysResId"
                  :checked="selection.has(btn.sysResId)"
                  :disabled="!canSave"
                  :title="btn.permission || ''"
                  @change="select(btn.sysResId)"
                >
                  {{ btn.sysResName }}
                  <span
                    v-if="!tree.selectableIds.includes(btn.sysResId)"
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
      <Empty v-else-if="!loading" :description="$t('rights.noItems')" />
    </Spin>
  </Drawer>
</template>
