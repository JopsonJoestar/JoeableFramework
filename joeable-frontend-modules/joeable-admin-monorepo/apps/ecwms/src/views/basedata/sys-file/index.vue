<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { FileFilters } from './utils/file-util';

import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysFileRow } from '#/api/basedata/sys-file/model';

import { computed, ref, shallowRef, useTemplateRef, watch } from 'vue';

import { Page } from '@vben/common-ui';
import {
  ArrowUpToLine,
  BookOpenText,
  Copy,
  Grid,
  ImagePlus,
  Inbox,
  RotateCw,
  TextQuote,
} from '@vben/icons';
import { downloadFileFromBlob } from '@vben/utils';

import { JoeTableAction } from '@joeable/ui';
import { Button, message, Modal } from 'antdv-next';

import { useVbenVxeGrid } from '#/adapter/vxe-table';
import {
  deleteSysFileById,
  downloadSysFile,
  getSysFilePage,
} from '#/api/basedata/sys-file';
import { usePageQuery } from '#/hooks/use-page-query';
import { useQueryLayout } from '#/hooks/use-query-layout';
import { useSysRights } from '#/hooks/use-sys-rights';
import { useTableActions } from '#/hooks/use-table-actions';
import { $t } from '#/locales';
import { useAuthStore } from '#/store';
import { formatDateTime } from '#/utils/date-util';

import FileThumbnail from './components/file-thumbnail.vue';
import SysFilePreviewModal from './components/preview-modal.vue';
import SysFileUploadModal from './components/upload-modal.vue';
import { buildFileQuery, formatFileSize, previewType } from './utils/file-util';

defineOptions({ name: 'SysFile' });

const auth = useAuthStore();
const { hasPermission } = useSysRights();
const actionContainer = useTemplateRef<HTMLElement>('actionContainer');
const { actionWidth, maxVisible } = useTableActions(actionContainer, 'file');
const prefix = 'Admin:BaseData:SysFile:';
const uploading = ref(false);
const preview = shallowRef<SysFileRow>();
const downloading = ref(new Set<string>());
const columns = computed<VxeTableGridOptions<SysFileRow>['columns']>(() => [
  {
    field: 'originalFileName',
    title: $t('admin.sysFile.name'),
    align: 'left',
    minWidth: 260,
    slots: { default: 'name' },
  },
  {
    field: 'fileExt',
    title: $t('admin.sysFile.ext'),
    width: 90,
    formatter: ({ row }: { row: SysFileRow }) =>
      row.fileExt?.toUpperCase() ?? '',
  },
  {
    field: 'fileSize',
    title: $t('admin.sysFile.size'),
    width: 100,
    headerAlign: 'center',
    align: 'right',
    formatter: ({ row }: { row: SysFileRow }) => formatFileSize(row.fileSize),
  },
  {
    field: 'objectType',
    title: $t('admin.sysFile.object'),
    align: 'left',
    minWidth: 132,
    slots: { default: 'object' },
  },
  {
    field: 'uploaderName',
    title: $t('admin.sysFile.uploader'),
    align: 'left',
    minWidth: 96,
    showOverflow: 'tooltip',
  },
  {
    field: 'createTime',
    title: $t('admin.sysFile.date'),
    width: 176,
    slots: { default: 'date' },
  },
  {
    field: 'operation',
    title: $t('common.field.operation'),
    fixed: 'right',
    width: actionWidth.value,
    slots: { default: 'actions' },
  },
]);
const { appliedFilters, gridClass, proxyConfig, failed, loadingRows } =
  usePageQuery((page, filters: FileFilters, signal) =>
    getSysFilePage(buildFileQuery(page, filters), signal),
  );
const [GridTable, grid] = useVbenVxeGrid<SysFileRow>({
  gridClass,
  tableTitle: $t('admin.sysFile.list'),
  formOptions: {
    schema: [
      {
        fieldName: 'originalFileName',
        label: $t('admin.sysFile.name'),
        component: 'Input',
        componentProps: { allowClear: true },
      },
      {
        fieldName: 'fileExt',
        label: $t('admin.sysFile.ext'),
        component: 'Input',
        componentProps: {
          allowClear: true,
          placeholder: $t('admin.sysFile.extHint'),
        },
      },
      {
        fieldName: 'uploadDates',
        label: $t('admin.sysFile.date'),
        component: 'RangePicker',
        componentProps: { allowClear: true, valueFormat: 'YYYY-MM-DD' },
      },
      {
        fieldName: 'objectType',
        label: $t('admin.sysFile.objectType'),
        component: 'Input',
        componentProps: { allowClear: true },
      },
      {
        fieldName: 'objectId',
        label: $t('admin.sysFile.objectId'),
        component: 'Input',
        componentProps: { allowClear: true },
      },
    ],
  },
  gridOptions: {
    height: 'auto',
    cellConfig: { height: 58 },
    rowConfig: { isHover: true, keyField: 'sysFileId' },
    pagerConfig: {
      enabled: true,
      pagerCount: 5,
      pageSize: 20,
      pageSizes: [10, 20, 50, 100],
    },
    proxyConfig: proxyConfig((): FileFilters =>
      grid.formApi.getLatestSubmissionValues(),
    ),
    columns: columns.value,
  },
});
const hiddenCount = useQueryLayout(
  actionContainer,
  () => grid.formApi,
  appliedFilters,
);
watch(loadingRows, (value) => grid.setLoading(value));
watch(columns, (value) => grid.setGridOptions({ columns: value }));

function fileIcon(ext: null | string) {
  const kind = previewType(ext);
  if (kind === 'image') return ImagePlus;
  if (ext && /^(csv|xlsx?)$/i.test(ext)) return Grid;
  if (ext && /^zip$/i.test(ext)) return Inbox;
  if (kind === 'text') return TextQuote;
  return kind === 'pdf' ? BookOpenText : Copy;
}

async function download(file: SysFileRow) {
  const id = file.sysFileId;
  if (downloading.value.has(id)) return;
  downloading.value.add(id);
  try {
    // 请求层已处理业务错误和会话失效，失败时不触发浏览器保存。
    const source = await downloadSysFile(id).catch(() => undefined);
    if (!source) return;
    downloadFileFromBlob({ source, fileName: file.originalFileName || id });
  } finally {
    downloading.value.delete(id);
  }
}

function confirmDelete(file: SysFileRow) {
  Modal.confirm({
    title: $t('admin.sysFile.removeTitle', {
      name: file.originalFileName || file.sysFileId,
    }),
    content: $t('admin.sysFile.removeWarning'),
    okType: 'danger',
    okText: $t('common.action.delete'),
    async onOk() {
      await deleteSysFileById(file.sysFileId);
      auth.onAvatarFileDeleted(file.sysFileId);
      message.success($t('common.message.deleted'));
      await grid.query();
    },
  });
}

function actionsFor(row: SysFileRow) {
  const actions: JoeTableActionItem[] = [
    {
      key: 'preview',
      type: 'preview',
      text: $t('common.action.preview'),
      auth: `${prefix}Preview`,
      ifShow: !!previewType(row.fileExt),
      onClick: () => {
        preview.value = row;
      },
    },
    {
      key: 'download',
      type: 'download',
      text: $t('common.action.download'),
      auth: `${prefix}Download`,
      loading: downloading.value.has(row.sysFileId),
      onClick: () => download(row),
    },
    {
      key: 'delete',
      type: 'delete',
      text: $t('common.action.delete'),
      auth: `${prefix}DeleteById`,
      onClick: () => confirmDelete(row),
    },
  ];
  return { actions };
}
</script>
<template>
  <Page auto-content-height>
    <div ref="actionContainer" class="@container h-full min-h-0 min-w-0">
      <GridTable>
        <template #expand-after>
          <span
            v-if="hiddenCount"
            class="-ms-2 text-xs font-medium tabular-nums text-primary"
          >
            {{ `(${hiddenCount})` }}
          </span>
        </template>
        <template #empty>
          <Button v-if="failed" type="link" @click="grid.query()">
            {{ $t('common.message.retryHint') }}
          </Button>
          <span v-else-if="!loadingRows">{{
            $t('common.message.noMatches')
          }}</span>
        </template>
        <template #toolbar-tools>
          <Button type="primary" @click="uploading = true">
            <template #icon><ArrowUpToLine class="size-4" /></template>
            {{ $t('admin.sysFile.upload') }}
          </Button>
          <Button
            type="text"
            :title="$t('common.action.refresh')"
            @click="grid.query()"
          >
            <template #icon><RotateCw class="size-4" /></template>
          </Button>
        </template>
        <template #name="{ row }">
          <div class="flex min-w-0 items-center gap-2">
            <FileThumbnail
              class="shrink-0"
              :file-id="
                row.hasThumbnail && hasPermission(`${prefix}Preview`)
                  ? row.sysFileId
                  : undefined
              "
            >
              <component :is="fileIcon(row.fileExt)" class="size-4" />
            </FileThumbnail>
            <div
              class="truncate font-medium"
              :title="row.originalFileName || row.sysFileId"
            >
              {{ row.originalFileName || row.sysFileId }}
            </div>
          </div>
        </template>
        <template #object="{ row }">
          <div v-if="row.objectType" :title="row.objectType" class="truncate">
            {{ row.objectType }}
          </div>
          <div
            v-if="row.objectId"
            class="truncate text-xs text-muted-foreground"
            :title="row.objectId"
          >
            {{ row.objectId }}
          </div>
        </template>
        <template #date="{ row }">
          <span class="whitespace-nowrap tabular-nums">{{
            formatDateTime(row.createTime)
          }}</span>
        </template>
        <template #actions="{ row }">
          <JoeTableAction
            :has-permission="hasPermission"
            v-bind="actionsFor(row)"
            :max-visible="maxVisible"
            align="center"
            :more-text="$t('common.action.more')"
          />
        </template>
      </GridTable>
    </div>
    <SysFileUploadModal
      v-if="uploading"
      @closed="uploading = false"
      @uploaded="grid.reload()"
    />
    <SysFilePreviewModal
      v-if="preview"
      :file="preview"
      @closed="preview = undefined"
    />
  </Page>
</template>
