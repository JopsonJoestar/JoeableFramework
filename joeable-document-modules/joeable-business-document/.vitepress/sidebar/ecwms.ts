import type { DefaultTheme } from 'vitepress'

export default [
  {
    text: 'ECWMS',
    items: [
      { text: 'ECWMS 使用指南', link: '/ecwms/introduction/' },
      { text: '工作台与经营分析', link: '/ecwms/analysis/' },
      { text: '系统初始化与交付检查', link: '/ecwms/initialization/' },
    ],
  },
  {
    text: '仓储作业',
    items: [
      { text: '开仓资料与计量换算', link: '/ecwms/basedata/' },
      { text: '上架、拣货与波次规则', link: '/ecwms/rule/' },
      { text: '入库、收货与上架', link: '/ecwms/inbound/' },
      { text: '库存数量与来源追溯', link: '/ecwms/stock/' },
      { text: '综合查询与期间对账', link: '/ecwms/stock/reports' },
      { text: '手持端登录与扫码', link: '/ecwms/mobile/' },
      { text: '移仓、盘点与冻结', link: '/ecwms/internal/' },
      { text: '分配、拣货、复核与装车', link: '/ecwms/outbound/' },
    ],
  },
  {
    text: '费用管理',
    items: [
      { text: '合同、费用与仓租核对', link: '/ecwms/cost/' },
    ],
  },
] satisfies DefaultTheme.SidebarItem[]
