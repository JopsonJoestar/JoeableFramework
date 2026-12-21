import type { CustomerBank } from '../src/api/basedata/customer/model';

import { describe, expect, it } from 'vitest';

import {
  copyDetails,
  detailChanges,
  selectDefault,
  tabs,
  validateDetails,
} from '../src/views/basedata/customer/components/details';

function bank(currencyCode: string, customerBankId: string): CustomerBank {
  return {
    currencyCode,
    customerBankId,
    defaulted: true,
    enabled: true,
    version: 0,
    accountNo: '****1234',
  };
}

describe('客户子资料', () => {
  it('按币别切换默认账户，停用账户不能设为默认', () => {
    const original = bank('001', 'one');
    const target = bank('001', 'two');
    const other = bank('002', 'three');
    const details = copyDetails();
    details.banks = [original, target, other];
    expect(validateDetails(details, [])).toEqual({
      tab: 'banks',
      index: 1,
      reason: 'partner.accountDefault',
    });
    selectDefault(details.banks, target, true);
    expect(details.banks.map((row) => row.defaulted)).toEqual([
      false,
      true,
      true,
    ]);
    expect(validateDetails(details, [])).toBeUndefined();
    target.enabled = false;
    selectDefault(details.banks, target, true);
    expect(target.defaulted).toBe(false);
  });

  it('仅提交有权限、有变动的明细，账号掩码不会提交', () => {
    const before = copyDetails();
    before.contacts = [
      { customerContactId: 'one', contactName: '甲' },
      { customerContactId: 'two', contactName: '乙' },
    ];
    before.banks = [bank('001', 'one')];
    const current = structuredClone(before);
    current.contacts.shift();
    current.banks = [{ ...bank('001', 'one'), remark: 'test' }];
    expect(detailChanges(current, before, ['contacts'])).toEqual({
      deletedContactIds: ['one'],
    });
    expect(
      JSON.parse(JSON.stringify(detailChanges(current, before, tabs))),
    ).toEqual({
      deletedContactIds: ['one'],
      banks: [
        {
          customerBankId: 'one',
          currencyCode: '001',
          defaulted: true,
          enabled: true,
          version: 0,
          remark: 'test',
        },
      ],
    });
    expect(detailChanges(before, before, tabs)).toEqual({});
  });
  it('自有货权必须兼具委托人和货主角色', () => {
    const data = copyDetails();
    data.relations.push({ own: true, customerType: 'SHIPPER', enabled: true });
    expect(validateDetails(data, ['ENTRUSTER'])).toMatchObject({
      reason: 'partner.requireShipper',
    });
    expect(validateDetails(data, ['SHIPPER'])).toMatchObject({
      reason: 'partner.requireEntruster',
    });
    expect(validateDetails(data, ['ENTRUSTER', 'SHIPPER'])).toBeUndefined();
    data.relations.push({
      own: false,
      customerId: 'a',
      customerType: 'SHIPPER',
      enabled: true,
    });
    expect(validateDetails(data, ['ENTRUSTER', 'SHIPPER'], 'a')).toMatchObject({
      reason: 'partner.duplicate',
      index: 1,
    });
  });
  it('邮箱和账号校验定位到对应页签和明细行', () => {
    const data = copyDetails();
    data.contacts.push(
      { contactName: '甲' },
      { contactName: '乙', email: 'bad' },
    );
    data.banks.push({ currencyCode: '001', enabled: true, defaulted: false });
    expect(validateDetails(data, [])).toEqual({
      tab: 'contacts',
      index: 1,
      reason: 'partner.invalidEmail',
    });
    expect(validateDetails(data, [], undefined, ['banks'])).toEqual({
      tab: 'banks',
      index: 0,
      reason: 'partner.fullAccount',
    });
  });
});
