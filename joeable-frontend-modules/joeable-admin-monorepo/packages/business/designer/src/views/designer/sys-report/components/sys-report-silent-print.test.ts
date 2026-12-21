import type { SetupContext } from 'vue';

import type { PageLayout } from '../../../../api/designer/sys-report/model';

import { flushPromises, mount } from '@vue/test-utils';

import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { newReport } from '../engine/model';
import { requiredValue } from '../engine/required-value';
import SilentPrint from './sys-report-silent-print.vue';

import '../sys-report-test-locale';

const mocks = vi.hoisted(() => ({
  close: vi.fn(),
  connect: vi.fn(),
  prepare: vi.fn(),
  request: vi.fn(),
}));
vi.mock('../../../../api/designer/sys-report', () => ({
  doPreparePrint: mocks.prepare,
}));
vi.mock('@vben/icons', () => ({ IconifyIcon: { template: '<span />' } }));
vi.mock('../engine/print-agent', async (importOriginal) => ({
  ...(await importOriginal<typeof import('../engine/print-agent')>()),
  PrintAgent: class {
    close = mocks.close;
    connect = mocks.connect;
    request = mocks.request;
  },
}));
vi.mock('antdv-next', async () => {
  const { h, ref } = await import('vue');
  const slot = { template: '<div><slot /><slot name="content" /></div>' };
  return {
    Alert: { props: ['message'], template: '<div>{{ message }}</div>' },
    Button: { template: '<button><slot /></button>' },
    InputNumber: slot,
    Modal: { template: '<div />' },
    Popconfirm: {
      emits: ['confirm'],
      setup(_: unknown, { emit, slots }: SetupContext) {
        const open = ref(false);
        return () =>
          h('div', [
            h(
              'span',
              { onClick: () => (open.value = true) },
              slots.default?.(),
            ),
            ...(open.value
              ? [
                  h('button', { onClick: () => (open.value = false) }, '取消'),
                  h('button', { onClick: () => emit('confirm') }, '确认'),
                ]
              : []),
          ]);
      },
    },
    Popover: slot,
    Select: slot,
  };
});

const clientId = 'c'.repeat(32);
const requestId = 'a'.repeat(32);
const definition = { ...newReport(), sysReportId: 'd'.repeat(32) };
const layout: PageLayout = {
  runId: 'e'.repeat(32),
  pages: [
    {
      sheetId: requiredValue(definition.sheets[0]).sysReportSheetId,
      width: 210,
      height: 297,
      scale: 1,
      items: [],
    },
  ],
};
const pending = { requestId, clientId, runId: 'f'.repeat(32) };
const key = `joeable:print:pending:${definition.sysReportId}`;
const bindingKey = `joeable:print:bindings:${clientId}:${definition.sysReportId}`;
const profile = {
  profileId: 'b'.repeat(32),
  profileHash: '0'.repeat(64),
  name: 'A4',
  printerName: '隔离打印机',
  width: 210,
  height: 297,
};
const bindings = [
  {
    sheetId: requiredValue(definition.sheets[0]).sysReportSheetId,
    profileId: profile.profileId,
    profileHash: profile.profileHash,
    copies: 1,
  },
];
let wrapper: ReturnType<typeof mount>;
function button(text: string) {
  const found = wrapper.findAll('button').find((node) => node.text() === text);
  expect(found, `应显示按钮：${text}`).toBeDefined();
  return requiredValue(found);
}
async function query() {
  await button('查询打印结果').trigger('click');
  await flushPromises();
}
beforeEach(() => {
  vi.resetAllMocks();
  localStorage.clear();
  localStorage.setItem(key, JSON.stringify(pending));
  localStorage.setItem(bindingKey, JSON.stringify(bindings));
  mocks.connect.mockResolvedValue({ protocolVersion: 1, clientId });
  mocks.request.mockImplementation(async (action, payload) => {
    if (action === 'getProfiles') return [profile];
    if (action === 'getJob') return null;
    if (action === 'submitPrint')
      return { requestId: payload.requestId, state: 'SUBMITTED', units: [] };
    throw new Error(`不支持的测试操作：${action}`);
  });
  mocks.prepare.mockImplementation(async (request) => request);
  wrapper = mount(SilentPrint, { props: { definition, layout, busy: false } });
});
afterEach(() => wrapper.unmount());

describe('缺失打印任务的人工恢复', () => {
  it('旧快照查无记录后，取消保留关联，确认只解除当前报表的 pending', async () => {
    const otherKey = 'joeable:print:pending:other-report';
    localStorage.setItem(otherKey, JSON.stringify(pending));
    expect(wrapper.text()).not.toContain('核对后解除旧任务');
    await query();
    expect(mocks.request).toHaveBeenCalledWith('getJob', { requestId });
    expect(
      wrapper.findAll('button').some((node) => node.text() === '继续原任务'),
    ).toBe(false);
    await button('核对后解除旧任务').trigger('click');
    await button('取消').trigger('click');
    expect(JSON.parse(requiredValue(localStorage.getItem(key)))).toEqual(
      pending,
    );
    await button('核对后解除旧任务').trigger('click');
    await button('确认').trigger('click');
    expect(localStorage.getItem(key)).toBeNull();
    expect(JSON.parse(requiredValue(localStorage.getItem(bindingKey)))).toEqual(
      bindings,
    );
    expect(JSON.parse(requiredValue(localStorage.getItem(otherKey)))).toEqual(
      pending,
    );
    expect(wrapper.text()).not.toContain(requestId);
    expect(wrapper.text()).not.toContain('本机未找到原任务');
    expect(mocks.prepare).not.toHaveBeenCalled();
    expect(mocks.request.mock.calls.map(([action]) => action)).toEqual([
      'getJob',
    ]);
    await button('静默打印').trigger('click');
    await flushPromises();
    expect(mocks.prepare).toHaveBeenCalledExactlyOnceWith(
      expect.objectContaining({
        layout,
        bindings,
        requestId: expect.stringMatching(/^[a-f\d]{32}$/),
      }),
    );
    expect(requiredValue(mocks.prepare.mock.calls[0])[0].requestId).not.toBe(
      requestId,
    );
    expect(
      mocks.request.mock.calls.filter(([action]) => action === 'submitPrint'),
    ).toHaveLength(1);
  });

  it('相同快照继续原任务时保留原编号，查询本身不重提', async () => {
    await wrapper.setProps({ layout: { ...layout, runId: pending.runId } });
    await query();
    expect(mocks.prepare).not.toHaveBeenCalled();
    await button('继续原任务').trigger('click');
    await button('确认').trigger('click');
    await flushPromises();
    expect(mocks.prepare).toHaveBeenCalledWith(
      expect.objectContaining({ requestId }),
    );
  });

  it.each([
    'RECEIVED',
    'QUEUED',
    'SUBMITTING',
    'SUBMITTED',
    'FAILED',
    'UNKNOWN',
  ])('任务仍存在（%s）时不开放解除', async (state) => {
    mocks.request.mockResolvedValue({ requestId, state, units: [] });
    await query();
    expect(wrapper.text()).not.toContain('核对后解除旧任务');
    expect(JSON.parse(requiredValue(localStorage.getItem(key)))).toEqual(
      pending,
    );
    expect(mocks.prepare).not.toHaveBeenCalled();
  });

  it.each(['连接失败', '查询失败', '客户端不一致'])(
    '%s 时撤销上次查无记录的恢复入口并保留关联',
    async (failure) => {
      await query();
      expect(wrapper.text()).toContain('核对后解除旧任务');
      if (failure === '连接失败')
        mocks.connect.mockRejectedValue(new Error(failure));
      else if (failure === '查询失败')
        mocks.request.mockRejectedValue(new Error(failure));
      else mocks.connect.mockResolvedValue({ clientId: '1'.repeat(32) });
      await query();
      expect(wrapper.text()).not.toContain('核对后解除旧任务');
      expect(JSON.parse(requiredValue(localStorage.getItem(key)))).toEqual(
        pending,
      );
      expect(mocks.prepare).not.toHaveBeenCalled();
      expect(
        mocks.request.mock.calls.filter(([action]) => action === 'getJob'),
      ).toHaveLength(failure === '查询失败' ? 2 : 1);
    },
  );
});
