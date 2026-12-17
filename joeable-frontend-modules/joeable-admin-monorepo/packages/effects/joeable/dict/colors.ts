import { isPresetColor } from 'antdv-next/dist/_util/colors';

const hexColor = /^#[\da-f]{6}$/i;

export function getDictTagColor(color?: null | string) {
  return color && (isPresetColor(color, false) || hexColor.test(color))
    ? color
    : undefined;
}

export function getDictTagProps(value?: null | string) {
  const color = getDictTagColor(value);
  if (!color?.startsWith('#')) return { color };

  // 实色背景用相对亮度选择对比度更高的黑字或白字。
  const linear = (offset: number) => {
    const channel = Number.parseInt(color.slice(offset, offset + 2), 16) / 255;
    return channel <= 0.04045
      ? channel / 12.92
      : ((channel + 0.055) / 1.055) ** 2.4;
  };
  const luminance =
    0.2126 * linear(1) + 0.7152 * linear(3) + 0.0722 * linear(5);
  return {
    color,
    variant: 'solid' as const,
    style: { color: luminance > 0.179 ? '#000' : '#fff' },
  };
}
