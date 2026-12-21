import type { AuditResult, PageQuery } from '@vben/types';

export interface CustomerQuery extends PageQuery {
  customerCode?: string;
  customerName?: string;
  customerType?: string;
  enabled?: boolean;
  sysOrgId?: string;
  parentCustomerId?: string;
  countryCode?: string;
  internal?: boolean;
  helpCode?: string;
  createStart?: string;
  createEnd?: string;
}

export interface CustomerContact {
  customerContactId?: string;
  version?: number;
  contactName: string;
  contactNameEn?: string;
  gender?: string;
  duty?: string;
  phone?: string;
  mobile?: string;
  fax?: string;
  email?: string;
  remark?: string;
}

export interface CustomerBank {
  customerBankId?: string;
  version?: number;
  bankNameCn?: string;
  bankNameEn?: string;
  accountNo?: string;
  accountNameCn?: string;
  accountNameEn?: string;
  currencyCode?: string;
  defaulted: boolean;
  enabled: boolean;
  remark?: string;
}

export interface CustomerRelation {
  customerRelationId?: string;
  version?: number;
  customerId?: string;
  customerType?: string;
  own: boolean;
  enabled: boolean;
  remark?: string;
}

export interface CustomerRow extends AuditResult {
  customerId: string;
  version: number;
  customerCode: string;
  customerName: string;
  customerTypes: string[];
  countryCode?: string;
  helpCode?: string;
  internal: boolean;
  enabled: boolean;
}

export interface CustomerDetail extends CustomerRow {
  customerNameCn?: string;
  customerNameEn?: string;
  sysOrgId: string;
  parentCustomerId?: string;
  postalCode?: string;
  address?: string;
  remark?: string;
  contacts?: CustomerContact[];
  banks?: CustomerBank[];
  relations?: CustomerRelation[];
}

export interface CustomerChanges {
  contacts?: CustomerContact[];
  deletedContactIds?: string[];
  banks?: CustomerBank[];
  deletedBankIds?: string[];
  relations?: CustomerRelation[];
  deletedRelationIds?: string[];
}

export type CustomerSave = CustomerChanges &
  Partial<Omit<CustomerDetail, keyof AuditResult>>;
export type ChildTab = 'banks' | 'contacts' | 'relations';
