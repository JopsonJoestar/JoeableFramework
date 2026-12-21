import type { DefaultTheme } from 'vitepress'

export default [
  {
    text: '使用指南',
    items: [
      { text: 'Admin 使用指南', link: '/admin/introduction/' },
      { text: '为新员工开通权限', link: '/admin/introduction/access' },
      { text: '常见权限问题排查', link: '/admin/introduction/troubleshooting' },
    ],
  },
  {
    text: '设计中心',
    items: [
      { text: '报表中心与单据打印', link: '/admin/designer/' },
    ],
  },
  {
    text: '账号与登录',
    items: [
      { text: '系统登录', link: '/admin/system/sys-login' },
      { text: '个人中心', link: '/admin/system/sys-profile' },
    ],
  },
  {
    text: '权限管理',
    items: [
      { text: '组织管理', link: '/admin/rights/sys-org' },
      { text: '角色管理', link: '/admin/rights/sys-role' },
      { text: '用户管理', link: '/admin/rights/sys-user' },
      { text: '权限身份', link: '/admin/rights/sys-rights' },
      { text: '资源管理', link: '/admin/rights/sys-res' },
      { text: '角色授权', link: '/admin/rights/sys-role-auth' },
    ],
  },
  {
    text: '基础资料',
    items: [
      { text: '数据字典', link: '/admin/basedata/sys-dict' },
      { text: '文件管理', link: '/admin/basedata/sys-file' },
    ],
  },
  {
    text: '日志管理',
    items: [
      { text: '操作日志', link: '/admin/logging/sys-log' },
      { text: '登录日志', link: '/admin/logging/sys-login-log' },
    ],
  },
] satisfies DefaultTheme.SidebarItem[]
