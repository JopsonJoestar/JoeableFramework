import { flushPromises, mount } from '@vue/test-utils';

import { beforeEach, describe, expect, it, vi } from 'vitest';

import { requiredValue } from './engine/required-value';
import Manage from './index.vue';

import './sys-report-test-locale';

const state = vi.hoisted(() => ({
  forms: [] as Array<{
    validate: ReturnType<typeof vi.fn>;
    getValues: ReturnType<typeof vi.fn>;
    setValues: ReturnType<typeof vi.fn>;
    resetForm: ReturnType<typeof vi.fn>;
  }>,
  modals: [] as Array<{
    onConfirm?: () => Promise<void>;
    onOpenChange?: (open: boolean) => void;
  }>,
  inspect: vi.fn(),
  import: vi.fn(),
  query: vi.fn(),
}));
vi.mock('@joeable/core/hooks/use-table-actions', () => ({
  useTableActions: () => ({
    actionWidth: { value: 210 },
    maxVisible: { value: 2 },
  }),
}));
vi.mock('@vben/stores', async (original) => ({
  ...(await original<typeof import('@vben/stores')>()),
  useUserStore: () => ({ userInfo: { userId: 'tester' } }),
}));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({ hasPermission: () => true }),
}));
vi.mock('@vben/utils', async (original) => ({
  ...(await original<typeof import('@vben/utils')>()),
  downloadFileFromBlob: vi.fn(),
}));
vi.mock('@vben/icons', async (original) => ({
  ...(await original<typeof import('@vben/icons')>()),
  IconifyIcon: { template: '<i />' },
}));
vi.mock('@joeable/ui', () => ({
  JoeTableAction: { template: '<div />' },
}));
vi.mock('antdv-next', () => ({
  Button: { template: '<button><slot /></button>' },
  Tag: { template: '<span />' },
  message: { success: vi.fn(), error: vi.fn() },
}));
vi.mock('@vben/common-ui', async (original) => ({
  ...(await original<typeof import('@vben/common-ui')>()),
  Page: { template: '<div><slot /></div>' },
  useVbenModal: (options: (typeof state.modals)[number]) => {
    state.modals.push(options);
    return [
      { template: '<div><slot /></div>' },
      {
        open: vi.fn(),
        close: async () => options.onOpenChange?.(false),
        lock: vi.fn(),
        unlock: vi.fn(),
      },
    ];
  },
}));
vi.mock('@joeable/core/adapter/vxe-table', () => ({
  useVbenVxeGrid: () => [{ template: '<div />' }, { query: state.query }],
}));
vi.mock('@joeable/core/adapter/form', async (original) => ({
  ...(await original<typeof import('@joeable/core/adapter/form')>()),
  useVbenForm: () => {
    const api = {
      validate: vi.fn(async () => ({ valid: true })),
      getValues: vi.fn(async () => ({
        reportCode: 'imported',
        reportName: '导入模板',
      })),
      setValues: vi.fn(),
      resetForm: vi.fn(),
    };
    state.forms.push(api);
    return [{ template: '<form><slot name="file" /></form>' }, api];
  },
}));
vi.mock('../../../api/designer/sys-report', () => ({
  doInspectPackage: state.inspect,
  doImportPackage: state.import,
  doCopy: vi.fn(),
  doDelete: vi.fn(),
  doGetById: vi.fn(),
  doImage: vi.fn(),
  doPage: vi.fn(),
  doSave: vi.fn(),
  doSetState: vi.fn(),
  doExportPackage: vi.fn(),
}));
vi.mock('./components/sys-report-standard-template-import.vue', () => ({
  default: { template: '<div />' },
}));
vi.mock('./components/sys-report-editor.vue', () => ({
  default: { template: '<div />' },
}));
vi.mock('./components/sys-report-preview.vue', () => ({
  default: { template: '<div />' },
}));

beforeEach(() => {
  vi.clearAllMocks();
  state.forms.length = 0;
  state.modals.length = 0;
  state.inspect.mockResolvedValue({
    reportCode: 'demo',
    reportName: '模板',
    sheetCount: 1,
    datasetCount: 0,
    imageCount: 0,
    missingDependencies: [],
  });
  state.import.mockResolvedValue({ reportCode: 'imported' });
});
async function select(wrapper: ReturnType<typeof mount>, file: File) {
  const input = wrapper.get('input[type=file]');
  Object.defineProperty(input.element, 'files', {
    value: [file],
    configurable: true,
  });
  await input.trigger('change');
}
describe('模板包交互隔离', () => {
  it('确认期间先锁定，重复提交只创建一次', async () => {
    const wrapper = mount(Manage);
    try {
      await select(wrapper, new File(['zip'], 'template.zip'));
      await flushPromises();
      let release: (value: { valid: boolean }) => void = () => {};
      requiredValue(state.forms[1]).validate.mockImplementation(
        () =>
          new Promise((resolve) => {
            release = resolve;
          }),
      );
      const first = requiredValue(requiredValue(state.modals[1]).onConfirm)();
      const second = requiredValue(requiredValue(state.modals[1]).onConfirm)();
      expect(requiredValue(state.forms[1]).validate).toHaveBeenCalledTimes(1);
      release({ valid: true });
      await Promise.all([first, second]);
      expect(state.import).toHaveBeenCalledTimes(1);
    } finally {
      wrapper.unmount();
    }
  });
  it('关闭后到达的预检不回填，也不能发起导入', async () => {
    const wrapper = mount(Manage);
    let resolve: (value: unknown) => void = () => {};
    state.inspect.mockImplementation(
      () =>
        new Promise((done) => {
          resolve = done;
        }),
    );
    try {
      await select(wrapper, new File(['zip'], 'template.zip'));
      Object.defineProperty(wrapper.get('input[type=file]').element, 'value', {
        value: 'template.zip',
        writable: true,
      });
      requiredValue(requiredValue(state.modals[1]).onOpenChange)(false);
      expect(
        (wrapper.get('input[type=file]').element as HTMLInputElement).value,
      ).toBe('');
      resolve({
        reportCode: 'late',
        reportName: '迟到',
        missingDependencies: [],
      });
      await flushPromises();
      expect(requiredValue(state.forms[1]).setValues).not.toHaveBeenCalled();
      await requiredValue(requiredValue(state.modals[1]).onConfirm)();
      expect(state.import).not.toHaveBeenCalled();
    } finally {
      wrapper.unmount();
    }
  });
  it('包大小超限时不发送请求', async () => {
    const wrapper = mount(Manage);
    const file = new File(['zip'], 'large.zip');
    Object.defineProperty(file, 'size', { value: 31 * 1024 * 1024 });
    try {
      await select(wrapper, file);
      expect(state.inspect).not.toHaveBeenCalled();
      expect(wrapper.text()).toContain('30MB');
    } finally {
      wrapper.unmount();
    }
  });
});
