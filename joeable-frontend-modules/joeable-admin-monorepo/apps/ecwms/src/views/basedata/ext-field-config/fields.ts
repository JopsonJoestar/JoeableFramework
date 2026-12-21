import type {
  ExtFieldConfigRow,
  ExtFieldConfigSave,
  FieldControl,
  FieldType,
} from '#/api/basedata/ext-field-config/model';

export const controls: Record<FieldType, [FieldControl, ...FieldControl[]]> = {
  STRING: ['INPUT', 'TEXTAREA', 'SELECT', 'RADIO'],
  INTEGER: ['NUMBER'],
  DECIMAL: ['NUMBER'],
  BOOLEAN: ['SWITCH'],
  DATE: ['DATE'],
  DATETIME: ['DATETIME'],
};
export const scalarTypes = Object.keys(controls);
export function hasOptions(control: FieldControl) {
  return control === 'SELECT' || control === 'RADIO';
}
export function draft(row?: ExtFieldConfigRow): ExtFieldConfigSave {
  return {
    extFieldConfigId: row?.extFieldConfigId,
    version: row?.version,
    entrusterId: row?.entrusterId,
    extScope: row?.extScope ?? 'PRODUCT',
    fieldName: row?.fieldName ?? '',
    displayName: row?.displayName ?? '',
    dataType: row?.dataType ?? 'STRING',
    controlType: row?.controlType ?? 'INPUT',
    required: row?.required ?? false,
    formVisible: row?.formVisible ?? true,
    detailVisible: row?.detailVisible ?? true,
    queryVisible: row?.queryVisible ?? false,
    listVisible: row?.listVisible ?? false,
    sortNo: row?.sortNo ?? 0,
    remark: row?.remark,
    options: row?.options.map((option) => ({ ...option })) ?? [],
  };
}
export function validateConfig(field: ExtFieldConfigSave) {
  if (
    !field.entrusterId ||
    !field.displayName.trim() ||
    !field.extScope ||
    field.sortNo === null
  )
    return 'required';
  if (!/^[A-Za-z][A-Za-z0-9_]{0,49}$/.test(field.fieldName))
    return 'fieldKeyHelp';
  if (field.required && !field.formVisible) return 'visibleHelp';
  if (!controls[field.dataType].includes(field.controlType)) return 'typeHelp';
  if (hasOptions(field.controlType)) {
    const codes = new Set(field.options.map((o) => o.code));
    if (
      field.options.length === 0 ||
      field.options.some((o) => !o.code.trim() || !o.label.trim()) ||
      codes.size !== field.options.length
    )
      return 'optionsHelp';
  }
  return undefined;
}
