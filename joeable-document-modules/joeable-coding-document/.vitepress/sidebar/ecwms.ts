import type { DefaultTheme } from 'vitepress'

export default [
  {
    text: '应用开发',
    items: [
      { text: '应用架构与模块装配', link: '/ecwms/architecture/' },
      { text: '应用开发指南', link: '/ecwms/development/' },
      { text: '接口请求与异常处理', link: '/ecwms/development/requests' },
      { text: '动态菜单与内置资源', link: '/ecwms/development/resources' },
      { text: '国际化与语言资源', link: '/ecwms/development/locales' },
    ],
  },
  {
    text: '配置与部署',
    items: [
      { text: '应用配置与运行环境', link: '/ecwms/configuration/' },
      { text: '一体化打包与部署', link: '/ecwms/deployment/' },
      { text: 'Docker 部署与运维', link: '/ecwms/deployment/docker' },
    ],
  },
] satisfies DefaultTheme.SidebarItem[]
