export interface JoeIconSelectProps {
  allowClear?: boolean;
  disabled?: boolean;
  placeholder?: string;
  labels?: {
    clear: string;
    search: string;
    total: (count: number) => string;
    unsupported: string;
  };
}
