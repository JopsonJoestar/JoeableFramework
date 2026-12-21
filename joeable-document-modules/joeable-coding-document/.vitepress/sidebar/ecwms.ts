import type { DefaultTheme } from 'vitepress'

export default [
  {
    text: '应用开发',
    items: [
      { text: '应用架构与模块装配', link: '/ecwms/architecture/' },
      { text: '应用开发指南', link: '/ecwms/development/' },
      { text: '入库接口与库存过账', link: '/ecwms/development/inbound' },
      { text: '库内作业与库存占用', link: '/ecwms/development/internal' },
      { text: '明细分配与装车出库', link: '/ecwms/development/outbound' },
      { text: '合同计价与结算', link: '/ecwms/development/cost' },
      { text: '库存综合查询', link: '/ecwms/development/reports' },
      { text: '工作台与经营指标字典', link: '/ecwms/development/analysis' },
      { text: 'Android 手持端', link: '/ecwms/mobile/' },
      { text: '接口请求与异常处理', link: '/ecwms/development/requests' },
      { text: '动态菜单与内置资源', link: '/ecwms/development/resources' },
      { text: '国际化与语言资源', link: '/ecwms/development/locales' },
    ],
  },
  {
    text: '数据库设计 · V1.4',
    items: [
      { text: '设计总览与表目录', link: '/ecwms/database/' },
      { text: '表结构与字段约定', link: '/ecwms/database/conventions' },
      { text: '实体关系图', link: '/ecwms/database/relationship' },
      { text: '业务枚举及编码', link: '/ecwms/database/enums' },
    ],
  },
  {
    text: '业务表字段字典',
    items: [
      { text: '基础资料', link: '/ecwms/database/basedata' },
      { text: '作业规则', link: '/ecwms/database/rule' },
      { text: '入库管理', link: '/ecwms/database/inbound' },
      { text: '库存管理', link: '/ecwms/database/stock' },
      { text: '库内管理', link: '/ecwms/database/internal' },
      { text: '出库及装车', link: '/ecwms/database/outbound' },
      { text: '费用管理', link: '/ecwms/database/cost' },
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
