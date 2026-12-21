<script setup lang="ts">
import type { SysDictRow } from '../../../../api/basedata/sys-dict/model';

import { $t } from '@joeable/core/locales';
import Tag from 'antdv-next/dist/tag/index';

defineProps<{ dict: SysDictRow; showEnabled?: boolean }>();
</script>

<template>
  <Tag class="shrink-0" :color="dict.fixed ? 'blue' : undefined">
    {{ $t(dict.fixed ? 'common.status.builtIn' : 'common.status.custom') }}
  </Tag>
  <Tag
    v-if="!dict.enabled || (showEnabled && !dict.fixed)"
    class="shrink-0"
    :color="dict.enabled ? 'green' : undefined"
  >
    {{ $t(dict.enabled ? 'common.status.enabled' : 'common.status.disabled') }}
  </Tag>
</template>
