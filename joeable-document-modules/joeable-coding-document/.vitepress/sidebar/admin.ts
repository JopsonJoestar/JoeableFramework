import type { DefaultTheme } from 'vitepress'

export default [
  {
    text: '架构与设计',
    items: [
      { text: 'Admin 模块架构', link: '/admin/architecture/' },
      { text: '数据模型与关联关系', link: '/admin/architecture/data-model' },
      { text: '认证与权限体系', link: '/admin/architecture/access' },
    ],
  },
  {
    text: '设计中心',
    items: [
      { text: '报表设计器接入', link: '/admin/designer/' },
      { text: 'Windows 打印插件', link: '/admin/designer/print-plugin' },
    ],
  },
  {
    text: '账号与登录',
    items: [
      { text: '系统登录与会话管理', link: '/admin/system/sys-login' },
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
      { text: '文件管理与分片存储', link: '/admin/basedata/sys-file' },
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
