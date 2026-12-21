import {
  addCollection,
  addIcon,
  lucide,
  lucideIcons,
  resolveLucideIcon,
} from '@joeable/ui/icon';

export { Icon } from '@joeable/ui/icon';

// Vben 内置组件仍使用这些名称，应用只为已知编码注册本地替代图标。
const legacy = new Map([
  ['ant-design:upload-outlined', 'upload'],
  ['carbon:workspace', 'panels-top-left'],
  ['ep:expand', 'panel-left-open'],
  ['ep:fold', 'panel-left-close'],
  ['fluent-mdl2:world-clock', 'globe'],
  ['mdi:home-outline', 'house'],
  ['mdi:keyboard-esc', 'keyboard'],
]);
const names = new Set([
  ...lucideIcons,
  ...Object.keys(lucide.aliases ?? {}).map((name) => `lucide:${name}`),
]);

function registerIcon(...[name, icon]: Parameters<typeof addIcon>) {
  addIcon(name, icon);
  names.add(name);
}

function registerCollection(
  ...[data, prefix]: Parameters<typeof addCollection>
) {
  addCollection(data, prefix);
  let base = `${data.prefix}:`;
  if (typeof prefix === 'string') base = prefix;
  if (prefix === false) base = '';
  for (const name of [
    ...Object.keys(data.icons),
    ...Object.keys(data.aliases ?? {}),
  ]) {
    names.add(base + name);
  }
}

export { registerCollection as addCollection, registerIcon as addIcon };

export function listIcons(provider = '', prefix = '') {
  if (provider) return [];
  return [...names].filter((name) => !prefix || name.startsWith(`${prefix}:`));
}

for (const [old, name] of legacy) {
  const icon = lucide.icons[name];
  if (icon)
    registerIcon(old, { width: lucide.width, height: lucide.height, ...icon });
}

export function resolveAppIcon(value: unknown) {
  if (typeof value !== 'string') return undefined;
  // 已有 Lucide 别名本身可以离线渲染，保留原编码以免增量导入产生差异。
  if (resolveLucideIcon(value)) return value;
  const name = legacy.get(value);
  return name ? resolveLucideIcon(`lucide:${name}`) : undefined;
}
