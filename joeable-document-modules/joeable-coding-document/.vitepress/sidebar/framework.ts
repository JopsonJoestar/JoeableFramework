import type { DefaultTheme } from 'vitepress'

export const gettingStarted = [
  {
    text: '开始使用',
    items: [
      { text: '框架介绍', link: '/framework/introduction/' },
      { text: '整体架构与设计理念', link: '/framework/architecture/' },
      { text: '快速开始', link: '/framework/getting-started/' },
      { text: '依赖管理与模块接入', link: '/framework/getting-started/starter' },
      { text: '开发第一个管理功能', link: '/framework/getting-started/feature' },
      { text: '文档工程维护', link: '/framework/getting-started/documentation' },
    ],
  },
] satisfies DefaultTheme.SidebarItem[]

export const backend = [
  {
    text: 'Core',
    items: [
      { text: 'Core 基础能力', link: '/framework/backend/core/' },
      { text: '业务状态码', link: '/framework/backend/core/result-codes' },
      { text: 'JSON 序列化与业务枚举', link: '/framework/backend/core/json' },
      { text: '应用日志与运行诊断', link: '/framework/backend/core/application-logs' },
    ],
  },
  {
    text: 'Web 与 Security',
    items: [
      { text: 'Web 应用开发', link: '/framework/backend/web/' },
      { text: '认证与方法授权', link: '/framework/backend/security/' },
    ],
  },
  {
    text: 'MyBatis-Plus 与数据权限',
    items: [
      { text: '数据库访问与 CRUD', link: '/framework/backend/mybatis-plus/' },
      { text: '条件查询与分页', link: '/framework/backend/mybatis-plus/query' },
      { text: '数据写入与并发控制', link: '/framework/backend/mybatis-plus/write' },
      { text: '批量数据操作', link: '/framework/backend/mybatis-plus/batch' },
      { text: '查询数据权限', link: '/framework/backend/data-scope/' },
    ],
  },
  {
    text: '缓存与操作日志',
    items: [
      { text: 'Redis 缓存与分布式锁', link: '/framework/backend/cache/' },
      { text: '操作日志采集', link: '/framework/backend/logging/' },
      { text: '日志持久化与扩展', link: '/framework/backend/logging/persistence' },
    ],
  },
  {
    text: 'HTTP 与文件存储',
    items: [
      { text: 'HTTP 客户端', link: '/framework/backend/forest/' },
      { text: '文件存储', link: '/framework/backend/xfile/' },
    ],
  },
] satisfies DefaultTheme.SidebarItem[]

export const frontend = [
  {
    text: '应用接入',
    items: [
      { text: '前端架构与开发环境', link: '/framework/frontend/architecture/' },
      { text: '应用初始化与框架接入', link: '/framework/frontend/architecture/integration' },
    ],
  },
  {
    text: '页面开发',
    items: [
      { text: '页面、布局与组件', link: '/framework/frontend/components/' },
      { text: 'Joeable UI', link: '/framework/frontend/components/joeable' },
      { text: '数据表格', link: '/framework/frontend/components/vxe-table' },
      { text: '图表、动效与插件扩展', link: '/framework/frontend/components/plugins' },
    ],
  },
  {
    text: '公共包与工具',
    items: [
      { text: '公共包与组合式函数', link: '/framework/frontend/packages/' },
      { text: '图标与品牌资源', link: '/framework/frontend/packages/icons' },
      { text: '浏览器存储', link: '/framework/frontend/packages/cache' },
      { text: '存储驱动与扩展', link: '/framework/frontend/packages/cache-drivers' },
      { text: '构建与命令行工具', link: '/framework/frontend/tooling/' },
    ],
  },
] satisfies DefaultTheme.SidebarItem[]
