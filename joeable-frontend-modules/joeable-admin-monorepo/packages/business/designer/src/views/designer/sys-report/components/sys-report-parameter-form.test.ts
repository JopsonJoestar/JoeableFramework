import type { RuntimeParameter } from '../../../../api/designer/sys-report/model';

import { flushPromises, mount } from '@vue/test-utils';

import { globalShareState } from '@vben/common-ui';

import { initSetupVbenForm } from '@joeable/core/adapter/form';
import { Input } from 'antdv-next';
import { afterEach, beforeAll, describe, expect, it, vi } from 'vitest';

import { newDataset } from '../engine/datasets';
import { newReport } from '../engine/model';
import { requiredValue } from '../engine/required-value';
import ParameterForm from './sys-report-parameter-form.vue';
import ParameterInput from './sys-report-parameter-input.vue';
import Preview from './sys-report-preview.vue';

import '../sys-report-test-locale';

const run = vi.hoisted(() => vi.fn());
vi.mock('../../../../api/designer/sys-report', () => ({
  doRun: run,
  doExportPdf: vi.fn(),
  doGetById: vi.fn(),
  doInteraction: vi.fn(),
  doPrint: vi.fn(),
  doUploadImage: vi.fn(),
}));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({ hasPermission: () => false }),
}));
vi.mock('@vben/icons', () => ({
  IconifyIcon: { template: '<span />' },
  createIconifyIcon: () => ({ template: '<span />' }),
}));
vi.mock('./sys-report-page.vue', () => ({ default: { template: '<div />' } }));
vi.mock('./sys-report-silent-print.vue', () => ({
  default: { template: '<div />' },
}));
vi.mock('../engine/assets', () => ({
  fontsCss: vi.fn(),
  fontVersions: vi.fn(),
  loadFonts: vi.fn(),
  loadImages: vi.fn(),
  loadPrintFonts: vi.fn(),
}));

vi.mock('antdv-next', () => {
  const input = { props: ['value'], template: '<input :value="value" />' };
  return {
    Button: {
      props: ['disabled'],
      template: '<button type="button" :disabled="disabled"><slot /></button>',
    },
    Alert: { props: ['message'], template: '<div>{{ message }}</div>' },
    Popover: { template: '<div><slot /></div>' },
    Slider: input,
    Input: input,
    InputNumber: input,
    Select: input,
    Switch: {
      props: ['checked'],
      template: '<button role="switch" :aria-checked="checked" />',
    },
  };
});

describe('预览与独立运行查询', () => {
  function preview(standalone: boolean) {
    const definition = newReport();
    const dataset = newDataset(definition);
    dataset.params = [
      { ...parameter('job', 'STRING'), sysReportDatasetParamId: 'param-id' },
    ];
    definition.datasets.push(dataset);
    definition.sysReportId = 'report-id';
    const wrapper = mount(Preview, {
      props: { definition, standalone, parameterDefinitions: dataset.params },
    });
    mounted.push(wrapper);
    return { wrapper, dataset };
  }
  it('独立运行字段错误不提交，修正后重复点击仅提交一次', async () => {
    run.mockClear();
    const { wrapper } = preview(true);
    await flushPromises();
    const query = wrapper.get('button[aria-label="查询"]');
    await query.trigger('click');
    await vi.waitFor(() => expect(wrapper.text()).toContain('请填写job'));
    expect(wrapper.emitted('query')).toBeUndefined();
    wrapper.getComponent(ParameterInput).vm.$emit('change', 'JOB-1');
    await flushPromises();
    await Promise.all([query.trigger('click'), query.trigger('click')]);
    await vi.waitFor(() =>
      expect(wrapper.emitted('query')).toEqual([[{ job: 'JOB-1' }]]),
    );
    expect(run).not.toHaveBeenCalled();
  });
  it('设计预览保留原取数参数结构，校验失败不发请求', async () => {
    run.mockReset().mockRejectedValue(new Error('运行测试响应'));
    const { wrapper, dataset } = preview(false);
    await flushPromises();
    expect(run).not.toHaveBeenCalled();
    await wrapper.get('button[aria-label="查询"]').trigger('click');
    await vi.waitFor(() => expect(wrapper.text()).toContain('请填写'));
    expect(run).not.toHaveBeenCalled();
    wrapper.getComponent(ParameterInput).vm.$emit('change', 'JOB-2');
    await flushPromises();
    await wrapper.get('button[aria-label="查询"]').trigger('click');
    await vi.waitFor(() => expect(run).toHaveBeenCalledOnce());
    expect(run).toHaveBeenCalledWith('report-id', 0, {
      [dataset.sysReportDatasetId]: { job: 'JOB-2' },
    });
  });
});

const mounted: ReturnType<typeof mount>[] = [];
beforeAll(async () => {
  globalShareState.setComponents({ Input });
  await initSetupVbenForm();
});
afterEach(() => {
  for (const wrapper of mounted.splice(0)) wrapper.unmount();
});
function parameter(
  code: string,
  dataType: RuntimeParameter['dataType'],
  controlType: RuntimeParameter['controlType'] = 'Input',
): RuntimeParameter {
  return {
    paramCode: code,
    paramName: code,
    dataType,
    controlType,
    control: {},
    required: true,
    queryVisible: true,
  };
}
function form(
  definitions: RuntimeParameter[],
  values: Record<string, unknown>,
) {
  const wrapper = mount(ParameterForm, { props: { definitions, values } });
  mounted.push(wrapper);
  return wrapper;
}
describe('报表查询 Vben Form', () => {
  it('整数输入按字符串提交，超大整数不会先转成浏览器数字', async () => {
    const huge = '1234567890123456789012345678901234567890';
    const wrapper = form([parameter('quantity', 'INTEGER', 'InputNumber')], {
      quantity: huge,
    });
    await flushPromises();
    const input = wrapper.getComponent(ParameterInput);
    expect(input.props('value')).toBe(huge);
    input.vm.$emit('change', huge);
    await flushPromises();
    expect(wrapper.emitted('change')).toEqual([['quantity', huge]]);
  });

  it('长标签仍可定位输入并按原参数编码提交和校验', async () => {
    const paramName =
      '出库作业明细 · 需要完整显示的业务单据编号 LongParameterName';
    const wrapper = form([{ ...parameter('data.job', 'STRING'), paramName }], {
      'data.job': null,
    });
    await flushPromises();
    expect(wrapper.get('[data-slot="form-label"]').text()).toContain(paramName);
    await expect(wrapper.vm.validate()).resolves.toMatchObject({
      valid: false,
    });
    await wrapper.get('input').setValue('JOB-1');
    await wrapper.setProps({ values: { 'data.job': 'JOB-1' } });
    await flushPromises();
    expect(wrapper.get('input').attributes('aria-label')).toBe(paramName);
    expect(wrapper.emitted('change')).toEqual([['data.job', 'JOB-1']]);
    await expect(wrapper.vm.validate()).resolves.toMatchObject({ valid: true });
  });
  it('保留 false、0、高精度数字、数组和日期时间，不拆分带点的参数编码', async () => {
    const definitions = [
      parameter('data.enabled', 'BOOLEAN', 'Switch'),
      parameter('amount', 'DECIMAL', 'InputNumber'),
      parameter('ids', 'DECIMAL_ARRAY'),
      parameter('time', 'DATETIME'),
    ];
    const values = {
      'data.enabled': false,
      amount: 0,
      ids: ['9007199254740993.123456789', '0'],
      time: '2026-10-19T14:30:00',
    };
    const wrapper = form(definitions, values);
    await flushPromises();
    await expect(wrapper.vm.validate()).resolves.toMatchObject({ valid: true });
    expect(
      wrapper
        .findAllComponents(ParameterInput)
        .map((input) => input.props('value')),
    ).toEqual(Object.values(values));
    const amount = requiredValue(wrapper.findAllComponents(ParameterInput)[1]);
    amount.vm.$emit('change', '9007199254740993.123456789');
    await flushPromises();
    expect(wrapper.emitted('change')).toEqual([
      ['amount', '9007199254740993.123456789'],
    ]);
    await expect(wrapper.vm.validate()).resolves.toMatchObject({ valid: true });
  });
  it('必填空值与非法数组在对应字段显示错误，修正后可重新校验', async () => {
    const definitions = [
      parameter('job', 'STRING'),
      parameter('ids', 'DECIMAL_ARRAY'),
    ];
    const wrapper = form(definitions, { job: null, ids: ['abc'] });
    await flushPromises();
    await expect(wrapper.vm.validate()).resolves.toMatchObject({
      valid: false,
    });
    expect(wrapper.text()).toContain('请填写job');
    expect(wrapper.text()).toContain('ids列表格式不正确');
    await wrapper.setProps({ values: { job: 'JOB-1', ids: ['0', '1.25'] } });
    await flushPromises();
    await expect(wrapper.vm.validate()).resolves.toMatchObject({ valid: true });
    expect(wrapper.text()).not.toContain('请填写job');
  });
  it('动态增加、移除和重排查询项仍使用原输入组件，显式空值不会恢复默认值', async () => {
    const wrapper = form([], {});
    await flushPromises();
    const definitions = [
      parameter('flag', 'BOOLEAN', 'Switch'),
      { ...parameter('job', 'STRING'), defaultValue: 'DEFAULT' },
    ];
    await wrapper.setProps({ definitions, values: { flag: false, job: null } });
    await flushPromises();
    expect(wrapper.findAllComponents(ParameterInput)).toHaveLength(2);
    await expect(wrapper.vm.validate()).resolves.toMatchObject({
      valid: false,
    });
    await wrapper.setProps({
      definitions: [requiredValue(definitions[1])],
      values: { job: 'NEW' },
    });
    await flushPromises();
    expect(wrapper.findAllComponents(ParameterInput)).toHaveLength(1);
    expect(wrapper.getComponent(ParameterInput).props('value')).toBe('NEW');
    await expect(wrapper.vm.validate()).resolves.toMatchObject({ valid: true });
  });
});
