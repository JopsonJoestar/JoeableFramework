<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { ChildRow } from '../customer-details';

import type {
  CustomerBank,
  CustomerContact,
  CustomerRelation,
} from '#/api/basedata/customer/model';

import { markRaw, watch } from 'vue';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';

import { getCustomerAccount } from '#/api/basedata/customer';
import { CurrencySelect, CustomerSelect } from '#/components/basedata';

import SecureNumber from './customer-secure-number.vue';

const props = defineProps<{ row: ChildRow; readonly: boolean }>();
const emit = defineEmits<{ change: [patch: Partial<ChildRow>] }>();
const { hasPermission } = useSysRights();

function contactFields(contact: CustomerContact): VbenFormSchema[] {
  return [
    {
      component: 'Input',
      fieldName: 'contactName',
      label: $t('partner.contactName'),
      defaultValue: contact.contactName,
      componentProps: { maxlength: 100 },
      rules: 'required',
    },
    {
      component: 'Input',
      fieldName: 'contactNameEn',
      label: $t('partner.contactNameEn'),
      defaultValue: contact.contactNameEn,
      componentProps: { maxlength: 100 },
    },
    {
      component: 'JoeDictSelect',
      fieldName: 'gender',
      label: $t('partner.gender'),
      defaultValue: contact.gender,
      componentProps: { dictCode: 'GENDER', allowClear: true },
    },
    {
      component: 'Input',
      fieldName: 'duty',
      label: $t('partner.duty'),
      defaultValue: contact.duty,
      componentProps: { maxlength: 100 },
    },
    {
      component: 'Input',
      fieldName: 'mobile',
      label: $t('partner.mobile'),
      defaultValue: contact.mobile,
      componentProps: { maxlength: 50 },
    },
    {
      component: 'Input',
      fieldName: 'phone',
      label: $t('partner.phone'),
      defaultValue: contact.phone,
      componentProps: { maxlength: 50 },
    },
    {
      component: 'Input',
      fieldName: 'fax',
      label: $t('partner.fax'),
      defaultValue: contact.fax,
      componentProps: { maxlength: 50 },
    },
    {
      component: 'Input',
      fieldName: 'email',
      label: $t('partner.email'),
      defaultValue: contact.email,
      componentProps: { maxlength: 255 },
    },
  ];
}

function bankFields(bank: CustomerBank): VbenFormSchema[] {
  const id = bank.customerBankId;
  return [
    {
      component: markRaw(CurrencySelect),
      modelPropName: 'value',
      fieldName: 'currencyCode',
      label: $t('partner.currencyCode'),
      defaultValue: bank.currencyCode,
      rules: 'selectRequired',
    },
    {
      component: markRaw(SecureNumber),
      modelPropName: 'value',
      fieldName: 'accountNo',
      label: $t('partner.accountNo'),
      defaultValue: bank.accountNo,
      rules: 'required',
      formItemClass: '@[520px]:col-span-2',
      componentProps: {
        maxlength: 100,
        existing: !!id,
        reveal:
          id && hasPermission('Ecwms:BaseData:Customer:Account')
            ? () => getCustomerAccount(id)
            : undefined,
      },
    },
    {
      component: 'Input',
      fieldName: 'bankNameCn',
      label: $t('partner.bankNameCn'),
      defaultValue: bank.bankNameCn,
      componentProps: { maxlength: 100 },
    },
    {
      component: 'Input',
      fieldName: 'bankNameEn',
      label: $t('partner.bankNameEn'),
      defaultValue: bank.bankNameEn,
      componentProps: { maxlength: 100 },
    },
    {
      component: 'Input',
      fieldName: 'accountNameCn',
      label: $t('partner.accountNameCn'),
      defaultValue: bank.accountNameCn,
      componentProps: { maxlength: 255 },
    },
    {
      component: 'Input',
      fieldName: 'accountNameEn',
      label: $t('partner.accountNameEn'),
      defaultValue: bank.accountNameEn,
      componentProps: { maxlength: 255 },
    },
    {
      component: 'Switch',
      fieldName: 'defaulted',
      label: $t('partner.defaulted'),
      defaultValue: bank.defaulted,
      dependencies: {
        triggerFields: ['currencyCode', 'enabled'],
        resolve: ({ values }) => ({
          disabled: !values.enabled || !values.currencyCode,
        }),
      },
    },
  ];
}

function relationFields(relation: CustomerRelation): VbenFormSchema[] {
  return [
    {
      component: 'JoeDictSelect',
      fieldName: 'customerType',
      label: $t('partner.partnerRole'),
      defaultValue: relation.customerType,
      rules: 'selectRequired',
      componentProps: {
        dictCode: 'CUSTOMER_TYPE',
        allowedCodes: ['SHIPPER', 'SUPPLIER', 'CARRIER', 'PROVIDER'],
      },
    },
    {
      component: markRaw(CustomerSelect),
      modelPropName: 'value',
      fieldName: 'customerId',
      label: $t('partner.partnerName'),
      defaultValue: relation.customerId,
      dependencies: {
        triggerFields: ['customerType', 'own'],
        resolve: ({ values }) => ({
          disabled: !values.customerType || !!values.own,
          required: !values.own,
          componentProps: {
            customerType: values.customerType,
            placeholder: values.own ? $t('partner.own') : undefined,
          },
        }),
      },
    },
    {
      component: 'Switch',
      fieldName: 'own',
      label: $t('partner.own'),
      defaultValue: relation.own,
      dependencies: {
        triggerFields: ['customerType'],
        resolve: ({ values }) => ({
          disabled: values.customerType !== 'SHIPPER',
        }),
      },
    },
  ];
}

function fields(row: ChildRow): VbenFormSchema[] {
  if ('contactName' in row) return contactFields(row);
  const entries = 'defaulted' in row ? bankFields(row) : relationFields(row);
  entries.push({
    component: 'Switch',
    fieldName: 'enabled',
    label: $t('common.status.enabled'),
    defaultValue: row.enabled,
  });
  return entries;
}

const schema: VbenFormSchema[] = [
  ...fields(props.row),
  {
    component: 'Input',
    fieldName: 'remark',
    label: $t('common.field.remark'),
    defaultValue: props.row.remark,
    componentProps: { maxlength: 500 },
    formItemClass: 'col-span-full',
  },
];
const [Form, form] = useVbenForm({
  schema,
  layout: 'horizontal',
  commonConfig: { disabled: props.readonly },
  handleValuesChange(values, changed) {
    if (props.readonly) return;
    const patch = Object.fromEntries(
      changed.map((field) => [field, values[field]]),
    );
    if (changed.includes('customerType')) {
      patch.own = false;
      patch.customerId = undefined;
      void form.setValues({ own: false, customerId: undefined });
    } else if (changed.includes('own')) {
      patch.customerId = undefined;
      void form.setFieldValue('customerId', undefined, false);
    }
    if (
      'defaulted' in props.row &&
      (changed.includes('currencyCode') || !values.enabled)
    ) {
      patch.defaulted = false;
    }
    emit('change', patch);
  },
});

// 同币别其他账户成为默认账户时，父表会取消当前行的默认状态。
watch(
  () => 'defaulted' in props.row && props.row.defaulted,
  (value) => {
    if (form.isMounted && value !== form.form.values.defaulted)
      void form.setFieldValue('defaulted', value, false);
  },
);
</script>
<template>
  <Form />
</template>
