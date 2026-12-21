import { flushPromises, mount } from '@vue/test-utils';

import { afterEach, describe, expect, it, vi } from 'vitest';

import { doFormatPreview } from '../../../../api/designer/sys-report';
import { requiredValue } from '../engine/required-value';
import FormatEditor from './sys-report-format-editor.vue';

import '../sys-report-test-locale';

vi.mock('../../../../api/designer/sys-report', () => ({
  doFormatPreview: vi.fn(),
}));
vi.mock('../../../../api/designer/sys-report/sys-report-error', () => ({
  extractRequestErrorMessage: (e: Error) => e.message,
}));
vi.mock('antdv-next', () => ({
  Modal: {
    props: ['open', 'okButtonProps'],
    emits: ['ok', 'cancel'],
    template:
      '<div v-if="open"><slot/><button :disabled="okButtonProps.disabled" @click="$emit(\'ok\')">应用</button><button @click="$emit(\'cancel\')">取消</button></div>',
  },
  Input: {
    props: ['value'],
    emits: ['update:value'],
    template:
      '<input :value="value" @input="$emit(\'update:value\', $event.target.value)" />',
  },
  Select: { template: '<select />' },
  Alert: { props: ['message'], template: '<p role="alert">{{message}}</p>' },
}));
afterEach(() => {
  vi.useRealTimers();
  vi.resetAllMocks();
});
const props = {
  open: true,
  format: '0.00',
  sampleValue: '9007199254740993.125',
  sampleType: 'NUMBER' as const,
};

describe('格式设置示例', () => {
  it('以字符串提交高精度原值，应用与取消保持明确', async () => {
    vi.useFakeTimers();
    vi.mocked(doFormatPreview).mockResolvedValue('9007199254740993.12');
    const wrapper = mount(FormatEditor, { props: { ...props, open: false } });
    try {
      await wrapper.setProps({ open: true });
      await vi.advanceTimersByTimeAsync(300);
      expect(doFormatPreview).toHaveBeenCalledTimes(1);
      expect(doFormatPreview).toHaveBeenCalledWith({
        format: '0.00',
        sampleValue: props.sampleValue,
        sampleType: 'NUMBER',
      });
      expect(wrapper.get('output').text()).toBe('9007199254740993.12');
      await wrapper.get('button').trigger('click');
      await flushPromises();
      expect(wrapper.emitted('apply')).toEqual([['0.00']]);
      await requiredValue(wrapper.findAll('button')[1]).trigger('click');
      expect(wrapper.emitted('close')).toEqual([[]]);
    } finally {
      wrapper.unmount();
    }
  });
  it('后发结果优先，关闭后不能用旧请求应用到新选区', async () => {
    vi.useFakeTimers();
    let first!: (v: string) => void;
    vi.mocked(doFormatPreview)
      .mockImplementationOnce(
        () =>
          new Promise((resolve) => {
            first = resolve;
          }),
      )
      .mockResolvedValue('新结果');
    const wrapper = mount(FormatEditor, { props });
    try {
      await wrapper.get('input[aria-label="格式代码"]').setValue('0.000');
      await vi.advanceTimersByTimeAsync(250);
      expect(wrapper.get('output').text()).toBe('新结果');
      first('旧结果');
      await flushPromises();
      expect(wrapper.get('output').text()).toBe('新结果');
      await wrapper.setProps({ open: false });
      expect(wrapper.emitted('apply')).toBeUndefined();
    } finally {
      wrapper.unmount();
    }
  });
  it('无效格式显示实际原因并禁止应用，取消不修改草稿', async () => {
    vi.mocked(doFormatPreview).mockRejectedValue(
      new Error('单元格格式与数据不匹配'),
    );
    const wrapper = mount(FormatEditor, { props });
    try {
      await flushPromises();
      expect(wrapper.get('[role="alert"]').text()).toBe(
        '单元格格式与数据不匹配',
      );
      expect(wrapper.get('button').attributes('disabled')).toBeDefined();
      await requiredValue(wrapper.findAll('button')[1]).trigger('click');
      expect(wrapper.emitted('apply')).toBeUndefined();
    } finally {
      wrapper.unmount();
    }
  });
});
