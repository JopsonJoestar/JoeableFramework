import type { SysResTreeOption } from '../api/rights/sys-res/model';

import { computed, shallowRef } from 'vue';

import { $t, $te } from '@vben/locales';

import { getSysResTreeOptions } from '../api/rights/sys-role-auth';

export function useSysResTrees() {
  const trees = shallowRef<SysResTreeOption[]>([]);
  const treeOptions = computed(() =>
    trees.value.map(({ code, label, website }) => {
      const key = `admin.sysRes.tree.${code}`;
      return { label: $te(key) ? $t(key) : label, value: code, website };
    }),
  );
  const defaultTreeOption = computed(
    () =>
      treeOptions.value.find((option) => option.website) ??
      treeOptions.value[0],
  );

  async function loadTreeOptions() {
    trees.value = await getSysResTreeOptions();
  }

  return { treeOptions, defaultTreeOption, loadTreeOptions };
}
