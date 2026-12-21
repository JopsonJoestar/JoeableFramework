<script setup lang="ts">
import { onMounted } from 'vue';

import {
  useVbenDrawer,
  VbenDescriptions,
  VbenDescriptionsItem,
} from '@vben/common-ui';
import { Copy } from '@vben/icons';
import { useTimezoneStore } from '@vben/stores';

import { $t } from '@joeable/core/locales';
import { Button, Empty, Spin, Tag } from 'antdv-next';

import { getSysLogById } from '../../../../api/logging/sys-log';
import { formatLogTime } from '../../shared/detail/log-time';
import { useLogDetail } from '../../shared/detail/use-log-detail';
import { formatDuration, logResult } from '../sys-log-query';

const props = defineProps<{ sysLogId: string }>();
const emit = defineEmits<{ closed: [] }>();
const zone = useTimezoneStore();
const { log, loading, load, copyTraceId } = useLogDetail(() =>
  getSysLogById(props.sysLogId),
);
const [Drawer, drawer] = useVbenDrawer({
  title: $t('admin.sysLog.details'),
  class: 'w-full sm:w-[600px]',
  contentClass: 'p-5',
  footer: false,
  onClosed: () => emit('closed'),
});

onMounted(() => {
  drawer.open();
  void load();
});
</script>

<template>
  <Drawer>
    <div v-if="loading" class="flex justify-center py-12"><Spin /></div>
    <Empty v-else-if="!log" :description="$t('admin.sysLog.loadFailed')">
      <Button @click="load">{{ $t('common.action.retry') }}</Button>
    </Empty>
    <div v-else class="space-y-5 [&_th]:w-28 sm:[&_th]:w-36">
      <VbenDescriptions
        bordered
        :column="1"
        :title="$t('common.field.basic')"
        :content-style="{ overflowWrap: 'anywhere' }"
      >
        <VbenDescriptionsItem :label="$t('admin.sysLog.module')">
          {{ log.moduleName }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLog.operation')">
          {{ log.operationName }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLog.businessId')">
          {{ log.businessId }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLog.operator')">
          {{ log.operatorName || log.operatorCode || log.operatorId }}
          <span
            v-if="log.operatorName && log.operatorCode"
            class="text-muted-foreground"
          >
            ({{ log.operatorCode }})
          </span>
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLog.time')">
          {{ formatLogTime(log.operationTime, zone.timezone) }}
          <span
            v-if="log.operationTime"
            class="ml-1 text-xs text-muted-foreground"
          >
            {{ zone.timezone }}
          </span>
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <VbenDescriptions
        bordered
        :column="1"
        :title="$t('admin.sysLog.execution')"
      >
        <VbenDescriptionsItem :label="$t('admin.sysLog.result')">
          <Tag
            v-if="typeof log.success === 'boolean'"
            :color="logResult(log.success).color"
          >
            {{ $t(logResult(log.success).label) }}
          </Tag>
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLog.code')">
          {{ log.resultCode }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLog.httpStatus')">
          {{ log.httpStatusCode }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLog.duration')">
          {{ formatDuration(log.durationMs) }}
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <VbenDescriptions
        bordered
        :column="1"
        :title="$t('admin.sysLog.request')"
        :content-style="{ overflowWrap: 'anywhere' }"
      >
        <VbenDescriptionsItem :label="$t('admin.sysLog.method')">
          {{ log.httpMethod }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLog.route')">
          {{ log.routePattern }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLog.traceId')">
          <span v-if="log.traceId" class="font-mono text-xs">{{
            log.traceId
          }}</span>
          <Button
            v-if="log.traceId"
            type="text"
            size="small"
            :title="$t('admin.sysLog.copy')"
            @click="copyTraceId(log.traceId)"
          >
            <template #icon><Copy class="size-4" /></template>
          </Button>
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <section v-if="log.exceptionType">
        <h3 class="mb-2 font-medium">{{ $t('admin.sysLog.exception') }}</h3>
        <div
          class="break-all rounded-md bg-destructive/10 p-3 font-mono text-sm text-destructive"
        >
          {{ log.exceptionType }}
        </div>
      </section>
      <section v-if="log.durationReport">
        <h3 class="mb-2 font-medium">{{ $t('admin.sysLog.report') }}</h3>
        <pre class="overflow-x-auto rounded-md bg-muted p-3 text-sm">{{
          log.durationReport
        }}</pre>
      </section>
    </div>
  </Drawer>
</template>
