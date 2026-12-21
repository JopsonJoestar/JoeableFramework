<script setup lang="ts">
import type {
  PageLayout,
  ReportDefinition,
} from '../../../../api/designer/sys-report/model';
import type {
  AgentProfile,
  PrintBinding,
  PrintJob,
  PrintPackage,
} from '../engine/print-agent';

import { computed, onBeforeUnmount, ref, toRaw } from 'vue';

import { IconifyIcon } from '@vben/icons';

import { $t } from '@joeable/core/locales';
import {
  Alert,
  Button,
  InputNumber,
  Modal,
  Popconfirm,
  Popover,
  Select,
} from 'antdv-next';

import { doPreparePrint } from '../../../../api/designer/sys-report';
import {
  PrintAgent,
  printRequestId,
  validateBindings,
} from '../engine/print-agent';
import { requiredValue } from '../engine/required-value';

const props = defineProps<{
  definition: ReportDefinition;
  layout?: PageLayout;
  busy: boolean;
}>();
const emit = defineEmits<{ busy: [value: boolean]; action: [] }>();
const agent = new PrintAgent();
const error = ref('');
const open = ref(false);
const working = ref(false);
const bindings = ref<PrintBinding[]>([]);
const draft = ref<PrintBinding[]>([]);
const profiles = ref<AgentProfile[]>([]);
const printerOptions = computed(() =>
  [...new Set(profiles.value.map((p) => p.printerName))].map((name) => ({
    value: name,
    label: name,
  })),
);
const selectedPrinters = ref<Record<string, string>>({});
const absent = ref(false);
const clientId = ref('');
const job = ref<null | PrintJob>(null);
const unitStates: Record<string, string> = {
  NOT_SUBMITTED: $t('designer.pending'),
  SUBMITTING: $t('designer.submitting'),
  SUBMITTED: $t('designer.submitted'),
  UNKNOWN: $t('designer.checkResult'),
};
interface Pending {
  requestId: string;
  runId: string;
  clientId: string;
}
const key = () => `joeable:print:pending:${props.definition.sysReportId}`;
const bindingKey = () =>
  `joeable:print:bindings:${clientId.value}:${props.definition.sysReportId}`;
const pending = ref<null | Pending>(read<null | Pending>(key(), null));
let disposed = false;
onBeforeUnmount(() => {
  disposed = true;
  agent.close();
});
function read<T>(name: string, fallback: T): T {
  try {
    return (JSON.parse(localStorage.getItem(name) || 'null') as T) ?? fallback;
  } catch {
    return fallback;
  }
}
function savePending(value: null | Pending) {
  if (value) localStorage.setItem(key(), JSON.stringify(value));
  else localStorage.removeItem(key());
  pending.value = value;
}
const canReprint = computed(
  () =>
    job.value && ['FAILED', 'SUBMITTED', 'UNKNOWN'].includes(job.value.state),
);
const newRun = computed(
  () =>
    pending.value &&
    props.layout &&
    pending.value.runId !== props.layout.runId &&
    job.value?.state === 'SUBMITTED',
);
async function perform(action: () => Promise<void>) {
  emit('action');
  working.value = true;
  emit('busy', true);
  error.value = '';
  try {
    await action();
  } catch (error_) {
    error.value =
      error_ instanceof Error
        ? error_.message
        : $t('designer.silentPrintingFailed');
  } finally {
    working.value = false;
    emit('busy', false);
  }
}
async function loadProfiles() {
  if (!props.layout) throw new Error($t('designer.runTheFullReportFirst'));
  const hello = await agent.connect();
  clientId.value = hello.clientId;
  profiles.value = await agent.request<AgentProfile[]>('getProfiles', {});
  const outputSheets = new Set(props.layout.pages.map((page) => page.sheetId));
  bindings.value = read<PrintBinding[]>(bindingKey(), []).filter((binding) =>
    outputSheets.has(binding.sheetId),
  );
}
async function settings() {
  emit('action');
  open.value = true;
  await perform(async () => {
    await loadProfiles();
    const outputSheets = new Set(
      requiredValue(props.layout).pages.map((page) => page.sheetId),
    );
    draft.value = props.definition.sheets
      .filter((sheet) => outputSheets.has(sheet.sysReportSheetId))
      .map((sheet) => {
        const saved = bindings.value.find(
          (b) => b.sheetId === sheet.sysReportSheetId,
        );
        selectedPrinters.value[sheet.sysReportSheetId] =
          profiles.value.find((p) => p.profileId === saved?.profileId)
            ?.printerName || '';
        return saved
          ? { ...saved }
          : {
              sheetId: sheet.sysReportSheetId,
              profileId: '',
              profileHash: '',
              copies: 1,
            };
      });
  });
}
function saveSettings() {
  try {
    if (!props.layout) return;
    const selected = draft.value.map((b) => ({
      ...b,
      profileHash:
        profiles.value.find((p) => p.profileId === b.profileId)?.profileHash ||
        '',
    }));
    validateBindings(props.layout, selected, profiles.value);
    localStorage.setItem(bindingKey(), JSON.stringify(selected));
    bindings.value = selected;
    open.value = false;
  } catch (error_) {
    error.value =
      error_ instanceof Error
        ? error_.message
        : $t('designer.invalidPrintSettings');
  }
}
async function query() {
  if (!pending.value) return;
  absent.value = false;
  const hello = await agent.connect();
  if (hello.clientId !== pending.value.clientId)
    throw new Error($t('designer.theConnectedClientDiffersFromTheOriginal'));
  job.value = await agent.request<null | PrintJob>('getJob', {
    requestId: pending.value.requestId,
  });
  absent.value = !job.value;
  if (!job.value) error.value = $t('designer.noLocalRecordWasFoundTheJob');
}
function clearMissing() {
  if (!pending.value || !absent.value || working.value || props.busy) return;
  savePending(null);
  job.value = null;
  absent.value = false;
  error.value = '';
}
async function start(mode: 'new' | 'reprint' | 'resume') {
  const layout = props.layout
    ? structuredClone(toRaw(props.layout))
    : undefined;
  if (!layout) throw new Error($t('designer.runTheFullReportFirst'));
  if (mode === 'new' && pending.value) {
    await query();
    return;
  }
  if (mode === 'resume' && pending.value?.runId !== layout.runId)
    throw new Error($t('designer.theSnapshotChangedCheckPrintedOutputBefore'));
  await loadProfiles();
  validateBindings(layout, bindings.value, profiles.value);
  const old = pending.value;
  const requestId = mode === 'resume' && old ? old.requestId : printRequestId();
  const pack: PrintPackage = await doPreparePrint({
    layout,
    requestId,
    clientId: clientId.value,
    bindings: bindings.value,
    reprintOf: mode === 'reprint' ? old?.requestId : undefined,
  });
  savePending({ requestId, runId: layout.runId, clientId: clientId.value });
  absent.value = false;
  job.value = await agent.request<PrintJob>('submitPrint', pack);
  for (
    let count = 0;
    count < 15 &&
    job.value &&
    ['QUEUED', 'RECEIVED', 'SUBMITTING'].includes(job.value.state);
    count++
  ) {
    await new Promise((resolve) => setTimeout(resolve, 1000));
    if (disposed) break;
    await query();
  }
}
function clearCompleted() {
  if (newRun.value) {
    savePending(null);
    job.value = null;
    absent.value = false;
  }
}
</script>

<template>
  <div class="silent-print">
    <Button
      size="small"
      type="text"
      :disabled="busy || working || !layout"
      :loading="working"
      @click="perform(() => start('new'))"
    >
      <IconifyIcon icon="lucide:printer-check" />{{
        pending ? $t('designer.checkPrintStatus') : $t('designer.silentPrint')
      }}
    </Button>
    <Button
      size="small"
      type="text"
      :disabled="busy || working || !layout"
      @click="settings"
    >
      <IconifyIcon icon="lucide:settings-2" />{{ $t('designer.printSettings') }}
    </Button>
    <Popover
      v-if="pending"
      placement="bottomRight"
      :trigger="['click', 'hover']"
    >
      <template #content>
        <div class="print-status" role="status">
          <p>{{ $t('designer.job') }}{{ pending.requestId }}</p>
          <p>
            {{
              job?.message ||
              $t('designer.checkTheOriginalJobBeforeSubmittingAgain')
            }}
          </p>
          <p v-for="unit in job?.units" :key="unit.firstPage">
            {{ $t('designer.pageRangeStart') }} {{ unit.firstPage + 1 }}–{{
              unit.lastPage + 1
            }}
            {{ $t('designer.pageRangeSeparator') }} {{ unit.printerName }} ·
            {{ unitStates[unit.state] || unit.state }}
          </p>
          <Button v-if="newRun" size="small" @click="clearCompleted">
            {{ $t('designer.startANewJobForThisReport') }}
          </Button>
          <Popconfirm
            v-if="absent && pending.runId === layout?.runId"
            :title="$t('designer.continueWithTheOriginalJobId')"
            @confirm="perform(() => start('resume'))"
          >
            <Button size="small" :disabled="working || busy">
              {{ $t('designer.resumeJob') }}
            </Button>
          </Popconfirm>
          <Popconfirm
            v-if="absent"
            :title="$t('designer.aMissingRecordDoesNotRuleOut')"
            :ok-text="$t('designer.checkedUnlink')"
            :cancel-text="$t('designer.cancel')"
            @confirm="clearMissing"
          >
            <Button size="small" :disabled="working || busy">
              {{ $t('designer.checkAndUnlinkJob') }}
            </Button>
          </Popconfirm>
          <Popconfirm
            v-if="canReprint"
            :title="$t('designer.checkPrintedOutputFirstReprintingCoversThe')"
            @confirm="perform(() => start('reprint'))"
          >
            <Button size="small" :disabled="working || busy">
              {{ $t('designer.reprintEntireReport') }}
            </Button>
          </Popconfirm>
        </div>
      </template>
      <Button
        size="small"
        type="text"
        :aria-label="$t('designer.viewPrintJobStatus')"
      >
        <IconifyIcon icon="lucide:list-checks" />
      </Button>
    </Popover>
    <Popover v-if="error" placement="bottomRight" :trigger="['click', 'hover']">
      <template #content>
        <Alert :message="error" type="error" show-icon />
      </template>
      <Button
        type="text"
        danger
        size="small"
        :aria-label="$t('designer.viewSilentPrintingError')"
      >
        <IconifyIcon icon="lucide:triangle-alert" />{{
          $t('designer.printNotice')
        }}
      </Button>
    </Popover>
    <Modal
      v-model:open="open"
      :title="$t('designer.localPrintSettings')"
      :width="720"
      :styles="{ body: { maxHeight: '65vh', overflowY: 'auto' } }"
      :confirm-loading="working"
      @ok="saveSettings"
    >
      <Alert v-if="error" :message="error" type="error" show-icon />
      <p>
        {{ $t('designer.localPrintHelp') }}
      </p>
      <Button :loading="working" @click="settings">
        {{ $t('designer.refreshSettings') }}
      </Button>
      <div
        v-for="binding in draft"
        :key="binding.sheetId"
        class="print-binding"
      >
        <div class="sheet-name">
          {{
            definition.sheets.find(
              (s) => s.sysReportSheetId === binding.sheetId,
            )?.sheetName
          }}
        </div>
        <div>
          <label :for="`printer-${binding.sheetId}`">{{
            $t('designer.printer')
          }}</label>
          <Select
            :id="`printer-${binding.sheetId}`"
            v-model:value="selectedPrinters[binding.sheetId]"
            :options="printerOptions"
            :placeholder="$t('designer.chooseAPrinter')"
            @change="
              () => {
                binding.profileId = '';
                binding.profileHash = '';
              }
            "
          />
        </div>
        <div>
          <label :for="`profile-${binding.sheetId}`">{{
            $t('designer.printProfile')
          }}</label>
          <Select
            :id="`profile-${binding.sheetId}`"
            v-model:value="binding.profileId"
            :options="
              profiles
                .filter(
                  (p) => p.printerName === selectedPrinters[binding.sheetId],
                )
                .map((p) => ({
                  value: p.profileId,
                  label: `${p.name} · ${p.printerName} · ${p.width}×${p.height} mm`,
                }))
            "
            :placeholder="$t('designer.chooseACalibratedLocalProfile')"
          />
        </div>
        <div>
          <label :for="`copies-${binding.sheetId}`">{{
            $t('designer.copies')
          }}</label>
          <InputNumber
            :id="`copies-${binding.sheetId}`"
            v-model:value="binding.copies"
            :min="1"
            :max="99"
            :precision="0"
          />
        </div>
      </div>
    </Modal>
  </div>
</template>

<style scoped>
.silent-print {
  display: flex;
  align-items: center;
  gap: 2px;
}
.print-status {
  max-width: 520px;
  overflow-wrap: anywhere;
}
.print-binding {
  display: grid;
  grid-template-columns: 1fr 1.2fr 80px;
  gap: 8px;
  margin-top: 16px;
}
.sheet-name {
  grid-column: 1 / -1;
  font-weight: 500;
}
.print-binding label {
  display: block;
  margin-bottom: 6px;
}
.print-binding :deep(.ant-select),
.print-binding :deep(.ant-input-number) {
  width: 100%;
}
</style>
