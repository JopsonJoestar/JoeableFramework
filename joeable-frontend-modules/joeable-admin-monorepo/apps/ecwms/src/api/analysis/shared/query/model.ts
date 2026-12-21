export type Module = 'bin' | 'cost' | 'operation' | 'stock' | 'workspace';
export type View =
  | 'aging'
  | 'alerts'
  | 'details'
  | 'expiry'
  | 'overview'
  | 'page'
  | 'pending'
  | 'trend'
  | 'turnover';
export type Filters = Record<string, boolean | number | string | undefined>;
export interface AnalysisRow {
  [field: string]: boolean | number | string | undefined;
  label?: string;
  unit?: string;
  node?: string;
  metric?: string;
  previous?: boolean;
  missingMeasure?: boolean;
  inconsistent?: boolean;
}
export interface AnalysisResult {
  warehouseId: string;
  warehouseName: string;
  cutoff: number;
  timeZone: string;
  today: string;
  startDate: string;
  endDate: string;
  restricted: boolean;
  items: AnalysisRow[];
  total: number;
  pending: Record<string, number>;
}
