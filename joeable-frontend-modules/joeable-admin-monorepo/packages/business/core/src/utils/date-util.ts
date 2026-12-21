// 接口返回的本地日期时间只调整显示精度，不额外改变时区。
export function formatDateTime(value: null | string | undefined) {
  return value ? value.slice(0, 19).replace('T', ' ') : '';
}
