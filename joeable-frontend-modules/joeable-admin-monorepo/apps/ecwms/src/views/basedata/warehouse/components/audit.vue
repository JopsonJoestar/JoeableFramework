<script setup lang="ts">
import type { AuditResult } from '@vben/types';

import { formatDateTime } from '@joeable/core/utils/date-util';
defineProps<{ row: AuditResult; updated?: boolean }>();
</script>
<template>
  <div class="min-w-0 text-start">
    <div class="truncate">
      {{ (updated ? row.updateName : row.createName) || '—' }}
    </div>
    <div class="text-xs tabular-nums text-muted-foreground">
      {{ formatDateTime(updated ? row.updateTime : row.createTime) }}
    </div>
  </div>
</template>
