<script setup lang="ts">
import type {
  ImportResult,
  ResourceImport,
  ResourceTreeCode,
} from '#/api/rights/sys-res/model';

import { computed, onMounted, ref, shallowRef, watch } from 'vue';

import { useVbenModal, VbenCheckbox } from '@vben/common-ui';
import { ArrowUpToLine } from '@vben/icons';

import { JoeDictTag } from '@joeable/ui';
import { Alert, Button, Segmented, Select, Tag, Upload } from 'antdv-next';

import { useVbenForm } from '#/adapter/form';
import { useVbenVxeGrid } from '#/adapter/vxe-table';
import { SysDictCode } from '#/api/basedata/sys-dict/model';
import { importSysRes } from '#/api/rights/sys-res';
import { ImportAction } from '#/api/rights/sys-res/model';
import { $t } from '#/locales';

import { prepareSysResIcons } from '../utils/tree-util';

const props = defineProps<{ treeCode: ResourceTreeCode; treeLabel: string }>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const definitions = import.meta.glob<ResourceImport>(
  '../../../../resources/**/*.json',
  { eager: true, import: 'default' },
);
const builtInLabels: Record<string, string> = {
  'basedata.json': $t('admin.sysRes.importGroups.baseData'),
  'logging.json': $t('admin.sysRes.importGroups.logging'),
  'rights.json': $t('admin.sysRes.importGroups.rights'),
};
const configs = Object.entries(definitions)
  .filter(([, data]) => data?.treeCode === props.treeCode)
  .map(([value, data]) => {
    const filename = value.slice(value.lastIndexOf('/') + 1);
    const first = data.children?.[0] as
      | undefined
      | { sortNo?: number; sysResName: string };
    return {
      value,
      label: builtInLabels[filename] || first?.sysResName || filename,
      sortNo: first?.sortNo ?? Number.MAX_SAFE_INTEGER,
    };
  })
  .toSorted((a, b) => a.sortNo - b.sortNo);
const local = ref(configs.length > 0 ? 0 : 1);
const configPaths = configs.map(({ value }) => value);
const choices = ref([...configPaths]);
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
watch(choices, () => {
  errorMessage.value = '';
});

const [Form] = useVbenForm({
  wrapperClass: 'grid-cols-1',
  schema: [
    {
      fieldName: 'source',
      label: $t('admin.sysRes.source'),
      component: 'RadioGroup',
    },
    {
      fieldName: 'configuration',
      label: $t('admin.sysRes.config'),
      component: 'Select',
    },
  ],
});

function chooseFile(selected: File) {
  file.value = selected;
  errorMessage.value = '';
  return false;
}

type ResultRow = Omit<ImportResult['items'][number], 'action'> & {
  action: ImportResult['items'][number]['action'] | null;
};
const rows = computed<ResultRow[]>(() => {
  const items = result.value?.items ?? [];
  if (conflictOnly.value) return items;
  return [
    ...items,
    ...otherPaths.value.map((path) => ({
      path,
      sysResType: null,
      action: null,
      message: null,
    })),
  ];
});
const [ResultGrid, resultGrid] = useVbenVxeGrid<ResultRow>({
  gridClass: 'p-0',
  gridOptions: {
    height: 'auto',
    border: true,
    showOverflow: false,
    pagerConfig: { enabled: false },
    columns: [
      {
        field: 'path',
        title: $t('admin.sysRes.importPath'),
        align: 'left',
        minWidth: 218,
      },
      {
        field: 'sysResType',
        title: $t('admin.sysRes.type'),
        width: 116,
        slots: { default: 'type' },
      },
      {
        field: 'action',
        title: $t('admin.sysRes.result'),
        width: 114,
        slots: { default: 'action' },
      },
      {
        field: 'message',
        title: $t('admin.sysRes.reason'),
        align: 'left',
        minWidth: 194,
        slots: { default: 'reason' },
      },
    ],
  },
});
watch(rows, (data) => resultGrid.setGridOptions({ data }));

function isValidConfiguration(data: unknown): data is ResourceImport {
  return (
    data !== null &&
    typeof data === 'object' &&
    'treeCode' in data &&
    data.treeCode === props.treeCode &&
    'children' in data &&
    Array.isArray(data.children) &&
    data.children.length > 0
  );
}

async function readConfiguration() {
  if (!local.value) {
    // 按选项顺序拼接根节点，保留各配置内部层级和跨配置冲突。
    const selected = configPaths
      .filter((path) => choices.value.includes(path))
      .map((path) => definitions[path]);
    if (
      selected.length === 0 ||
      selected.length !== choices.value.length ||
      !selected.every((data) => isValidConfiguration(data))
    ) {
      return undefined;
    }
    return {
      treeCode: props.treeCode,
      children: structuredClone(selected.flatMap((data) => data.children)),
    };
  }

  const selected = file.value;
  if (
    !selected ||
    !/\.json$/i.test(selected.name) ||
    selected.size > 2 * 1024 * 1024
  ) {
    return undefined;
  }
  try {
    const data: unknown = JSON.parse(await selected.text());
    return isValidConfiguration(data) ? data : undefined;
  } catch {
    return undefined;
  }
}

const [Dialog, modal] = useVbenModal({
  class: 'w-full sm:w-[820px]',
  title: $t('admin.sysRes.importTitle'),
  confirmText: $t('admin.sysRes.confirmImport'),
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
      if (!body) {
        errorMessage.value = local.value
          ? $t('admin.sysRes.invalidImport')
          : $t('admin.sysRes.invalidBuiltIn');
        return;
      }

      const invalidPath = prepareSysResIcons(body.children);
      if (invalidPath !== undefined) {
        errorMessage.value = $t('admin.sysRes.invalidImportIcon', {
          path: invalidPath,
        });
        return;
      }

      const data = await importSysRes(body, (conflict) => {
        otherPaths.value = otherSubmittedPaths(body.children, conflict.items);
        showResult(conflict);
      });
      if (!data) {
        errorMessage.value = $t('admin.sysRes.importUnconfirmed');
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
        errorMessage.value = $t('admin.sysRes.importUnconfirmed');
      }
    } finally {
      modal.unlock();
    }
  },
});

function showResult(data: ImportResult) {
  result.value = data;
  modal.setState({
    title: $t('admin.sysRes.importResult'),
    cancelText: $t('common.action.close'),
    showConfirmButton: false,
  });
}

onMounted(() => modal.open());
</script>
<template>
  <Dialog :confirm-disabled="local ? !file : choices.length === 0">
    <div class="space-y-4 p-2">
      <div class="flex items-center gap-3 text-sm">
        <span class="text-muted-foreground">{{
          $t('admin.sysRes.targetTree')
        }}</span>
        <Tag color="blue">{{ treeLabel }}</Tag>
      </div>
      <template v-if="!result">
        <Form>
          <template #source>
            <Segmented
              v-model:value="local"
              @change="
                file = undefined;
                errorMessage = '';
              "
              :options="[
                {
                  label: $t('admin.sysRes.builtInConfig'),
                  value: 0,
                  disabled: configs.length === 0,
                },
                { label: $t('admin.sysRes.local'), value: 1 },
              ]"
            />
          </template>
          <template #configuration>
            <Select
              v-if="!local"
              v-model:value="choices"
              class="w-full min-w-0"
              mode="multiple"
              :placeholder="$t('admin.sysRes.selectConfigs')"
              :show-search="{ optionFilterProp: 'label' }"
              :options="configs"
            >
              <template #popupRender="menu">
                <div
                  class="mb-1 flex items-center justify-between border-b pb-1"
                  @mousedown.prevent
                >
                  <Button
                    type="link"
                    size="small"
                    :disabled="choices.length === configPaths.length"
                    @click="choices = [...configPaths]"
                  >
                    {{ $t('admin.sysRes.selectAllConfigs') }}
                  </Button>
                  <Button
                    type="link"
                    size="small"
                    :disabled="choices.length === 0"
                    @click="choices = []"
                  >
                    {{ $t('common.action.clear') }}
                  </Button>
                </div>
                <component :is="menu" />
              </template>
            </Select>
            <div v-else class="w-full min-w-0">
              <Upload
                accept=".json,application/json"
                :before-upload="chooseFile"
                :max-count="1"
                @remove="
                  file = undefined;
                  errorMessage = '';
                "
              >
                <Button>
                  <template #icon><ArrowUpToLine class="size-4" /></template>
                  {{ $t('admin.sysRes.chooseFile') }}
                </Button>
              </Upload>
              <p class="mt-2 text-muted-foreground text-xs">
                {{ $t('admin.sysRes.jsonFile') }}
              </p>
            </div>
          </template>
        </Form>
        <p class="text-muted-foreground text-sm">
          {{
            local ? $t('admin.sysRes.importRule') : $t('admin.sysRes.batchRule')
          }}
        </p>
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
          :title="$t('admin.sysRes.importConflict')"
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
            {{ $t('admin.sysRes.conflictsOnly') }}
          </VbenCheckbox>
        </div>
        <div class="h-[min(48vh,460px)] min-w-0">
          <ResultGrid>
            <template #type="{ row }">
              <JoeDictTag
                :dict-code="SysDictCode.SYS_RES_TYPE"
                :code="row.sysResType"
              />
            </template>
            <template #action="{ row }">
              <JoeDictTag
                v-if="row.action"
                :dict-code="SysDictCode.SYS_RES_IMPORT_ACTION"
                :code="row.action"
              />
              <span v-else class="text-muted-foreground">{{
                $t('admin.sysRes.notImported')
              }}</span>
            </template>
            <template #reason="{ row }">
              <span
                v-if="row.message"
                class="whitespace-normal break-all"
                :class="
                  row.action === ImportAction.CONFLICT
                    ? 'text-destructive'
                    : 'text-muted-foreground'
                "
              >
                {{ row.message }}
              </span>
            </template>
          </ResultGrid>
        </div>
      </div>
    </div>
  </Dialog>
</template>
