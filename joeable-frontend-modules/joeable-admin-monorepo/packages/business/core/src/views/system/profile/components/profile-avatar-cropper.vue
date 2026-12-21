<script setup lang="ts">
import {
  computed,
  nextTick,
  onMounted,
  onUnmounted,
  ref,
  shallowRef,
  useTemplateRef,
  watch,
} from 'vue';

import { useVbenModal, VCropper } from '@vben/common-ui';
import { useUserStore } from '@vben/stores';

import { useElementSize, useEventListener } from '@vueuse/core';
import { Button, message } from 'antdv-next';

import { uploadAvatar } from '../../../../api/system/profile';
import { $t } from '../../../../locales';
import { useAuthStore } from '../../../../store';

const emit = defineEmits<{ closed: [] }>();
const users = useUserStore();
const auth = useAuthStore();
const input = useTemplateRef<HTMLInputElement>('input');
const cropper = useTemplateRef<InstanceType<typeof VCropper>>('cropper');
const area = useTemplateRef<HTMLElement>('area');
const { width } = useElementSize(area);
const size = computed(() => Math.min(360, Math.floor(width.value)));
const source = ref('');
const preview = ref('');
const cropped = shallowRef<Blob>();
const saving = ref(false);
let revision = 0;

const [Dialog, modal] = useVbenModal({
  class: 'w-[94vw] max-w-[600px]',
  title: $t('account.profile.replace'),
  confirmText: $t('account.profile.upload'),
  confirmDisabled: true,
  fullscreenButton: false,
  onClosed: () => emit('closed'),
  async onConfirm() {
    if (!cropped.value || saving.value) return;
    saving.value = true;
    modal.lock();
    try {
      const fileId = await uploadAvatar(cropped.value);
      if (users.userInfo) auth.updateProfile(users.userInfo.realName, fileId);
      message.success($t('account.profile.uploadDone'));
      await modal.close();
    } catch {
      modal.unlock();
      saving.value = false;
    }
  },
});

function clearPreview() {
  revision++;
  cropped.value = undefined;
  modal.setState({ confirmDisabled: true });
  if (preview.value) URL.revokeObjectURL(preview.value);
  preview.value = '';
}

function choose() {
  const picker = input.value;
  const file = picker?.files?.[0];
  if (!picker || !file) return;
  picker.value = '';
  if (
    !['image/jpeg', 'image/png', 'image/webp'].includes(file.type) ||
    file.size === 0 ||
    file.size > 5 * 1024 * 1024
  ) {
    message.error($t('account.profile.imageHint'));
    return;
  }
  clearPreview();
  if (source.value) URL.revokeObjectURL(source.value);
  source.value = URL.createObjectURL(file);
}

function invalidImage() {
  clearPreview();
  URL.revokeObjectURL(source.value);
  source.value = '';
  message.error($t('account.profile.imageInvalid'));
}

async function refreshPreview() {
  if (!source.value || saving.value) return;
  clearPreview();
  const current = revision;
  await nextTick();
  if (current !== revision || !cropper.value) return;
  try {
    // VCropper 按屏幕像素比放大画布，传入对应的逻辑尺寸。
    const pixels = 256 / (window.devicePixelRatio || 1);
    const blob = await cropper.value.getCropImage(
      'image/png',
      1,
      'blob',
      pixels,
      pixels,
    );
    if (current !== revision) return;
    if (!(blob instanceof Blob) || blob.size === 0 || blob.size > 1024 * 1024) {
      message.error($t('account.profile.imageInvalid'));
      return;
    }
    cropped.value = blob;
    preview.value = URL.createObjectURL(blob);
    modal.setState({ confirmDisabled: false });
  } catch {
    if (current === revision) message.error($t('account.profile.imageInvalid'));
  }
}

// 本版本 VCropper 监听鼠标拖动。在裁剪区内将触屏拖动交给同一套事件处理。
let dragging = false;
function startDrag(event: PointerEvent) {
  if (!event.isPrimary || !source.value || saving.value) return;
  dragging = true;
  revision++;
  modal.setState({ confirmDisabled: true });
  if (event.pointerType !== 'mouse') {
    event.preventDefault();
    event.target?.dispatchEvent(new MouseEvent('mousedown', event));
  }
}

useEventListener(window, 'pointermove', (event) => {
  if (dragging && event.isPrimary && event.pointerType !== 'mouse') {
    document.dispatchEvent(new MouseEvent('mousemove', event));
  }
});
function endDrag(event: PointerEvent) {
  if (!dragging || !event.isPrimary) return;
  dragging = false;
  if (event.pointerType !== 'mouse' || event.type === 'pointercancel') {
    document.dispatchEvent(new MouseEvent('mouseup', event));
  }
  void refreshPreview();
}
useEventListener(window, 'pointerup', endDrag);
useEventListener(window, 'pointercancel', endDrag);
watch(size, refreshPreview);
onMounted(() => modal.open());
onUnmounted(() => {
  revision++;
  if (source.value) URL.revokeObjectURL(source.value);
  if (preview.value) URL.revokeObjectURL(preview.value);
});
</script>

<template>
  <Dialog>
    <input
      ref="input"
      class="hidden"
      type="file"
      accept="image/jpeg,image/png,image/webp"
      @change="choose"
    />
    <div class="grid gap-4 sm:grid-cols-[1fr_150px]">
      <div
        ref="area"
        class="flex aspect-square min-w-0 items-center justify-center overflow-hidden rounded-lg border border-dashed bg-muted/40"
      >
        <div
          v-if="source && size > 0"
          class="touch-none"
          :class="{ 'pointer-events-none': saving }"
          @load.capture="refreshPreview"
          @error.capture="invalidImage"
          @pointerdown="startDrag"
        >
          <VCropper
            ref="cropper"
            :key="source"
            :img="source"
            aspect-ratio="1:1"
            :width="size"
            :height="size"
          />
        </div>
        <Button v-else type="primary" @click="input?.click()">
          <span>{{ $t('account.profile.choose') }}</span>
        </Button>
      </div>
      <div class="flex items-center justify-center gap-3 sm:flex-col sm:gap-5">
        <span class="text-sm text-muted-foreground">{{
          $t('account.profile.preview')
        }}</span>
        <div
          v-for="diameter in [96, 48, 32]"
          :key="diameter"
          class="shrink-0 overflow-hidden rounded-full bg-muted ring-1 ring-border"
          :style="{ height: `${diameter}px`, width: `${diameter}px` }"
        >
          <img
            v-if="preview"
            :src="preview"
            alt=""
            class="size-full object-cover"
          />
        </div>
      </div>
    </div>
    <div class="mt-4 flex flex-wrap items-center gap-3">
      <Button v-if="source" :disabled="saving" @click="input?.click()">
        <span>{{ $t('account.profile.reselect') }}</span>
      </Button>
      <span class="text-sm text-muted-foreground">{{
        $t('account.profile.imageHint')
      }}</span>
    </div>
  </Dialog>
</template>
