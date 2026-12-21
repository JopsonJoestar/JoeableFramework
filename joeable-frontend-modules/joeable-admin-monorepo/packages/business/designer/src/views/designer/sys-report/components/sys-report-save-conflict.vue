<script setup lang="ts">
import type { ReportDefinition } from '../../../../api/designer/sys-report/model';

import { ref } from 'vue';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { Alert, Button, Input, Modal } from 'antdv-next';

import { doSaveAs } from '../../../../api/designer/sys-report';
import { extractRequestErrorMessage } from '../../../../api/designer/sys-report/sys-report-error';
import { address, cellText } from '../engine/grid';
const props = defineProps<{
  copyOnly?: boolean;
  local: ReportDefinition;
  latest: ReportDefinition;
}>();
const emit = defineEmits<{ close: []; saved: [result: ReportDefinition] }>();
const { hasPermission: hasAccessByCodes } = useSysRights();
const mode = ref<'compare' | 'copy' | 'prompt'>(
  props.copyOnly ? 'copy' : 'prompt',
);
const labels = Object.fromEntries(
  props.latest.datasets.flatMap((d) =>
    d.fields.map((f) => [
      f.sysReportDatasetFieldId,
      `${d.datasetName} · ${f.fieldName}`,
    ]),
  ),
);
const code = ref('');
const name = ref(
  $t('designer.copyName', [
    props.local.reportName.slice(0, 99 - $t('designer.suffix').length),
  ]),
);
const busy = ref(false);
const displayLimit = ref<Record<string, number>>({});
function toggleSheet(event: Event, id: string) {
  const el = event.currentTarget as HTMLDetailsElement;
  displayLimit.value[id] = el.open ? 100 : 0;
}
const error = ref('');
async function saveCopy() {
  if (busy.value) return;
  if (
    !name.value.trim() ||
    !code.value.trim() ||
    code.value.trim() === props.latest.reportCode
  ) {
    error.value = $t('designer.enterANameAndANewUnique');
    return;
  }
  busy.value = true;
  error.value = '';
  try {
    const result = await doSaveAs({
      ...props.local,
      reportName: name.value.trim(),
      reportCode: code.value.trim(),
    });
    emit('saved', result);
  } catch (error_) {
    error.value = extractRequestErrorMessage(
      error_,
      $t('designer.couldNotSaveACopy'),
    );
  } finally {
    busy.value = false;
  }
}
</script>
<template>
  <Modal
    open
    :title="copyOnly ? $t('designer.saveAs') : $t('designer.conflict')"
    :closable="!busy"
    :mask-closable="false"
    @cancel="!busy && emit('close')"
  >
    <p v-if="!copyOnly">
      {{ $t('designer.localVersion') }}{{ local.version }}
      {{ $t('designer.remoteVersion') }}{{ latest.version }}
    </p>
    <p v-if="!copyOnly">
      {{ $t('designer.yourChangesRemainInTheDesignerContinuing') }}
    </p>
    <section v-if="mode === 'compare'" class="comparison">
      <strong>{{ latest.reportName }} · {{ latest.reportCode }}</strong>
      <p>{{ latest.reportDesc }}</p>
      <p>
        {{ $t('designer.dataset') }}
        {{
          latest.datasets.map((d) => d.datasetName).join('、') ||
          $t('designer.none')
        }}
      </p>
      <ul>
        <li v-for="s in latest.sheets" :key="s.sysReportSheetId">
          {{ s.sheetName }} · {{ s.cells.length }} {{ $t('designer.cells') }}
          {{ s.regions.length }} {{ $t('designer.regions') }}
        </li>
      </ul>
      <details
        v-for="s in latest.sheets"
        :key="s.sysReportSheetId"
        @toggle="toggleSheet($event, s.sysReportSheetId)"
      >
        <summary>
          {{ s.sheetName }} {{ $t('designer.latestContentsReadOnly') }}
        </summary>
        <template v-if="s.cells.length">
          <p
            v-for="c in s.cells.slice(0, displayLimit[s.sysReportSheetId] ?? 0)"
            :key="c.id"
          >
            {{ address(c.row, c.column) }} {{ cellText(c, labels) }}
          </p>
          <Button
            v-if="s.cells.length > (displayLimit[s.sysReportSheetId] ?? 0)"
            type="link"
            @click="
              displayLimit[s.sysReportSheetId] =
                (displayLimit[s.sysReportSheetId] ?? 0) + 100
            "
          >
            {{ $t('designer.showMore') }}
          </Button>
        </template>
        <span v-else>{{ $t('designer.emptySheet') }}</span>
      </details>
    </section>
    <section v-if="mode === 'copy'" class="comparison">
      <p>{{ $t('designer.saveTheCurrentDesignAsANew') }}</p>
      <label>
        {{ $t('designer.newTemplateCode')
        }}<Input v-model:value="code" :maxlength="50" :disabled="busy" />
      </label>
      <label>
        {{ $t('designer.newTemplateName')
        }}<Input
          v-model:value="name"
          :maxlength="100"
          :disabled="busy"
          @press-enter="saveCopy"
        />
      </label>
      <Alert v-if="error" type="error" :message="error" show-icon />
    </section>
    <template #footer>
      <Button :disabled="busy" @click="emit('close')">
        {{ $t('designer.keepEditingLabel') }}
      </Button>
      <Button v-if="!copyOnly" :disabled="busy" @click="mode = 'compare'">
        {{ $t('designer.viewLatestVersion') }}
      </Button>
      <Button
        v-if="
          hasAccessByCodes('Admin:Designer:SysReport:Create') &&
          hasAccessByCodes('Admin:Designer:SysReport:Design')
        "
        type="primary"
        :loading="busy"
        @click="mode === 'copy' ? saveCopy() : (mode = 'copy')"
      >
        {{
          mode === 'copy' ? $t('designer.confirmSaveAs') : $t('designer.saveAs')
        }}
      </Button>
    </template>
  </Modal>
</template>
<style scoped>
.comparison {
  max-height: 45vh;
  overflow: auto;
  padding: 12px 2px;
}
.comparison label {
  display: block;
  margin-bottom: 12px;
}
.comparison summary {
  cursor: pointer;
}
</style>
