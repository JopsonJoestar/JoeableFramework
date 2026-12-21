import dayjs from 'dayjs';
import timezone from 'dayjs/plugin/timezone.js';
import utc from 'dayjs/plugin/utc.js';

dayjs.extend(utc);
dayjs.extend(timezone);

const dateFormat = 'YYYY-MM-DD';
const timestampFormat = 'YYYY-MM-DD HH:mm:ss';

export function recentLogDates(zone: string) {
  const today = dayjs().tz(zone);
  return [
    today.subtract(6, 'day').format(dateFormat),
    today.format(dateFormat),
  ];
}

export function logTimeRange(dates: string[] | undefined, zone: string) {
  const [start, end] = dates ?? [];
  // 先计算下一个日历日，再按所选时区取零点，兼容夏令时切换日。
  const next = end && dayjs.utc(end).add(1, 'day').format(dateFormat);
  return {
    startTime: start
      ? dayjs.tz(start, zone).utc().format(timestampFormat)
      : undefined,
    endTime: next
      ? dayjs.tz(next, zone).utc().format(timestampFormat)
      : undefined,
  };
}

export function formatLogTime(time: null | string | undefined, zone: string) {
  return time ? dayjs.utc(time).tz(zone).format(timestampFormat) : '';
}
