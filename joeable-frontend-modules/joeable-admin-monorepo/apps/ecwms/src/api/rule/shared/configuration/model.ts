import type { PageQuery } from '@vben/types';

export type Kind = 'pick' | 'put' | 'wave';
export type FieldValue = boolean | number | string | string[] | undefined;
export type Fields = Record<string, FieldValue>;
export interface RuleField {
  key: string;
  control: 'CLOCK' | 'MULTIPLE' | 'SELECT' | 'SWITCH' | 'TAGS' | 'ZONES';
  initial: FieldValue;
  options: string[];
  required: boolean;
}
export interface Definition {
  ruleCode: string;
  label: string;
  description: string;
  phase: string;
  fields: RuleField[];
  excludes: string[];
}
export interface Step {
  ruleCode: string;
  ruleOrder: number;
  ruleParams: Fields;
  enabled: boolean;
  measureDimension?: string;
  missingExpiryPolicy?: string;
  remark?: string;
}
export interface Scope {
  warehouseId: string;
  entrusterId?: string;
  skuId?: string;
  carrierId?: string;
}
export interface RuleConfig extends Scope {
  ruleName: string;
  rulePriority: number;
  items: Step[];
  remark?: string;
  maxOrderCount?: number;
  cronExpression?: string;
}
export interface RuleRow extends RuleConfig {
  ruleId: string;
  enabled: boolean;
  version: number;
  warehouseName: string;
  entrusterName?: string;
  skuName?: string;
  carrierName?: string;
  createName?: string;
  updateName?: string;
  createTime?: string;
  updateTime?: string;
}
export interface RuleQuery extends PageQuery, Partial<Scope> {
  enabled?: boolean;
  keyword?: string;
}
export interface TrialInput {
  warehouseId: string;
  draft?: RuleConfig;
  occupancies?: Fields[];
  stocks?: Fields[];
  orders?: Fields[];
}
export interface Candidate {
  key: string;
  bin?: string;
  available: number;
  reason: string;
  ranking: string[];
}
export interface Allocation {
  key: string;
  bin: string;
  qty: number;
  mode: string;
  ranking: string[];
}
export interface Wave {
  ruleName: string;
  entrusterId: string;
  carrierId: string;
  bonded: boolean;
  attributes: Record<string, string>;
  orders: string[];
}
export interface Trial {
  customerNames: Record<string, string>;
  snapshots: RuleRow[];
  steps: { reason: string; count: number }[];
  candidates: Candidate[];
  allocations: Allocation[];
  waves: Wave[];
  triggers: string[];
  requested: number;
  assigned: number;
  remaining: number;
}
