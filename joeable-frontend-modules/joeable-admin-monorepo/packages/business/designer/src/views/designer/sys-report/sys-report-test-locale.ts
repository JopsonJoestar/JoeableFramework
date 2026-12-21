import { i18n } from '@vben/locales';

import designer from '../../../locales/langs/zh-CN/designer.json';

// 组件测试不启动整个应用，沿用实际报表词条。
i18n.global.locale.value = 'zh-CN';
i18n.global.mergeLocaleMessage('zh-CN', { designer });
