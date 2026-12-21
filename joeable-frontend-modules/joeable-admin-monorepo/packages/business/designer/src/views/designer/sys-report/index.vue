<script setup lang="ts">
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';

import type {
  ReportDefinition,
  ReportPackageInspection,
  ReportRow,
} from '../../../api/designer/sys-report/model';

import {
  computed,
  defineAsyncComponent,
  nextTick,
  onBeforeUnmount,
  ref,
  watch,
} from 'vue';

import { Page, useVbenModal } from '@vben/common-ui';
import { IconifyIcon } from '@vben/icons';
import { useUserStore } from '@vben/stores';
import { downloadFileFromBlob } from '@vben/utils';

import { useVbenForm, z } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { JoeTableAction } from '@joeable/ui';
import { Button, Dropdown, message, Modal, Tag } from 'antdv-next';

import {
  doCopy,
  doDelete,
  doExportPackage,
  doGetById,
  doImage,
  doImportPackage,
  doInspectPackage,
  doPage,
  doSave,
  doSetState,
} from '../../../api/designer/sys-report';
import { extractRequestErrorMessage } from '../../../api/designer/sys-report/sys-report-error';
import Preview from './components/sys-report-preview.vue';
import StandardTemplateImport from './components/sys-report-standard-template-import.vue';
import { newReport } from './engine/model';

defineOptions({ name: 'SysReportManage' });
const Editor = defineAsyncComponent(
  () => import('./components/sys-report-editor.vue'),
);
const { hasPermission: hasAccessByCodes } = useSysRights();
const userStore = useUserStore();
const loadingImages = new Set<string>();
const needsQuery = ref(false);
let previousRow: string | undefined;
async function returnToList() {
  editing.value = undefined;
  previewing.value = undefined;
  await nextTick();
  if (needsQuery.value) {
    needsQuery.value = false;
    await gridApi.query();
  }
  if (previousRow) {
    const row = gridApi.grid.getRowById(previousRow);
    if (row) {
      await gridApi.grid.scrollToRow(row);
      await gridApi.grid.setCurrentRow(row);
    }
  }
  previousRow = undefined;
}
async function copyCode(code: string) {
  try {
    await navigator.clipboard.writeText(code);
    message.success($t('designer.copied'));
  } catch {
    message.warning($t('designer.clipboard'));
  }
}
const editing = ref<ReportDefinition>();
const previewing = ref<ReportDefinition>();
const opening = ref(false);
const standardImport = ref<InstanceType<typeof StandardTemplateImport>>();
async function importedStandard(definition: ReportDefinition) {
  await gridApi.query();
  if (!disposed) editing.value = definition;
}
const copySource = ref<ReportRow>();
const thumbnails = ref<Record<string, string>>({});
const thumbnailErrors = ref<Record<string, boolean>>({});
let disposed = false;
const { maxVisible, actionWidth } = useTableActions('resource');
const columns = computed<VxeTableGridOptions<ReportRow>['columns']>(() => [
  { type: 'seq', width: 56 },
  {
    field: 'reportName',
    title: $t('designer.template'),
    minWidth: 174,
    slots: { default: 'info' },
  },
  {
    field: 'reportCode',
    title: $t('designer.code'),
    minWidth: 196,
    slots: { default: 'code' },
  },
  { field: 'reportDesc', title: $t('designer.description'), minWidth: 144 },
  {
    field: 'disabled',
    title: $t('designer.state'),
    minWidth: 76,
    slots: { default: 'state' },
  },
  { field: 'version', title: $t('designer.version'), minWidth: 72 },
  { field: 'updateTime', title: $t('designer.updatedAt'), minWidth: 158 },
  {
    field: 'action',
    title: $t('designer.actions'),
    width: actionWidth.value,
    fixed: 'right',
    resizable: false,
    showOverflow: false,
    slots: { default: 'action' },
  },
]);
const gridOptions: VxeTableGridOptions<ReportRow> = {
  id: 'designer-sys-report-grid',
  height: 'auto',
  columns: columns.value,
  rowConfig: { keyField: 'sysReportId', isCurrent: true },
  toolbarConfig: { refresh: true, custom: true, zoom: true },
  proxyConfig: {
    ajax: {
      query: async ({ page }, values = {}) => {
        const result = await doPage({
          ...values,
          createTimeRange: undefined,
          createTimeBegin: values.createTimeRange?.[0],
          createTimeEnd: values.createTimeRange?.[1],
          page: page.currentPage,
          pageSize: page.pageSize,
        });
        const records = result.items ?? [];
        for (const row of records) {
          const fileId = row.thumbnailFileId;
          if (!fileId || thumbnails.value[fileId] || loadingImages.has(fileId))
            continue;
          loadingImages.add(fileId);
          void doImage(row.sysReportId, fileId)
            .then((blob) => {
              if (!disposed)
                thumbnails.value[fileId] = URL.createObjectURL(blob);
            })
            .catch(() => {
              thumbnailErrors.value[fileId] = true;
            })
            .finally(() => loadingImages.delete(fileId));
        }
        return result;
      },
    },
  },
};
const [Grid, gridApi] = useVbenVxeGrid({
  gridOptions,
  formOptions: {
    collapsed: true,
    collapsedRows: 1,
    schema: [
      {
        component: 'RangePicker',
        componentProps: { showTime: true, valueFormat: 'YYYY-MM-DD HH:mm:ss' },
        fieldName: 'createTimeRange',
        label: $t('designer.createdAt'),
      },
      {
        fieldName: 'reportCode',
        label: $t('designer.reportCode'),
        component: 'Input',
        componentProps: { allowClear: true, maxlength: 50 },
      },
      {
        fieldName: 'reportName',
        label: $t('designer.reportName'),
        component: 'Input',
        componentProps: { allowClear: true, maxlength: 100 },
      },
      {
        fieldName: 'disabled',
        label: $t('designer.state'),
        component: 'Select',
        componentProps: {
          allowClear: true,
          options: [
            { value: false, label: $t('designer.enabled') },
            { value: true, label: $t('designer.disabled') },
          ],
        },
      },
    ],
  },
});
watch(columns, (value) => gridApi.setGridOptions({ columns: value }));

async function open(row: ReportRow, mode: 'edit' | 'preview') {
  opening.value = true;
  try {
    const value = await doGetById(row.sysReportId);
    previousRow = row.sysReportId;
    if (mode === 'edit') editing.value = value;
    else previewing.value = value;
  } catch (error) {
    message.error(extractRequestErrorMessage(error, $t('designer.loadError')));
  } finally {
    opening.value = false;
  }
}
async function remove(row: ReportRow) {
  await doDelete(row.sysReportId, row.version);
  message.success($t('designer.deleted'));
  await gridApi.query();
}
async function state(row: ReportRow) {
  await doSetState(row.sysReportId, row.version, !row.disabled);
  await gridApi.query();
}
const [CopyForm, copyFormApi] = useVbenForm({
  wrapperClass: 'grid-cols-1',
  showDefaultActions: false,
  schema: [
    {
      fieldName: 'reportCode',
      label: $t('designer.newCode'),
      component: 'Input',
      rules: 'required',
      componentProps: { maxlength: 50 },
    },
    {
      fieldName: 'reportName',
      label: $t('designer.newName'),
      component: 'Input',
      rules: 'required',
      componentProps: { maxlength: 100 },
    },
  ],
});
const [CopyModal, copyModalApi] = useVbenModal({
  async onConfirm() {
    const validation = await copyFormApi.validate();
    if (!validation.valid || !copySource.value) return;
    copyModalApi.lock();
    try {
      const values = await copyFormApi.getValues<{
        reportCode: string;
        reportName: string;
      }>();
      const result = await doCopy(
        copySource.value.sysReportId,
        copySource.value.version,
        values.reportCode,
        values.reportName,
      );
      await copyModalApi.close();
      await gridApi.query();
      editing.value = result;
    } finally {
      copyModalApi.unlock();
    }
  },
});
async function copy(row: ReportRow) {
  copySource.value = row;
  await copyFormApi.setValues({
    reportCode: `${row.reportCode}_copy`,
    reportName: `${row.reportName} ${$t('designer.suffix')}`,
  });
  copyModalApi.open();
}
const packageFile = ref<File>();
const packageInput = ref<HTMLInputElement>();
const packageInfo = ref<ReportPackageInspection>();
const packageError = ref('');
const inspecting = ref(false);
const importing = ref(false);
let packageGeneration = 0;
const [PackageForm, packageFormApi] = useVbenForm({
  wrapperClass: 'grid-cols-1',
  showDefaultActions: false,
  submitOnEnter: false,
  schema: [
    {
      fieldName: 'file',
      label: $t('designer.packageFile'),
      component: 'Input',
    },
    {
      fieldName: 'identity',
      hideLabel: true,
      component: 'Input',
      wrapperClass: 'block w-full',
    },
    {
      fieldName: 'reportCode',
      label: $t('designer.newTemplateCode'),
      component: 'Input',
      rules: z
        .string()
        .max(50, $t('designer.codeMax'))
        .refine((value) => !!value.trim(), $t('designer.codeRequired')),
      componentProps: { maxlength: 50 },
    },
    {
      fieldName: 'reportName',
      label: $t('designer.newTemplateName'),
      component: 'Input',
      rules: z
        .string()
        .max(100, $t('designer.nameMax'))
        .refine((value) => !!value.trim(), $t('designer.nameRequired')),
      componentProps: { maxlength: 100 },
    },
  ],
});
const [PackageModal, packageModalApi] = useVbenModal({
  title: $t('designer.importZip'),
  onOpenChange(open) {
    if (!open) {
      packageGeneration++;
      if (packageInput.value) packageInput.value.value = '';
      packageFile.value = undefined;
      packageInfo.value = undefined;
      packageError.value = '';
      inspecting.value = false;
      void packageFormApi.resetForm();
    }
  },
  async onConfirm() {
    if (
      importing.value ||
      inspecting.value ||
      !packageFile.value ||
      !packageInfo.value
    )
      return;
    if (packageInfo.value.missingDependencies.length > 0) {
      message.error($t('designer.requireDeps'));
      return;
    }
    const file = packageFile.value;
    const generation = packageGeneration;
    importing.value = true;
    packageModalApi.lock();
    try {
      const { valid } = await packageFormApi.validate();
      if (!valid) return;
      const values = await packageFormApi.getValues<{
        reportCode: string;
        reportName: string;
      }>();
      if (generation !== packageGeneration || disposed) return;
      const result = await doImportPackage(
        file,
        values.reportCode,
        values.reportName,
      );
      if (generation !== packageGeneration || disposed) return;
      await packageModalApi.close();
      await gridApi.query();
      if (disposed) return;
      editing.value = result;
      message.success($t('designer.imported'));
    } finally {
      importing.value = false;
      packageModalApi.unlock();
    }
  },
});
async function inspectPackage(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  const generation = ++packageGeneration;
  packageFile.value = undefined;
  packageInfo.value = undefined;
  packageError.value = '';
  if (!file) return;
  if (
    !file.name.toLowerCase().endsWith('.zip') ||
    file.size > 30 * 1024 * 1024
  ) {
    packageError.value = $t('designer.zipLimit');
    input.value = '';
    return;
  }
  inspecting.value = true;
  try {
    const info = await doInspectPackage(file);
    if (generation !== packageGeneration || disposed) return;
    packageFile.value = file;
    packageInfo.value = info;
    await packageFormApi.setValues({
      reportCode: '',
      reportName: info.reportName,
    });
  } catch (error) {
    if (generation === packageGeneration) {
      packageError.value = extractRequestErrorMessage(
        error,
        $t('designer.zipFailed'),
      );
      input.value = '';
    }
  } finally {
    if (generation === packageGeneration) inspecting.value = false;
  }
}
async function exportPackage(row: ReportRow) {
  opening.value = true;
  try {
    downloadFileFromBlob({
      source: await doExportPackage(row.sysReportId),
      fileName: `${row.reportCode}.zip`,
    });
  } finally {
    opening.value = false;
  }
}
async function thumbnail(fileId: string) {
  if (!previewing.value) return;
  previewing.value = await doSave({
    ...previewing.value,
    thumbnailFileId: fileId,
  });
  await gridApi.query();
}
onBeforeUnmount(() => {
  disposed = true;
  packageGeneration++;
  Object.values(thumbnails.value).forEach((url) => URL.revokeObjectURL(url));
});
</script>
<template>
  <Page
    auto-content-height
    :content-class="
      editing
        ? 'flex h-full min-h-0 flex-col overflow-hidden p-0'
        : 'flex h-full min-h-0 flex-col'
    "
  >
    <Editor
      v-if="editing"
      :initial="editing"
      :user-id="userStore.userInfo?.userId"
      @close="returnToList"
      @saved="needsQuery = true"
    />
    <Preview
      v-else-if="previewing"
      :definition="previewing"
      @close="returnToList"
      @thumbnail="thumbnail"
    />
    <div v-show="!editing && !previewing" class="flex h-full min-h-0 flex-col">
      <Grid :table-title="$t('designer.title')">
        <template #toolbar-tools>
          <Button
            v-if="hasAccessByCodes(['Admin:Designer:SysReport:Create'])"
            type="primary"
            :disabled="opening"
            @click="editing = newReport()"
          >
            <template #icon>
              <IconifyIcon icon="lucide:plus" class="size-4" />
            </template>
            {{ $t('designer.new') }}
          </Button>
          <Dropdown
            v-if="hasAccessByCodes(['Admin:Designer:SysReport:Create'])"
            :trigger="['click']"
            :menu="{
              items: [
                { key: 'standard', label: $t('designer.standard') },
                { key: 'zip', label: $t('designer.zip') },
              ],
              onClick: ({ key }) =>
                key === 'zip' ? packageModalApi.open() : standardImport?.open(),
            }"
          >
            <Button :disabled="opening">
              {{ $t('designer.import')
              }}<IconifyIcon icon="lucide:chevron-down" />
            </Button>
          </Dropdown>
        </template>
        <template #code="{ row }">
          <div class="flex items-center gap-1">
            <span :title="row.reportCode" class="truncate">{{
              row.reportCode
            }}</span>
            <Button
              type="text"
              size="small"
              :aria-label="$t('designer.copyReportCode')"
              :title="$t('designer.copyCode')"
              @click="copyCode(row.reportCode)"
            >
              <IconifyIcon icon="lucide:copy" />
            </Button>
          </div>
        </template>
        <template #info="{ row }">
          <div class="flex min-w-0 items-center justify-start gap-3">
            <img
              v-if="row.thumbnailFileId && thumbnails[row.thumbnailFileId]"
              :src="thumbnails[row.thumbnailFileId]"
              :alt="$t('designer.thumbnail')"
              class="h-12 w-10 rounded border object-cover object-top"
            />
            <span
              v-else
              class="bg-primary/10 text-primary inline-flex h-10 w-10 items-center justify-center rounded"
              :title="
                row.thumbnailFileId && thumbnailErrors[row.thumbnailFileId]
                  ? $t('designer.imageFailed')
                  : $t('designer.template')
              "
            >
              <IconifyIcon icon="lucide:sheet" class="size-5" />
            </span>
            <span :title="row.reportName" class="truncate font-medium">
              {{ row.reportName }}
            </span>
          </div>
        </template>
        <template #state="{ row }">
          <Tag :color="row.disabled ? 'default' : 'success'">
            {{
              row.disabled ? $t('designer.disabled') : $t('designer.enabled')
            }}
          </Tag>
        </template>
        <template #action="{ row }">
          <JoeTableAction
            :has-permission="hasAccessByCodes"
            :max-visible="maxVisible"
            :more-text="$t('common.action.more')"
            :actions="[
              {
                key: 'design',
                text: $t('designer.design'),
                icon: 'lucide:pencil-ruler',
                ifShow: hasAccessByCodes(['Admin:Designer:SysReport:Design']),
                disabled: opening,
                onClick: () => open(row, 'edit'),
              },
              {
                key: 'preview',
                text: $t('designer.preview'),
                icon: 'lucide:eye',
                ifShow: hasAccessByCodes(['Admin:Designer:SysReport:Preview']),
                disabled: row.disabled || opening,
                onClick: () => open(row, 'preview'),
              },
            ]"
            :dropdown-actions="[
              {
                key: 'copy',
                text: $t('designer.copy'),
                icon: 'lucide:copy',
                ifShow: hasAccessByCodes(['Admin:Designer:SysReport:Create']),
                onClick: () => copy(row),
              },
              {
                key: 'export',
                text: $t('designer.export'),
                icon: 'lucide:archive',
                ifShow:
                  hasAccessByCodes(['Admin:Designer:SysReport:Design']) &&
                  hasAccessByCodes(['Admin:Designer:SysReport:ExportPdf']),
                disabled: opening,
                onClick: () => exportPackage(row),
              },
              {
                key: 'enabled',
                text: row.disabled
                  ? $t('designer.enable')
                  : $t('designer.disable'),
                icon: row.disabled ? 'lucide:play' : 'lucide:pause',
                ifShow: hasAccessByCodes(['Admin:Designer:SysReport:Enabled']),
                onClick: () => state(row),
              },
              {
                key: 'delete',
                text: $t('designer.remove'),
                icon: 'lucide:trash-2',
                danger: true,
                ifShow: hasAccessByCodes([
                  'Admin:Designer:SysReport:DeleteById',
                ]),
                onClick: () => {
                  Modal.confirm({
                    title: $t('designer.confirmDelete'),
                    content: $t('designer.keepAssets'),
                    onOk: () => remove(row),
                  });
                },
              },
            ]"
            @click.stop
          />
        </template>
      </Grid>
    </div>
    <StandardTemplateImport ref="standardImport" @imported="importedStandard" />
    <PackageModal
      class="w-[min(680px,calc(100vw-2rem))]"
      :confirm-text="$t('designer.import')"
      :confirm-disabled="
        !packageInfo ||
        !!packageInfo.missingDependencies.length ||
        inspecting ||
        importing
      "
      :confirm-loading="importing"
    >
      <p class="mb-4 text-sm text-muted-foreground">
        {{ $t('designer.hint') }}
      </p>
      <PackageForm>
        <template #file>
          <input
            ref="packageInput"
            type="file"
            :aria-label="$t('designer.zipFile')"
            accept=".zip"
            :disabled="importing"
            @change="inspectPackage"
          />
        </template>
        <template #identity>
          <h3 class="mt-3 border-t pt-4 font-medium">
            {{ $t('designer.details') }}
          </h3>
        </template>
      </PackageForm>
      <section
        class="mt-4 border-t pt-4"
        :aria-label="$t('designer.checkDeps')"
      >
        <h3 class="mb-3 font-medium">{{ $t('designer.deps') }}</h3>
        <p v-if="inspecting" role="status">
          {{ $t('designer.checking') }}
        </p>
        <p v-if="packageError" role="alert">
          {{ packageError }}
        </p>
        <template v-if="packageInfo">
          <p>
            {{
              $t('designer.summary', {
                sheets: packageInfo.sheetCount,
                datasets: packageInfo.datasetCount,
                images: packageInfo.imageCount,
              })
            }}
          </p>
          <p
            v-for="dependency in packageInfo.missingDependencies"
            :key="dependency"
            role="alert"
          >
            {{ $t('designer.missingDeps') }}
            {{ dependency }}
          </p>
          <p>{{ $t('designer.review') }}</p>
        </template>
        <p
          v-else-if="!inspecting && !packageError"
          class="text-sm text-muted-foreground"
        >
          {{ $t('designer.chooseZip') }}
        </p>
      </section>
    </PackageModal>
    <CopyModal :title="$t('designer.copyTemplate')">
      <CopyForm />
    </CopyModal>
  </Page>
</template>
