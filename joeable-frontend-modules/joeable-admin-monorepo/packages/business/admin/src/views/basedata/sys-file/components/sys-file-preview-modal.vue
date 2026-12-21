<script setup lang="ts">
import type { SysFileRow } from '../../../../api/basedata/sys-file/model';

import { onMounted, onUnmounted, ref } from 'vue';

import { useVbenModal } from '@vben/common-ui';
import { Expand, Plus, SquareMinus } from '@vben/icons';

import { $t } from '@joeable/core/locales';
import { Button, Spin } from 'antdv-next';

import { previewSysFile } from '../../../../api/basedata/sys-file';
import { previewType } from '../sys-file-presentation';

const props = defineProps<{ file: SysFileRow }>();
const emit = defineEmits<{ closed: [] }>();
const kind = previewType(props.file.fileExt);
const loading = ref(true);
const failed = ref(false);
const source = ref('');
const content = ref('');
const zoom = ref(100);
const controller = new AbortController();
const [Dialog, modal] = useVbenModal({
  title: props.file.originalFileName || $t('common.action.preview'),
  class: 'w-[94vw] sm:w-[88vw] lg:max-w-6xl',
  footer: false,
  fullscreenButton: true,
  onClosed() {
    emit('closed');
  },
});

onMounted(async () => {
  modal.open();
  try {
    const blob = await previewSysFile(props.file.sysFileId, controller.signal);
    if (controller.signal.aborted) return;
    if (kind === 'text') {
      content.value = await blob.text();
    } else {
      source.value = URL.createObjectURL(blob);
    }
  } catch {
    failed.value = true;
  } finally {
    loading.value = false;
  }
});

onUnmounted(() => {
  controller.abort();
  if (source.value) URL.revokeObjectURL(source.value);
});
</script>

<template>
  <Dialog>
    <div class="flex h-[72vh] flex-col overflow-hidden rounded-md bg-muted/40">
      <Spin v-if="loading" class="m-auto" />
      <p v-else-if="failed" class="m-auto text-muted-foreground">
        {{ $t('admin.sysFile.failed') }}
      </p>
      <template v-else-if="kind === 'image'">
        <div
          class="flex items-center justify-center gap-2 border-b bg-card p-2"
        >
          <Button
            type="text"
            :title="$t('admin.sysFile.zoomOut')"
            :disabled="zoom <= 25"
            @click="zoom -= 25"
          >
            <SquareMinus class="size-4" />
          </Button>
          <Button
            type="text"
            :title="$t('common.action.reset')"
            @click="zoom = 100"
          >
            <Expand class="size-4" />{{ zoom }}%
          </Button>
          <Button
            type="text"
            :title="$t('admin.sysFile.zoomIn')"
            :disabled="zoom >= 400"
            @click="zoom += 25"
          >
            <Plus class="size-4" />
          </Button>
        </div>
        <div class="min-h-0 flex-1 overflow-auto">
          <img
            :src="source"
            :alt="file.originalFileName || ''"
            class="mx-auto max-w-none object-contain"
            :style="{ width: `${zoom}%`, height: `${zoom}%` }"
            @error="failed = true"
          />
        </div>
      </template>
      <iframe
        v-else-if="kind === 'pdf'"
        :src="source"
        :title="file.originalFileName || $t('common.action.preview')"
        class="h-full w-full border-0"
      ></iframe>
      <pre v-else class="h-full overflow-auto whitespace-pre p-4 text-sm">{{
        content || $t('admin.sysFile.empty')
      }}</pre>
    </div>
  </Dialog>
</template>
