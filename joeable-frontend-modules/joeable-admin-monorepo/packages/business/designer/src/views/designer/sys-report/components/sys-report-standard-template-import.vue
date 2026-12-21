<script setup lang="ts">
import type {
  ReportDefinition,
  ReportStandardTemplate,
  ReportStandardTemplateInspection,
} from '../../../../api/designer/sys-report/model';

import { computed, onBeforeUnmount, ref, useId } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { Button, Checkbox, message, Select } from 'antdv-next';

import {
  doImportStandardTemplate,
  doInspectStandardTemplate,
  doStandardTemplates,
} from '../../../../api/designer/sys-report';
import { extractRequestErrorMessage } from '../../../../api/designer/sys-report/sys-report-error';

const emit = defineEmits<{ imported: [definition: ReportDefinition] }>();
const { hasPermission: hasAccessByCodes } = useSysRights();
const fieldId = useId();
const templates = ref<ReportStandardTemplate[]>([]);
const selected = ref<string>();
const inspection = ref<ReportStandardTemplateInspection>();
const updateExisting = ref(false);
const loading = ref(false);
const inspecting = ref(false);
const importing = ref(false);
const error = ref('');
let generation = 0;
let disposed = false;
const canUpdate = computed(() =>
  hasAccessByCodes(['Admin:Designer:SysReport:Design']),
);
const confirmDisabled = computed(
  () =>
    loading.value ||
    inspecting.value ||
    importing.value ||
    !inspection.value ||
    inspection.value.missingDependencies.length > 0 ||
    (!!inspection.value.existing &&
      (!updateExisting.value || !canUpdate.value)),
);

async function loadTemplates() {
  const current = ++generation;
  loading.value = true;
  error.value = '';
  try {
    const result = await doStandardTemplates();
    if (current === generation && !disposed) templates.value = result;
  } catch (error_) {
    if (current === generation && !disposed)
      error.value = extractRequestErrorMessage(
        error_,
        $t('designer.couldNotLoadBuiltInTemplates'),
      );
  } finally {
    if (current === generation && !disposed) loading.value = false;
  }
}

async function inspect(value: unknown) {
  const current = ++generation;
  selected.value = typeof value === 'string' ? value : undefined;
  inspection.value = undefined;
  updateExisting.value = false;
  error.value = '';
  inspecting.value = !!selected.value;
  if (!selected.value) return;
  try {
    const result = await doInspectStandardTemplate(selected.value);
    if (current === generation && !disposed) inspection.value = result;
  } catch (error_) {
    if (current === generation && !disposed)
      error.value = extractRequestErrorMessage(
        error_,
        $t('designer.templateCheckFailed'),
      );
  } finally {
    if (current === generation && !disposed) inspecting.value = false;
  }
}

const [Modal, modalApi] = useVbenModal({
  title: $t('designer.import'),
  onOpenChange(open) {
    generation++;
    selected.value = undefined;
    inspection.value = undefined;
    updateExisting.value = false;
    error.value = '';
    loading.value = false;
    inspecting.value = false;
    templates.value = [];
    if (open) void loadTemplates();
  },
  async onConfirm() {
    if (confirmDisabled.value || !inspection.value || !selected.value) return;
    const current = generation;
    const existing = inspection.value.existing;
    importing.value = true;
    error.value = '';
    modalApi.lock();
    try {
      const result = await doImportStandardTemplate({
        templateCode: selected.value,
        updateExisting: !!existing && updateExisting.value,
        existingReportId: existing?.sysReportId,
        version: existing?.version,
      });
      if (current !== generation || disposed) return;
      await modalApi.close();
      if (disposed) return;
      message.success(
        existing
          ? $t('designer.templateUpdatedStatusUnchanged')
          : $t('designer.imported'),
      );
      emit('imported', result);
    } catch (error_) {
      if (current === generation && !disposed) {
        error.value = extractRequestErrorMessage(
          error_,
          $t('designer.importFailedCheckTheTemplateAgain'),
        );
        inspection.value = undefined;
        updateExisting.value = false;
      }
    } finally {
      importing.value = false;
      modalApi.unlock();
    }
  },
});

onBeforeUnmount(() => {
  disposed = true;
  generation++;
});
defineExpose({ open: () => modalApi.open() });
</script>

<template>
  <Modal
    class="w-[min(680px,calc(100vw-2rem))]"
    :confirm-text="$t('designer.confirmImport')"
    :confirm-disabled="confirmDisabled"
    :confirm-loading="importing"
  >
    <div class="space-y-4">
      <div>
        <label :for="fieldId" class="mb-2 block">{{
          $t('designer.selectTemplate')
        }}</label>
        <Select
          :id="fieldId"
          :value="selected"
          class="w-full"
          :placeholder="$t('designer.chooseABuiltInTemplate')"
          :loading="loading"
          :disabled="loading || importing"
          show-search
          option-filter-prop="label"
          :options="
            templates.map((item) => ({
              value: item.reportCode,
              label: `${item.reportName}（${item.reportCode}）`,
            }))
          "
          @change="inspect"
        />
      </div>
      <p v-if="loading" role="status">
        {{ $t('designer.loadingBuiltInTemplates') }}
      </p>
      <p v-else-if="!templates.length && !error" class="text-muted-foreground">
        {{ $t('designer.noBuiltInTemplatesAvailable') }}
      </p>
      <p v-if="inspecting" role="status">
        {{ $t('designer.checkingTemplateAndDependencies') }}
      </p>
      <div v-if="error" role="alert" class="text-destructive">
        <p>{{ error }}</p>
        <Button
          size="small"
          class="mt-2"
          :disabled="importing"
          @click="selected ? inspect(selected) : loadTemplates()"
        >
          {{ $t('designer.retryCheck') }}
        </Button>
      </div>
      <section
        v-if="inspection"
        class="space-y-3 break-words"
        :aria-label="$t('designer.builtInTemplateCheck')"
      >
        <p>{{ $t('designer.templateCode') }}{{ inspection.reportCode }}</p>
        <p>{{ $t('designer.templateName') }}{{ inspection.reportName }}</p>
        <p>
          {{ inspection.sheetCount }} {{ $t('designer.sheetCount')
          }}{{ inspection.datasetCount }} {{ $t('designer.datasetCount')
          }}{{ inspection.imageCount }} {{ $t('designer.imageCount') }}
        </p>
        <p
          v-for="dependency in inspection.missingDependencies"
          :key="dependency"
          role="alert"
          class="text-destructive"
        >
          {{ $t('designer.missingDeps') }}{{ dependency }}
        </p>
        <template v-if="inspection.existing">
          <p>
            {{ $t('designer.existingTemplate')
            }}{{ inspection.existing.reportName
            }}{{ $t('designer.existingVersion') }}
            {{ inspection.existing.version }}，{{
              inspection.existing.disabled
                ? $t('designer.disabled')
                : $t('designer.enabled')
            }}。
          </p>
          <Checkbox
            v-model:checked="updateExisting"
            :disabled="!canUpdate || importing"
          >
            {{ $t('designer.updateExistingTemplate') }}
          </Checkbox>
          <p class="text-muted-foreground">
            {{ $t('designer.replaceTemplateNote') }}
          </p>
          <p v-if="!canUpdate" role="alert" class="text-destructive">
            {{ $t('designer.youDoNotHavePermissionToUpdate') }}
          </p>
        </template>
        <p v-else>{{ $t('designer.aNewDisabledTemplateWillBeCreated') }}</p>
      </section>
    </div>
  </Modal>
</template>
