<script setup lang="ts">
import type {
  ImportResult,
  ResourceImport,
  ResourceTreeCode,
} from '#/api/rights/sys-res/model';

import { onMounted, ref, shallowRef } from 'vue';

import { useVbenModal, VbenCheckbox } from '@vben/common-ui';

import { JoeDictTag } from '@joeable/ui';
import { Alert, Segmented, Select, Tag } from 'antdv-next';

import { SysDictCode } from '#/api/basedata/sys-dict/model';
import { importSysRes } from '#/api/rights/sys-res';
import { ImportAction } from '#/api/rights/sys-res/model';
import { $t } from '#/locales';

const props = defineProps<{ treeCode: ResourceTreeCode; treeLabel: string }>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const definitions = import.meta.glob<ResourceImport>(
  '../../../../resources/**/*.json',
  { eager: true, import: 'default' },
);
const configs = Object.entries(definitions)
  .filter(([, data]) => data.treeCode === props.treeCode)
  .map(([value, data]) => ({
    value,
    label: value.endsWith('/rights.json')
      ? $t('rights.rights')
      : (data.children.length > 0 &&
          (data.children[0] as { sysResName: string }).sysResName) ||
        value.split('/').pop(),
  }));
const local = ref(configs.length > 0 ? 0 : 1);
const choice = ref(configs[0]?.value);
const file = shallowRef<File>();
const result = shallowRef<ImportResult>();
const conflictOnly = ref(true);
const otherPaths = shallowRef<string[]>([]);

// 校验失败时服务端仅返回冲突。其余路径从已提交配置中读取，不推断新增或跳过结果。
function otherSubmittedPaths(
  nodes: unknown[],
  conflicts: ImportResult['items'],
) {
  const paths: string[] = [];
  const excluded = new Set(conflicts.map((item) => item.path));
  function visit(children: unknown[], parent: string) {
    for (const item of children) {
      if (
        !item ||
        typeof item !== 'object' ||
        !('sysResName' in item) ||
        typeof item.sysResName !== 'string'
      )
        continue;
      const path = parent ? `${parent} / ${item.sysResName}` : item.sysResName;
      if (!excluded.has(path)) paths.push(path);
      if ('children' in item && Array.isArray(item.children))
        visit(item.children, path);
    }
  }
  visit(nodes, '');
  return paths;
}

const errorMessage = ref('');

async function readConfiguration() {
  if (!local.value) return choice.value && definitions[choice.value];
  const selected = file.value;
  if (
    !selected ||
    !/\.json$/i.test(selected.name) ||
    selected.size > 2 * 1024 * 1024
  ) {
    return;
  }
  try {
    return JSON.parse(await selected.text()) as ResourceImport;
  } catch {
    return undefined;
  }
}

const [Dialog, modal] = useVbenModal({
  class: 'w-full sm:w-[740px]',
  title: $t('rights.importTitle'),
  confirmText: $t('rights.confirmImport'),
  onClosed() {
    if (result.value?.conflicts === 0) emit('saved');
    emit('closed');
  },
  async onConfirm() {
    if (modal.store.state.submitting || result.value) return;
    modal.lock();
    errorMessage.value = '';
    try {
      const body = await readConfiguration();
      if (
        !body ||
        body.treeCode !== props.treeCode ||
        !Array.isArray(body.children) ||
        body.children.length === 0
      ) {
        errorMessage.value = $t('rights.invalid');
        return;
      }

      const data = await importSysRes(body, (conflict) => {
        otherPaths.value = otherSubmittedPaths(body.children, conflict.items);
        showResult(conflict);
      });
      if (!data) {
        errorMessage.value = $t('rights.importUnconfirmed');
        return;
      }
      showResult(data);
    } catch (error) {
      // 业务及 HTTP 错误由请求层处理，连接中断时无法确认服务端是否已提交。
      if (
        error instanceof Error &&
        error.name !== 'AbortError' &&
        !('response' in error && error.response)
      ) {
        errorMessage.value = $t('rights.importUnconfirmed');
      }
    } finally {
      modal.unlock();
    }
  },
});

function showResult(data: ImportResult) {
  result.value = data;
  modal.setState({
    title: $t('rights.importResult'),
    cancelText: $t('rights.close'),
    showConfirmButton: false,
  });
}

onMounted(() => modal.open());
</script>
<template>
  <Dialog :confirm-disabled="local ? !file : !choice">
    <div class="space-y-4 p-2">
      <div class="flex items-center gap-3 text-sm">
        <span class="text-muted-foreground">{{
          $t('business.targetTree')
        }}</span>
        <Tag color="blue">{{ treeLabel }}</Tag>
      </div>
      <template v-if="!result">
        <div class="flex flex-wrap items-center gap-3">
          <span class="text-muted-foreground text-sm">{{
            $t('business.source')
          }}</span>
          <Segmented
            v-model:value="local"
            @change="
              file = undefined;
              errorMessage = '';
            "
            :options="[
              {
                label: $t('rights.builtin'),
                value: 0,
                disabled: configs.length === 0,
              },
              { label: $t('rights.local'), value: 1 },
            ]"
          />
          <Select
            v-if="!local"
            v-model:value="choice"
            @change="errorMessage = ''"
            class="min-w-44 flex-1"
            :options="configs"
          />
          <input
            v-else
            type="file"
            class="min-w-0 flex-1"
            accept=".json,application/json"
            @change="
              file = ($event.target as HTMLInputElement).files?.[0];
              errorMessage = '';
            "
          />
        </div>
        <p v-if="local" class="text-muted-foreground text-sm">
          {{ $t('business.jsonFile') }}
        </p>
        <p class="text-muted-foreground text-sm">{{ $t('rights.rule') }}</p>
        <Alert
          v-if="errorMessage"
          type="error"
          show-icon
          :title="errorMessage"
        />
      </template>
      <div v-else class="space-y-3">
        <Alert
          v-if="result.conflicts"
          type="error"
          show-icon
          :title="$t('rights.importConflict')"
        />
        <div class="flex flex-wrap gap-2 font-medium">
          <JoeDictTag
            :dict-code="SysDictCode.SYS_RES_IMPORT_ACTION"
            :code="ImportAction.CREATE"
          >
            <span class="ms-1">{{ result.created }}</span>
          </JoeDictTag>
          <JoeDictTag
            :dict-code="SysDictCode.SYS_RES_IMPORT_ACTION"
            :code="ImportAction.SKIP"
          >
            <span class="ms-1">{{ result.skipped }}</span>
          </JoeDictTag>
          <JoeDictTag
            :dict-code="SysDictCode.SYS_RES_IMPORT_ACTION"
            :code="ImportAction.CONFLICT"
          >
            <span class="ms-1">{{ result.conflicts }}</span>
          </JoeDictTag>
          <VbenCheckbox
            v-if="otherPaths.length > 0"
            v-model="conflictOnly"
            class="ms-auto"
          >
            {{ $t('business.conflictsOnly') }}
          </VbenCheckbox>
        </div>
        <div class="max-h-[48vh] overflow-auto rounded-md border">
          <div
            v-for="(item, i) in result.items"
            :key="i"
            class="flex items-start gap-2 border-b px-3 py-2 last:border-b-0"
          >
            <JoeDictTag
              :dict-code="SysDictCode.SYS_RES_TYPE"
              :code="item.sysResType"
            />
            <div class="min-w-0 flex-1 break-words">
              {{ item.path }}
              <p
                v-if="item.message"
                :class="
                  item.action === ImportAction.CONFLICT
                    ? 'text-destructive'
                    : 'text-muted-foreground'
                "
                class="mt-1 text-xs"
              >
                {{ item.message }}
              </p>
            </div>
            <JoeDictTag
              :dict-code="SysDictCode.SYS_RES_IMPORT_ACTION"
              :code="item.action"
            />
          </div>
          <div
            v-if="!conflictOnly && otherPaths.length"
            class="bg-muted/40 px-3 py-2 text-sm"
          >
            <strong>{{ $t('business.notWritten') }}</strong>
            <ul class="text-muted-foreground mt-1 space-y-1 break-words">
              <li v-for="(path, index) in otherPaths" :key="index">
                {{ path }}
              </li>
            </ul>
          </div>
        </div>
      </div>
    </div>
  </Dialog>
</template>
