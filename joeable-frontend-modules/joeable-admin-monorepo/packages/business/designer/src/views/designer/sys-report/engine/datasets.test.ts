import { describe, expect, it } from 'vitest';

import {
  API,
  datasetReferences,
  jsonTable,
  newDataset,
  STATIC_JSON,
  synchronizeFields,
  validateDatasetChange,
} from './datasets';
import { clone, defaultStyle, newId, newReport, ReportHistory } from './model';
import { requiredValue } from './required-value';

import '../sys-report-test-locale';
function fixture() {
  const definition = newReport();
  const dataset = newDataset(definition);
  dataset.providerCode = 'test.provider';
  dataset.fields.push({
    sysReportDatasetFieldId: newId(),
    fieldCode: 'amount',
    fieldName: '金额',
    dataType: 'DECIMAL',
    format: { pattern: '#,##0.00' },
  });
  definition.datasets.push(dataset);
  return { definition, dataset, field: requiredValue(dataset.fields[0]) };
}
describe('数据集草稿和同步', () => {
  it('空数组保留字段，非空记录缺少所有键时仍须报告缺失', () => {
    const { definition, dataset } = fixture();
    dataset.providerCode = STATIC_JSON;
    const empty = { fields: [], parameters: [], conflictingPaths: [] };
    expect(
      synchronizeFields(definition, dataset, { ...empty, rowCount: 0 }).fields,
    ).toEqual(dataset.fields);
    expect(
      synchronizeFields(definition, dataset, { ...empty, rowCount: 1 }).changes,
    ).toMatchObject([{ kind: '移除', fieldCode: 'amount' }]);
  });
  it('业务数据显式映射不能与其他参数隐式同名目标重复', () => {
    const definition = newReport();
    const ds = newDataset(definition, 'business');
    ds.providerCode = 'orders';
    ds.config = {
      parameterMappings: { second: 'first' },
    };
    ds.params = ['first', 'second'].map((paramCode) => ({
      paramCode,
      paramName: paramCode,
      sysReportDatasetParamId: newId(),
      dataType: 'STRING',
      controlType: 'Input',
      required: true,
      queryVisible: false,
      control: {},
    }));
    expect(() => validateDatasetChange(definition, ds)).toThrow(/重复/);
  });
  it.each(['business', 'api', 'json'] as const)(
    '%s 数据集优先使用 data，并跳过已占用编码',
    (source) => {
      const definition = newReport();
      const first = newDataset(definition, source);
      expect(first.datasetCode).toBe('data');
      definition.datasets.push(first);
      expect(newDataset(definition, source).datasetCode).toBe('data1');
      definition.datasets.push({ ...first, datasetCode: 'data2' });
      expect(newDataset(definition, source).datasetCode).toBe('data1');
      definition.datasets.push({ ...first, datasetCode: 'data1' });
      expect(newDataset(definition, source).datasetCode).toBe('data3');
      definition.datasets.shift();
      expect(newDataset(definition, source).datasetCode).toBe('data');
    },
  );
  it('字段编码即来源键，拒绝嵌套路径、危险名称和重复编码', () => {
    const { definition, dataset, field } = fixture();
    for (const code of [
      'order.amount',
      'items[0]',
      '__proto__',
      'constructor',
      'prototype',
    ]) {
      field.fieldCode = code;
      expect(() => validateDatasetChange(definition, dataset)).toThrow(
        '字段编码',
      );
    }
    field.fieldCode = 'amount';
    dataset.fields.push({ ...field, sysReportDatasetFieldId: newId() });
    expect(() => validateDatasetChange(definition, dataset)).toThrow('重复');
  });
  it('外部 api 数据集默认使用 POST JSON，空结果保留手工日期声明', () => {
    const definition = newReport();
    const dataset = newDataset(definition, 'api');
    expect(dataset.providerCode).toBe(API);
    expect(dataset.config).toEqual({
      url: '',
      authRef: '',
      method: 'POST',
      parameterMode: 'JSON',
      resultPath: '',
      parameterMappings: {},
    });
    dataset.config.url = 'https://external.example/report/orders';
    dataset.fields = [
      {
        sysReportDatasetFieldId: newId(),
        fieldCode: 'time',
        fieldName: '时间',
        dataType: 'DATETIME',
        format: {},
      },
    ];
    validateDatasetChange(definition, dataset);
    expect(
      synchronizeFields(definition, dataset, {
        fields: [],
        parameters: [],
        conflictingPaths: [],
      }).fields,
    ).toEqual(dataset.fields);
    expect(
      requiredValue(
        synchronizeFields(definition, dataset, {
          fields: [{ ...requiredValue(dataset.fields[0]), dataType: 'STRING' }],
          parameters: [],
          conflictingPaths: [],
        }).fields[0],
      ).dataType,
    ).toBe('DATETIME');
  });
  it('已引用的 API 服务、路径、方法、参数位置和数据路径不能被更换', () => {
    const { definition, dataset, field } = fixture();
    dataset.providerCode = API;
    dataset.config = {
      url: 'https://external.example/report/orders',
      authRef: '',
      method: 'POST',
      parameterMode: 'JSON',
      resultPath: 'data',
    };
    requiredValue(definition.sheets[0]).cells.push({
      id: newId(),
      row: 0,
      column: 0,
      value: '',
      binding: {
        datasetId: dataset.sysReportDatasetId,
        fieldId: field.sysReportDatasetFieldId,
      },
      style: defaultStyle(),
      conditions: [],
    });
    for (const [key, value] of Object.entries({
      url: 'https://external.example/report/other',
      authRef: 'partner',
      method: 'GET',
      parameterMode: 'QUERY',
      resultPath: 'data.items',
    })) {
      const draft = clone(dataset);
      draft.config[key] = value;
      if (key === 'method') draft.config.parameterMode = 'QUERY';
      expect(() => validateDatasetChange(definition, draft, dataset)).toThrow(
        '更换来源',
      );
    }
  });
  it('api 参数映射拒绝重复、危险名称和不允许的路径', () => {
    const definition = newReport();
    const dataset = newDataset(definition, 'api');
    dataset.config.url = 'file:///secret';
    expect(() => validateDatasetChange(definition, dataset)).toThrow(
      '外部 HTTP(S)',
    );
    dataset.config.url = 'https://external.example/report/orders';
    dataset.params = ['a', 'b'].map((paramCode) => ({
      sysReportDatasetParamId: newId(),
      paramCode,
      paramName: paramCode,
      dataType: 'STRING',
      required: false,
      queryVisible: true,
      controlType: 'Input',
      control: {},
    }));
    dataset.config.parameterMappings = { a: 'same', b: 'same' };
    expect(() => validateDatasetChange(definition, dataset)).toThrow('重复');
    dataset.config.parameterMappings = { a: '__proto__' };
    expect(() => validateDatasetChange(definition, dataset)).toThrow('无效');
  });
  it.each([
    'row.amount',
    "SUM(group['amount'])",
    "'row.amount'",
    "string.contains('group.amount', 'amount')",
  ])('按区域区分同名字段与字符串 %s', (expression) => {
    const { definition, dataset, field } = fixture();
    const other = fixture().dataset;
    other.datasetCode = 'returns';
    definition.datasets.push(other);
    const sheet = requiredValue(definition.sheets[0]);
    sheet.regions.push({
      id: newId(),
      startRow: 6,
      endRow: 6,
      startColumn: 0,
      endColumn: 4,
      type: 'DETAIL',
      datasetId: dataset.sysReportDatasetId,
      direction: 'ROWS',
      headerRows: 0,
      footerRows: 0,
      groupFieldIds: [],
      aggregate: 'SUM',
    });
    sheet.cells.push({
      id: newId(),
      row: 6,
      column: 3,
      expression,
      value: '',
      style: defaultStyle(),
      conditions: [],
    });
    expect(datasetReferences(definition, other, other.fields[0])).toEqual([]);
    expect(datasetReferences(definition, dataset, field)).toEqual(
      /^(row|SUM)/.test(expression) ? ['Sheet1 · D7'] : [],
    );
  });

  it('方括号和点号表达式引用均受保护，JSON 明确选择的日期类型不被重新推断覆盖', () => {
    const { definition, dataset, field } = fixture();
    requiredValue(definition.sheets[0]).cells.push({
      id: newId(),
      row: 0,
      column: 0,
      value: null,
      expression: `data["${dataset.datasetCode}"]['amount']`,
      style: defaultStyle(),
      conditions: [],
    });
    expect(datasetReferences(definition, dataset, field)).toEqual([
      'Sheet1 · A1',
    ]);
    requiredValue(requiredValue(definition.sheets[0]).cells[0]).expression =
      "row['amount']";
    expect(datasetReferences(definition, dataset, field)).toEqual([
      'Sheet1 · A1',
    ]);
    dataset.providerCode = STATIC_JSON;
    field.dataType = 'DATE';
    expect(
      requiredValue(
        synchronizeFields(definition, dataset, {
          fields: [{ ...field, dataType: 'STRING' }],
          parameters: [],
          conflictingPaths: [],
        }).fields[0],
      ).dataType,
    ).toEqual('DATE');
  });
  it('表格查看支持根对象、嵌套数组与下标，保留数值原文', () => {
    const row =
      '{"id":9007199254740993,"price":10.0500,"x":-1e-8,"text":"12.00"}';
    const expected = {
      id: '9007199254740993',
      price: '10.0500',
      x: '-1e-8',
      text: '12.00',
    };
    const data = `{"items":[{"rows":[${row}]}]}`;
    expect(jsonTable(row)?.rows).toEqual([expected]);
    expect(jsonTable(data, 'items[0].rows')?.rows).toEqual([expected]);
    expect(jsonTable(data, 'items[0].rows[0]')?.rows).toEqual([expected]);
    for (const path of [
      'items[1]',
      'items[0].rows[0].price',
      'items.map',
      'items.0',
      'toString',
    ])
      expect(jsonTable(data, path)).toBeUndefined();
    expect(jsonTable('{"id":01}')).toBeUndefined();
  });
  it('阻止移除或改变被表达式使用的参数类型，允许改显示名', () => {
    const { definition, dataset } = fixture();
    dataset.params.push({
      sysReportDatasetParamId: newId(),
      paramCode: 'value',
      paramName: '数量',
      dataType: 'STRING',
      required: false,
      queryVisible: true,
      controlType: 'Input',
      control: {},
    });
    requiredValue(definition.sheets[0]).cells.push({
      id: newId(),
      row: 6,
      column: 3,
      expression: "params['data'].value",
      value: null,
      style: defaultStyle(),
      conditions: [],
    });
    const draft = clone(dataset);
    requiredValue(draft.params[0]).paramName = '商品数量';
    validateDatasetChange(definition, draft, dataset);
    requiredValue(draft.params[0]).dataType = 'DECIMAL';
    expect(() => validateDatasetChange(definition, draft, dataset)).toThrow(
      '参数 数量',
    );
    draft.params = [];
    expect(() => validateDatasetChange(definition, draft, dataset)).toThrow(
      '参数 数量',
    );
  });
  it('独立草稿不影响模板，应用及撤销重做只形成一个单位', () => {
    const { definition, dataset } = fixture();
    const before = clone(definition);
    const history = new ReportHistory(definition);
    const draft = clone(dataset);
    draft.datasetName = '新的名称';
    requiredValue(draft.fields[0]).fieldName = '新字段名称';
    expect(definition).toEqual(before);
    validateDatasetChange(definition, draft, dataset);
    definition.datasets[0] = draft;
    history.commit(definition);
    expect(history.undo()).toEqual(before);
    expect(history.redo().datasets[0]).toEqual(draft);
  });
  it('同步保留稳定 ID 和用户设置，新增字段生成 ID，列出被引用移除项', () => {
    const { definition, dataset, field } = fixture();
    const description = {
      fields: [
        { ...field, sysReportDatasetFieldId: '', fieldName: '来源名称' },
      ],
      parameters: [],
      conflictingPaths: [],
    };
    const first = synchronizeFields(definition, dataset, description);
    expect(first.fields[0]).toEqual(field);
    expect(first.changes).toEqual([]);
    requiredValue(definition.sheets[0]).cells.push({
      id: newId(),
      row: 0,
      column: 0,
      value: null,
      binding: {
        datasetId: dataset.sysReportDatasetId,
        fieldId: field.sysReportDatasetFieldId,
      },
      style: defaultStyle(),
      conditions: [],
    });
    const result = synchronizeFields(definition, dataset, {
      ...description,
      fields: [{ ...field, fieldCode: 'newValue' }],
    });
    expect(requiredValue(result.fields[0]).sysReportDatasetFieldId).not.toEqual(
      field.sysReportDatasetFieldId,
    );
    expect(result.changes.find((c) => c.kind === '移除')?.references).toContain(
      'Sheet1 · A1',
    );
    expect(() =>
      validateDatasetChange(
        definition,
        { ...dataset, fields: result.fields },
        dataset,
      ),
    ).toThrow('被引用');
  });
  it('条件表达式、图层和关联同样阻止移除及改码', () => {
    const { definition, dataset, field } = fixture();
    requiredValue(definition.sheets[0]).cells.push({
      id: newId(),
      row: 0,
      column: 0,
      value: '',
      style: defaultStyle(),
      conditions: [
        {
          expression: `data.${dataset.datasetCode}.amount > 0`,
          style: defaultStyle(),
        },
      ],
    });
    definition.links.push({
      sysReportLinkId: newId(),
      linkName: '主子关联',
      linkType: 'DATASET_RELATION',
      config: {
        sourceDatasetId: dataset.sysReportDatasetId,
        sourceFieldId: field.sysReportDatasetFieldId,
      },
    });
    expect(datasetReferences(definition, dataset, field)).toEqual([
      'Sheet1 · A1',
      '关联 · 主子关联',
    ]);
    expect(() =>
      validateDatasetChange(
        definition,
        { ...dataset, datasetCode: 'renamed' },
        dataset,
      ),
    ).toThrow('不能直接改码');
    expect(() =>
      validateDatasetChange(
        definition,
        { ...dataset, fields: [{ ...field, dataType: 'STRING' }] },
        dataset,
      ),
    ).toThrow('被引用');
  });
  it('空 JSON 保留手工字段，非法和重复编码被拒绝', () => {
    const { definition, dataset } = fixture();
    dataset.providerCode = STATIC_JSON;
    expect(
      synchronizeFields(definition, dataset, {
        fields: [],
        parameters: [],
        conflictingPaths: [],
      }).fields,
    ).toEqual(dataset.fields);
    expect(() =>
      validateDatasetChange(definition, {
        ...dataset,
        datasetCode: 'bad-code',
      }),
    ).toThrow('编码');
    const another = newDataset(definition);
    another.providerCode = 'test.provider';
    another.datasetCode = dataset.datasetCode;
    expect(() => validateDatasetChange(definition, another)).toThrow('重复');
  });
});

describe('旧数据源兼容提示', () => {
  it('旧内部 API 配置显式提示迁移', () => {
    const definition = newReport();
    const dataset = newDataset(definition, 'api');
    dataset.config = {
      serviceId: 'legacy-service',
      path: '/report-data/orders',
    };
    expect(() => validateDatasetChange(definition, dataset)).toThrow(
      '重新配置',
    );
  });
});
