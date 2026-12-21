import type { StandardImportRow } from '../src/api/basedata/shared/standard-data/model';

import { createApp, h, nextTick } from 'vue';

import { afterEach, assert, describe, expect, it, vi } from 'vitest';

import { countryApi } from '../src/api/basedata/country';
import { convertUnit, unitApi } from '../src/api/basedata/unit';
import { basedata } from '../src/application';
import { refreshBaseOptions, UnitSelect } from '../src/components/basedata';
import {
  disposition,
  importStatuses,
  selectWithBases,
} from '../src/views/basedata/shared/standard-data/standard-data-import-selection';

const { get, post } = vi.hoisted(() => ({ get: vi.fn(), post: vi.fn() }));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({ hasPermission: () => true }),
}));
vi.mock('@joeable/core/api/request', () => ({ requestClient: { get, post } }));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
vi.mock('antdv-next', () => ({
  Select: (props: {
    onChange: (value: string) => void;
    onOpenChange: (value: boolean) => void;
    onPopupScroll: (event: Event) => void;
    options: { value: string; label: string; disabled: boolean }[];
  }) =>
    h('div', [
      h('button', { id: 'open', onClick: () => props.onOpenChange(true) }),
      h('button', { id: 'more', onClick: props.onPopupScroll }),
      ...props.options.map((item) =>
        h(
          'button',
          {
            disabled: item.disabled,
            onClick: () => props.onChange(item.value),
          },
          item.label,
        ),
      ),
    ]),
}));

function mountUnitSelect(value: string) {
  const selected = vi.fn();
  const host = document.createElement('div');
  const app = createApp({
    render: () =>
      h(UnitSelect, {
        value,
        unitType: 'W',
        'onUpdate:value': selected,
      }),
  });
  app.mount(host);
  return { app, host, selected };
}

describe('开仓资料', () => {
  afterEach(() => {
    vi.clearAllMocks();
  });
  it('同级九个业务菜单与文件管理，标准资料不提供删除', () => {
    const menus = basedata.children[0].children;
    expect(menus.map((menu) => menu.routeName)).toEqual([
      'Unit',
      'Country',
      'Currency',
      'Customer',
      'Vehicle',
      'Warehouse',
      'Pack',
      'Sku',
      'ExtFieldConfig',
      'SysFile',
    ]);
    const permissions = menus.flatMap((menu) => [
      menu.permission,
      ...menu.children.map((action) => action.permission),
    ]);
    expect(new Set(permissions).size).toBe(permissions.length);
    expect(permissions).not.toContain('Ecwms:BaseData:Unit:DeleteById');
    const warehouse = menus.find((menu) => menu.routeName === 'Warehouse');
    assert.isDefined(warehouse);
    expect(warehouse.children).toContainEqual(
      expect.objectContaining({
        sysResType: 'BUTTON',
        permission: 'Ecwms:BaseData:WareBin:Page',
      }),
    );
    expect(
      warehouse.children.filter(({ permission }) =>
        /:Ware(Bin|Zone):/.test(permission),
      ),
    ).toHaveLength(17);
    expect(permissions).toContain('Ecwms:BaseData:WareBin:BatchUpdate');
    for (const name of ['Unit', 'Country', 'Currency']) {
      expect(permissions).toContain(`Ecwms:BaseData:${name}:ImportPreview`);
      expect(permissions).toContain(`Ecwms:BaseData:${name}:Import`);
    }
  });
  it('内置导入只提交勾选代码、预览版本和覆盖标志', async () => {
    const signal = new AbortController().signal;
    await countryApi.preview(signal);
    expect(get).toHaveBeenCalledWith('/basedata/country/import-preview', {
      signal,
    });
    const data = {
      codes: ['001', '035'],
      previewVersion: 'a'.repeat(64),
      overwrite: false,
    };
    await unitApi.importSelected(data);
    expect(post).toHaveBeenCalledWith('/basedata/unit/import', data);
  });
  it('缺失基准随所选单位联动，手工选择的基准不随从属项移除', () => {
    const kilo: StandardImportRow = {
      code: '035',
      common: true,
      standard: { unitCode: '035' },
      current: {},
      changes: [],
      referenced: false,
      invalidBase: false,
    };
    const gram = {
      ...kilo,
      code: '036',
      standard: { unitCode: '036', baseUnitCode: '035' },
    };
    const rows = [kilo, gram];
    const chosen = new Set(['036']);
    expect([...selectWithBases(rows, chosen).codes]).toEqual(['036', '035']);
    expect(selectWithBases(rows, chosen).required.has('035')).toBe(true);
    chosen.delete('036');
    expect(selectWithBases(rows, chosen).codes.size).toBe(0);
    chosen.add('035');
    expect([...selectWithBases(rows, chosen).codes]).toEqual(['035']);
    const existing = {
      ...kilo,
      current: { unitCode: '035' },
      changes: ['unitName'],
    };
    expect(selectWithBases([existing, gram], new Set(['036'])).codes.size).toBe(
      1,
    );
    expect(disposition(kilo, false)).toBe('created');
    expect(disposition(existing, false)).toBe('skipped');
    expect(disposition(existing, true)).toBe('updated');
    expect(disposition({ ...existing, changes: [] }, true)).toBe('skipped');
    expect(disposition({ ...existing, referenced: true }, true)).toBe(
      'restricted',
    );
    expect(disposition({ ...gram, invalidBase: true }, true)).toBe(
      'restricted',
    );
    expect(importStatuses).toEqual({
      created: 'CREATE',
      updated: 'UPDATE',
      skipped: 'SKIP',
      restricted: 'RESTRICTED',
    });
  });
  it('请求保留三位代码、零版本和显式停用', async () => {
    await convertUnit('036', '035', '2500');
    expect(post).toHaveBeenCalledWith('/basedata/unit/convert', {
      sourceCode: '036',
      targetCode: '035',
      quantity: '2500',
    });
    await countryApi.enabled(
      { countryId: 'country', version: 0, enabled: true },
      false,
    );
    expect(post).toHaveBeenLastCalledWith('/basedata/country/enabled', {
      countryId: 'country',
      version: 0,
      enabled: false,
    });
    await unitApi.page(
      { page: 2, pageSize: 20, period: ['2026-01-01', '2026-01-31'] },
      new AbortController().signal,
    );
    expect(get.mock.calls[0][1].params).toMatchObject({
      page: 2,
      createdFrom: '2026-01-01T00:00:00',
      createdTo: '2026-01-31T23:59:59.999',
    });
  });
  it('导入后只刷新对应选择器，保留已选代码并显示新名称', async () => {
    get
      .mockResolvedValueOnce({
        items: [{ value: '035', label: '原名称', enabled: true }],
      })
      .mockResolvedValueOnce({
        items: [{ value: '035', label: '千克', enabled: true }],
      });
    const { app, host, selected } = mountUnitSelect('035');
    try {
      await vi.waitFor(() => expect(host.textContent).toContain('原名称'));
      refreshBaseOptions('country');
      await nextTick();
      expect(get).toHaveBeenCalledTimes(1);
      refreshBaseOptions('unit');
      await vi.waitFor(() => expect(host.textContent).toContain('千克'));
      expect(get.mock.calls[1][1].params.value).toBe('035');
      expect(selected).not.toHaveBeenCalled();
    } finally {
      app.unmount();
    }
  });
  it('已选停用值独立回显，向下滚动取下一页并返回字符串代码', async () => {
    get
      .mockResolvedValueOnce({
        items: [{ value: '000', label: '旧单位', enabled: false }],
        total: 1,
      })
      .mockResolvedValueOnce({
        items: [{ value: '035', label: '千克', enabled: true }],
        total: 2,
      })
      .mockResolvedValueOnce({
        items: [{ value: '036', label: '克', enabled: true }],
        total: 2,
      });
    const { app, host, selected } = mountUnitSelect('000');
    try {
      await nextTick();
      await nextTick();
      const disabled = host.querySelector('button:disabled');
      assert.isNotNull(disabled);
      expect(disabled.textContent).toContain('旧单位');
      expect(get.mock.calls[0][1].params).toMatchObject({
        value: '000',
        unitType: 'W',
      });
      for (const id of ['#open', '#more']) {
        const button = host.querySelector<HTMLButtonElement>(id);
        assert.isNotNull(button);
        button.click();
        await nextTick();
        await nextTick();
      }
      expect(get.mock.calls[2][1].params.page).toBe(2);
      const last = host.querySelector<HTMLButtonElement>('button:last-child');
      assert.isNotNull(last);
      last.click();
      expect(selected).toHaveBeenCalledWith('036');
    } finally {
      app.unmount();
    }
  });
});
