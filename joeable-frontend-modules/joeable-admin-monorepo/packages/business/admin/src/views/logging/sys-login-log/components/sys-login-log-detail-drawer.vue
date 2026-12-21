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

import { getSysLoginLogById } from '../../../../api/logging/sys-login-log';
import { formatLogTime } from '../../shared/detail/log-time';
import { useLogDetail } from '../../shared/detail/use-log-detail';
import { eventColors } from '../sys-login-log-query';

const props = defineProps<{ sysLoginLogId: string }>();
const emit = defineEmits<{ closed: [] }>();
const zone = useTimezoneStore();
const { log, loading, load, copyTraceId } = useLogDetail(() =>
  getSysLoginLogById(props.sysLoginLogId),
);
const [Drawer, drawer] = useVbenDrawer({
  title: $t('admin.sysLoginLog.details'),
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
        :title="$t('admin.sysLoginLog.info')"
        :content-style="{ overflowWrap: 'anywhere' }"
      >
        <VbenDescriptionsItem :label="$t('admin.sysLoginLog.time')">
          {{ formatLogTime(log.loginTime, zone.timezone) }}
          <span v-if="log.loginTime" class="ml-1 text-xs text-muted-foreground">
            {{ zone.timezone }}
          </span>
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLoginLog.event')">
          <Tag
            v-if="log.loginEventType"
            :color="eventColors[log.loginEventType]"
          >
            {{ $t(`admin.sysLoginLog.events.${log.loginEventType}`) }}
          </Tag>
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLog.code')">
          {{ log.resultCode }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLoginLog.reasonLabel')">
          {{ log.reason ? $t(`admin.sysLoginLog.reasons.${log.reason}`) : '' }}
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <VbenDescriptions
        bordered
        :column="1"
        :title="$t('admin.sysLoginLog.userInfo')"
        :content-style="{ overflowWrap: 'anywhere' }"
      >
        <VbenDescriptionsItem :label="$t('admin.sysLoginLog.userId')">
          {{ log.sysUserId }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('account.field.account')">
          {{ log.sysUserCode }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('account.field.name')">
          {{ log.sysUserName }}
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <VbenDescriptions
        bordered
        :column="1"
        :title="$t('admin.sysLoginLog.rights')"
        :content-style="{ overflowWrap: 'anywhere' }"
      >
        <VbenDescriptionsItem :label="$t('admin.sysLoginLog.rightsId')">
          {{ log.sysRightsId }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysOrg.code')">
          {{ log.sysOrgCode }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLoginLog.org')">
          {{ log.sysOrgName }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysRole.code')">
          {{ log.sysRoleCode }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('common.field.role')">
          {{ log.sysRoleName }}
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <VbenDescriptions
        bordered
        :column="1"
        :title="$t('admin.sysLoginLog.client')"
        :content-style="{ overflowWrap: 'anywhere' }"
      >
        <VbenDescriptionsItem :label="$t('admin.sysLoginLog.ip')">
          {{ log.loginIp }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLoginLog.browser')">
          {{ log.browser }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('admin.sysLoginLog.os')">
          {{ log.operatingSystem }}
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <VbenDescriptions
        bordered
        :column="1"
        :title="$t('admin.sysLoginLog.trace')"
        :content-style="{ overflowWrap: 'anywhere' }"
      >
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
    </div>
  </Drawer>
</template>
