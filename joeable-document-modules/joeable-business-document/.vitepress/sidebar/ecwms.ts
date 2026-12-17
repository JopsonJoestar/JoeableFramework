import type { DefaultTheme } from 'vitepress'

export default [
  {
    text: 'ECWMS',
    items: [
      { text: 'ECWMS 使用指南', link: '/ecwms/introduction/' },
      { text: '系统初始化与交付检查', link: '/ecwms/initialization/' },
    ],
  },
] satisfies DefaultTheme.SidebarItem[]
