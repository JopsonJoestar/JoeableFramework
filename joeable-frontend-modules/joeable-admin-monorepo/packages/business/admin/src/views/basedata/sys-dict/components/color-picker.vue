<script setup lang="ts">
import { computed, ref, watch } from 'vue';

import { $t } from '@joeable/core/locales';
import { getDictTagColor, useJoeDict } from '@joeable/ui';
import Button from 'antdv-next/dist/button/index';
import ColorPicker from 'antdv-next/dist/color-picker/index';
import Input from 'antdv-next/dist/input/index';
import Spin from 'antdv-next/dist/spin/index';
import Tag from 'antdv-next/dist/tag/index';

import { SysDictCode } from '../../../../api/basedata/sys-dict/model';

const model = defineModel<null | string>();
const { options, loading, refresh } = useJoeDict(SysDictCode.SYS_DICT_COLOR);
const draft = ref('');
const hex = computed(() =>
  draft.value.startsWith('#') ? getDictTagColor(draft.value) : undefined,
);
const choices = computed(() => [
  { label: $t('admin.sysDict.defaultColor'), value: null },
  ...options.value.flatMap(({ label, value }) =>
    typeof value === 'string' ? [{ label, value }] : [],
  ),
]);

watch(
  model,
  (value) => {
    if (value !== '') {
      draft.value = value?.startsWith('#') ? value : '';
    }
  },
  { immediate: true },
);

function inputHex(value: string) {
  draft.value = value;
  // 保留尚未输完的内容，手填区只接受 HEX，不能将输入的文字认作内置编码。
  model.value = value ? (hex.value ?? '') : null;
}
</script>

<template>
  <div class="flex w-full min-w-0 flex-col gap-3">
    <div class="flex flex-wrap items-center gap-2" :aria-busy="loading">
      <button
        v-for="{ label, value } in choices"
        :key="value ?? 'default'"
        type="button"
        :aria-pressed="(model ?? null) === value"
        class="min-w-0 max-w-full rounded-md outline-offset-2 focus-visible:outline-2 focus-visible:outline-primary aria-pressed:ring-2 aria-pressed:ring-primary aria-pressed:ring-offset-1 aria-pressed:ring-offset-background"
        @click="model = value"
      >
        <Tag
          :color="value ?? undefined"
          class="max-w-full cursor-pointer px-2 py-1"
        >
          <span class="flex min-w-0 items-center gap-1">
            <span v-if="(model ?? null) === value" aria-hidden="true">✓</span>
            <span class="truncate" :title="label">{{ label }}</span>
          </span>
        </Tag>
      </button>
      <Spin v-if="loading" size="small" />
      <div
        v-else-if="choices.length === 1"
        class="flex flex-wrap items-center gap-1"
      >
        <span class="text-muted-foreground">{{
          $t('admin.sysDict.colorLoadFailed')
        }}</span>
        <Button type="link" size="small" @click="refresh()">
          {{ $t('common.action.retry') }}
        </Button>
      </div>
    </div>
    <div class="flex flex-col gap-1.5">
      <span class="text-sm">{{ $t('admin.sysDict.customColor') }}</span>
      <div class="flex items-center gap-2">
        <ColorPicker
          :value="hex ?? null"
          mode="single"
          format="hex"
          disabled-alpha
          disabled-format
          @change="(color) => inputHex(color.toHexString())"
        >
          <Button
            class="shrink-0 px-1"
            :aria-label="$t('admin.sysDict.pickColor')"
          >
            <span
              class="block size-5 rounded border"
              :style="{ backgroundColor: hex }"
              :class="{
                'bg-[linear-gradient(135deg,transparent_45%,currentColor_46%_54%,transparent_55%)] text-muted-foreground':
                  !hex,
              }"
            ></span>
          </Button>
        </ColorPicker>
        <Input
          :value="draft"
          class="min-w-0 flex-1 font-mono"
          :aria-label="$t('admin.sysDict.customColor')"
          :status="draft && !hex ? 'error' : undefined"
          placeholder="#RRGGBB"
          @update:value="inputHex"
        />
        <Button
          type="link"
          class="shrink-0 px-1"
          :disabled="model == null"
          @click="model = null"
        >
          {{ $t('admin.sysDict.clearColor') }}
        </Button>
      </div>
    </div>
  </div>
</template>
