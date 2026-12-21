import { expect, it } from 'vitest';

import { application } from '../src/application';

async function messageParameters(locale: string) {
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

  const prefix = `./locales/langs/${locale}/`;
  for (const [file, load] of Object.entries(application.locales)) {
    if (!file.startsWith(prefix)) continue;
    const name = file.slice(prefix.length, -'.json'.length);
    const bundle = (await load()) as { default: unknown };
    visit(name, bundle.default);
  }
  expect(Object.keys(result)).toEqual(
    expect.arrayContaining([
      'account.login.username',
      'common.action.add',
      'admin.sysUser.title',
      'designer.title',
      application.login.formTitle,
    ]),
  );
  return result;
}

it('中英文的翻译键和每条文案的插值参数一致', async () => {
  expect(await messageParameters('en-US')).toEqual(
    await messageParameters('zh-CN'),
  );
});
