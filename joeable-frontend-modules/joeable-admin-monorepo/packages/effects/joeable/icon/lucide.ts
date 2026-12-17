import type { IconifyJSON } from '@iconify/vue/offline';

import icons from '@iconify/json/json/lucide.json';
import { addCollection } from '@iconify/vue/offline';

export { addCollection, addIcon, Icon } from '@iconify/vue/offline';

// 选择器和应用的动态渲染共用离线存储，别名仅作查找和回显。
export const lucide: IconifyJSON = icons;
addCollection(lucide);

export const lucideIcons = Object.keys(lucide.icons).map(
  (name) => `lucide:${name}`,
);
const canonical = new Map(lucideIcons.map((code) => [code, code]));
for (const [alias, { parent }] of Object.entries(lucide.aliases ?? {})) {
  canonical.set(`lucide:${alias}`, `lucide:${parent}`);
}

export function resolveLucideIcon(value: unknown) {
  return typeof value === 'string' ? canonical.get(value) : undefined;
}

const keywords = {
  仓库: 'warehouse',
  库存: 'warehouse boxes package',
  商品: 'package box shopping-bag',
  物流: 'truck shipping container',
  订单: 'clipboard-list receipt shopping-cart',
  入库: 'package-plus import',
  出库: 'package-minus export',
  首页: 'house home',
  工作台: 'panels-top-left layout-dashboard',
  用户: 'user contact',
  人员: 'user contact',
  组织: 'network building',
  角色: 'shield-check users',
  权限: 'shield key lock',
  安全: 'shield lock',
  菜单: 'menu panel-left',
  资源: 'panels layout folder',
  字典: 'book library',
  文件: 'file folder',
  日志: 'logs scroll-text history',
  登录: 'log-in',
  退出: 'log-out',
  上传: 'upload',
  下载: 'download',
  搜索: 'search',
  新增: 'plus',
  编辑: 'pencil pen',
  删除: 'trash',
  保存: 'save',
  设置: 'settings cog',
  刷新: 'refresh rotate-cw',
  消息: 'message bell mail',
  时间: 'clock calendar',
  报表: 'chart',
};

export function searchLucideIcons(input: string) {
  const keyword = input
    .trim()
    .toLowerCase()
    .replace(/^lucide:/, '');
  if (!keyword) return lucideIcons;
  const terms = [
    keyword,
    ...Object.entries(keywords)
      .filter(([word]) => word.includes(keyword))
      .flatMap(([, names]) => names.split(' ')),
  ];
  const matches = new Set<string>();
  for (const [code, primary] of canonical) {
    if (terms.some((term) => code.slice(7).includes(term)))
      matches.add(primary);
  }
  return [...matches];
}
