<script setup lang="ts">
import { useTemplateRef } from 'vue';

import { getSysFileThumbnail } from '#/api/basedata/sys-file';
import { useListImage } from '#/hooks/use-list-image';
import { loadListImage } from '#/utils/list-image';

const props = defineProps<{ fileId?: string }>();
const element = useTemplateRef<HTMLElement>('element');
const { picture, failed } = useListImage(
  element,
  () => props.fileId,
  (id, signal) =>
    loadListImage(
      (abortSignal) => getSysFileThumbnail(id, abortSignal),
      signal,
      true,
    ),
);
</script>

<template>
  <span
    ref="element"
    class="inline-flex size-9 items-center justify-center overflow-hidden rounded-md bg-primary/10 align-middle text-primary"
  >
    <img
      v-if="picture && failed !== picture"
      :key="picture"
      :src="picture"
      alt=""
      class="size-full object-contain"
      @error="failed = picture"
    />
    <slot v-else></slot>
  </span>
</template>
