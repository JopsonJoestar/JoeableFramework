import { $t } from '@joeable/core/locales';
/** 网格操作依赖的行列、单元格或对应字段缺失时，停止本次操作，避免写入错误位置。 */
export function requiredValue<T>(value: T): NonNullable<T> {
  if (value === null || value === undefined) {
    throw new Error($t('designer.incompleteReportDataReloadAndTryAgain'));
  }
  return value;
}
