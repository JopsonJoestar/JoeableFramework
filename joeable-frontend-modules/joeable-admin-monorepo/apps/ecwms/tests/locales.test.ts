import { expect, it } from 'vitest';

const bundles = import.meta.glob('../src/locales/langs/*/*.json', {
  eager: true,
  import: 'default',
});

function messageParameters(locale: string) {
  const result: Record<string, string[]> = {};
  function visit(path: string, value: unknown) {
    if (typeof value === 'string') {
      result[path] = (value.match(/\{\w+\}/g) ?? []).toSorted();
      return;
    }
    if (!value || typeof value !== 'object' || Array.isArray(value)) {
      throw new Error(`无效的语言资源 ${locale}/${path}`);
    }
    for (const [key, child] of Object.entries(value)) {
      visit(`${path}.${key}`, child);
    }
  }

  for (const name of ['common', 'admin', 'ecwms']) {
    visit(name, bundles[`../src/locales/langs/${locale}/${name}.json`]);
  }
  return result;
}

it('中英文的翻译键和每条文案的插值参数一致', () => {
  expect(messageParameters('en-US')).toEqual(messageParameters('zh-CN'));
});
