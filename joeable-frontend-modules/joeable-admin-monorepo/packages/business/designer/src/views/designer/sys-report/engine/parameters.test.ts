import type { RuntimeParameter } from '../../../../api/designer/sys-report/model';

import { describe, expect, it } from 'vitest';

import { parameterDefaults, validateParameters } from './parameters';

import '../sys-report-test-locale';
const param: RuntimeParameter = {
  paramCode: 'codes',
  paramName: '条件',
  dataType: 'STRING_ARRAY',
  defaultValue: ['default'],
  required: false,
  queryVisible: true,
  controlType: 'MultiSelect',
  control: {},
};
describe('报表条件', () => {
  it('必填值拒绝空白并保留 0 和 false', () => {
    const p: RuntimeParameter = {
      ...param,
      dataType: 'STRING',
      required: true,
      controlType: 'Input',
    };
    for (const value of [null, '   ', '', []])
      expect(() => validateParameters([p], { codes: value })).toThrow('请填写');
    for (const value of [0, false, '001'])
      expect(() => validateParameters([p], { codes: value })).not.toThrow();
  });
  it('按键是否存在应用默认值，显式空值不被覆盖', () => {
    for (const value of [null, false, 0, []])
      expect(parameterDefaults([param], { codes: value }).codes).toEqual(value);
    const values = parameterDefaults([param]);
    (values.codes as string[]).push('other');
    expect(param.defaultValue).toEqual(['default']);
  });
  it('校验多选类型、容量和高精度十进制', () => {
    expect(() => validateParameters([param], { codes: [1] })).toThrow(
      '列表格式不正确',
    );
    expect(() =>
      validateParameters([param], {
        codes: Array.from({ length: 1001 }, () => 'x'),
      }),
    ).toThrow('1000');
    expect(() =>
      validateParameters([{ ...param, required: true }], { codes: [] }),
    ).toThrow('请填写');
    const precise = '12345678901234567890.123456789';
    const values = { codes: [precise, '0'] };
    validateParameters([{ ...param, dataType: 'DECIMAL_ARRAY' }], values);
    expect(values.codes[0]).toBe(precise);
  });
});
