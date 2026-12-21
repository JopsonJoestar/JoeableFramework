<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { ValidationRequestConfig } from '@joeable/core/api/request';

import type { FormValues } from '@vben/common-ui';

import type { Issue } from '../customer-details';

import type {
  ChildTab,
  CustomerChanges,
  CustomerDetail,
} from '#/api/basedata/customer/model';
import type { EditorMode } from '#/components/basedata/use-catalog-editor';

import {
  computed,
  markRaw,
  nextTick,
  ref,
  shallowRef,
  useTemplateRef,
  watch,
} from 'vue';
import { onBeforeRouteLeave } from 'vue-router';

import { confirm } from '@vben/common-ui';
import { Plus } from '@vben/icons';

import { formValidation, useVbenForm, z } from '@joeable/core/adapter/form';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { Button, message, Tabs } from 'antdv-next';

import {
  getCustomerById,
  saveCustomer,
  saveCustomerDetails,
} from '#/api/basedata/customer';
import {
  CountrySelect,
  CustomerSelect,
  OrgSelect,
} from '#/components/basedata';

import {
  copyDetails,
  detailChanges,
  permissions,
  tabs,
  validateDetails,
} from '../customer-details';
import DetailRows from './customer-detail-rows.vue';

const { mode, row = undefined } = defineProps<{
  mode: EditorMode;
  row?: CustomerDetail;
}>();
const emit = defineEmits<{ closed: [saved: boolean, again?: boolean] }>();
const { currentRights, hasPermission } = useSysRights();
const creating = mode === 'create';
const readonly = mode === 'detail';
const title = {
  create: 'partner.customerCreate',
  edit: 'partner.customerEdit',
  detail: 'partner.customerDetail',
};
const required = z
  .string({ error: $t('common.message.required') })
  .regex(/\S/, $t('common.message.required'));
const schema: VbenFormSchema[] = [
  {
    component: 'Input',
    fieldName: 'customerCode',
    label: $t('partner.customerCode'),
    defaultValue: row?.customerCode ?? undefined,
    componentProps: { maxlength: 50, disabled: !creating },
    rules: required.max(50),
  },
  {
    component: 'Input',
    fieldName: 'customerName',
    label: $t('partner.customerName'),
    defaultValue: row?.customerName ?? undefined,
    componentProps: { maxlength: 100, disabled: readonly },
    rules: required.max(100),
  },
  {
    component: markRaw(OrgSelect),
    modelPropName: 'value',
    fieldName: 'sysOrgId',
    label: $t('partner.sysOrgId'),
    componentProps: { disabled: readonly, allowClear: false },
    defaultValue: row?.sysOrgId ?? currentRights.value?.sysOrgId,
    rules: 'selectRequired',
  },
  {
    component: 'JoeDictSelect',
    fieldName: 'customerTypes',
    label: $t('partner.customerTypes'),
    componentProps: {
      disabled: readonly,
      multiple: true,
      dictCode: 'CUSTOMER_TYPE',
    },
    defaultValue: row?.customerTypes ?? [],
    rules: z.array(z.string()).min(1, $t('common.message.required')),
  },
  {
    component: 'Input',
    fieldName: 'customerNameCn',
    label: $t('partner.customerNameCn'),
    defaultValue: row?.customerNameCn ?? undefined,
    componentProps: { maxlength: 255, disabled: readonly },
  },
  {
    component: 'Input',
    fieldName: 'customerNameEn',
    label: $t('partner.customerNameEn'),
    defaultValue: row?.customerNameEn ?? undefined,
    componentProps: { maxlength: 255, disabled: readonly },
  },
  {
    component: markRaw(CountrySelect),
    modelPropName: 'value',
    fieldName: 'countryCode',
    label: $t('partner.countryCode'),
    defaultValue: row?.countryCode ?? undefined,
    componentProps: { disabled: readonly },
  },
  {
    component: markRaw(CustomerSelect),
    modelPropName: 'value',
    fieldName: 'parentCustomerId',
    label: $t('partner.parentCustomerId'),
    defaultValue: row?.parentCustomerId ?? undefined,
    componentProps: { disabled: readonly },
  },
  {
    component: 'Input',
    fieldName: 'helpCode',
    label: $t('partner.helpCode'),
    defaultValue: row?.helpCode ?? undefined,
    componentProps: { maxlength: 255, disabled: readonly },
  },
  {
    component: 'Input',
    fieldName: 'postalCode',
    label: $t('partner.postalCode'),
    defaultValue: row?.postalCode ?? undefined,
    componentProps: { maxlength: 20, disabled: readonly },
  },
  {
    component: 'Switch',
    fieldName: 'internal',
    label: $t('partner.internal'),
    componentProps: { disabled: readonly },
    defaultValue: row?.internal ?? false,
  },
  {
    component: 'Switch',
    fieldName: 'enabled',
    label: $t('common.status.enabled'),
    componentProps: { disabled: !creating },
    defaultValue: row?.enabled ?? true,
  },
  {
    component: 'Input',
    fieldName: 'address',
    label: $t('partner.address'),
    defaultValue: row?.address ?? undefined,
    componentProps: { maxlength: 500, disabled: readonly },
    formItemClass: 'col-span-full',
  },
  {
    component: 'Textarea',
    fieldName: 'remark',
    label: $t('common.field.remark'),
    defaultValue: row?.remark ?? undefined,
    componentProps: { maxlength: 500, disabled: readonly, rows: 2 },
    formItemClass: 'col-span-full',
  },
];
const roles = ref<string[]>(row?.customerTypes ?? []);
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  schema,
  handleValuesChange(values, changed) {
    if (changed.includes('customerTypes'))
      roles.value = values.customerTypes ?? [];
  },
});

const allowed = tabs.filter((tab) => hasPermission(permissions[tab]));
const tab = ref<ChildTab>(allowed[0] ?? 'contacts');
const details = ref(copyDetails(row));
const baseline = shallowRef(copyDetails(row));
const version = ref(row?.version);
const maintaining = ref(false);
const saving = ref(false);
const issue = ref<Issue>();
const rows = useTemplateRef('rows');
const additions = {
  contacts: 'partner.addContact',
  banks: 'partner.addBank',
  relations: 'partner.addRelation',
};
const operational = computed(() => !readonly || maintaining.value);
const sections = computed(() =>
  allowed.map((key) => ({
    key,
    label: `${$t(`partner.${key}`)} (${details.value[key].length})`,
  })),
);
const changes = computed(() =>
  detailChanges(details.value, baseline.value, allowed),
);
let savedTab = false;
let closing = false;

watch(
  details,
  () => {
    issue.value = undefined;
  },
  { deep: true },
);

async function canLeave() {
  if (closing) return true;
  if (saving.value) return false;
  const current: FormValues = await form.getValues();
  const initial: Partial<FormValues> = form.getLatestSubmissionValues();
  const basicChanged =
    !readonly &&
    Object.keys(current).some(
      (key) =>
        JSON.stringify(current[key] ?? '') !==
        JSON.stringify(initial[key] ?? ''),
    );
  if (!basicChanged && Object.keys(changes.value).length === 0) return true;
  try {
    await confirm({
      title: $t('common.message.discardTitle'),
      content: $t('common.message.discardContent'),
      confirmText: $t('common.action.discardChanges'),
      cancelText: $t('common.action.continueEditing'),
      icon: 'warning',
    });
    return true;
  } catch {
    return false;
  }
}
onBeforeRouteLeave(canLeave);
async function cancel() {
  if (await canLeave()) emit('closed', savedTab);
}
async function locate(item: Issue) {
  issue.value = item;
  tab.value = item.tab;
  await nextTick();
  await rows.value?.locate(item.index);
}
function add() {
  const draft = details.value;
  switch (tab.value) {
    case 'contacts': {
      draft.contacts.push({ contactName: '' });
      break;
    }
    case 'banks': {
      draft.banks.push({ enabled: true, defaulted: false });
      break;
    }
    case 'relations': {
      draft.relations.push({
        enabled: true,
        own: false,
        customerType: 'SHIPPER',
      });
      break;
    }
  }
  void rows.value?.locate(draft[tab.value].length - 1);
}

function validation(payload: CustomerChanges): ValidationRequestConfig {
  const main = formValidation(form);
  return {
    onValidationError(errors) {
      const unmatched = main.onValidationError?.(errors) ?? errors;
      for (const error of unmatched) {
        const match = error.field?.match(
          /^(contacts|banks|relations)\[(\d+)\]/,
        );
        if (!match) continue;
        const key = match[1] as ChildTab;
        const index = Number(match[2]);
        const submitted = payload[key]?.[index];
        if (!submitted) continue;
        const all = details.value[key];
        const idField = {
          contacts: 'customerContactId',
          banks: 'customerBankId',
          relations: 'customerRelationId',
        }[key];
        const original = Reflect.get(submitted, idField);
        const position = all.findIndex((entry) =>
          original
            ? Reflect.get(entry, idField) === original
            : entry === submitted,
        );
        tab.value = key;
        void rows.value?.locate(position);
        break;
      }
      return unmatched;
    },
  };
}

async function save(again = false) {
  if (saving.value || readonly) return;
  saving.value = true;
  try {
    const { valid } = await form.validate();
    if (!valid) return;
    const values: FormValues = await form.getValues();
    if (row && row.customerId === values.parentCustomerId) {
      form.form.setFieldError('parentCustomerId', $t('partner.requireParent'));
      form.scrollToFirstError('parentCustomerId');
      return;
    }
    const problem = validateDetails(
      details.value,
      values.customerTypes,
      row?.customerId,
      allowed,
    );
    if (problem) {
      await locate(problem);
      return;
    }
    const { enabled, ...basic } = values;
    const payload = changes.value;
    await saveCustomer(
      {
        ...basic,
        ...(row
          ? {
              customerId: row.customerId,
              customerCode: row.customerCode,
              version: version.value,
            }
          : { enabled }),
        ...payload,
      },
      validation(payload),
    );
    closing = true;
    message.success($t('common.message.saved'));
    emit('closed', true, again);
  } catch {
    // 请求层负责提示。保留当前表单和未保存明细。
  } finally {
    saving.value = false;
  }
}

async function saveTab() {
  if (saving.value || !row || version.value === undefined) return;
  const key = tab.value;
  const payload = detailChanges(details.value, baseline.value, [key]);
  if (Object.keys(payload).length === 0) {
    maintaining.value = false;
    return;
  }
  const problem = validateDetails(
    details.value,
    row.customerTypes,
    row.customerId,
    [key],
  );
  if (problem) {
    await locate(problem);
    return;
  }
  saving.value = true;
  try {
    await saveCustomerDetails(
      key,
      { ...row, version: version.value },
      payload,
      validation(payload),
    );
    savedTab = true;
    const fresh = await getCustomerById(row.customerId);
    if (Number(fresh.version) !== Number(version.value) + 1) {
      message.warning($t('partner.stale'));
      return;
    }
    version.value = fresh.version;
    details.value = { ...details.value, [key]: copyDetails(fresh)[key] };
    baseline.value = { ...baseline.value, [key]: copyDetails(fresh)[key] };
    maintaining.value = false;
    message.success($t('common.message.saved'));
  } catch {
    // 提交失败时保留当前页签。
  } finally {
    saving.value = false;
  }
}
</script>
<template>
  <div class="@container flex h-full min-h-0 min-w-0 flex-col gap-3">
    <header
      class="card-box flex shrink-0 flex-wrap items-center justify-between gap-3 px-4 py-3"
    >
      <div class="flex min-w-0 items-center gap-3">
        <Button type="link" class="px-0" :disabled="saving" @click="cancel">
          ← {{ $t('partner.back') }}
        </Button>
        <h2 class="truncate text-base font-semibold">
          {{ $t(title[mode]) }}
        </h2>
        <span
          v-if="row"
          class="hidden truncate text-sm text-muted-foreground @[660px]:block"
        >
          {{ row.customerName }}
        </span>
      </div>
      <div v-if="!readonly" class="flex flex-wrap gap-2">
        <Button :disabled="saving" @click="cancel">
          {{ $t('partner.cancel') }}
        </Button>
        <Button v-if="creating" :disabled="saving" @click="save(true)">
          {{ $t('partner.continue') }}
        </Button>
        <Button type="primary" :loading="saving" @click="save()">
          {{ $t('common.action.save') }}
        </Button>
      </div>
    </header>
    <div class="min-h-0 flex-1 space-y-3 overflow-y-auto" :inert="saving">
      <section class="card-box p-3 @[520px]:p-5">
        <h3 class="mb-5 text-sm font-semibold">
          {{ $t('common.field.basic') }}
        </h3>
        <Form />
      </section>
      <section
        v-if="sections.length"
        class="card-box p-3 pt-1 @[520px]:px-5 @[520px]:pb-5"
      >
        <Tabs v-model:active-key="tab" :items="sections" />
        <div class="mb-4 flex flex-wrap items-center gap-3">
          <span v-if="tab === 'banks'" class="text-sm text-muted-foreground">
            {{ $t('partner.defaultHint') }}
          </span>
          <span
            v-if="tab === 'relations' && !roles.includes('ENTRUSTER')"
            class="text-sm text-muted-foreground"
          >
            {{ $t('partner.requireEntruster') }}
          </span>
          <div class="ms-auto flex flex-wrap gap-2">
            <Button v-if="!operational" @click="maintaining = true">
              {{ $t('partner.editDetails') }}
            </Button>
            <template v-else>
              <Button
                :disabled="tab === 'relations' && !roles.includes('ENTRUSTER')"
                @click="add"
              >
                <template #icon><Plus class="size-4" /></template>

                {{ $t(additions[tab]) }}
              </Button>
              <Button v-if="row" :loading="saving" @click="saveTab">
                {{ $t('partner.saveChanges') }}
              </Button>
            </template>
          </div>
        </div>
        <DetailRows
          ref="rows"
          v-model="details"
          :issue="issue"
          :tab="tab"
          :readonly="!operational"
        />
      </section>
    </div>
  </div>
</template>
