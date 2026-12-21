import { i18n } from '@vben/locales';

import { $t } from '@joeable/core/locales';
import { describe, expect, it } from 'vitest';

import en from '../../../locales/langs/en-US/designer.json';
import zh from '../../../locales/langs/zh-CN/designer.json';
import { datasetSources } from './engine/datasets';
import { numberFormats } from './engine/formats';
import { paperOptions, paperPresets } from './engine/paper';

import './sys-report-test-locale';

describe('设计器语言切换', () => {
  it('中英文提示的变量保持一致', () => {
    const variables = (messages: Record<string, string>) =>
      Object.fromEntries(
        Object.entries(messages).map(([key, text]) => [
          key,
          text.match(/\{\w+\}/g)?.toSorted() ?? [],
        ]),
      );
    expect(variables(en)).toEqual(variables(zh));
  });

  it('数据源、纸张和格式按当前语言显示，保持保存值与尺寸不变', () => {
    const global = i18n.global;
    global.mergeLocaleMessage('en-US', { designer: en });
    const values = () => [
      datasetSources.map((s) => s.key),
      numberFormats.map((s) => s.value),
      paperOptions().flatMap((group) => group.options.map((s) => s.value)),
      paperPresets.map((p) => [p.width, p.height]),
    ];
    const original = values();
    expect(datasetSources[0]?.label).toBe('本地业务数据');
    try {
      global.locale.value = 'en-US';
      expect(datasetSources[0]?.label).toBe('Local business data');
      expect(numberFormats[0]?.label).toBe('General');
      expect(paperOptions()[0]?.label).toBe('Standard paper');
      expect($t('designer.outputFields', [5])).toBe('Output fields (5)');
      expect(values()).toEqual(original);
    } finally {
      global.locale.value = 'zh-CN';
    }
  });
});
