<script setup lang="ts">
import type {
  ImportResult,
  ResourceImport,
  ResourceTreeCode,
} from '#/api/rights/sys-res/model';

import { onMounted, ref, shallowRef } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { Alert, Segmented, Select, Tag } from 'antdv-next';

import { importResources } from '#/api/rights/sys-res';
import { ImportAction } from '#/api/rights/sys-res/model';
import { $t } from '#/locales';

const props = defineProps<{ treeCode: ResourceTreeCode; treeLabel: string }>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const definitions = import.meta.glob<ResourceImport>(
  '../../../resources/**/*.json',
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

      const { code, data, message } = await importResources(body);
      if (!data || (code !== 0 && code !== 3002)) {
        errorMessage.value = message || $t('rights.importUnconfirmed');
        return;
      }
      result.value = data;
      modal.setState({
        title: $t('rights.importResult'),
        cancelText: $t('rights.close'),
        showConfirmButton: false,
      });
    } catch (error) {
      // HTTP 错误由请求层处理，连接中断时无法确认服务端是否已提交。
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

onMounted(() => modal.open());
</script>
<template>
  <Dialog :confirm-disabled="local ? !file : !choice">
    <div class="space-y-4 p-2">
      <template v-if="!result">
        <div class="flex flex-wrap items-center gap-3">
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
          <Tag color="blue">{{ treeLabel }}</Tag>
        </div>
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
          <Tag color="green">
            {{ $t('rights.CREATE') }} {{ result.created }}
          </Tag>
          <Tag>{{ $t('rights.SKIP') }} {{ result.skipped }}</Tag>
          <Tag color="red">
            {{ $t('rights.CONFLICT') }} {{ result.conflicts }}
          </Tag>
        </div>
        <div class="max-h-[48vh] overflow-auto rounded-md border">
          <div
            v-for="(item, i) in result.items"
            :key="i"
            class="flex items-start gap-2 border-b px-3 py-2 last:border-b-0"
          >
            <Tag>
              {{ item.sysResType ? $t(`resource.${item.sysResType}`) : '—' }}
            </Tag>
            <div class="min-w-0 flex-1 break-words">
              {{ item.path }}
              <p v-if="item.message" class="text-xs text-amber-600">
                {{ item.message }}
              </p>
            </div>
            <Tag
              :color="
                item.action === ImportAction.CREATE
                  ? 'green'
                  : item.action === ImportAction.CONFLICT
                    ? 'red'
                    : undefined
              "
            >
              {{ $t(`rights.${item.action}`) }}
            </Tag>
          </div>
        </div>
      </div>
    </div>
  </Dialog>
</template>
