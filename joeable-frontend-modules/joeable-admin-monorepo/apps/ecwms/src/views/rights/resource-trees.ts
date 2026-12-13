import { $t, $te } from '@vben/locales';

import { getTreeOptions } from '#/api/rights/sys-role-auth';

export async function loadResourceTrees() {
  const trees = await getTreeOptions();
  return trees.map(({ code, label, website }) => {
    const key = `resource.${code}`;
    return { label: $te(key) ? $t(key) : label, value: code, website };
  });
}
