export type JoeDictCode = number | string;

export interface JoeDictItem {
  code: JoeDictCode;
  label: string;
  color: null | string;
  enabled: boolean;
}

export interface JoeDictSource {
  refresh: (code?: string) => void;
  items: ReadonlyMap<string, JoeDictItem[]>;
  loading: ReadonlySet<string>;
  load: (code: string, refresh?: boolean) => Promise<void>;
}

export interface JoeDictSelectProps {
  dictCode: string;
  multiple?: boolean;
  disabled?: boolean;
  placeholder?: string;
  allowClear?: boolean;
  allowedCodes?: readonly JoeDictCode[];
  disabledCodes?: readonly JoeDictCode[];
}
