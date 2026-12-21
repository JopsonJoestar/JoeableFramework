import type { AuditResult } from '@vben/types';

export type StandardKind = 'country' | 'currency' | 'unit';
export interface StandardRow extends AuditResult {
  enabled: boolean;
  version: number;
  remark?: string;
  sortNo?: number;
  unitId?: string;
  unitCode?: string;
  unitName?: string;
  unitNameEn?: string;
  unitSymbol?: string;
  unitType?: string;
  baseUnitId?: string;
  conversionRate?: string;
  decimalPlaces?: number;
  countryId?: string;
  countryCode?: string;
  countryName?: string;
  countryNameEn?: string;
  isoAlpha2?: string;
  isoAlpha3?: string;
  isoNumeric?: string;
  helpCode?: string;
  currencyId?: string;
  currencyCode?: string;
  currencyName?: string;
  currencyNameEn?: string;
  isoCode?: string;
  currencySymbol?: string;
}

export interface StandardImportRow {
  code: string;
  common: boolean;
  standard: Record<string, string>;
  current: Record<string, string>;
  changes: string[];
  referenced: boolean;
  invalidBase: boolean;
}
export interface StandardPreview {
  version: string;
  verifiedOn: string;
  previewVersion: string;
  items: StandardImportRow[];
}
export interface StandardImportResult {
  created: string[];
  updated: string[];
  skipped: string[];
  restricted: string[];
}
