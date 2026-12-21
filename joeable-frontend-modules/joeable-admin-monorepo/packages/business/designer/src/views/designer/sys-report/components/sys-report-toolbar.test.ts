import { mount } from '@vue/test-utils';

import { Select } from 'antdv-next';
import { afterEach, describe, expect, it, vi } from 'vitest';

import { newDataset } from '../engine/datasets';
import { defaultStyle, newReport } from '../engine/model';
import { requiredValue } from '../engine/required-value';
import Toolbar from './sys-report-toolbar.vue';

import '../sys-report-test-locale';

vi.mock('@vben/icons', () => ({ IconifyIcon: { template: '<i />' } }));
vi.mock('antdv-next', () => ({
  Button: { template: '<button><slot /></button>' },
  Popover: { template: '<div><slot /><slot name="content" /></div>' },
  Dropdown: {
    props: ['menu'],
    template:
      '<div><slot /><button v-for="item in menu.items" :key="item.key" @click="menu.onClick({key: item.key})">{{item.label}}</button></div>',
  },
  Select: { props: ['options'], template: '<select />' },
  AutoComplete: { template: '<input />' },
  InputNumber: { template: '<input />' },
  message: { warning: vi.fn() },
}));
vi.mock('./sys-report-color-picker.vue', () => ({
  default: { template: '<span />' },
}));
afterEach(() => vi.unstubAllGlobals());
function toolbar() {
  vi.stubGlobal(
    'ResizeObserver',
    class {
      disconnect() {}
      observe() {}
    },
  );
  const dataset = newDataset(newReport(), 'json');
  const wrapper = mount(Toolbar, {
    props: {
      state: {
        range: { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
        style: { ...defaultStyle(), format: '0.00' },
        mixed: [],
        painting: false,
        merged: false,
      },
      fonts: [],
      datasets: [dataset],
      canUndo: true,
      canRedo: false,
      dataOpen: false,
      inspectorOpen: true,
      showHidden: true,
    },
    slots: {
      document: '<strong>测试模板</strong><span>已保存 · v1</span>',
      actions: '<button>保存</button>',
    },
  });
  return { wrapper, dataset };
}
describe('报表分类工具栏', () => {
  it('常规与数字格式可调整小数位，复杂或混合格式保持禁用', async () => {
    const { wrapper } = toolbar();
    try {
      for (const [format, mixed, disabled] of [
        [null, false, false],
        ["'CHF'0.00", false, false],
        ['date:yyyy-MM-dd', false, true],
        ['0.00E0', false, true],
        ['0.00', true, true],
      ] as const) {
        await wrapper.setProps({
          state: {
            ...wrapper.props('state'),
            style: { ...defaultStyle(), format },
            mixed: mixed ? ['format'] : [],
          },
        });
        expect(
          wrapper
            .get('button[aria-label="增加小数位"]')
            .attributes('disabled') !== undefined,
        ).toBe(disabled);
      }
    } finally {
      wrapper.unmount();
    }
  });
  it('默认字体归入中文，缺失字体不挤占可选项，名称支持中英文搜索', async () => {
    const { wrapper } = toolbar();
    try {
      await wrapper.setProps({
        fonts: [
          {
            family: 'Noto Sans SC',
            label: '默认正文',
            category: '兼容字体',
            available: true,
            error: null,
            unicodeRange: '',
            faces: [],
          },
          {
            family: 'Liberation Sans',
            label: '西文无衬线',
            category: '英文',
            available: true,
            error: null,
            unicodeRange: '',
            faces: [],
          },
          {
            family: 'SimSun',
            label: '宋体',
            category: '中文',
            available: false,
            error: '字体文件未配置',
            unicodeRange: '',
            faces: [],
          },
        ],
      });
      const options = requiredValue(
        wrapper
          .findAllComponents(Select)
          .find((c) => c.attributes('class')?.includes('font-family')),
      ).props('options');
      expect(options).toEqual([
        {
          label: '中文',
          options: [
            expect.objectContaining({
              value: 'Noto Sans SC',
              searchLabel: '默认正文 Noto Sans SC',
              disabled: false,
            }),
          ],
        },
        {
          label: '西文',
          options: [
            expect.objectContaining({
              value: 'Liberation Sans',
              searchLabel: '西文无衬线 Liberation Sans',
              disabled: false,
            }),
          ],
        },
      ]);
    } finally {
      wrapper.unmount();
    }
  });
  it('文件信息、分类和操作共用一栏，加载时保留文件信息并禁用分类', async () => {
    const { wrapper } = toolbar();
    try {
      const header = wrapper.get('.ribbon-header');
      expect(header.get('.ribbon-document').text()).toBe('测试模板已保存 · v1');
      expect(
        header.get('[role="tablist"]').findAll('[role="tab"]'),
      ).toHaveLength(5);
      expect(header.get('.ribbon-actions button').text()).toBe('保存');
      expect(wrapper.find('.ribbon-group small').exists()).toBe(false);
      expect(wrapper.find('[role="group"][aria-label="历史"]').exists()).toBe(
        true,
      );
      await wrapper.setProps({ loading: true });
      expect(wrapper.find('[role="toolbar"]').exists()).toBe(false);
      expect(header.text()).toContain('测试模板');
      expect(
        header
          .findAll('[role="tab"]')
          .every((button) => button.attributes('disabled') !== undefined),
      ).toBe(true);
      await wrapper.setProps({ loading: false });
      expect(wrapper.find('[role="toolbar"]').exists()).toBe(true);
      expect(
        header
          .findAll('[role="tab"]')
          .every((button) => button.attributes('disabled') === undefined),
      ).toBe(true);
    } finally {
      wrapper.unmount();
    }
  });
  it('默认开始页保留命令，小数位与自动尺寸转发既有操作', async () => {
    const { wrapper } = toolbar();
    try {
      expect(wrapper.get('[role="tab"][aria-selected="true"]').text()).toBe(
        '开始',
      );
      expect(wrapper.text()).not.toContain('条码／二维码');
      await wrapper.get('button[aria-label="减少小数位"]').trigger('click');
      await requiredValue(
        wrapper.findAll('button').find((b) => b.text() === '自动行高'),
      ).trigger('click');
      expect(wrapper.emitted('command')).toEqual([
        [{ type: 'style', patch: { format: '0.0' } }],
        [{ type: 'auto-row-height' }],
      ]);
    } finally {
      wrapper.unmount();
    }
  });
  it('插入、页面与视图入口保持明确目标，分类支持键盘切换', async () => {
    const { wrapper } = toolbar();
    try {
      await wrapper
        .get('[role="tab"]')
        .trigger('keydown', { key: 'ArrowRight' });
      expect(wrapper.get('[role="tab"][aria-selected="true"]').text()).toBe(
        '插入',
      );
      for (const label of [
        '图片',
        '文本框',
        '二维码',
        'Code 128',
        'EAN-13',
        '柱状图',
        '折线图',
        '饼图',
        '明细循环',
        '分组',
        '交叉表',
        '报表钻取',
        '外部链接',
      ])
        await requiredValue(
          wrapper.findAll('button').find((b) => b.text() === label),
        ).trigger('click');
      expect(wrapper.emitted('panel')?.map((e) => e[0])).toEqual([
        'IMAGE',
        'TEXT',
        'QR_CODE',
        'CODE_128',
        'EAN_13',
        'bar',
        'line',
        'pie',
        'DETAIL',
        'GROUP',
        'CROSSTAB',
        'REPORT_DRILL',
        'URL',
      ]);
      await requiredValue(
        wrapper.findAll('[role="tab"]').find((b) => b.text() === '页面布局'),
      ).trigger('click');
      await requiredValue(
        wrapper.findAll('button').find((b) => b.text() === '打印范围'),
      ).trigger('click');
      expect(wrapper.emitted('panel')?.at(-1)).toEqual(['print:range']);
      await requiredValue(
        wrapper.findAll('[role="tab"]').find((b) => b.text() === '视图'),
      ).trigger('click');
      await requiredValue(
        wrapper.findAll('button').find((b) => b.text() === '显示已隐藏内容'),
      ).trigger('click');
      expect(wrapper.emitted('toggle')).toEqual([['hidden']]);
    } finally {
      wrapper.unmount();
    }
  });
  it('三种新增来源及现有数据集配置、同步、测试沿用原入口', async () => {
    const { wrapper, dataset } = toolbar();
    try {
      await requiredValue(
        wrapper.findAll('[role="tab"]').find((b) => b.text() === '数据'),
      ).trigger('click');
      for (const label of ['本地业务数据', '外部接口数据', '静态数据'])
        await requiredValue(
          wrapper.findAll('button').find((b) => b.text() === label),
        ).trigger('click');
      expect(wrapper.emitted('panel')).toEqual([
        ['add-business'],
        ['add-api'],
        ['add-json'],
      ]);
      for (const button of wrapper
        .findAll('button')
        .filter((b) => b.text().includes(` · ${dataset.datasetCode}`)))
        await button.trigger('click');
      expect(wrapper.emitted('selectDataset')).toEqual([
        [dataset.sysReportDatasetId],
      ]);
      for (const label of ['配置', '同步', '测试取数'])
        await requiredValue(
          wrapper.findAll('button').find((b) => b.text() === label),
        ).trigger('click');
      expect(wrapper.emitted('dataset')).toEqual(
        ['edit', 'sync', 'test'].map((action) => [
          dataset.sysReportDatasetId,
          action,
        ]),
      );
    } finally {
      wrapper.unmount();
    }
  });
});
