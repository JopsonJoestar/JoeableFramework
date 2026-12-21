<script setup lang="ts">
import type {
  ReportRunResult,
  ReportRuntimeDefinition,
} from '../../../api/designer/sys-report/model';

import { computed, onBeforeUnmount, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { Alert, Button } from 'antdv-next';

import {
  doRunByCode,
  doRunResult,
  doRuntimeDefinition,
} from '../../../api/designer/sys-report';
import Preview from './components/sys-report-preview.vue';
import { newReport } from './engine/model';

const access = useAccessStore();
const route = useRoute();
const router = useRouter();
const { hasPermission: hasAccessByCodes } = useSysRights();
const snapshot = ref<ReportRunResult>();
const metadata = ref<ReportRuntimeDefinition>();
const error = ref('');
const loading = ref(false);
let generation = 0;
const loginNeeded = computed(() => !access.accessToken);
const permitted = computed(
  () =>
    typeof route.query.runId === 'string' ||
    hasAccessByCodes(['Admin:Designer:SysReport:Preview']),
);
const definition = computed(
  () =>
    snapshot.value?.definition ??
    Object.assign(newReport(), metadata.value ?? {}),
);
const loginHref = computed(
  () =>
    router.resolve({ path: '/auth/login', query: { redirect: route.fullPath } })
      .href,
);

async function load() {
  if (
    route.query.runId &&
    snapshot.value?.report.runId === route.query.runId &&
    (route.query.reportCode === null || route.query.reportCode === undefined)
  )
    return;
  const request = ++generation;
  if (loginNeeded.value || !permitted.value) return;
  const code = route.query.reportCode;
  const runId = route.query.runId;
  if (
    ((typeof runId !== 'string' || !runId) &&
      (typeof code !== 'string' || !code)) ||
    (runId !== null &&
      runId !== undefined &&
      code !== null &&
      code !== undefined) ||
    (runId !== null && runId !== undefined && typeof runId !== 'string') ||
    (code !== null && code !== undefined && typeof code !== 'string')
  ) {
    snapshot.value = undefined;
    metadata.value = undefined;
    error.value = $t('designer.provideEitherRunidOrReportcode');
    return;
  }
  snapshot.value = undefined;
  metadata.value = undefined;
  error.value = '';
  loading.value = true;
  try {
    if (runId) {
      const result = await doRunResult(String(runId));
      if (request === generation) snapshot.value = result;
    } else {
      const result = await doRuntimeDefinition(String(code));
      if (request === generation) metadata.value = result;
    }
  } catch (error_) {
    if (request === generation)
      error.value =
        error_ instanceof Error
          ? error_.message
          : $t('designer.couldNotLoadReport');
  } finally {
    if (request === generation) loading.value = false;
  }
}
async function query(parameters: Record<string, unknown>) {
  const request = ++generation;
  const code =
    snapshot.value?.definition.reportCode ?? metadata.value?.reportCode;
  if (!code) return;
  loading.value = true;
  error.value = '';
  try {
    const receipt = await doRunByCode(code, parameters);
    if (request !== generation) return;
    const result = await doRunResult(receipt.runId);
    if (request !== generation) return;
    snapshot.value = result;
    await router.replace({
      path: route.path,
      query: { runId: result.report.runId },
    });
  } catch (error_) {
    if (request === generation)
      error.value =
        error_ instanceof Error
          ? error_.message
          : $t('designer.reportRunFailed');
  } finally {
    if (request === generation) loading.value = false;
  }
}
function closePreview() {
  if (window.history.length === 1) window.close();
  else router.back();
}

async function drill(runId: string, sheetId?: string) {
  const request = ++generation;
  try {
    const result = await doRunResult(runId);
    if (request !== generation) return;
    snapshot.value = result;
    await router.replace({
      path: route.path,
      query: { runId, ...(sheetId ? { sheetId } : {}) },
    });
  } catch (error_) {
    if (request === generation)
      error.value =
        error_ instanceof Error
          ? error_.message
          : $t('designer.couldNotReadDrillDownResults');
  }
}
watch(
  loginNeeded,
  (value) => {
    if (value && window.self !== window.top) {
      access.setLoginExpired(false);
      ++generation;
      snapshot.value = undefined;
      metadata.value = undefined;
      loading.value = false;
    }
  },
  { immediate: true },
);
watch(
  () => [route.query.runId, route.query.reportCode],
  () => {
    void load();
  },
  { immediate: true },
);
onBeforeUnmount(() => {
  ++generation;
});
</script>
<template>
  <main class="report-runtime">
    <div v-if="loginNeeded" class="runtime-message">
      <Alert
        type="info"
        :message="$t('designer.signInInANewWindowThen')"
      /><Button
        :href="loginHref"
        target="_blank"
        rel="noopener noreferrer"
        :aria-label="$t('designer.signIn')"
      >
        {{ $t('designer.signIn') }}
      </Button>
    </div>
    <Alert
      v-else-if="!permitted"
      type="error"
      :message="$t('designer.reportPreviewPermissionRequired')"
    />
    <Preview
      v-else-if="snapshot || metadata"
      :definition="definition"
      :snapshot="snapshot"
      standalone
      :parameter-definitions="metadata?.parameterDefinitions"
      :runtime-loading="loading"
      :runtime-error="error"
      :initial-sheet-id="
        typeof route.query.sheetId === 'string'
          ? route.query.sheetId
          : undefined
      "
      @query="query"
      @drill="drill"
      @close="closePreview"
    />
    <div v-else class="runtime-message">
      <Alert v-if="error" type="error" :message="error" />
      <p v-else role="status">{{ $t('designer.loadingReport') }}</p>
      <Button v-if="error" @click="load">{{ $t('designer.reload') }}</Button>
    </div>
  </main>
</template>
<style scoped>
.report-runtime {
  height: 100dvh;
  min-width: 0;
  overflow: hidden;
  background: #fff;
}
.runtime-message {
  padding: 24px;
  display: flex;
  gap: 12px;
  flex-direction: column;
  align-items: start;
}
</style>
