import type {
  ChildTab,
  CustomerBank,
  CustomerChanges,
  CustomerContact,
  CustomerDetail,
  CustomerRelation,
} from '#/api/basedata/customer/model';

export interface Details {
  contacts: CustomerContact[];
  banks: CustomerBank[];
  relations: CustomerRelation[];
}

export type ChildRow = Details[ChildTab][number];

export const permissions = {
  contacts: 'Ecwms:BaseData:Customer:Contact',
  banks: 'Ecwms:BaseData:Customer:Bank',
  relations: 'Ecwms:BaseData:Customer:Relation',
};

export const tabs: ChildTab[] = ['contacts', 'banks', 'relations'];

export function copyDetails(source?: CustomerDetail): Details {
  return {
    contacts: source?.contacts?.map((row) => ({ ...row })) ?? [],
    banks: source?.banks?.map((row) => ({ ...row })) ?? [],
    relations: source?.relations?.map((row) => ({ ...row })) ?? [],
  };
}

// 只发送已更改行。未加载或无权维护的页签没有删除语义。
function changes<T extends object>(
  rows: T[],
  base: T[],
  id: (row: T) => string | undefined,
) {
  const originals = new Map(base.map((row) => [id(row), row]));
  const edited = rows.filter((row) => {
    const key = id(row);
    if (!key) return true;
    const old = originals.get(key);
    originals.delete(key);
    return JSON.stringify(old) !== JSON.stringify(row);
  });
  const deleted = [...originals.keys()].filter((key): key is string => !!key);
  return { edited, deleted };
}

export function detailChanges(
  data: Details,
  base: Details,
  allowed: ChildTab[],
): CustomerChanges {
  const result: CustomerChanges = {};
  if (allowed.includes('contacts')) {
    const { edited, deleted } = changes(
      data.contacts,
      base.contacts,
      (row) => row.customerContactId,
    );
    if (edited.length > 0) result.contacts = edited;
    if (deleted.length > 0) result.deletedContactIds = deleted;
  }
  if (allowed.includes('banks')) {
    const { edited, deleted } = changes(
      data.banks,
      base.banks,
      (row) => row.customerBankId,
    );
    if (edited.length > 0)
      result.banks = edited.map((row) => {
        if (row.customerBankId && row.accountNo?.includes('*'))
          return { ...row, accountNo: undefined };
        return row;
      });
    if (deleted.length > 0) result.deletedBankIds = deleted;
  }
  if (allowed.includes('relations')) {
    const { edited, deleted } = changes(
      data.relations,
      base.relations,
      (row) => row.customerRelationId,
    );
    if (edited.length > 0) result.relations = edited;
    if (deleted.length > 0) result.deletedRelationIds = deleted;
  }
  return result;
}

export function selectDefault(
  rows: CustomerBank[],
  bank: CustomerBank,
  selected: boolean,
) {
  bank.defaulted = selected && bank.enabled && !!bank.currencyCode;
  if (!bank.defaulted) return;
  for (const row of rows) {
    if (row !== bank && row.currencyCode === bank.currencyCode)
      row.defaulted = false;
  }
}

export interface Issue {
  tab: ChildTab;
  index: number;
  reason: string;
}

export function validateDetails(
  data: Details,
  roles: string[],
  customerId?: string,
  allowed: ChildTab[] = tabs,
): Issue | undefined {
  if (allowed.includes('contacts')) {
    for (const [index, contact] of data.contacts.entries()) {
      if (!contact.contactName?.trim())
        return { tab: 'contacts', index, reason: 'partner.contactRequired' };
      if (contact.email && !/^[^\s@]+@[^\s@]+$/.test(contact.email))
        return { tab: 'contacts', index, reason: 'partner.invalidEmail' };
    }
  }
  if (allowed.includes('banks')) {
    const keys = new Set<string>();
    const defaults = new Set<string>();
    for (const [index, bank] of data.banks.entries()) {
      if (!bank.currencyCode)
        return { tab: 'banks', index, reason: 'partner.selectCurrency' };
      if (
        !bank.accountNo?.trim() ||
        (!bank.customerBankId && bank.accountNo.includes('*'))
      )
        return { tab: 'banks', index, reason: 'partner.fullAccount' };
      // 不同账号的尾号可能相同，掩码不参与前端查重。
      if (!bank.accountNo.includes('*')) {
        const key = `${bank.currencyCode}:${bank.accountNo}`;
        if (keys.has(key))
          return { tab: 'banks', index, reason: 'partner.duplicate' };
        keys.add(key);
      }
      if (bank.enabled && bank.defaulted) {
        if (defaults.has(bank.currencyCode))
          return { tab: 'banks', index, reason: 'partner.accountDefault' };
        defaults.add(bank.currencyCode);
      }
    }
  }
  if (allowed.includes('relations')) {
    const partners = new Set<string>();
    for (const [index, row] of data.relations.entries()) {
      if (!roles.includes('ENTRUSTER'))
        return { tab: 'relations', index, reason: 'partner.requireEntruster' };
      if (!row.customerType || row.customerType === 'ENTRUSTER')
        return { tab: 'relations', index, reason: 'partner.selectRole' };
      if (!row.own && !row.customerId)
        return { tab: 'relations', index, reason: 'partner.selectPartner' };
      const self = row.own || row.customerId === customerId;
      if (
        self &&
        (row.customerType !== 'SHIPPER' || !roles.includes('SHIPPER'))
      )
        return { tab: 'relations', index, reason: 'partner.requireShipper' };
      const key = `${row.customerType}:${self ? 'self' : row.customerId}`;
      if (partners.has(key))
        return { tab: 'relations', index, reason: 'partner.duplicate' };
      partners.add(key);
    }
  }
  return undefined;
}
