import type { ChildTab } from '../src/api/basedata/customer/model';
import type { Details } from '../src/views/basedata/customer/customer-details';

import { createApp, h, nextTick, ref } from 'vue';

import { globalShareState } from '@vben/common-ui';

import { initSetupVbenForm } from '@joeable/core/adapter/form';
import { afterEach, assert, beforeAll, expect, it, vi } from 'vitest';

import DetailRows from '../src/views/basedata/customer/components/customer-detail-rows.vue';
import {
  copyDetails,
  detailChanges,
  tabs,
} from '../src/views/basedata/customer/customer-details';

vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({ hasPermission: () => false }),
}));
vi.mock('#/api/basedata/customer', () => ({ getCustomerAccount: vi.fn() }));
vi.mock('@joeable/ui', () => ({ JoeTableAction: () => h('span') }));
vi.mock('antdv-next', () => ({ Button: 'button', Input: 'input' }));
vi.mock('#/components/basedata', () => ({
  CurrencySelect: (props: Record<string, unknown>) =>
    h('input', {
      'data-field': 'currencyCode',
      disabled: props.disabled,
      value: props.value,
    }),
  CustomerSelect: (props: Record<string, unknown>) =>
    h('input', {
      'data-field': 'customerId',
      disabled: props.disabled,
      value: props.value,
    }),
}));

interface FieldProps {
  name: string;
  disabled?: boolean;
  value?: string;
  modelValue?: string;
  checked?: boolean;
  'onUpdate:value'?: (value: string) => void;
  'onUpdate:modelValue'?: (value: string) => void;
  'onUpdate:checked'?: (value: boolean) => void;
}
beforeAll(async () => {
  globalShareState.setComponents({
    Input: (props: FieldProps) =>
      h('input', {
        'data-field': props.name,
        value: props.value,
        disabled: props.disabled,
        onInput: (event: Event) =>
          props['onUpdate:value']?.((event.target as HTMLInputElement).value),
      }),
    JoeDictSelect: (props: FieldProps) =>
      h('input', {
        'data-field': props.name,
        value: props.modelValue,
        disabled: props.disabled,
        onInput: (event: Event) =>
          props['onUpdate:modelValue']?.(
            (event.target as HTMLInputElement).value,
          ),
      }),
    Switch: (props: FieldProps) =>
      h('button', {
        'data-field': props.name,
        'aria-checked': String(props.checked),
        disabled: props.disabled,
        type: 'button',
        onClick: () => props['onUpdate:checked']?.(!props.checked),
      }),
  });
  await initSetupVbenForm();
});
const root = document.createElement('div');
let app: ReturnType<typeof createApp>;
afterEach(() => {
  app.unmount();
  root.remove();
});
async function mount(
  tab: ChildTab,
  initial: Partial<Details>,
  readonly = false,
) {
  const draft = ref({ ...copyDetails(), ...initial });
  app = createApp({
    render() {
      return h(DetailRows, { tab, readonly, modelValue: draft.value });
    },
  });
  document.body.append(root);
  app.mount(root);
  await nextTick();
  await nextTick();
  return draft;
}
function control(index: number, name: string) {
  const field = root.querySelector<HTMLInputElement>(
    `[data-row="${index}"] [data-field="${name}"]`,
  );
  assert.isNotNull(field);
  return field;
}
function expectHorizontal(name: string, label: string) {
  const field = control(0, name);
  const line = field.closest('.flex-row');
  assert.isNotNull(line);
  expect(line.textContent).toContain(label);
  const grid = field.closest('form')?.firstElementChild;
  assert.isOk(grid);
  expect(grid.classList.contains('grid-cols-1')).toBe(true);
}
it('每个联系人独立编辑，提交只包含更改后的行', async () => {
  const original = {
    contacts: [
      { customerContactId: 'a', contactName: '甲' },
      { customerContactId: 'b', contactName: '乙' },
    ],
    banks: [],
    relations: [],
  };
  const draft = await mount('contacts', structuredClone(original));
  expectHorizontal('contactName', 'partner.contactName');
  const input = control(1, 'contactName');
  input.value = '丙';
  input.dispatchEvent(new Event('input'));
  await nextTick();
  expect(control(0, 'contactName').value).toBe('甲');
  expect(detailChanges(draft.value, original, tabs)).toEqual({
    contacts: [{ customerContactId: 'b', contactName: '丙' }],
  });
});
it('切换默认账户时同步同币别其他行，停用时取消默认', async () => {
  const draft = await mount('banks', {
    banks: [
      { currencyCode: '001', enabled: true, defaulted: true },
      { currencyCode: '001', enabled: true, defaulted: false },
      { currencyCode: '002', enabled: true, defaulted: true },
    ],
  });
  expectHorizontal('currencyCode', 'partner.currencyCode');
  control(1, 'defaulted').click();
  await vi.waitFor(() =>
    expect(control(0, 'defaulted').getAttribute('aria-checked')).toBe('false'),
  );
  expect(draft.value.banks.map((row) => row.defaulted)).toEqual([
    false,
    true,
    true,
  ]);
  control(1, 'enabled').click();
  await vi.waitFor(() => expect(control(1, 'defaulted').disabled).toBe(true));
  expect(control(1, 'defaulted').getAttribute('aria-checked')).toBe('false');
  expect(draft.value.banks.map((row) => row.defaulted)).toEqual([
    false,
    false,
    true,
  ]);
});
it('合作角色变化时清空不再适用的合作方和自有货权', async () => {
  const draft = await mount('relations', {
    relations: [
      { customerType: 'SHIPPER', customerId: 'a', own: true, enabled: true },
    ],
  });
  expectHorizontal('customerType', 'partner.partnerRole');
  const role = control(0, 'customerType');
  role.value = 'SUPPLIER';
  role.dispatchEvent(new Event('input'));
  await vi.waitFor(() => expect(control(0, 'own').disabled).toBe(true));
  expect(draft.value.relations[0]).toMatchObject({
    own: false,
    customerType: 'SUPPLIER',
    customerId: undefined,
  });
  expect(control(0, 'customerId').disabled).toBe(false);
});
it('只读明细不可改变账户及默认状态', async () => {
  await mount(
    'banks',
    { banks: [{ currencyCode: '001', enabled: true, defaulted: true }] },
    true,
  );
  expect(control(0, 'currencyCode').disabled).toBe(true);
  expect(control(0, 'defaulted').disabled).toBe(true);
  expect(control(0, 'enabled').disabled).toBe(true);
});
