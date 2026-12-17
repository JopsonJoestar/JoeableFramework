import { defineConfig } from 'vitepress'
import nav from './nav'
import admin from './sidebar/admin'
import ecwms from './sidebar/ecwms'

export default defineConfig({
  lang: 'zh-CN',
  title: 'Joeable 业务文档',
  description: 'Admin 系统管理操作与 ECWMS 业务流程',
  base: '/business/',
  srcDir: 'src',
  outDir: '../dist/business',
  cleanUrls: true,
  head: [['link', { rel: 'icon', href: '/business/joe.svg' }]],
  themeConfig: {
    logo: '/joe.svg',
    outline: { label: '本页目录', level: [2, 3] },
    docFooter: { prev: '上一篇', next: '下一篇' },
    sidebarMenuLabel: '目录',
    returnToTopLabel: '返回顶部',
    darkModeSwitchLabel: '外观',
    lightModeSwitchTitle: '切换到浅色模式',
    darkModeSwitchTitle: '切换到深色模式',
    search: {
      provider: 'local',
      options: {
        miniSearch: {
          options: {
            tokenize(text) {
              const words = new Intl.Segmenter('zh-CN', { granularity: 'word' })
              return Array.from(words.segment(text))
                .filter((word) => word.isWordLike)
                .map((word) => word.segment)
            },
          },
          searchOptions: { combineWith: 'AND' },
        },
        locales: {
          root: {
            translations: {
              button: { buttonText: '搜索文档', buttonAriaLabel: '搜索文档' },
              modal: {
                noResultsText: '未找到相关文档',
                resetButtonTitle: '清空搜索',
                displayDetails: '显示详情',
                backButtonTitle: '返回',
                footer: {
                  selectText: '选择',
                  navigateText: '切换',
                  closeText: '关闭',
                },
              },
            },
          },
        },
      },
    },
    nav,
    sidebar: {
      '/admin/': admin,
      '/ecwms/': ecwms,
    },
  },
})
