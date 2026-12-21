<script setup lang="ts">
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';
import type { JoeTableActionItem } from '@joeable/ui';

import type { LocinAttachmentRow, LocinJobDetail } from '#/api/locin/job/model';

import { computed, ref, useTemplateRef, watch } from 'vue';

import { downloadFileFromBlob } from '@vben/utils';

import { uploadSysFile } from '@joeable/admin/files';
import { useVbenForm } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, message, Modal } from 'antdv-next';

import { attachment, saveAttachments } from '#/api/locin/job';

import { dictionary, label } from '../../shared/document/locin-document-fields';

const props = defineProps<{ job: LocinJobDetail }>();
const emit = defineEmits<{ refresh: [] }>();
const { hasPermission } = useSysRights();
const file = useTemplateRef<HTMLInputElement>('file');
const busy = ref(false);
const [Form, form] = useVbenForm({
  schema: [
    {
      ...dictionary('attachmentType', 'LOCIN_ATTACHMENT'),
      defaultValue: 'DOCUMENT',
      rules: 'selectRequired',
    },
  ],
});
const { actionWidth, maxVisible } = useTableActions('compact');
const columns = computed<VxeTableGridOptions<LocinAttachmentRow>['columns']>(
  () => [
    { field: 'fileName', title: label('fileName'), minWidth: 220 },
    {
      field: 'attachmentType',
      title: label('attachmentType'),
      minWidth: 130,
      slots: { default: 'kind' },
    },
    { field: 'fileSize', title: label('fileSize'), minWidth: 130 },
    {
      field: 'operation',
      title: $t('common.field.operation'),
      width: actionWidth.value,
      fixed: 'right',
      slots: { default: 'actions' },
    },
  ],
);
const [Grid, grid] = useVbenVxeGrid<LocinAttachmentRow>({
  gridClass: 'p-0',
  gridOptions: {
    height: 'auto',
    minHeight: 100,
    pagerConfig: { enabled: false },
    toolbarConfig: { enabled: false },
    columns: columns.value,
  },
});
watch(columns, (value) => grid.setGridOptions({ columns: value }));
function retained(skip?: string) {
  return (props.job.attachments ?? [])
    .filter((row) => row.sysFileId !== skip)
    .map(({ attachmentType, sysFileId }) => ({ attachmentType, sysFileId }));
}
async function upload() {
  const current = file.value?.files?.[0];
  if (!current || !file.value || busy.value) return;
  file.value.value = '';
  const validation = await form.validate();
  if (!validation.valid) return;
  busy.value = true;
  try {
    const { attachmentType } = await form.getValues();
    const { sysFileId } = await uploadSysFile(current);
    await saveAttachments(props.job, [
      ...retained(),
      { attachmentType, sysFileId },
    ]);
    emit('refresh');
    message.success($t('common.message.saved'));
  } finally {
    busy.value = false;
  }
}
function actions(row: LocinAttachmentRow): JoeTableActionItem[] {
  return [
    {
      key: 'download',
      type: 'download',
      text: label('download'),
      auth: 'Ecwms:Locin:Job:Attachment',
      async onClick() {
        const source = await attachment(
          props.job.locinJobId,
          row.locinJobAttachmentId,
        );
        downloadFileFromBlob({ source, fileName: row.fileName });
      },
    },
    {
      key: 'remove',
      type: 'delete',
      text: label('unlink'),
      auth: 'Ecwms:Locin:Job:Attachments',
      ifShow: props.job.locinStatus !== -100,
      disabled: busy.value,
      onClick() {
        Modal.confirm({
          title: $t('common.message.confirmAction', {
            action: label('unlink'),
            name: row.fileName,
          }),
          async onOk() {
            await saveAttachments(props.job, retained(row.sysFileId));
            emit('refresh');
          },
        });
      },
    },
  ];
}
</script>
<template>
  <div
    v-if="
      job.locinStatus !== -100 && hasPermission('Ecwms:Locin:Job:Attachments')
    "
    class="flex flex-wrap items-start gap-4"
  >
    <Form class="flex-1" />
    <input ref="file" type="file" hidden @change="upload" />
    <Button type="primary" :loading="busy" @click="file?.click()">
      {{ label('upload') }}
    </Button>
  </div>
  <Grid :table-data="job.attachments ?? []">
    <template #kind="{ row }">
      <JoeDictTag dict-code="LOCIN_ATTACHMENT" :code="row.attachmentType" />
    </template>
    <template #actions="{ row }">
      <JoeTableAction
        :actions="actions(row)"
        :has-permission="hasPermission"
        :max-visible="maxVisible ?? 2"
        :more-text="$t('common.action.more')"
      />
    </template>
  </Grid>
</template>
