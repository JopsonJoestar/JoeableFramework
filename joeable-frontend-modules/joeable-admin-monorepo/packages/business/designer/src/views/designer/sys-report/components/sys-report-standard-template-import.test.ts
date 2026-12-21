import { flushPromises, mount } from '@vue/test-utils';

import { beforeEach, describe, expect, it, vi } from 'vitest';

import { requiredValue } from '../engine/required-value';
import ImportTemplate from './sys-report-standard-template-import.vue';

import '../sys-report-test-locale';

const state = vi.hoisted(() => ({
  list: vi.fn(),
  inspect: vi.fn(),
  import: vi.fn(),
  canDesign: true,
  confirm: undefined as (() => Promise<void>) | undefined,
  changed: undefined as ((open: boolean) => void) | undefined,
}));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({ hasPermission: () => state.canDesign }),
}));
vi.mock('../../../../api/designer/sys-report/sys-report-error', () => ({
  extractRequestErrorMessage: (error: Error) => error.message,
}));
vi.mock('@vben/common-ui', () => ({
  useVbenModal: (options: {
    onConfirm: () => Promise<void>;
    onOpenChange: (open: boolean) => void;
  }) => {
    state.confirm = options.onConfirm;
    state.changed = options.onOpenChange;
    return [
      {
        props: ['confirmDisabled'],
        methods: { confirm: options.onConfirm },
        template:
          '<section><slot /><button data-confirm :disabled="confirmDisabled" @click="confirm">确认导入</button></section>',
      },
      {
        open: () => options.onOpenChange(true),
        close: async () => options.onOpenChange(false),
        lock: vi.fn(),
        unlock: vi.fn(),
      },
    ];
  },
}));
vi.mock('antdv-next', () => ({
  Button: { template: '<button><slot /></button>' },
  Select: {
    props: ['value', 'options'],
    emits: ['change'],
    template:
      '<select :value="value" @change="$emit(\'change\', $event.target.value)"><option value="">请选择</option><option v-for="item in options" :key="item.value" :value="item.value">{{item.label}}</option></select>',
  },
  Checkbox: {
    props: ['checked', 'disabled'],
    emits: ['update:checked'],
    template:
      '<label><input type="checkbox" :checked="checked" :disabled="disabled" @change="$emit(\'update:checked\', $event.target.checked)"/><slot /></label>',
  },
  message: { success: vi.fn() },
}));
vi.mock('../../../../api/designer/sys-report', () => ({
  doStandardTemplates: state.list,
  doInspectStandardTemplate: state.inspect,
  doImportStandardTemplate: state.import,
}));
const info = (code = 'A', exists = false) => ({
  reportCode: code,
  reportName: `模板${code}`,
  sheetCount: 1,
  datasetCount: 0,
  imageCount: 0,
  missingDependencies: [],
  existing: exists
    ? {
        sysReportId: 'old-id',
        reportName: '现场模板',
        version: 4,
        disabled: false,
      }
    : null,
});
beforeEach(() => {
  vi.clearAllMocks();
  state.canDesign = true;
  state.list.mockResolvedValue([
    { reportCode: 'A', reportName: '模板A' },
    { reportCode: 'B', reportName: '模板B' },
  ]);
  state.inspect.mockImplementation(async (code: string) => info(code));
  state.import.mockResolvedValue({ sysReportId: 'saved', reportCode: 'A' });
});
async function open() {
  const wrapper = mount(ImportTemplate);
  wrapper.vm.open();
  await flushPromises();
  return wrapper;
}

describe('内置模板导入', () => {
  it('选择并预检后新增，只提交源码模板代码', async () => {
    const wrapper = await open();
    try {
      expect(
        wrapper.get('[data-confirm]').attributes('disabled'),
      ).toBeDefined();
      await wrapper.get('select').setValue('A');
      await flushPromises();
      expect(wrapper.text()).toContain('新增报表');
      await wrapper.get('[data-confirm]').trigger('click');
      await flushPromises();
      expect(state.import).toHaveBeenCalledWith({
        templateCode: 'A',
        updateExisting: false,
        existingReportId: undefined,
        version: undefined,
      });
      expect(wrapper.emitted('imported')?.[0]?.[0]).toEqual({
        sysReportId: 'saved',
        reportCode: 'A',
      });
    } finally {
      wrapper.unmount();
    }
  });
  it('同代码默认不更新，勾选后提交原ID和版本，重复确认只发一次', async () => {
    state.inspect.mockResolvedValue(info('A', true));
    const wrapper = await open();
    try {
      await wrapper.get('select').setValue('A');
      await flushPromises();
      expect(
        wrapper.get('[data-confirm]').attributes('disabled'),
      ).toBeDefined();
      expect(wrapper.text()).toMatch(/当前版本为\s*4，已启用/);
      await requiredValue(state.confirm)();
      expect(state.import).not.toHaveBeenCalled();
      await wrapper.get('input[type=checkbox]').setValue(true);
      let finish: (value: unknown) => void = () => {};
      state.import.mockImplementation(
        () =>
          new Promise((done) => {
            finish = done;
          }),
      );
      const first = requiredValue(state.confirm)();
      await requiredValue(state.confirm)();
      expect(state.import).toHaveBeenCalledTimes(1);
      expect(state.import).toHaveBeenCalledWith({
        templateCode: 'A',
        updateExisting: true,
        existingReportId: 'old-id',
        version: 4,
      });
      finish({ sysReportId: 'old-id' });
      await first;
    } finally {
      wrapper.unmount();
    }
  });
  it('快速切换只接受最后一次预检，旧响应不能恢复更新勾选', async () => {
    let first: (value: unknown) => void = () => {};
    state.inspect.mockImplementation((code: string) =>
      code === 'A'
        ? new Promise((done) => {
            first = done;
          })
        : Promise.resolve(info('B')),
    );
    const wrapper = await open();
    try {
      await wrapper.get('select').setValue('A');
      await wrapper.get('select').setValue('B');
      await flushPromises();
      first(info('A', true));
      await flushPromises();
      expect(wrapper.text()).toContain('模板代码：B');
      expect(wrapper.find('input[type=checkbox]').exists()).toBe(false);
      await requiredValue(state.confirm)();
      expect(state.import.mock.calls[0]?.[0].templateCode).toBe('B');
    } finally {
      wrapper.unmount();
    }
  });
  it('关闭后迟到的预检不能发起导入', async () => {
    let finish: (value: unknown) => void = () => {};
    state.inspect.mockImplementation(
      () =>
        new Promise((done) => {
          finish = done;
        }),
    );
    const wrapper = await open();
    try {
      await wrapper.get('select').setValue('A');
      requiredValue(state.changed)(false);
      finish(info('A', true));
      await flushPromises();
      await requiredValue(state.confirm)();
      expect(state.import).not.toHaveBeenCalled();
    } finally {
      wrapper.unmount();
    }
  });
  it('失败后保留原因，重新检查须再次勾选更新', async () => {
    state.inspect.mockResolvedValue(info('A', true));
    state.import.mockRejectedValue(new Error('模板已被其他用户修改'));
    const wrapper = await open();
    try {
      await wrapper.get('select').setValue('A');
      await flushPromises();
      await wrapper.get('input').setValue(true);
      await requiredValue(state.confirm)();
      await flushPromises();
      expect(wrapper.text()).toContain('模板已被其他用户修改');
      await wrapper.get('[role=alert] button').trigger('click');
      await flushPromises();
      expect((wrapper.get('input').element as HTMLInputElement).checked).toBe(
        false,
      );
      expect(
        wrapper.get('[data-confirm]').attributes('disabled'),
      ).toBeDefined();
    } finally {
      wrapper.unmount();
    }
  });
  it('缺少设计权限不能勾选更新', async () => {
    state.canDesign = false;
    state.inspect.mockResolvedValue(info('A', true));
    const wrapper = await open();
    try {
      await wrapper.get('select').setValue('A');
      await flushPromises();
      expect(wrapper.text()).toContain('没有更新');
      expect(wrapper.get('input').attributes('disabled')).toBeDefined();
      await requiredValue(state.confirm)();
      expect(state.import).not.toHaveBeenCalled();
    } finally {
      wrapper.unmount();
    }
  });
});
