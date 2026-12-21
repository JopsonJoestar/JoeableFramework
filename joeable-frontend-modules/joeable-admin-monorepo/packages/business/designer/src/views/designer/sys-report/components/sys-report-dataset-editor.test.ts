import type { SetupContext } from 'vue';

import type {
  Merge,
  ReportDataset,
  ReportDefinition,
} from '../../../../api/designer/sys-report/model';

import { flushPromises, mount } from '@vue/test-utils';
import { ref } from 'vue';

import { globalShareState } from '@vben/common-ui';

import { initSetupVbenForm } from '@joeable/core/adapter/form';
import { Input, Modal, Select } from 'antdv-next';
import {
  afterEach,
  beforeAll,
  beforeEach,
  describe,
  expect,
  it,
  vi,
} from 'vitest';

import { newDataset } from '../engine/datasets';
import { clone, defaultStyle, newId, newReport } from '../engine/model';
import { requiredValue } from '../engine/required-value';
import DataPanel from './sys-report-data-panel.vue';
import DatasetEditor from './sys-report-dataset-editor.vue';
import Editor from './sys-report-editor.vue';
import ParameterForm from './sys-report-parameter-form.vue';
import Properties from './sys-report-properties.vue';

import '../sys-report-test-locale';

const mocks = vi.hoisted(() => ({
  authReferences: vi.fn(),
  parse: vi.fn(),
  describe: vi.fn(),
  preview: vi.fn(),
  formatPreview: vi.fn(),
  save: vi.fn(),
  flush: vi.fn(),
  finishEditing: vi.fn(),
  allowed: true,
  execute: vi.fn(),
  undo: () => {},
  openContext: () => {},
  focus: vi.fn(),
  select: (_range: Merge) => {},
}));
vi.mock('../../../../api/designer/sys-report', () => ({
  doExternalAuthReferences: mocks.authReferences,
  doDatasetApiParse: mocks.parse,
  doDatasetDescribe: mocks.describe,
  doDatasetPreview: mocks.preview,
  doFormatPreview: mocks.formatPreview,
  doProviders: vi.fn().mockResolvedValue([]),
  doSave: mocks.save,
}));
vi.mock('../engine/assets', () => ({
  loadFonts: vi.fn().mockResolvedValue(undefined),
  loadFontCatalog: vi.fn().mockResolvedValue([]),
  loadImages: vi.fn().mockResolvedValue({}),
}));
vi.mock('../engine/gwsheet', () => ({
  GwSheet: class {
    constructor(...args: unknown[]) {
      mocks.undo = args[4] as () => void;
      mocks.select = args[3] as (range: Merge) => void;
      const options = args[8] as {
        context: (value: { x: number; y: number }) => void;
      };
      mocks.openContext = () => options.context({ x: 0, y: 0 });
    }
    destroy() {}
    execute(action: { type: string }) {
      if (action.type === 'undo') mocks.undo();
      else mocks.execute(action);
    }
    finishEditing() {
      mocks.finishEditing();
    }
    load() {}
    pause() {}
    setSelection(value: Merge) {
      mocks.select(value);
    }
    async settled() {}
    update() {}
  },
}));
vi.mock('./sys-report-preview.vue', () => ({
  default: {
    props: ['draft', 'definition'],
    template:
      '<div data-preview :data-draft="draft" :data-scale="definition.sheets[0].print.scale"/>',
  },
}));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({ hasPermission: () => mocks.allowed }),
}));
vi.mock('@vben/icons', () => ({
  IconifyIcon: { template: '<span />' },
  createIconifyIcon: () => ({ template: '<span />' }),
}));
vi.mock('@vben/common-ui', async (importOriginal) => {
  const original = await importOriginal<typeof import('@vben/common-ui')>();
  const { defineComponent, h, reactive } = await import('vue');
  return {
    ...original,
    useVbenModal(options: {
      title?: string;
      confirmText?: string;
      onBeforeClose?: () => boolean | Promise<boolean>;
      onConfirm?: () => Promise<void> | void;
      onOpenChange?: (open: boolean) => void;
    }) {
      const state = reactive({
        title: '',
        confirmText: '确认',
        ...options,
        open: false,
        locked: false,
      });
      const api = {
        open() {
          state.open = true;
          options.onOpenChange?.(true);
        },
        async close() {
          if ((await options.onBeforeClose?.()) === false) return;
          state.open = false;
          options.onOpenChange?.(false);
        },
        setState(value: object) {
          Object.assign(state, value);
        },
        lock() {
          state.locked = true;
        },
        unlock() {
          state.locked = false;
        },
      };
      return [
        defineComponent({
          setup:
            (_, { slots }) =>
            () =>
              state.open
                ? h('section', [
                    slots.default?.(),
                    h(
                      'button',
                      {
                        'data-modal-ok': state.title,
                        disabled: state.locked,
                        onClick: options.onConfirm,
                      },
                      state.confirmText ?? '确认',
                    ),
                    h(
                      'button',
                      {
                        'data-modal-cancel': state.title,
                        onClick: () => api.close(),
                      },
                      '取消',
                    ),
                  ])
                : null,
        }),
        api,
      ];
    },
  };
});
vi.mock('./sys-report-json-input.vue', () => ({
  default: {
    props: ['modelValue'],
    emits: ['update:modelValue'],
    template:
      '<textarea :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />',
  },
}));
vi.mock('./sys-report-parameter-input.vue', () => ({
  default: {
    props: ['value', 'parameter', 'id'],
    emits: ['change'],
    template:
      '<input :id="id" :aria-label="parameter.paramName" :value="value" @input="$emit(\'change\', $event.target.value)" />',
  },
}));
vi.mock('antdv-next', async () => {
  const { h } = await import('vue');
  const slot = { template: '<div><slot /></div>' };
  const input = {
    methods: {
      focus(this: { $attrs: { name?: string } }) {
        mocks.focus(this.$attrs.name);
      },
    },
    props: {
      value: {
        type: [String, Number, Boolean, Object, Array],
        default: undefined,
      },
    },
    emits: ['update:value'],
    setup:
      (props: { value?: unknown }, { emit }: SetupContext) =>
      () =>
        h('input', {
          value: props.value,
          onInput: (event: Event) =>
            emit('update:value', (event.target as HTMLInputElement).value),
        }),
  };
  const modal = Object.assign(
    {
      props: {
        open: Boolean,
        title: { type: String, default: '' },
        okText: { type: String, default: '' },
      },
      emits: ['ok', 'cancel'],
      setup:
        (
          props: { open: boolean; title: string; okText: string },
          { emit, slots }: SetupContext,
        ) =>
        () =>
          props.open
            ? h('section', [
                slots.default?.(),
                h(
                  'button',
                  { 'data-modal-ok': props.title, onClick: () => emit('ok') },
                  props.okText,
                ),
              ])
            : null,
    },
    { confirm: vi.fn(), error: vi.fn() },
  );
  return {
    Alert: {
      props: ['message'],
      template: '<div>{{ message }}<slot name="action" /></div>',
    },
    Button: {
      props: ['disabled'],
      template: '<button type="button" :disabled="disabled"><slot /></button>',
    },
    Empty: { props: ['description'], template: '<p>{{ description }}</p>' },
    Input: Object.assign(input, { TextArea: input }),
    InputNumber: {
      props: ['value'],
      emits: ['update:value'],
      setup:
        (props: { value?: number }, { emit }: SetupContext) =>
        () =>
          h('input', {
            type: 'number',
            value: props.value,
            onInput: (event: Event) =>
              emit(
                'update:value',
                Number((event.target as HTMLInputElement).value),
              ),
          }),
    },
    message: { error: vi.fn(), success: vi.fn() },
    Modal: modal,
    Select: {
      props: {
        value: { type: [String, Number, Array], default: undefined },
        options: { type: Array, default: () => [] },
        disabled: Boolean,
      },
      emits: ['update:value', 'change'],
      setup(
        props: {
          value?: unknown;
          options?: { value: string; label: string }[];
          disabled?: boolean;
        },
        { emit }: SetupContext,
      ) {
        return () =>
          h(
            'select',
            {
              value: props.value,
              disabled: props.disabled,
              onChange: (event: Event) => {
                const value = (event.target as HTMLSelectElement).value;
                emit('update:value', value);
                emit('change', value);
              },
            },
            (props.options ?? []).map((option) =>
              h('option', { value: option.value }, option.label),
            ),
          );
      },
    },
    Spin: slot,
    Tabs: slot,
    TabPane: slot,
    Switch: slot,
    Dropdown: {
      props: ['menu'],
      setup:
        (
          props: {
            menu?: {
              items: { key: string; label: string }[];
              onClick: (value: { key: string }) => void;
            };
          },
          { slots }: SetupContext,
        ) =>
        () =>
          h('div', [
            slots.default?.(),
            ...(props.menu?.items ?? []).map((item) =>
              h(
                'button',
                { onClick: () => props.menu?.onClick({ key: item.key }) },
                item.label,
              ),
            ),
          ]),
    },
  };
});

function fixture() {
  const definition = newReport();
  const dataset = newDataset(definition, 'api');
  dataset.config.url = 'https://external.example/report/orders';
  return { definition, dataset };
}
function field() {
  return {
    sysReportDatasetFieldId: '',
    fieldCode: 'operateTime',
    fieldName: '操作时间',
    dataType: 'STRING' as const,
    format: {},
  };
}
const mounted: ReturnType<typeof mount>[] = [];
beforeAll(async () => {
  const { InputNumber } = await import('antdv-next');
  globalShareState.setComponents({
    Input,
    InputNumber,
    Select,
    Textarea: Input.TextArea,
  });
  await initSetupVbenForm();
});

describe('报表模板配置 Vben Form', () => {
  async function reportEditor(code = 'original', saved = false) {
    const initial = newReport();
    initial.reportName = '原报表';
    initial.reportCode = code;
    if (saved) initial.sysReportId = 'existing';
    const wrapper = mount(Editor, {
      props: { initial },
      global: {
        stubs: {
          Toolbar: {
            props: ['canUndo'],
            emits: ['format', 'command'],
            template:
              '<div><slot name="document" /><slot name="actions" /><button data-format @click="$emit(\'format\')">格式</button><button data-undo :disabled="!canUndo" @click="$emit(\'command\', { type: \'undo\' })">撤销</button></div>',
          },
          DataPanel: true,
          Properties: {
            props: ['definition', 'sheet'],
            emits: ['change'],
            setup: () => ({
              flush: mocks.flush,
              validatePrint: async () => true,
            }),
            template: '<div />',
          },
          SheetTabs: true,
          Expression: true,
          ContextMenu: {
            emits: ['choose'],
            template:
              "<div><button data-size @click=\"$emit('choose', 'column-width')\">列宽</button><button data-count @click=\"$emit('choose', 'insert-row')\">插入行</button></div>",
          },
        },
      },
    });
    mounted.push(wrapper);
    await flushPromises();
    return wrapper;
  }
  it('数据面板通过事件更新父级草稿，并作为一次编辑撤销', async () => {
    const wrapper = await reportEditor();
    if (!wrapper.findComponent(DataPanel).exists())
      await wrapper.get('button[aria-label="数据面板"]').trigger('click');
    const panel = wrapper.getComponent(DataPanel);
    const dataset = newDataset(panel.props('definition'), 'api');
    panel.vm.$emit('change', [dataset]);
    await flushPromises();
    expect(
      wrapper.getComponent(DataPanel).props('definition').datasets,
    ).toEqual([dataset]);
    await wrapper.get('[data-undo]').trigger('click');
    expect(
      wrapper.getComponent(DataPanel).props('definition').datasets,
    ).toEqual([]);
    expect(wrapper.get('[data-undo]').attributes('disabled')).toBeDefined();
  });
  it('打印属性草稿通过父级提交，仅产生一次可撤销记录', async () => {
    const wrapper = await reportEditor();
    const panel = wrapper.getComponent(Properties);
    const updated = clone(panel.props('definition'));
    requiredValue(updated.sheets[0]).print.scale = 0.75;
    panel.vm.$emit('change', updated);
    await flushPromises();
    expect(wrapper.getComponent(Properties).props('sheet').print.scale).toBe(
      0.75,
    );
    await wrapper.get('[data-undo]').trigger('click');
    expect(wrapper.getComponent(Properties).props('sheet').print.scale).toBe(1);
    expect(wrapper.get('[data-undo]').attributes('disabled')).toBeDefined();
  });
  it('未填写编码允许草稿预览，不发送保存请求', async () => {
    const api = await import('../../../../api/designer/sys-report');
    vi.mocked(api.doSave).mockClear();
    mocks.focus.mockClear();
    const wrapper = await reportEditor('');
    await requiredValue(
      wrapper.findAll('button').find((button) => button.text() === '预览'),
    ).trigger('click');
    await flushPromises();
    expect(wrapper.get('[data-preview]').attributes('data-draft')).toBe('true');
    expect(api.doSave).not.toHaveBeenCalled();
    expect(mocks.focus).not.toHaveBeenCalled();
  });
  it('保存先提交末次属性输入，校验失败不调用保存接口', async () => {
    const wrapper = await reportEditor();
    const save = requiredValue(
      wrapper.findAll('button').find((button) => button.text() === '保存'),
    );
    mocks.flush.mockResolvedValueOnce(false);
    await save.trigger('click');
    await flushPromises();
    expect(mocks.save).not.toHaveBeenCalled();
    await save.trigger('click');
    await flushPromises();
    expect(mocks.flush).toHaveBeenCalledTimes(2);
    expect(mocks.save).toHaveBeenCalledOnce();
    expect(wrapper.emitted('saved')).toHaveLength(1);
  });
  it.each([false, true])(
    '打开已保存报表预览先提交末次输入（有修改：%s），只在有修改时使用草稿且不保存',
    async (changed) => {
      const wrapper = await reportEditor('original', true);
      mocks.flush.mockImplementationOnce(async () => {
        if (changed) {
          const panel = wrapper.getComponent(Properties);
          const updated = clone(panel.props('definition'));
          requiredValue(updated.sheets[0]).print.scale = 0.75;
          panel.vm.$emit('change', updated);
        }
        return true;
      });
      await requiredValue(
        wrapper.findAll('button').find((button) => button.text() === '预览'),
      ).trigger('click');
      await flushPromises();
      expect(mocks.save).not.toHaveBeenCalled();
      const preview = wrapper.get('[data-preview]');
      expect(preview.attributes('data-draft')).toBe(String(changed));
      expect(preview.attributes('data-scale')).toBe(changed ? '0.75' : '1');
    },
  );
  it('模板设置取消不改草稿，确认仅记录一次且可撤销', async () => {
    const wrapper = await reportEditor();
    await wrapper.get('[aria-label="模板设置"]').trigger('click');
    await flushPromises();
    expect(wrapper.get('input[name="reportName"]').element).toHaveProperty(
      'value',
      '原报表',
    );
    await wrapper.get('input[name="reportName"]').setValue('取消的内容');
    await wrapper.get('[data-modal-cancel="模板设置"]').trigger('click');
    expect(wrapper.get('.report-name').text()).toBe('原报表');
    await wrapper.get('[aria-label="模板设置"]').trigger('click');
    await flushPromises();
    expect(wrapper.get('input[name="reportName"]').element).toHaveProperty(
      'value',
      '原报表',
    );
    await wrapper.get('input[name="reportName"]').setValue('');
    await wrapper.get('[data-modal-ok="模板设置"]').trigger('click');
    await vi.waitFor(() => expect(wrapper.text()).toContain('请填写报表名称'));
    expect(wrapper.get('.report-name').text()).toBe('原报表');
    await wrapper.get('input[name="reportName"]').setValue('新报表');
    const confirm = wrapper.get('[data-modal-ok="模板设置"]');
    await Promise.all([confirm.trigger('click'), confirm.trigger('click')]);
    await vi.waitFor(() =>
      expect(wrapper.get('.report-name').text()).toBe('新报表'),
    );
    await wrapper.get('[data-undo]').trigger('click');
    expect(wrapper.get('.report-name').text()).toBe('原报表');
    expect(wrapper.get('[data-undo]').attributes('disabled')).toBeDefined();
  });
  it('格式和行列尺寸仅确认后发送原有编辑命令，数量校验失败不会编辑', async () => {
    const wrapper = await reportEditor();
    await wrapper.get('[data-format]').trigger('click');
    await flushPromises();
    await wrapper.get('input[aria-label="格式代码"]').setValue('#,##0.000');
    await vi.waitFor(() =>
      expect(wrapper.get('output').text()).not.toContain('计算中'),
    );
    await wrapper.get('[data-modal-ok="格式设置"]').trigger('click');
    await vi.waitFor(() =>
      expect(mocks.execute).toHaveBeenCalledWith({
        type: 'style',
        patch: { format: '#,##0.000' },
      }),
    );
    mocks.openContext();
    await flushPromises();
    await wrapper.get('[data-size]').trigger('click');
    await flushPromises();
    await wrapper.get('input[name="value"]').setValue('15.5');
    await wrapper.get('[data-modal-ok="列宽（毫米）"]').trigger('click');
    await vi.waitFor(() =>
      expect(mocks.execute).toHaveBeenCalledWith({
        type: 'column-width',
        value: 15.5,
      }),
    );
    mocks.openContext();
    await flushPromises();
    await wrapper.get('[data-count]').trigger('click');
    await flushPromises();
    await wrapper.get('input[name="value"]').setValue('1.5');
    await wrapper.get('[data-modal-ok="插入行数"]').trigger('click');
    await vi.waitFor(() =>
      expect(wrapper.text()).toContain('请输入 1 至 10000 的整数'),
    );
    expect(mocks.execute).toHaveBeenCalledTimes(2);
    await wrapper.get('input[name="value"]').setValue('3');
    await wrapper.get('[data-modal-ok="插入行数"]').trigger('click');
    await vi.waitFor(() =>
      expect(mocks.execute).toHaveBeenCalledWith({
        type: 'insert-row',
        count: 3,
      }),
    );
  });
  it('格式示例等待期间切换选区，旧结果不能修改新选区', async () => {
    let finish!: (value: string) => void;
    mocks.formatPreview.mockImplementationOnce(
      () =>
        new Promise((resolve) => {
          finish = resolve;
        }),
    );
    const wrapper = await reportEditor();
    await wrapper.get('[data-format]').trigger('click');
    await flushPromises();
    mocks.select({ startRow: 1, endRow: 1, startColumn: 0, endColumn: 0 });
    await flushPromises();
    finish('旧结果');
    await flushPromises();
    expect(wrapper.find('input[aria-label="格式代码"]').exists()).toBe(false);
    expect(mocks.execute).not.toHaveBeenCalled();
  });
  it('结束网格输入时重复发布相同选区，不关闭刚打开的格式设置', async () => {
    const wrapper = await reportEditor();
    mocks.finishEditing.mockImplementationOnce(() =>
      mocks.select({ startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 }),
    );
    await wrapper.get('[data-format]').trigger('click');
    await flushPromises();
    expect(wrapper.find('input[aria-label="格式代码"]').exists()).toBe(true);
  });
});
function editor(
  definition: ReportDefinition,
  initial: ReportDataset,
  syncOnOpen = false,
) {
  const wrapper = mount(DatasetEditor, {
    props: {
      definition,
      initial,
      providers: [
        { code: 'loginUser', label: '登录用户', fields: [], parameters: [] },
      ],
      syncOnOpen,
    },
  });
  mounted.push(wrapper);
  return wrapper;
}
const dictionary = {
  options: ref<{ value: string; label: string }[]>([]),
  loading: { value: false },
  refresh: vi.fn(),
};
vi.mock('@joeable/ui', () => ({ useJoeDict: () => dictionary }));
function setupSysDict({
  request,
}: {
  request: () => Promise<{ value: string; label: string }[]>;
}) {
  dictionary.options.value = [];
  void request()
    .then((items) => {
      dictionary.options.value = items;
    })
    .catch(() => {
      dictionary.options.value = [];
    });
}
beforeEach(() => {
  setupSysDict({
    request: vi.fn().mockResolvedValue([
      { value: 'STRING', label: '文字' },
      { value: 'INTEGER', label: '整数' },
      { value: 'DECIMAL', label: '数字' },
      { value: 'BOOLEAN', label: '布尔' },
      { value: 'DATE', label: '日期' },
      { value: 'DATETIME', label: '日期时间' },
      { value: 'STRING_ARRAY', label: '文字数组' },
      { value: 'DECIMAL_ARRAY', label: '数字数组' },
    ]),
  });
  vi.clearAllMocks();
  mocks.flush.mockResolvedValue(true);
  mocks.formatPreview.mockResolvedValue('1,234.568');
  mocks.save.mockImplementation(async (value: ReportDefinition) => ({
    ...value,
    sysReportId: 'saved',
    version: value.version + 1,
  }));
  mocks.allowed = true;
  mocks.authReferences.mockResolvedValue([]);
  mocks.parse.mockResolvedValue({
    fields: [field()],
    parameters: [],
    conflictingPaths: [],
  });
  mocks.describe.mockResolvedValue({
    fields: [],
    parameters: [],
    conflictingPaths: [],
  });
  mocks.preview.mockResolvedValue({
    fields: [],
    rows: [],
    elapsedMs: 1,
    hasMore: false,
  });
});
afterEach(() => {
  for (const wrapper of mounted.splice(0)) wrapper.unmount();
});

describe('数据源结构保护', () => {
  it('未手动同步也要提示缺失字段，明确保留后才允许应用，修改原文须重新确认', async () => {
    const definition = newReport();
    const ds = newDataset(definition, 'json');
    ds.config.jsonText = '[{"amount":123.45}]';
    const amount = {
      ...field(),
      sysReportDatasetFieldId: newId(),
      fieldCode: 'amount',
      fieldName: '金额',
    };
    ds.fields = [amount];
    definition.datasets.push(ds);
    requiredValue(definition.sheets[0]).cells.push({
      id: newId(),
      row: 1,
      column: 1,
      value: '',
      style: defaultStyle(),
      conditions: [],
      binding: {
        datasetId: ds.sysReportDatasetId,
        fieldId: amount.sysReportDatasetFieldId,
      },
    });
    mocks.describe.mockResolvedValue({
      fields: [{ ...field(), fieldCode: 'total' }],
      parameters: [],
      conflictingPaths: [],
      rowCount: 1,
    });
    const wrapper = editor(definition, ds);
    await flushPromises();
    const apply = async () => {
      await wrapper.get('[data-modal-ok="编辑数据集"]').trigger('click');
      await flushPromises();
    };
    await wrapper.get('textarea').setValue('[{"total":123.45}]');
    await apply();
    expect(wrapper.emitted('apply')).toBeUndefined();
    expect(wrapper.text()).toContain('B2');
    await requiredValue(
      wrapper.findAll('button').find((b) => b.text().includes('按空值保留')),
    ).trigger('click');
    await wrapper.get('textarea').setValue('[{"total":124}]');
    await apply();
    expect(wrapper.emitted('apply')).toBeUndefined();
    await requiredValue(
      wrapper.findAll('button').find((b) => b.text().includes('按空值保留')),
    ).trigger('click');
    await apply();
    expect(wrapper.emitted('apply')?.[0]?.[0]).toMatchObject({
      fields: expect.arrayContaining([amount]),
    });
    expect(ds.config.jsonText).toContain('amount');
  });
  it('新建 JSON 直接测试时先获取字段', async () => {
    const definition = newReport();
    const ds = newDataset(definition, 'json');
    ds.config.jsonText = '[{"operateTime":"001"}]';
    mocks.describe.mockResolvedValue({
      fields: [field()],
      parameters: [],
      conflictingPaths: [],
      rowCount: 1,
    });
    const wrapper = editor(definition, ds);
    await flushPromises();
    await requiredValue(
      wrapper.findAll('button').find((b) => b.text() === '测试取数'),
    ).trigger('click');
    await flushPromises();
    expect(mocks.preview.mock.calls[0]?.[0].fields).toMatchObject([
      { fieldCode: 'operateTime' },
    ]);
    expect(wrapper.text()).toContain('暂无数据');
  });
});

describe('api 数据集编辑', () => {
  it('类型名称使用后端字典，包含整数且未知类型保留原编码', async () => {
    setupSysDict({
      request: vi.fn().mockResolvedValue([
        { value: 'STRING', label: '服务端文本标签' },
        { value: 'INTEGER', label: '服务端整数标签' },
      ]),
    });
    const { definition, dataset } = fixture();
    const unknown = field();
    unknown.sysReportDatasetFieldId = newId();
    Reflect.set(unknown, 'dataType', 'UNRECOGNIZED');
    dataset.fields = [
      { ...field(), sysReportDatasetFieldId: newId(), dataType: 'INTEGER' },
      unknown,
    ];
    definition.datasets.push(dataset);
    const wrapper = mount(DataPanel, { props: { definition, providers: [] } });
    mounted.push(wrapper);
    await flushPromises();
    expect(wrapper.text()).toContain('服务端整数标签');
    expect(wrapper.text()).toContain('UNRECOGNIZED');
    expect(wrapper.text()).not.toContain('数字');
  });

  it('类型字典加载失败明确提示，不恢复本地类型名称', async () => {
    setupSysDict({
      request: vi.fn().mockRejectedValue(new Error('字典暂不可用')),
    });
    const { definition, dataset } = fixture();
    const wrapper = editor(definition, dataset);
    await flushPromises();
    expect(wrapper.text()).toContain('数据类型字典加载失败');
    expect(
      wrapper
        .findAllComponents(Select)
        .some((select) =>
          select.props('options')?.some((option) => option.value === 'DECIMAL'),
        ),
    ).toBe(false);
  });

  it('数据面板新增、编辑和删除只发出变更，不直接修改输入数据', async () => {
    const definition = newReport();
    const wrapper = mount(DataPanel, {
      props: { definition, providers: [] },
      global: {
        stubs: {
          DatasetEditor: {
            props: ['initial'],
            emits: ['apply'],
            template: '<div />',
          },
        },
      },
    });
    mounted.push(wrapper);
    expect(wrapper.find('[aria-label="新增数据集"]').exists()).toBe(false);
    wrapper.vm.add('api');
    await flushPromises();
    const created = newDataset(definition, 'api');
    wrapper.getComponent(DatasetEditor).vm.$emit('apply', created);
    await flushPromises();
    expect(definition.datasets).toEqual([]);
    const added = requiredValue(
      requiredValue(wrapper.emitted('change'))[0],
    )[0] as ReportDataset[];
    expect(added).toEqual([created]);
    expect(added[0]).not.toBe(created);
    await wrapper.setProps({ definition: { ...definition, datasets: added } });
    await requiredValue(
      wrapper
        .findAll('button')
        .find((button) => button.text() === '编辑数据集'),
    ).trigger('click');
    wrapper
      .getComponent(DatasetEditor)
      .vm.$emit('apply', { ...created, datasetName: '修改名称' });
    await flushPromises();
    const edited = requiredValue(
      requiredValue(wrapper.emitted('change'))[1],
    )[0] as ReportDataset[];
    expect(requiredValue(edited[0]).datasetName).toBe('修改名称');
    expect(requiredValue(added[0]).datasetName).toBe('外部 API 数据');
    await wrapper.setProps({ definition: { ...definition, datasets: edited } });
    await requiredValue(
      wrapper
        .findAll('button')
        .find((button) => button.text() === '删除数据集'),
    ).trigger('click');
    expect(wrapper.emitted('change')).toHaveLength(2);
    requiredValue(vi.mocked(Modal.confirm).mock.calls.at(-1))[0].onOk?.();
    expect(requiredValue(wrapper.emitted('change'))[2]).toEqual([[]]);
    expect(edited).toHaveLength(1);
  });
  it.each(['business', 'api', 'json'] as const)(
    '%s 返回字段只使用字段编码，业务来源不可改码',
    async (source) => {
      const definition = newReport();
      const dataset = newDataset(definition, source);
      if (source === 'business') dataset.providerCode = 'loginUser';
      dataset.fields = [{ ...field(), sysReportDatasetFieldId: newId() }];
      const wrapper = editor(definition, dataset);
      await flushPromises();
      const table = wrapper.get('.config-table');
      expect(table.findAll('th').map((header) => header.text())).toEqual([
        '字段编码',
        '中文名称',
        '类型',
        '默认格式',
        '操作',
      ]);
      const input = table.find('[aria-label="字段 1 编码"]');
      expect(input.exists()).toBe(source !== 'business');
      if (input.exists()) await input.setValue('currentTime');
      const displayed = input.exists()
        ? (input.element as HTMLInputElement).value
        : table.text();
      expect(displayed).toContain(
        source === 'business' ? 'operateTime' : 'currentTime',
      );
      expect(requiredValue(dataset.fields[0]).fieldCode).toBe('operateTime');
      expect(mocks.preview).not.toHaveBeenCalled();
      expect(mocks.parse).not.toHaveBeenCalled();
    },
  );
  it('修改配置后丢弃迟到的测试样本', async () => {
    let resolve!: (value: unknown) => void;
    mocks.preview.mockImplementationOnce(
      () =>
        new Promise((done) => {
          resolve = done;
        }),
    );
    const { definition, dataset } = fixture();
    const wrapper = editor(definition, dataset);
    await flushPromises();
    await requiredValue(
      wrapper.findAll('button').find((button) => button.text() === '测试取数'),
    ).trigger('click');
    await vi.waitFor(() => expect(mocks.preview).toHaveBeenCalledOnce());
    await requiredValue(
      wrapper
        .findAll('input')
        .find(
          (input) =>
            input.attributes('placeholder') ===
            'https://example.com/report/orders',
        ),
    ).setValue('https://external.example/report/new');
    resolve({
      fields: [{ ...field(), fieldCode: 'old' }],
      rows: [{ old: '迟到样本' }],
      elapsedMs: 1,
      hasMore: false,
    });
    await flushPromises();
    expect(wrapper.text()).not.toContain('迟到样本');
    expect(wrapper.emitted('apply')).toBeUndefined();
  });
  it('外部 API 可保存和重开，打开及应用不取业务数据', async () => {
    const { definition, dataset } = fixture();
    const wrapper = editor(definition, dataset, true);
    await flushPromises();
    expect(wrapper.text()).toContain('外部 API 地址');
    expect(mocks.authReferences).toHaveBeenCalledOnce();
    expect(mocks.parse).not.toHaveBeenCalled();
    expect(mocks.preview).not.toHaveBeenCalled();
    await wrapper.get('[data-modal-ok="新增数据集"]').trigger('click');
    await flushPromises();
    expect(mocks.describe).toHaveBeenCalledWith(dataset, true);
    const saved = wrapper.emitted('apply')?.[0]?.[0] as ReportDataset;
    expect(saved.config).toEqual(dataset.config);
    editor(definition, saved);
    await flushPromises();
    expect(mocks.parse).not.toHaveBeenCalled();
    expect(mocks.preview).not.toHaveBeenCalled();
  });
  it('明确解析才发请求，参数映射、临时值和参数 ID 保留', async () => {
    const { definition, dataset } = fixture();
    const wrapper = editor(definition, dataset);
    await flushPromises();
    await requiredValue(
      wrapper.findAll('button').find((button) => button.text() === '新增参数'),
    ).trigger('click');
    await wrapper.get('[aria-label="参数 1 映射"]').setValue('locoutJobId');
    await wrapper
      .get('.parameter-form input[aria-label="参数1"]')
      .setValue('JOB-1');
    await requiredValue(
      wrapper.findAll('button').find((button) => button.text() === 'API 解析'),
    ).trigger('click');
    await flushPromises();
    await vi.waitFor(() => expect(mocks.parse).toHaveBeenCalledOnce());
    const before = requiredValue(mocks.parse.mock.calls[0])[0] as ReportDataset;
    expect(before.config.parameterMappings).toEqual({ param1: 'locoutJobId' });
    expect(requiredValue(mocks.parse.mock.calls[0])[1]).toEqual({
      param1: 'JOB-1',
    });
    expect(wrapper.getComponent(ParameterForm).props('values')).toEqual({
      param1: 'JOB-1',
    });
    await wrapper.get('[data-modal-ok="字段同步差异"]').trigger('click');
    expect(wrapper.getComponent(ParameterForm).props('values')).toEqual({
      param1: 'JOB-1',
    });
    expect(wrapper.get('[aria-label="字段 1 编码"]').element).toHaveProperty(
      'value',
      'operateTime',
    );
    await wrapper.get('[aria-label="字段 1 类型"]').setValue('DATETIME');
    await flushPromises();
    expect(wrapper.getComponent(ParameterForm).emitted('change')).toEqual([
      ['param1', 'JOB-1'],
    ]);
    expect(wrapper.getComponent(ParameterForm).props('values')).toEqual({
      param1: 'JOB-1',
    });
    expect(
      wrapper.get('.parameter-form input[aria-label="参数1"]').element,
    ).toHaveProperty('value', 'JOB-1');
    await wrapper.get('[data-modal-ok="新增数据集"]').trigger('click');
    await flushPromises();
    const saved = wrapper.emitted('apply')?.[0]?.[0] as ReportDataset;
    expect(requiredValue(saved.params[0]).sysReportDatasetParamId).toBe(
      requiredValue(before.params[0]).sysReportDatasetParamId,
    );
    expect(requiredValue(saved.fields[0]).dataType).toBe('DATETIME');
    expect(mocks.preview).not.toHaveBeenCalled();
  });
  it('编辑接口后丢弃迟到的解析，关闭后不应用响应', async () => {
    let resolve!: (value: unknown) => void;
    mocks.parse.mockImplementationOnce(
      () =>
        new Promise((done) => {
          resolve = done;
        }),
    );
    const { definition, dataset } = fixture();
    const wrapper = editor(definition, dataset);
    await flushPromises();
    await requiredValue(
      wrapper.findAll('button').find((button) => button.text() === 'API 解析'),
    ).trigger('click');
    await vi.waitFor(() => expect(mocks.parse).toHaveBeenCalledOnce());
    const path = requiredValue(
      wrapper
        .findAll('input')
        .find(
          (input) =>
            input.attributes('placeholder') ===
            'https://example.com/report/orders',
        ),
    );
    await path.setValue('https://external.example/report/other');
    resolve({ fields: [field()], parameters: [], conflictingPaths: [] });
    await flushPromises();
    expect(wrapper.find('[aria-label="字段 1 编码"]').exists()).toBe(false);
    mocks.parse.mockImplementationOnce(
      () =>
        new Promise((done) => {
          resolve = done;
        }),
    );
    await requiredValue(
      wrapper.findAll('button').find((button) => button.text() === 'API 解析'),
    ).trigger('click');
    await vi.waitFor(() => expect(mocks.parse).toHaveBeenCalledTimes(2));
    wrapper.unmount();
    resolve({ fields: [field()], parameters: [], conflictingPaths: [] });
    await flushPromises();
    expect(wrapper.emitted('apply')).toBeUndefined();
  });
  it('没有预览权限时禁用解析和取数', async () => {
    mocks.allowed = false;
    const { definition, dataset } = fixture();
    const wrapper = editor(definition, dataset);
    await flushPromises();
    for (const button of wrapper
      .findAll('button')
      .filter((item) => ['API 解析', '测试取数'].includes(item.text())))
      expect(button.attributes('disabled')).toBeDefined();
    expect(mocks.parse).not.toHaveBeenCalled();
    expect(mocks.preview).not.toHaveBeenCalled();
  });
  it('服务列表可以重试，查询失败不反复请求或应用草稿', async () => {
    mocks.authReferences.mockRejectedValueOnce(new Error('服务列表加载失败'));
    const { definition, dataset } = fixture();
    const wrapper = editor(definition, dataset);
    await flushPromises();
    expect(wrapper.text()).toContain('服务列表加载失败');
    await requiredValue(
      wrapper.findAll('button').find((button) => button.text() === '重试'),
    ).trigger('click');
    await flushPromises();
    expect(mocks.authReferences).toHaveBeenCalledTimes(2);
    expect(wrapper.text()).not.toContain('服务列表加载失败');
    mocks.preview.mockRejectedValueOnce(new Error('无权访问业务数据'));
    await requiredValue(
      wrapper.findAll('button').find((button) => button.text() === '测试取数'),
    ).trigger('click');
    await flushPromises();
    await vi.waitFor(() =>
      expect(wrapper.text()).toContain('无权访问业务数据'),
    );
    expect(mocks.preview).toHaveBeenCalledOnce();
    expect(wrapper.emitted('apply')).toBeUndefined();
  });
  it('字段被引用时锁定接口来源，打开同步入口也不自动调用 API', async () => {
    const { definition, dataset } = fixture();
    dataset.fields = [
      { ...field(), dataType: 'STRING', sysReportDatasetFieldId: newId() },
    ];
    definition.datasets.push(dataset);
    requiredValue(definition.sheets[0]).cells.push({
      id: newId(),
      row: 0,
      column: 0,
      value: '',
      binding: {
        datasetId: dataset.sysReportDatasetId,
        fieldId: requiredValue(dataset.fields[0]).sysReportDatasetFieldId,
      },
      style: defaultStyle(),
      conditions: [],
    });
    const wrapper = editor(definition, dataset, true);
    await flushPromises();
    const path = requiredValue(
      wrapper
        .findAll('input')
        .find(
          (input) =>
            input.attributes('placeholder') ===
            'https://example.com/report/orders',
        ),
    );
    expect(path.attributes('disabled')).toBeDefined();
    expect(mocks.parse).not.toHaveBeenCalled();
  });
  it('业务提供器不可用时仍能新增 API 数据集', async () => {
    const definition = newReport();
    const wrapper = mount(DataPanel, {
      props: { definition, providers: [], providersError: '业务来源加载失败' },
      global: {
        stubs: {
          DatasetEditor: {
            props: ['initial'],
            template: '<div data-editor>{{ initial.providerCode }}</div>',
          },
        },
      },
    });
    mounted.push(wrapper);
    wrapper.vm.add('api');
    await flushPromises();
    expect(wrapper.get('[data-editor]').text()).toBe('designer.api');
  });
  it.each(['business', 'json'] as const)(
    '%s 配置回填与应用不触发测试取数',
    async (source) => {
      const definition = newReport();
      const dataset = newDataset(definition, source);
      if (source === 'business') dataset.providerCode = 'loginUser';
      const wrapper = editor(definition, dataset);
      await flushPromises();
      expect(wrapper.get('input[name="datasetName"]').element).toHaveProperty(
        'value',
        dataset.datasetName,
      );
      const jsonText =
        '[{"amount":9007199254740993.123456789,"enabled":false}]';
      const textArea = wrapper.find('textarea');
      expect(
        textArea.exists() && (textArea.element as HTMLTextAreaElement).value,
      ).toBe(source === 'json' ? dataset.config.jsonText : false);
      if (source === 'json') await textArea.setValue(jsonText);
      await wrapper.get('[data-modal-ok="新增数据集"]').trigger('click');
      await vi.waitFor(() => expect(wrapper.emitted('apply')).toHaveLength(1));
      const applied = requiredValue(
        requiredValue(wrapper.emitted('apply'))[0],
      )[0] as ReportDataset;
      expect(
        source === 'json' ? applied.config.jsonText : applied.providerCode,
      ).toBe(source === 'json' ? jsonText : 'loginUser');
      expect(mocks.parse).not.toHaveBeenCalled();
      expect(mocks.preview).not.toHaveBeenCalled();
    },
  );
  it('非法配置在字段内提示，不能应用、解析或测试', async () => {
    const { definition, dataset } = fixture();
    const wrapper = editor(definition, dataset);
    await flushPromises();
    await wrapper.get('input[name="datasetName"]').setValue('');
    await wrapper.get('input[name="url"]').setValue('not-a-url');
    await wrapper.get('[data-modal-ok="新增数据集"]').trigger('click');
    await vi.waitFor(() =>
      expect(wrapper.text()).toContain('请填写数据集名称'),
    );
    expect(
      wrapper.get('input[name="datasetName"]').attributes('aria-invalid'),
    ).toBe('true');
    for (const button of wrapper
      .findAll('button')
      .filter((item) => ['API 解析', '测试取数'].includes(item.text())))
      await button.trigger('click');
    await flushPromises();
    await vi.waitFor(() =>
      expect(wrapper.text()).toContain('外部 HTTP(S) 完整地址'),
    );
    expect(mocks.describe).not.toHaveBeenCalled();
    expect(mocks.parse).not.toHaveBeenCalled();
    expect(mocks.preview).not.toHaveBeenCalled();
    expect(wrapper.emitted('apply')).toBeUndefined();
  });
  it('测试条件缺省使用默认值，清空传 null，恢复默认不传覆盖值', async () => {
    const { definition, dataset } = fixture();
    dataset.params = [
      {
        sysReportDatasetParamId: newId(),
        paramCode: 'job',
        paramName: '作业单',
        dataType: 'STRING',
        controlType: 'Input',
        control: {},
        queryVisible: true,
        required: true,
        defaultValue: 'DEFAULT',
      },
    ];
    const wrapper = editor(definition, dataset);
    await flushPromises();
    const input = wrapper.get('.parameter-form input[aria-label="作业单"]');
    expect(input.element).toHaveProperty('value', 'DEFAULT');
    const test = requiredValue(
      wrapper.findAll('button').find((button) => button.text() === '测试取数'),
    );
    await test.trigger('click');
    await vi.waitFor(() => expect(mocks.preview).toHaveBeenCalledOnce());
    expect(requiredValue(mocks.preview.mock.calls[0])[1]).toEqual({});
    await requiredValue(
      wrapper
        .findAll('button')
        .find((button) => button.text() === '清空临时值'),
    ).trigger('click');
    await flushPromises();
    expect(
      wrapper.getComponent(ParameterForm).emitted('change'),
    ).toBeUndefined();
    expect(wrapper.getComponent(ParameterForm).props('values')).toEqual({
      job: null,
    });
    await test.trigger('click');
    await vi.waitFor(() => expect(wrapper.text()).toContain('请填写作业单'));
    expect(mocks.preview).toHaveBeenCalledOnce();
    await wrapper.get('[data-modal-ok="新增数据集"]').trigger('click');
    await vi.waitFor(() => expect(wrapper.emitted('apply')).toHaveLength(1));
    expect(
      requiredValue(
        (
          requiredValue(
            requiredValue(wrapper.emitted('apply'))[0],
          )[0] as ReportDataset
        ).params[0],
      ).defaultValue,
    ).toBe('DEFAULT');
    await requiredValue(
      wrapper
        .findAll('button')
        .find((button) => button.text() === '使用默认值'),
    ).trigger('click');
    await flushPromises();
    expect(input.element).toHaveProperty('value', 'DEFAULT');
    await test.trigger('click');
    await vi.waitFor(() => expect(mocks.preview).toHaveBeenCalledTimes(2));
    expect(requiredValue(mocks.preview.mock.calls[1])[1]).toEqual({});
    requiredValue(dataset.params[0]).required = false;
    const optional = editor(definition, dataset);
    await flushPromises();
    await requiredValue(
      optional
        .findAll('button')
        .find((button) => button.text() === '清空临时值'),
    ).trigger('click');
    await flushPromises();
    await requiredValue(
      optional.findAll('button').find((button) => button.text() === '测试取数'),
    ).trigger('click');
    await vi.waitFor(() => expect(mocks.preview).toHaveBeenCalledTimes(3));
    expect(requiredValue(mocks.preview.mock.calls[2])[1]).toEqual({
      job: null,
    });
  });
  it('重复应用仅提交一次，取消草稿后重开恢复初始配置', async () => {
    const { definition, dataset } = fixture();
    const wrapper = editor(definition, dataset);
    await flushPromises();
    await wrapper.get('input[name="datasetName"]').setValue('修改名称');
    await wrapper.get('[data-modal-cancel="新增数据集"]').trigger('click');
    expect(Modal.confirm).toHaveBeenCalledOnce();
    expect(wrapper.emitted('close')).toBeUndefined();
    requiredValue(vi.mocked(Modal.confirm).mock.calls[0])[0].onOk?.();
    expect(wrapper.emitted('close')).toHaveLength(1);
    wrapper.unmount();
    const reopened = editor(definition, dataset);
    await flushPromises();
    expect(reopened.get('input[name="datasetName"]').element).toHaveProperty(
      'value',
      dataset.datasetName,
    );
    const apply = reopened.get('[data-modal-ok="新增数据集"]');
    await Promise.all([apply.trigger('click'), apply.trigger('click')]);
    await vi.waitFor(() => expect(reopened.emitted('apply')).toHaveLength(1));
    expect(mocks.describe).toHaveBeenCalledOnce();
  });
});

describe('外部 API 的隔离', () => {
  it('外部 API 仅显示服务端凭证引用及描述', async () => {
    const { definition, dataset } = fixture();
    mocks.authReferences.mockResolvedValue([
      { authRef: 'partner', description: '合作方凭证' },
    ]);
    const wrapper = editor(definition, dataset);
    await flushPromises();
    expect(wrapper.text()).toContain('合作方凭证');
  });
});
