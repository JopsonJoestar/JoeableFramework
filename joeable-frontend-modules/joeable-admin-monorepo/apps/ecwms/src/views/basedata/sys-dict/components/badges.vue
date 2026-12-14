<script setup lang="ts">
import type { SysDictRow } from '#/api/basedata/sys-dict/model';

import { $t } from '#/locales';

defineProps<{ dict: SysDictRow; showEnabled?: boolean }>();
</script>

<template>
  <span
    class="shrink-0 rounded px-1.5 py-0.5 text-xs font-medium"
    :class="
      dict.fixed
        ? 'bg-blue-50 text-blue-700 dark:bg-blue-950 dark:text-blue-300'
        : 'bg-muted text-muted-foreground'
    "
  >
    {{ $t(dict.fixed ? 'dict.fixed' : 'dict.manual') }}
  </span>
  <span
    v-if="!dict.enabled || (showEnabled && !dict.fixed)"
    class="inline-flex shrink-0 items-center gap-1 text-xs"
    :class="
      dict.enabled
        ? 'text-green-700 dark:text-green-400'
        : 'text-muted-foreground'
    "
  >
    <span class="size-1.5 rounded-full bg-current"></span>
    {{ $t(dict.enabled ? 'resource.enabled' : 'resource.disabled') }}
  </span>
</template>
