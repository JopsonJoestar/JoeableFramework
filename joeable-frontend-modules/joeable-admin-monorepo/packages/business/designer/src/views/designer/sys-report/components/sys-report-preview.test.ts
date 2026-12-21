import { flushPromises, mount } from '@vue/test-utils';

import { beforeEach, describe, expect, it, vi } from 'vitest';

import { newDataset } from '../engine/datasets';
import { newReport } from '../engine/model';
import { requiredValue } from '../engine/required-value';
import Preview from './sys-report-preview.vue';

import '../sys-report-test-locale';

const calls = vi.hoisted(() => ({
  run: vi.fn(),
  draft: vi.fn(),
  pdf: vi.fn(),
  print: vi.fn(),
  available: vi.fn().mockResolvedValue(false),
}));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({ hasPermission: () => true }),
}));
vi.mock('@vben/icons', () => ({ IconifyIcon: { template: '<i />' } }));
vi.mock('antdv-next', () => ({
  Button: { template: '<button><slot /></button>' },
  Alert: {
    props: ['message'],
    template: '<div role="alert">{{message}}<slot name="action" /></div>',
  },
  Popover: { template: '<div><slot /><slot name="content" /></div>' },
  Select: { template: '<select />' },
  InputNumber: { template: '<input />' },
  Slider: { template: '<input />' },
}));
vi.mock('../../../../api/designer/sys-report', () => ({
  doRun: calls.run,
  doPreviewDraft: calls.draft,
  doExportPdf: calls.pdf,
  doPrint: calls.print,
  doPrintAvailable: calls.available,
  doGetById: vi.fn(),
  doInteraction: vi.fn(),
  doUploadImage: vi.fn(),
}));
vi.mock('../engine/assets', () => ({
  loadFonts: vi.fn(),
  loadImages: vi.fn().mockResolvedValue({}),
  fontVersions: () => [],
  fontsCss: () => '',
  loadPrintFonts: vi.fn(),
}));
vi.mock('../engine/layout', () => ({
  paginatePages: (report: { sheets: Array<{ sysReportSheetId: string }> }) => [
    {
      sheetId: requiredValue(report.sheets[0]).sysReportSheetId,
      width: 210,
      height: 297,
      scale: 1,
      items: [],
    },
  ],
  paginate: (report: {
    runId: string;
    sheets: Array<{ sysReportSheetId: string }>;
  }) => ({
    runId: report.runId,
    pages: [
      {
        sheetId: requiredValue(report.sheets[0]).sysReportSheetId,
        width: 210,
        height: 297,
        scale: 1,
        items: [],
      },
    ],
  }),
}));
vi.mock('./sys-report-page.vue', () => ({
  default: { template: '<div data-report-page />' },
}));
vi.mock('./sys-report-parameter-form.vue', () => ({
  default: {
    props: ['values', 'definitions'],
    emits: ['change'],
    setup: () => ({ validate: async () => ({ valid: true }) }),
    template:
      '<div data-parameters><input v-for="p in definitions.filter(d => d.queryVisible)" :key="p.paramCode" :name="p.paramCode" @input="$emit(\'change\',p.paramCode,$event.target.value)" /></div>',
  },
}));
vi.mock('./sys-report-silent-print.vue', () => ({
  default: { template: '<div>静默打印及本机设置</div>' },
}));
beforeEach(() => vi.clearAllMocks());
describe('预览浏览与输出', () => {
  it.each([true, false])(
    '设计预览补充隐藏必填值且不覆盖默认值，草稿 %s',
    async (draft) => {
      const definition = newReport();
      definition.sysReportId = 'report';
      const ds = newDataset(definition, 'business');
      ds.params = ['missing', 'known'].map((paramCode) => ({
        paramCode,
        paramName: paramCode,
        sysReportDatasetParamId: paramCode,
        dataType: 'STRING',
        controlType: 'Input',
        control: {},
        required: true,
        queryVisible: false,
        defaultValue: paramCode === 'missing' ? '   ' : '001',
      }));
      definition.datasets.push(ds);
      const wrapper = mount(Preview, {
        props: { definition, draft, designer: true },
      });
      try {
        await flushPromises();
        expect(wrapper.findAll('.parameters input')).toHaveLength(1);
        expect(calls.draft).not.toHaveBeenCalled();
        expect(calls.run).not.toHaveBeenCalled();
        await wrapper.get('.parameters input').setValue('002');
        expect(wrapper.get('.parameters input').attributes('name')).toContain(
          'missing',
        );
        expect(requiredValue(ds.params[0]).defaultValue).toBe('   ');
      } finally {
        wrapper.unmount();
      }
    },
  );
  it.each([false, true])(
    '未保存或停用模板草稿不创建正式输出，停用状态 %s',
    async (disabled) => {
      const definition = newReport();
      if (disabled) {
        definition.disabled = true;
        definition.sysReportId = 'stored';
        definition.reportCode = 'stored';
      }
      calls.draft.mockResolvedValueOnce({
        reportName: definition.reportName,
        sheets: definition.sheets,
        pagination: {},
      });
      const wrapper = mount(Preview, { props: { definition, draft: true } });
      try {
        await flushPromises();
        expect(calls.draft).toHaveBeenCalledWith(definition, {});
        expect(calls.run).not.toHaveBeenCalled();
        expect(wrapper.text()).toContain(disabled ? '停用模板' : '草稿预览');
        expect(wrapper.find('[data-report-page]').exists()).toBe(true);
        expect(wrapper.find('.output-actions').exists()).toBe(false);
        expect(wrapper.text()).not.toContain('设为缩略图');
        expect(wrapper.text()).not.toContain('静默打印');
        expect(calls.pdf).not.toHaveBeenCalled();
        expect(calls.print).not.toHaveBeenCalled();
      } finally {
        wrapper.unmount();
      }
    },
  );

  it('失败显示后台原因及重试，禁止输出；重试保留查询参数', async () => {
    const definition = newReport();
    definition.sysReportId = 'report';
    const dataset = newDataset(definition, 'json');
    dataset.params.push({
      sysReportDatasetParamId: 'param',
      paramCode: 'number',
      paramName: '号码',
      dataType: 'STRING',
      defaultValue: '001',
      required: false,
      queryVisible: true,
      controlType: 'Input',
      control: {},
    });
    definition.datasets.push(dataset);
    calls.run.mockRejectedValue({
      response: {
        data: { message: '数据源无权调用' },
      },
    });
    const wrapper = mount(Preview, { props: { definition } });
    try {
      await flushPromises();
      expect(wrapper.get('[role="alert"]').text()).toContain('数据源无权调用');
      expect(
        wrapper.get('button[aria-label="导出 PDF"]').attributes('disabled'),
      ).toBeDefined();
      expect(
        requiredValue(
          wrapper.findAll('button').find((b) => b.text() === '打印'),
        ).attributes('disabled'),
      ).toBeDefined();
      const parameters = { [dataset.sysReportDatasetId]: { number: '001' } };
      expect(calls.run).toHaveBeenLastCalledWith(
        'report',
        definition.version,
        parameters,
      );
      await requiredValue(
        wrapper.findAll('button').find((b) => b.text() === '重试'),
      ).trigger('click');
      await flushPromises();
      expect(calls.run).toHaveBeenCalledTimes(2);
      expect(calls.run).toHaveBeenLastCalledWith(
        'report',
        definition.version,
        parameters,
      );
      expect(calls.pdf).not.toHaveBeenCalled();
      expect(calls.print).not.toHaveBeenCalled();
    } finally {
      wrapper.unmount();
    }
  });
  it('业务动作优先于管理账号的授权，入库订单允许打印但不允许导出', async () => {
    calls.available.mockResolvedValueOnce(true);
    const definition = newReport();
    const snapshot = {
      definition,
      report: {
        runId: 'run',
        sysReportId: 'report',
        version: 1,
        reportName: definition.reportName,
        sheets: definition.sheets,
        pagination: {},
      },
      parameters: {},
      parameterDefinitions: [],
      expiresIn: 600,
    };
    const wrapper = mount(Preview, {
      props: {
        definition,
        standalone: true,
        snapshot: { ...snapshot, allowedActions: ['PREVIEW', 'PRINT'] },
      },
    });
    try {
      await flushPromises();
      expect(wrapper.find('[aria-label="打印选项"]').exists()).toBe(true);
      expect(wrapper.find('[aria-label="导出 PDF"]').exists()).toBe(false);
      await wrapper.setProps({
        snapshot: { ...snapshot, allowedActions: ['PREVIEW'] },
      });
      expect(wrapper.find('[aria-label="打印选项"]').exists()).toBe(false);
    } finally {
      wrapper.unmount();
    }
  });
  it('无查询项不占用查询区，成功后浏览与输出分组且重跑保留原契约', async () => {
    const definition = newReport();
    definition.sysReportId = 'report';
    calls.run.mockResolvedValue({
      runId: 'run',
      sysReportId: 'report',
      version: 0,
      reportName: definition.reportName,
      sheets: definition.sheets,
      pagination: {},
    });
    const wrapper = mount(Preview, { props: { definition } });
    try {
      await flushPromises();
      expect(wrapper.find('.parameters').exists()).toBe(false);
      expect(wrapper.find('[aria-label="预览浏览工具"]').exists()).toBe(true);
      expect(wrapper.find('[data-report-page]').exists()).toBe(true);
      expect(
        wrapper.get('button[aria-label="导出 PDF"]').attributes('disabled'),
      ).toBeUndefined();
      expect(wrapper.find('button[aria-label="打印选项"]').exists()).toBe(
        false,
      );
      expect(
        wrapper.findAll('button').some((button) => button.text() === '打印'),
      ).toBe(true);
      await requiredValue(
        wrapper.findAll('button').find((b) => b.text() === '重新运行'),
      ).trigger('click');
      await flushPromises();
      expect(calls.run).toHaveBeenCalledTimes(2);
      expect(calls.run).toHaveBeenLastCalledWith(
        'report',
        definition.version,
        {},
      );
    } finally {
      wrapper.unmount();
    }
  });
});
