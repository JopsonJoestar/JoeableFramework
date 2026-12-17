import { createApp, h, nextTick, ref, shallowRef } from 'vue';

import { JoeCardList } from '@joeable/ui';
import { afterEach, describe, expect, it, vi } from 'vitest';

const records = [
  { id: 0, name: '组织类型' },
  { id: '01', name: '运输方式' },
];
type Row = (typeof records)[number];

describe('卡片列表 JoeCardList', () => {
  const container = document.createElement('div');
  let app: ReturnType<typeof createApp>;

  afterEach(() => {
    app.unmount();
    container.remove();
  });

  function mountList(onEdit?: (row: Row) => void) {
    const selected = ref<Row['id']>(0);
    const items = shallowRef(records);
    const busy = ref(false);
    const disabled = ref(false);
    const update = vi.fn();
    app = createApp({
      render() {
        return h(
          JoeCardList<Row, Row['id']>,
          {
            items: items.value,
            modelValue: selected.value,
            itemKey: (row: Row) => row.id,
            loading: busy.value,
            disabled: disabled.value,
            'onUpdate:modelValue': update,
          },
          {
            header: () => '字典列表',
            filters: () => '筛选',
            item: ({ item, selected }: { item: Row; selected: boolean }) =>
              selected ? `已选 ${item.name}` : item.name,
            'item-actions': onEdit
              ? ({ item, selected }: { item: Row; selected: boolean }) =>
                  h(
                    'button',
                    { onClick: () => onEdit(item) },
                    selected ? '修改当前字典' : '修改',
                  )
              : undefined,
            empty: () => '没有匹配项',
            footer: () => '分页',
          },
        );
      },
    });
    document.body.append(container);
    app.mount(container);
    return { busy, disabled, items, selected, update };
  }

  it('受控选择保留编码类型，已选卡片不会重复触发更新', async () => {
    const { selected, update } = mountList();
    const [first, second] = container.querySelectorAll('button');
    expect(container.querySelectorAll('button[aria-pressed]')).toHaveLength(2);
    expect(first?.getAttribute('aria-pressed')).toBe('true');
    expect(first?.textContent).toBe('已选 组织类型');
    first?.click();
    second?.click();
    expect(update).toHaveBeenCalledExactlyOnceWith('01');
    expect(second?.getAttribute('aria-pressed')).toBe('false');
    selected.value = '01';
    await nextTick();
    expect(second?.getAttribute('aria-pressed')).toBe('true');
    second?.click();
    first?.click();
    expect(update).toHaveBeenCalledTimes(2);
    expect(update).toHaveBeenLastCalledWith(0);
  });

  it('操作栏与选择按钮独立，操作目标和选中状态跟随对应卡片', async () => {
    const edit = vi.fn();
    const { selected, update, busy, disabled } = mountList(edit);
    const [, second] = container.querySelectorAll<HTMLButtonElement>(
      'button[aria-pressed]',
    );
    const [currentButton, editButton] =
      container.querySelectorAll<HTMLButtonElement>('fieldset button');
    expect(container.querySelector('button button')).toBeNull();
    expect(currentButton?.textContent).toBe('修改当前字典');
    expect(editButton?.textContent).toBe('修改');
    editButton?.click();
    expect(edit).toHaveBeenCalledExactlyOnceWith(records[1]);
    expect(update).not.toHaveBeenCalled();
    second?.click();
    expect(update).toHaveBeenCalledExactlyOnceWith('01');
    selected.value = '01';
    await nextTick();
    expect(editButton?.textContent).toBe('修改当前字典');
    for (const state of [busy, disabled]) {
      state.value = true;
      await nextTick();
      expect(editButton?.closest('[inert]')).toBeTruthy();
      state.value = false;
      await nextTick();
      expect(editButton?.closest('[inert]')).toBeNull();
    }
  });

  it('翻页替换列表时保留头部和分页，按新一页数据渲染选择', async () => {
    const { items, selected, update } = mountList();
    items.value = [{ id: 'next', name: '资源类型' }];
    selected.value = 'next';
    await nextTick();
    expect(container.textContent).toContain('字典列表筛选已选 资源类型分页');
    expect(container.textContent).not.toContain('运输方式');
    expect(update).not.toHaveBeenCalled();
  });

  it('加载和禁用时保留内容并阻止选择，空列表仍显示操作插槽', async () => {
    const { busy, disabled, items, update } = mountList();
    const button = container.querySelector<HTMLButtonElement>(
      'button[aria-pressed="false"]',
    );
    disabled.value = true;
    await nextTick();
    expect(button?.disabled).toBe(true);
    button?.click();
    disabled.value = false;
    busy.value = true;
    await nextTick();
    expect(button?.disabled).toBe(true);
    expect(button?.textContent).toBe('运输方式');
    expect(container.querySelector('[aria-busy="true"]')).not.toBeNull();
    button?.click();
    expect(update).not.toHaveBeenCalled();
    items.value = [];
    await nextTick();
    expect(container.textContent).not.toContain('没有匹配项');
    busy.value = false;
    await nextTick();
    expect(container.querySelector('button')).toBeNull();
    for (const text of ['字典列表', '筛选', '没有匹配项', '分页']) {
      expect(container.textContent).toContain(text);
    }
  });
});
