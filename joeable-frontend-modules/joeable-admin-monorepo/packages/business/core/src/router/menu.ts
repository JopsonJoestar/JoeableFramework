import type {
  ComponentRecordType,
  RouteRecordStringComponent,
} from '@vben/types';

import type { SysResMenu } from '../api/system/login/model';

import { resolveAppIcon } from '../adapter/icons';
import { ResourceType } from '../api/system/login/model';

export function toMenuRoutes(
  menus: SysResMenu[],
  pages: ComponentRecordType,
  reserved: Set<string>,
) {
  const names = new Set(reserved);
  const paths = new Set([
    '/',
    '/dashboard',
    '/dashboard/workspace',
    '/designer/report-preview',
    '/system/profile',
  ]);

  function build(nodes: SysResMenu[], parent: string) {
    const routes: RouteRecordStringComponent[] = [];
    for (const node of nodes) {
      const folder = node.sysResType === ResourceType.FOLDER;
      const name =
        node.routeName || (folder ? `SysResFolder${node.sysResId}` : null);
      const raw = node.routePath || (folder ? `/_menu/${node.sysResId}` : null);
      if (!name || !raw || names.has(name)) continue;

      const path = raw.startsWith('/') ? raw : `${parent}/${raw}`;
      if (
        !/^\/[\w-]+(?:\/[\w-]+)*$/.test(path) ||
        /^\/(?:auth|ops)(?:\/|$)/i.test(path) ||
        paths.has(path.toLowerCase())
      ) {
        continue;
      }

      const component = node.component;
      if (
        !folder &&
        (!component || !Object.hasOwn(pages, `../views${component}.vue`))
      ) {
        continue;
      }
      names.add(name);
      paths.add(path.toLowerCase());
      const meta = {
        hideInMenu: node.routeMeta?.hideInMenu === true,
        icon: resolveAppIcon(node.routeMeta?.icon),
        keepAlive: node.routeMeta?.keepAlive === true,
        title: node.sysResName,
      };

      if (folder) {
        const children = build(node.children, path);
        if (children[0]) {
          routes.push({
            children,
            component: '',
            meta,
            name,
            path,
            redirect: children[0].path,
          });
        }
      } else if (component) {
        routes.push({ component, meta, name, path });
      }
    }
    return routes;
  }

  return build(menus, '');
}
