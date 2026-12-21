import { createApp, nextTick } from 'vue';

import { assert, expect, it, vi } from 'vitest';

import { saveVehicle } from '../src/api/basedata/vehicle';
import SecureNumber from '../src/views/basedata/customer/components/customer-secure-number.vue';

const post = vi.hoisted(() => vi.fn());
vi.mock('@joeable/core/api/request', () => ({ requestClient: { post } }));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
vi.mock('antdv-next', () => ({ Button: 'button', Input: 'input' }));

it('车辆编辑保留重量零值、单位前导零和初始版本号', async () => {
  const data = {
    vehicleNo: 'A-001',
    vehicleType: 'GENERAL',
    vehicleWeight: '0',
    weightUnit: '001',
    vehicleId: 'vehicle',
    version: 0,
  };
  await saveVehicle(data);
  expect(post).toHaveBeenCalledWith(
    '/basedata/vehicle/update-by-id',
    data,
    undefined,
  );
});

function mountNumber(reveal?: () => Promise<string>) {
  const root = document.createElement('div');
  const update = vi.fn();
  const app = createApp(SecureNumber, {
    value: '****6789',
    existing: true,
    maxlength: 50,
    reveal,
    'onUpdate:value': update,
  });
  app.mount(root);
  return { app, root, update };
}

it('无查看权限时司机证件号不可编辑', () => {
  const { app, root } = mountNumber();
  try {
    const input = root.querySelector('input');
    assert.isNotNull(input);
    expect(input.disabled).toBe(true);
    expect(input.value).toBe('****6789');
    expect(root.querySelector('button')).toBeNull();
  } finally {
    app.unmount();
  }
});

it('授权展示与隐藏完整证件号不会修改表单或重复加载', async () => {
  const reveal = vi.fn().mockResolvedValue('000123456789');
  const { app, root, update } = mountNumber(reveal);
  try {
    const button = root.querySelector('button');
    const input = root.querySelector('input');
    assert.isNotNull(button);
    assert.isNotNull(input);
    expect(reveal).not.toHaveBeenCalled();
    button.click();
    button.click();
    await vi.waitFor(() => expect(input.value).toBe('000123456789'));
    expect(input.disabled).toBe(false);
    button.click();
    await nextTick();
    expect(reveal).toHaveBeenCalledOnce();
    expect(input.value).toBe('****6789');
    expect(input.disabled).toBe(true);
    expect(update).not.toHaveBeenCalled();
  } finally {
    app.unmount();
  }
});
