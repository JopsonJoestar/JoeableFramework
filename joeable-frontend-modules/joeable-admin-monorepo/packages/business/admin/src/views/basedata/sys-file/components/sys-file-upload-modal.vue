<script setup lang="ts">
import { onMounted, onUnmounted, ref, shallowRef, useTemplateRef } from 'vue';

import { useVbenModal } from '@vben/common-ui';
import { ArrowUpToLine } from '@vben/icons';

import { $t } from '@joeable/core/locales';
import { message, Progress } from 'antdv-next';

import {
  maxUploadBytes,
  uploadSysFile,
} from '../../../../api/basedata/sys-file';
import { formatFileSize } from '../sys-file-presentation';

const emit = defineEmits<{ closed: []; uploaded: [] }>();
const input = useTemplateRef<HTMLInputElement>('input');
const selected = shallowRef<File>();
const percent = ref(0);
const sending = ref(false);
const failed = ref(false);
let controller: AbortController | undefined;

const [Dialog, modal] = useVbenModal({
  title: $t('admin.sysFile.upload'),
  class: 'w-[94vw] max-w-[480px]',
  confirmDisabled: true,
  confirmText: $t('admin.sysFile.confirmUpload'),
  fullscreenButton: false,
  onBeforeClose() {
    controller?.abort();
    return true;
  },
  onClosed: () => emit('closed'),
  async onConfirm() {
    if (!selected.value || sending.value) return;
    const current = new AbortController();
    controller = current;
    sending.value = true;
    failed.value = false;
    percent.value = 0;
    modal.setState({ confirmDisabled: true });
    try {
      await uploadSysFile(selected.value, {
        signal: current.signal,
        onProgress(value) {
          percent.value = value;
        },
      });
      if (current.signal.aborted) return;
      controller = undefined;
      message.success($t('admin.sysFile.uploadDone'));
      emit('uploaded');
      await modal.close();
    } catch {
      if (current.signal.aborted) return;
      sending.value = false;
      failed.value = true;
      controller = undefined;
      modal.setState({
        confirmDisabled: false,
        confirmText: $t('admin.sysFile.retry'),
      });
    }
  },
});

function choose() {
  const picker = input.value;
  const file = picker?.files?.[0];
  if (!picker || !file || sending.value) return;
  picker.value = '';
  if (file.size === 0 || file.size > maxUploadBytes) {
    message.error($t('admin.sysFile.sizeHint'));
    return;
  }
  selected.value = file;
  failed.value = false;
  modal.setState({
    confirmDisabled: false,
    confirmText: $t('admin.sysFile.confirmUpload'),
  });
}

onMounted(() => modal.open());
onUnmounted(() => controller?.abort());
</script>

<template>
  <Dialog>
    <input ref="input" type="file" hidden @change="choose" />
    <button
      type="button"
      class="flex w-full flex-col items-center gap-2 rounded-lg border border-dashed bg-muted/30 px-4 py-6 text-sm enabled:cursor-pointer enabled:hover:border-primary enabled:hover:bg-primary/5"
      :disabled="sending"
      @click="input?.click()"
    >
      <ArrowUpToLine class="size-6 text-primary" />
      <span v-if="selected" class="max-w-full truncate font-medium">
        {{ selected.name }}
      </span>
      <span v-else class="font-medium text-primary">{{
        $t('admin.sysFile.choose')
      }}</span>
      <span class="text-xs text-muted-foreground">{{
        selected ? formatFileSize(selected.size) : $t('admin.sysFile.sizeHint')
      }}</span>
      <span v-if="selected && !sending" class="text-xs text-primary">{{
        $t('admin.sysFile.reselect')
      }}</span>
    </button>
    <div v-if="sending || failed" class="mt-4" aria-live="polite">
      <Progress :percent="percent" :status="failed ? 'exception' : 'active'" />
      <p v-if="failed" class="text-sm text-destructive">
        {{ $t('admin.sysFile.uploadFailed') }}
      </p>
      <p v-else-if="percent === 100" class="text-sm text-muted-foreground">
        {{ $t('admin.sysFile.processing') }}
      </p>
    </div>
  </Dialog>
</template>
