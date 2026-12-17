import type { DefaultTheme } from 'vitepress'

export default [
  { text: '首页', link: '/' },
  { text: 'Admin', link: '/admin/introduction/', activeMatch: '^/admin/' },
  { text: 'ECWMS', link: '/ecwms/introduction/', activeMatch: '^/ecwms/' },
  { component: 'DocumentSwitch' },
] satisfies DefaultTheme.NavItem[]
