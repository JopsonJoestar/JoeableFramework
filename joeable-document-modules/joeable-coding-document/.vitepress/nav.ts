import type { DefaultTheme } from 'vitepress'

export default [
  { text: '首页', link: '/' },
  {
    text: '开始使用',
    link: '/framework/introduction/',
    activeMatch: '^/framework/(introduction|architecture|getting-started)/',
  },
  { text: '后端框架', link: '/framework/backend/core/', activeMatch: '^/framework/backend/' },
  { text: '前端框架', link: '/framework/frontend/architecture/', activeMatch: '^/framework/frontend/' },
  { text: 'Admin', link: '/admin/architecture/', activeMatch: '^/admin/' },
  { text: 'ECWMS', link: '/ecwms/architecture/', activeMatch: '^/ecwms/' },
  { component: 'DocumentSwitch' },
] satisfies DefaultTheme.NavItem[]
