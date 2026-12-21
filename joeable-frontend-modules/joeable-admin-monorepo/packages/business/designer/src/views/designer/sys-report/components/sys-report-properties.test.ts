import { flushPromises, mount } from '@vue/test-utils';

import { globalShareState } from '@vben/common-ui';

import { initSetupVbenForm } from '@joeable/core/adapter/form';
import { Input, InputNumber, Select, Switch, TextArea } from 'antdv-next';
import { beforeAll, describe, expect, it, vi } from 'vitest';

import { doUploadImage } from '../../../../api/designer/sys-report';
import { newDataset } from '../engine/datasets';
import { selectedCell } from '../engine/grid';
import { clone, newReport } from '../engine/model';
import { newObject } from '../engine/object-commands';
import { requiredValue } from '../engine/required-value';
import Properties from './sys-report-properties.vue';

import '../sys-report-test-locale';

const dialogs = vi.hoisted(() => ({
  confirm: vi.fn((options: { onOk: () => void; onCancel?: () => void }) =>
    options.onOk(),
  ),
}));
vi.mock('../../../../api/designer/sys-report', () => ({
  doUploadImage: vi.fn(),
}));
vi.mock('antdv-next', () => ({
  Button: { template: '<button type="button"><slot /></button>' },
  Input: {
    props: ['value'],
    emits: ['update:value'],
    template:
      '<input :value="value" @input="$emit(\'update:value\', $event.target.value)" />',
  },
  InputNumber: {
    props: ['value', 'min', 'max', 'precision'],
    emits: ['update:value', 'blur'],
    template:
      '<input type="number" :value="value" :min="min" :max="max" @input="$emit(\'update:value\', $event.target.value === \'\' ? null : Number($event.target.value))" @blur="$emit(\'blur\', $event)" />',
  },
  TextArea: {
    props: ['value'],
    emits: ['update:value'],
    template:
      '<textarea :value="value" @input="$emit(\'update:value\', $event.target.value)" />',
  },
  Modal: { confirm: dialogs.confirm },
  Select: {
    props: ['value', 'options'],
    emits: ['update:value'],
    template:
      '<select :value="value" @change="$emit(\'update:value\', $event.target.value)"><option v-for="item in options" :key="item.value" :value="item.value">{{item.label}}</option></select>',
  },
  Switch: {
    props: ['checked'],
    emits: ['update:checked'],
    template:
      '<button role="switch" :aria-checked="checked" @click="$emit(\'update:checked\', !checked)" />',
  },
  message: { error: vi.fn() },
}));
vi.mock('./sys-report-expression.vue', () => ({
  default: { template: '<div />' },
}));
beforeAll(async () => {
  globalShareState.setComponents({
    Input,
    InputNumber,
    Select,
    Switch,
    Textarea: TextArea,
  });
  await initSetupVbenForm();
});
describe('区域与图层数值提交', () => {
  it('打开旧交互并移开焦点不会删除额外参数映射或产生编辑记录', async () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    const selection = { startRow: 0, startColumn: 0, endRow: 0, endColumn: 0 };
    const cell = selectedCell(sheet, 0, 0);
    const link = newObject('URL', sheet, selection, undefined, cell.id);
    if (link.kind !== 'links') throw new Error('Expected links draft');
    link.value.config = {
      url: 'https://example.invalid',
      parameterMappings: { code: '$value', other: '$value' },
    };
    definition.links.push(link.value);
    const wrapper = mount(Properties, {
      props: {
        definition,
        sheet,
        selection,
        completions: [],
        target: { kind: 'links', id: link.value.sysReportLinkId },
      },
    });
    try {
      await flushPromises();
      const input = wrapper.get('input[placeholder="目标数据集编码.参数编码"]');
      await input.trigger('blur');
      expect(wrapper.emitted('change')).toBeUndefined();
      await input.setValue('other');
      await input.trigger('blur');
      expect(await wrapper.vm.flush()).toBe(false);
      expect(wrapper.emitted('change')).toBeUndefined();
      await input.setValue('newCode');
      await input.trigger('blur');
      const last = wrapper.emitted('change')?.at(-1)?.[0] as typeof definition;
      expect(last.links[0]?.config.parameterMappings).toEqual({
        newCode: '$value',
        other: '$value',
      });
    } finally {
      wrapper.unmount();
    }
  });
  it('锚点地址同时提交行列，越界和无效地址不能写入，未改动的原偏移保持精度', async () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    const selection = { startRow: 0, startColumn: 0, endRow: 0, endColumn: 0 };
    const draft = newObject('TEXT', sheet, selection);
    if (draft.kind !== 'layers') throw new Error('Expected layers draft');
    const layer = draft.value;
    layer.text = '标题';
    layer.offsetX = 92.074999999999;
    sheet.layers.push(layer);
    const wrapper = mount(Properties, {
      attachTo: document.body,
      props: {
        definition,
        sheet,
        selection,
        completions: [],
        target: { kind: 'layers', id: layer.id },
      },
    });
    try {
      const input = wrapper.get('input[aria-label="锚定位置"]');
      const fields = wrapper.findAllComponents(InputNumber);
      expect(fields[0]?.props('precision')).toBe(2);
      for (const bad of ['', 'M1', 'A41', 'A0', '1.5', 'D7:F8']) {
        await input.setValue(bad);
        await input.trigger('blur');
        expect(await wrapper.vm.flush()).toBe(false);
        expect(wrapper.emitted('change')).toBeUndefined();
      }
      for (const [pos, row, col] of [
        ['A1', 0, 0],
        ['L40', 39, 11],
        ['D7', 6, 3],
      ] as const) {
        (input.element as HTMLInputElement).focus();
        await input.setValue(pos);
        expect(await wrapper.vm.flush()).toBe(true);
        const last = wrapper
          .emitted('change')
          ?.at(-1)?.[0] as typeof definition;
        expect(requiredValue(last.sheets[0]).layers[0]).toMatchObject({
          anchorRow: row,
          anchorColumn: col,
          offsetX: 92.074999999999,
        });
      }
      expect(layer.anchorRow).toBe(0);
    } finally {
      wrapper.unmount();
    }
  });
  it('取消图片草稿后重建同类对象，迟到的上传结果不能写入任何图层', async () => {
    const definition = newReport();
    definition.sysReportId = 'report';
    const sheet = requiredValue(definition.sheets[0]);
    const selection = { startRow: 0, startColumn: 0, endRow: 0, endColumn: 0 };
    const first = newObject('IMAGE', sheet, selection);
    const second = newObject('IMAGE', sheet, selection);
    let finish!: (value: { sysFileId: string }) => void;
    vi.mocked(doUploadImage).mockReturnValueOnce(
      new Promise((resolve) => {
        finish = resolve;
      }),
    );
    const wrapper = mount(Properties, {
      props: { definition, sheet, selection, creation: first, completions: [] },
    });
    try {
      const field = wrapper.get('input[type="file"]');
      Object.defineProperty(field.element, 'files', {
        value: [new File(['a'], 'test.png', { type: 'image/png' })],
      });
      await field.trigger('change');
      await wrapper.setProps({ creation: undefined });
      await wrapper.setProps({ creation: second });
      finish({ sysFileId: 'late' });
      await flushPromises();
      expect(first.value).not.toHaveProperty('fileId');
      expect(second.value).not.toHaveProperty('fileId');
      expect(wrapper.emitted('change')).toBeUndefined();
      expect(sheet.layers).toEqual([]);
    } finally {
      wrapper.unmount();
    }
  });
  it('图片上传期间改选图层，等待上传完成并只更新最初的目标', async () => {
    const definition = newReport();
    definition.sysReportId = 'report';
    const sheet = requiredValue(definition.sheets[0]);
    let resolve!: (value: { sysFileId: string }) => void;
    vi.mocked(doUploadImage).mockReturnValueOnce(
      new Promise((r) => {
        resolve = r;
      }),
    );
    for (const id of ['A', 'B'])
      sheet.layers.push({
        id,
        type: 'IMAGE',
        anchorRow: 0,
        anchorColumn: 1,
        offsetX: 0,
        offsetY: 0,
        width: 40,
        height: 20,
        zIndex: 1,
        chartType: 'bar',
        barcodeFormat: 'QR_CODE',
        chartData: [],
        imageFit: 'CONTAIN',
      });
    const wrapper = mount(Properties, {
      props: {
        definition,
        sheet,
        target: { kind: 'layers', id: 'A' },
        completions: [],
        selection: { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
      },
    });
    try {
      await wrapper.vm.openTab('layers');
      const field = wrapper.get('input[type="file"]');
      Object.defineProperty(field.element, 'files', {
        value: [new File(['a'], 'local.png', { type: 'image/png' })],
      });
      await field.trigger('change');
      await wrapper.setProps({ target: { kind: 'layers', id: 'B' } });
      const flush = wrapper.vm.flush();
      await flushPromises();
      expect(wrapper.emitted('change')).toBeUndefined();
      resolve({ sysFileId: 'uploaded' });
      expect(await flush).toBe(true);
      const expected = clone(definition);
      requiredValue(requiredValue(expected.sheets[0]).layers[0]).fileId =
        'uploaded';
      expect(wrapper.emitted('change')?.at(-1)?.[0]).toEqual(expected);
      expect(requiredValue(sheet.layers[0]).fileId).toBeUndefined();
    } finally {
      wrapper.unmount();
    }
  });
  it.each([['条数', 10, 10_000]] as const)(
    '%s 使用数值草稿，失焦和保存均不写入事件对象',
    async (label, initial, maximum) => {
      const definition = newReport();
      const sheet = requiredValue(definition.sheets[0]);
      const dataset = newDataset(definition, 'json');
      definition.datasets.push(dataset);
      sheet.regions.push({
        id: 'detail',
        type: 'DETAIL',
        datasetId: dataset.sysReportDatasetId,
        direction: 'ROWS',
        startRow: 0,
        endRow: 1,
        startColumn: 0,
        endColumn: 1,
        headerRows: 0,
        footerRows: 0,
        groupFieldIds: [],
        aggregate: 'SUM',
        paddingMode: 'MINIMUM',
      });
      sheet.layers.push({
        id: 'layer',
        type: 'TEXT',
        anchorRow: 2,
        anchorColumn: 3,
        offsetX: 6,
        offsetY: 7,
        width: 40,
        height: 20,
        zIndex: 2,
        text: '保留文本',
        chartType: 'bar',
        barcodeFormat: 'QR_CODE',
        chartData: [],
      });
      const before = clone(definition);
      const wrapper = mount(Properties, {
        attachTo: document.body,
        props: {
          definition,
          sheet,
          target: { kind: 'regions', id: 'detail' },
          completions: [],
          selection: { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
        },
      });
      try {
        await flushPromises();
        const number = requiredValue(
          wrapper.findAll('label').find((item) => item.text().trim() === label),
        ).findComponent(InputNumber);
        const input = number.find('input');
        expect(number.props('value')).toBe(initial);
        expect(number.props('precision')).toBe(0);
        const expected = clone(definition);
        for (const value of [1, maximum]) {
          const count = wrapper.emitted('change')?.length ?? 0;
          await input.setValue(String(value));
          expect(wrapper.emitted('change')?.length ?? 0).toBe(count);
          input.element.dispatchEvent(new FocusEvent('blur'));
          await flushPromises();
          expect(wrapper.emitted('change')).toHaveLength(count + 1);
          requiredValue(
            requiredValue(expected.sheets[0]).regions[0],
          ).paddingCount = value;
          expect(
            requiredValue(requiredValue(wrapper.emitted('change')).at(-1))[0],
          ).toEqual(expected);
          await wrapper.setProps({
            definition: clone(expected),
            sheet: clone(requiredValue(expected.sheets[0])),
          });
        }
        for (const value of [
          null,
          undefined,
          Number.NaN,
          Number.POSITIVE_INFINITY,
          0,
          -1,
          maximum + 1,
          1.5,
          '5',
        ]) {
          const count = requiredValue(wrapper.emitted('change')).length;
          number.vm.$emit('update:value', value);
          await flushPromises();
          expect(wrapper.emitted('change')).toHaveLength(count);
          input.element.dispatchEvent(new FocusEvent('blur'));
          await flushPromises();
          expect(
            requiredValue(requiredValue(wrapper.emitted('change')).at(-1))[0],
          ).toEqual(expected);
        }
        await input.setValue('');
        input.element.dispatchEvent(new FocusEvent('blur'));
        await flushPromises();
        expect(
          requiredValue(requiredValue(wrapper.emitted('change')).at(-1))[0],
        ).toEqual(expected);
        input.element.focus();
        await input.setValue('5');
        expect(await wrapper.vm.flush()).toBe(true);
        requiredValue(
          requiredValue(expected.sheets[0]).regions[0],
        ).paddingCount = 5;
        expect(
          requiredValue(requiredValue(wrapper.emitted('change')).at(-1))[0],
        ).toEqual(expected);
        expect(definition).toEqual(before);
      } finally {
        wrapper.unmount();
      }
    },
  );
});
describe('打印属性表单', () => {
  it('切回单元格属性时回填当前选区，未编辑不修改草稿', async () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    selectedCell(sheet, 0, 0).value = '原文';
    sheet.rowHeights[0] = 12;
    const wrapper = mount(Properties, {
      props: {
        definition,
        sheet,
        selection: { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
        completions: [],
      },
    });
    try {
      await flushPromises();
      await wrapper.vm.openTab('print');
      await flushPromises();
      await wrapper.vm.openTab('cell');
      await flushPromises();
      expect(wrapper.find('textarea').element.value).toBe('原文');
      expect(
        wrapper.findAll('input').some((input) => input.element.value === '12'),
      ).toBe(true);
      expect(await wrapper.vm.flush()).toBe(true);
      expect(wrapper.emitted('change')).toBeUndefined();
    } finally {
      wrapper.unmount();
    }
  });
  it('选择纸型只更新纸型及尺寸，不被回填的旧尺寸和方向覆盖', async () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    const wrapper = mount(Properties, {
      props: {
        definition,
        sheet,
        selection: { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
        completions: [],
      },
    });
    try {
      await wrapper.vm.openTab('print');
      await flushPromises();
      wrapper.findComponent(Select).vm.$emit('update:value', 'A5');
      await flushPromises();
      const result = requiredValue(
        requiredValue(wrapper.emitted('change')).at(-1),
      )[0] as typeof definition;
      expect(requiredValue(result.sheets[0]).print.width).toBe(148);
      expect(requiredValue(result.sheets[0]).print.height).toBe(210);
      expect(requiredValue(result.sheets[0]).print.paper).toBe('A5');
      expect(requiredValue(result.sheets[0]).print.marginLeft).toBe(
        sheet.print.marginLeft,
      );
    } finally {
      wrapper.unmount();
    }
  });
  it('切换内容来源取消确认时不清空原值，普通文本支持换行', async () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    const dataset = newDataset(definition, 'json');
    dataset.fields.push({
      sysReportDatasetFieldId: 'field',
      fieldCode: 'value',
      fieldName: '字段',
      dataType: 'STRING',
      format: {},
    });
    definition.datasets.push(dataset);
    selectedCell(sheet, 0, 0).value = '原文';
    const wrapper = mount(Properties, {
      props: {
        definition,
        sheet,
        selection: { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
        completions: [],
      },
    });
    try {
      await flushPromises();
      const source = requiredValue(
        wrapper
          .findAll('select')
          .find((select) => select.element.value === 'STATIC'),
      );
      await source.setValue('BINDING');
      await flushPromises();
      dialogs.confirm.mockImplementationOnce(({ onCancel }) => onCancel?.());
      const count = dialogs.confirm.mock.calls.length;
      const binding = requiredValue(
        wrapper
          .findAll('select')
          .find((select) =>
            select
              .find(`option[value="${dataset.sysReportDatasetId}:field"]`)
              .exists(),
          ),
      );
      await binding.setValue(`${dataset.sysReportDatasetId}:field`);
      await flushPromises();
      expect(dialogs.confirm).toHaveBeenCalledTimes(count + 1);
      expect(source.element.value).toBe('STATIC');
      expect(wrapper.emitted('change')).toBeUndefined();
      const value = wrapper.find('textarea');
      await value.setValue('第一行\n第二行');
      await value.trigger('keydown', { key: 'Enter' });
      expect(wrapper.emitted('change')).toBeUndefined();
      await value.trigger('focusout');
      await flushPromises();
      expect(
        requiredValue(
          requiredValue(
            (
              requiredValue(
                requiredValue(wrapper.emitted('change')).at(-1),
              )[0] as typeof definition
            ).sheets[0],
          ).cells[0],
        ).value,
      ).toBe('第一行\n第二行');
      expect(requiredValue(sheet.cells[0]).value).toBe('原文');
    } finally {
      dialogs.confirm.mockImplementation(({ onOk }) => onOk());
      wrapper.unmount();
    }
  });
  it('属性失焦后立即点选其他格，只向原地址提交一次', async () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    const wrapper = mount(Properties, {
      props: {
        definition,
        sheet,
        completions: [],
        selection: { startRow: 6, endRow: 6, startColumn: 3, endColumn: 3 },
      },
    });
    try {
      await flushPromises();
      const input = wrapper.find('textarea');
      await input.setValue('直接换格');
      const apply = input.trigger('focusout');
      await wrapper.setProps({
        selection: { startRow: 2, endRow: 2, startColumn: 1, endColumn: 1 },
      });
      await apply;
      await flushPromises();
      expect(wrapper.emitted('change')).toHaveLength(1);
      const next = requiredValue(
        requiredValue(wrapper.emitted('change'))[0],
      )[0] as typeof definition;
      expect(requiredValue(next.sheets[0]).cells).toMatchObject([
        { row: 6, column: 3, value: '直接换格' },
      ]);
      expect(wrapper.find('textarea').element.value).toBe('');
      expect(sheet.cells).toHaveLength(0);
    } finally {
      wrapper.unmount();
    }
  });
  it('打开空选区不新增单元格；尺寸编辑失焦仅提交一次，保存也能提交末次输入', async () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    const wrapper = mount(Properties, {
      props: {
        definition,
        sheet,
        selection: { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
        completions: [],
      },
    });
    try {
      await flushPromises();
      expect(await wrapper.vm.flush()).toBe(true);
      expect(wrapper.emitted('change')).toBeUndefined();
      expect(sheet.cells).toEqual([]);
      const height = requiredValue(
        wrapper.findAll('input').find((i) => i.element.value === '7'),
      );
      await height.setValue('12');
      expect(wrapper.emitted('change')).toBeUndefined();
      await height.trigger('focusout');
      await height.trigger('focusout');
      await flushPromises();
      expect(wrapper.emitted('change')).toHaveLength(1);
      const result = requiredValue(
        requiredValue(wrapper.emitted('change'))[0],
      )[0] as typeof definition;
      expect(requiredValue(result.sheets[0]).cells).toEqual([]);
      expect(requiredValue(result.sheets[0]).rowHeights[0]).toBe(12);
      await height.setValue('14');
      expect(await wrapper.vm.flush()).toBe(true);
      expect(
        requiredValue(
          (
            requiredValue(
              requiredValue(wrapper.emitted('change')).at(-1),
            )[0] as typeof definition
          ).sheets[0],
        ).rowHeights[0],
      ).toBe(14);
    } finally {
      wrapper.unmount();
    }
  });
  it('校验期间切换选区，只将尺寸提交到原行，不写入新选区', async () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    const wrapper = mount(Properties, {
      props: {
        definition,
        sheet,
        selection: { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
        completions: [],
      },
    });
    try {
      await flushPromises();
      const height = requiredValue(
        wrapper.findAll('input').find((i) => i.element.value === '7'),
      );
      await height.setValue('12');
      const applying = wrapper.vm.flush();
      await wrapper.setProps({
        selection: { startRow: 1, endRow: 1, startColumn: 0, endColumn: 0 },
      });
      expect(await applying).toBe(true);
      await flushPromises();
      expect(wrapper.emitted('change')).toHaveLength(1);
      const result = requiredValue(
        requiredValue(wrapper.emitted('change'))[0],
      )[0] as typeof definition;
      expect(requiredValue(result.sheets[0]).rowHeights).toEqual({ 0: 12 });
      expect(requiredValue(result.sheets[0]).rowHeights[1]).toBeUndefined();
      expect(sheet.rowHeights).toEqual({});
      expect(sheet.cells).toEqual([]);
    } finally {
      wrapper.unmount();
    }
  });
  it.each([0, false, null])(
    '打开及无改动保存保留静态值 %s，不产生变更',
    async (value) => {
      const definition = newReport();
      const sheet = requiredValue(definition.sheets[0]);
      selectedCell(sheet, 0, 0).value = value;
      const wrapper = mount(Properties, {
        props: {
          definition,
          sheet,
          selection: { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
          completions: [],
        },
      });
      try {
        await flushPromises();
        expect(wrapper.emitted('change')).toBeUndefined();
        expect(await wrapper.vm.flush()).toBe(true);
        expect(wrapper.emitted('change')).toBeUndefined();
        expect(requiredValue(sheet.cells[0]).value).toBe(value);
      } finally {
        wrapper.unmount();
      }
    },
  );
  it('多选只改行高，保留不同内容、格式和隐藏状态', async () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    const a = selectedCell(sheet, 0, 0);
    const b = selectedCell(sheet, 1, 0);
    a.value = '甲';
    b.value = '乙';
    b.style.format = '0.00';
    b.hidden = true;
    const wrapper = mount(Properties, {
      props: {
        definition,
        sheet,
        selection: { startRow: 0, endRow: 1, startColumn: 0, endColumn: 0 },
        completions: [],
      },
    });
    try {
      await flushPromises();
      const height = requiredValue(
        wrapper.findAll('input').find((i) => i.element.value === '7'),
      );
      await height.setValue('12');
      await height.trigger('focusout');
      await flushPromises();
      const result = requiredValue(
        (
          requiredValue(
            requiredValue(wrapper.emitted('change'))[0],
          )[0] as typeof definition
        ).sheets[0],
      );
      expect(result.cells.map((c) => c.value)).toEqual(['甲', '乙']);
      expect(result.cells.map((c) => c.style.format)).toEqual([
        undefined,
        '0.00',
      ]);
      expect(result.cells.map((c) => c.hidden)).toEqual([undefined, true]);
      expect(result.rowHeights).toMatchObject({ 0: 12, 1: 12 });
      expect(sheet.rowHeights[0]).toBeUndefined();
    } finally {
      wrapper.unmount();
    }
  });
  it('新选区不能带走非法行高，保留原输入和错误', async () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    const selection = { startRow: 6, endRow: 6, startColumn: 3, endColumn: 3 };
    const wrapper = mount(Properties, {
      props: { definition, sheet, selection, completions: [] },
    });
    try {
      await flushPromises();
      const height = requiredValue(
        wrapper.findAll('input').find((i) => i.element.value === '7'),
      );
      await height.setValue('1');
      const applying = height.trigger('focusout');
      await wrapper.setProps({
        selection: { startRow: 2, endRow: 2, startColumn: 1, endColumn: 1 },
      });
      await applying;
      await flushPromises();
      expect(wrapper.emitted('change')).toBeUndefined();
      expect(wrapper.emitted('retainSelection')).toEqual([[selection]]);
      expect(wrapper.find('[aria-invalid="true"]').exists()).toBe(true);
      expect(height.element.value).toBe('1');
    } finally {
      wrapper.unmount();
    }
  });
  it('非法行高阻止提交并定位字段', async () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    const wrapper = mount(Properties, {
      props: {
        definition,
        sheet,
        selection: { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
        completions: [],
      },
    });
    try {
      await flushPromises();
      const height = requiredValue(
        wrapper.findAll('input').find((i) => i.element.value === '7'),
      );
      await height.setValue('1');
      await height.trigger('focusout');
      await flushPromises();
      expect(wrapper.emitted('change')).toBeUndefined();
      expect(wrapper.find('[aria-invalid="true"]').exists()).toBe(true);
    } finally {
      wrapper.unmount();
    }
  });
  it('页签重开回填配置，非法比例定位到表单且不能通过校验', async () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    sheet.print.scale = 0.75;
    const wrapper = mount(Properties, {
      props: {
        definition,
        sheet,
        selection: { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
        completions: [],
      },
    });
    try {
      wrapper.vm.openTab('print');
      await flushPromises();
      wrapper.vm.openTab('cell');
      await flushPromises();
      wrapper.vm.openTab('print');
      await flushPromises();
      const input = requiredValue(
        wrapper.findAll('input').find((i) => i.element.value === '75'),
      );
      expect(input).toBeDefined();
      expect(wrapper.emitted('change')).toBeUndefined();
      await input.setValue('0');
      await input.trigger('focusout');
      await flushPromises();
      expect(await wrapper.vm.validatePrint()).toBe(false);
      expect(wrapper.emitted('change')).toBeUndefined();
      await flushPromises();
      expect(input.attributes('aria-invalid')).toBe('true');
      expect(wrapper.findAll('.form-valid-error')).toHaveLength(1);
      expect(sheet.print.scale).toBe(0.75);
    } finally {
      wrapper.unmount();
    }
  });
  it('打开和回填不修改模板、不产生撤销记录；操作通过完整草稿提交', async () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    const before = clone(definition);
    const wrapper = mount(Properties, {
      props: {
        definition,
        sheet,
        selection: { startRow: 0, endRow: 1, startColumn: 0, endColumn: 11 },
        completions: [],
      },
    });
    try {
      wrapper.vm.openTab('print');
      await flushPromises();
      expect(wrapper.text()).toContain('纸张与方向');
      expect(wrapper.text()).toContain('页边距');
      expect(wrapper.text()).toContain('打印范围');
      expect(wrapper.text()).toContain('缩放与居中');
      expect(wrapper.text()).toContain('分页规则');
      expect(wrapper.text()).toContain('套打与背景');
      expect(wrapper.text()).toContain('重复表头');
      expect(wrapper.text()).toContain('固定表尾');
      expect(
        wrapper
          .findAll('.setting-repeat')
          .some((item) => item.text().includes('使用选中行作为表头')),
      ).toBe(true);
      expect(definition).toEqual(before);
      expect(wrapper.emitted('change')).toBeUndefined();
      await requiredValue(
        wrapper
          .findAll('button')
          .find((b) => b.text() === '使用选中行作为表头'),
      ).trigger('click');
      await flushPromises();
      const event = requiredValue(
        requiredValue(wrapper.emitted('change')).at(-1),
      )[0] as typeof definition;
      expect(requiredValue(event.sheets[0]).print.repeatHeaderRows).toBe(2);
      expect(sheet.print.repeatHeaderRows).toBe(0);
      await wrapper.setProps({
        definition: event,
        sheet: requiredValue(event.sheets[0]),
      });
      await flushPromises();
      await requiredValue(
        wrapper.findAll('button').find((b) => b.text() === '插入页码'),
      ).trigger('click');
      expect(
        requiredValue(
          (
            requiredValue(
              requiredValue(wrapper.emitted('change')).at(-1),
            )[0] as typeof definition
          ).sheets[0],
        ).print.header,
      ).toBe('{page}');
      expect(requiredValue(event.sheets[0]).print.header).toBe('');
    } finally {
      wrapper.unmount();
    }
  });
  it('百分比、开关和纸张方向具有可见字段标签', async () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    const wrapper = mount(Properties, {
      props: {
        definition,
        sheet,
        selection: { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
        completions: [],
      },
    });
    try {
      wrapper.vm.openTab('print');
      await flushPromises();
      expect(wrapper.text()).toContain('打印比例（%）');
      expect(wrapper.text()).toContain('整体水平居中');
      expect(wrapper.text()).toContain('纵向');
      const input = requiredValue(
        wrapper.findAll('input').find((i) => i.element.value === '100'),
      );
      expect(input).toBeDefined();
      await input.setValue('75');
      await input.trigger('focusout');
      await flushPromises();
      const changes = wrapper.emitted('change') ?? [];
      expect(
        changes.some(
          (e) =>
            requiredValue((e[0] as typeof definition).sheets[0]).print.scale ===
            0.75,
        ),
      ).toBe(true);
      expect(sheet.print.scale).toBe(1);
    } finally {
      wrapper.unmount();
    }
  });
});
