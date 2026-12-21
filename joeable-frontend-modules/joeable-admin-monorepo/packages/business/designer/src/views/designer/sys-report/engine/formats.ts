import { $t } from '@joeable/core/locales';

import { requiredValue } from './required-value';
export const numberFormats = [
  {
    value: '',
    get label() {
      return $t('designer.general');
    },
    example: '1234.567',
  },
  {
    value: '0',
    get label() {
      return $t('designer.wholeQuantity');
    },
    example: '1235',
  },
  {
    value: '0.00',
    get label() {
      return $t('designer.number');
    },
    example: '1234.57',
  },
  {
    value: '#,##0.00',
    get label() {
      return $t('designer.amountWithThousandsSeparator');
    },
    example: '1,234.57',
  },
  {
    value: '0.00%',
    get label() {
      return $t('designer.percentage');
    },
    example: '12.35%',
  },
  {
    value: "'¥'#,##0.00",
    get label() {
      return $t('designer.cny');
    },
    example: '¥1,234.57',
  },
  {
    value: "'$'#,##0.00",
    get label() {
      return $t('designer.usd');
    },
    example: '$1,234.57',
  },
  {
    value: "'€'#,##0.00",
    get label() {
      return $t('designer.eur');
    },
    example: '€1,234.57',
  },
  {
    value: 'CNY_UPPER',
    get label() {
      return $t('designer.chineseUppercaseCurrency');
    },
    example: '壹仟贰佰叁拾肆元伍角柒分',
  },
  {
    value: 'date:yyyy-MM-dd',
    get label() {
      return $t('designer.shortDate');
    },
    example: '2026-10-15',
  },
  {
    value: 'date:yyyy年MM月dd日',
    get label() {
      return $t('designer.longDate');
    },
    example: '2026年10月15日',
  },
  {
    value: 'date:HH:mm:ss',
    get label() {
      return $t('designer.timeLabel');
    },
    example: '10:11:12',
  },
  {
    value: 'date:yyyy-MM-dd HH:mm:ss',
    get label() {
      return $t('designer.dateAndTime');
    },
    example: '2026-10-15 10:11:12',
  },
  {
    value: '0.00E0',
    get label() {
      return $t('designer.scientific');
    },
    example: '1.23E3',
  },
  {
    value: 'custom',
    get label() {
      return $t('designer.customFormat');
    },
    example: '',
  },
];
function round(amount: bigint, scale: number, decimals: number) {
  if (scale <= decimals) return amount * 10n ** BigInt(decimals - scale);
  const divisor = 10n ** BigInt(scale - decimals);
  const remainder = amount % divisor;
  let rounded = amount / divisor;
  if (
    remainder * 2n > divisor ||
    (remainder * 2n === divisor && rounded % 2n !== 0n)
  )
    rounded++;
  return rounded;
}
const decimalPattern = /^(?:'([^']+)')?(#,##)?0(?:\.(0{1,16}))?(%)?$/;
/** 类别不随小数位变化；null 表示常规的自动位数，undefined 表示不能快捷调整。 */
export function numberFormatState(pattern?: null | string) {
  if (!pattern)
    return { value: '', label: $t('designer.general'), decimals: null };
  const match = decimalPattern.exec(pattern);
  let value = pattern;
  if (match?.[1]) value = `'${match[1]}'${match[2] ?? ''}0.00${match[4] ?? ''}`;
  else if (match?.[4]) value = '0.00%';
  else if (match) value = match[2] ? '#,##0.00' : '0.00';
  const preset = numberFormats.find((f) => f.value === value);
  return {
    value: preset?.value ?? 'custom',
    label: preset?.label ?? $t('designer.custom'),
    decimals: match ? (match[3]?.length ?? 0) : undefined,
  };
}
export function adjustDecimals(
  pattern: null | string | undefined,
  change: number,
) {
  const match = decimalPattern.exec(pattern || '0');
  if (!match) throw new Error($t('designer.useTheCustomFormatEditor'));
  const places = Math.max(0, Math.min(16, (match[3]?.length ?? 0) + change));
  return `${match[1] ? `'${match[1]}'` : ''}${match[2] ?? ''}0${places ? `.${'0'.repeat(places)}` : ''}${match[4] ?? ''}`;
}
export function moneyUpper(text: string) {
  if (!text) return '';
  const match = /^(-?)(\d+)(?:\.(\d+))?$/.exec(text);
  if (!match)
    throw new Error($t('designer.chineseCurrencyRequiresAValidNumber'));
  const fraction = match[3] ?? '';
  const original = BigInt((match[2] ?? '0') + fraction);
  if (original * 100n > 99_999_999_999_999n * 10n ** BigInt(fraction.length))
    throw new Error($t('designer.chineseCurrencyExceeds99999999999999'));
  const cents = round(original, fraction.length, 2);
  if (!cents) return '零元整';
  const digits = '零壹贰叁肆伍陆柒捌玖';
  const whole = (cents / 100n).toString();
  let result = '';
  let zero = false;
  for (let i = 0; i < whole.length; i++) {
    const digit = Number(whole[i]);
    const position = whole.length - i - 1;
    if (digit) {
      if (zero && result) result += '零';
      result +=
        requiredValue(digits[digit]) +
        (['', '拾', '佰', '仟'][position % 4] ?? '');
      zero = false;
    } else zero = true;
    if (position === 8 || position === 4) {
      if (!result.endsWith('亿') && !result.endsWith('万'))
        result += position === 8 ? '亿' : '万';
      zero = false;
    }
  }
  result = `${result || '零'}元`;
  const fen = Number(cents % 10n);
  const jiao = Number((cents % 100n) / 10n);
  if (jiao) result += `${requiredValue(digits[jiao])}角`;
  else if (fen && cents >= 100n) result += '零';
  if (fen) result += `${requiredValue(digits[fen])}分`;
  if (!jiao && !fen) result += '整';
  return (match[1] ? '负' : '') + result;
}
/** 内置格式与 Java DecimalFormat 的 HALF_EVEN 保持一致，原值不转浮点数。 */
export function formatText(text: string, pattern?: null | string) {
  if (!pattern) return text;
  if (pattern === 'CNY_UPPER') return moneyUpper(text);
  if (pattern.startsWith('date:')) {
    const date =
      /^(\d{4})-(\d{2})-(\d{2})(?:[T ](\d{2}):(\d{2})(?::(\d{2})(?:\.\d+)?)?)?$/.exec(
        text,
      );
    const time = /^(\d{2}):(\d{2})(?::(\d{2})(?:\.\d+)?)?$/.exec(text);
    const datePart = date ? `${date[1]}-${date[2]}-${date[3]}` : undefined;
    let timePart: string | undefined;
    if (date)
      timePart = `${date[4] ?? '00'}:${date[5] ?? '00'}:${date[6] ?? '00'}`;
    else if (time) timePart = `${time[1]}:${time[2]}:${time[3] ?? '00'}`;
    if (pattern === 'date:yyyy-MM-dd') return datePart ?? text;
    if (pattern === 'date:yyyy年MM月dd日')
      return date ? `${date[1]}年${date[2]}月${date[3]}日` : text;
    if (pattern === 'date:HH:mm:ss') return timePart ?? text;
    if (pattern === 'date:yyyy-MM-dd HH:mm:ss')
      return datePart ? `${datePart} ${timePart}` : text;
    return text;
  }
  if (!decimalPattern.test(pattern) && pattern !== '0.00E0') return text;
  const numeric = /^(-?)(\d+)(?:\.(\d+))?$/.exec(text);
  if (!numeric) return text;
  const fraction = numeric[3] ?? '';
  const amount = BigInt((numeric[2] ?? '0') + fraction);
  const negative = numeric[1] && amount !== 0n ? '-' : '';
  if (pattern === '0.00E0') {
    let exponent =
      amount === 0n ? 0 : amount.toString().length - fraction.length - 1;
    let significant = round(amount, fraction.length + exponent, 2);
    if (significant >= 1000n) {
      significant /= 10n;
      exponent++;
    }
    const digits = significant.toString().padStart(3, '0');
    return `${negative}${digits.slice(0, -2)}.${digits.slice(-2)}E${exponent}`;
  }
  const decimals = decimalPattern.exec(pattern)?.[3]?.length ?? 0;
  const rounded = round(
    amount,
    fraction.length - (pattern.endsWith('%') ? 2 : 0),
    decimals,
  );
  let whole = decimals
    ? rounded
        .toString()
        .padStart(decimals + 1, '0')
        .slice(0, -decimals)
    : rounded.toString();
  if (pattern.includes(','))
    whole = whole.replaceAll(/\B(?=(\d{3})+(?!\d))/g, ',');
  const currency = /^'([^']+)'/.exec(pattern)?.[1] ?? '';
  return `${negative}${currency}${whole}${
    decimals
      ? `.${rounded
          .toString()
          .padStart(decimals + 1, '0')
          .slice(-decimals)}`
      : ''
  }${pattern.endsWith('%') ? '%' : ''}`;
}
