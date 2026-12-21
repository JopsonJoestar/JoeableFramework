import type { Amount } from '#/api/cost/rate/model';

export interface PriceStep {
  start: Amount;
  end?: Amount;
  value: Amount;
  price: Amount;
  amount: Amount;
}
export interface Calculation {
  rawAmount?: Amount;
  minimumAdded?: Amount;
  amount?: Amount;
  agreedAmount?: Amount;
  steps?: PriceStep[];
  previous?: Amount;
  difference?: Amount;
  revised?: Amount;
  reason?: string;
  pricing?: Calculation;
}
export interface PriceRate {
  rateName: string;
  costBasis: string;
  chargeScope: string;
  formulaCode: string;
  currencyCode: string;
  costUnit?: string;
}

interface Source {
  jobNo: string;
  loadNo?: string;
  skuCode?: string;
  businessTime: string;
  qty?: Amount;
  qtyUnit?: string;
  eventId: string;
}
interface Factor {
  source?: Source;
  date?: string;
  value: Amount;
}
interface RentFacts {
  facts?: Factor[];
  days?: { rentDate: string; revisionNo: number }[];
}

export function readSnapshot(value?: string): unknown {
  if (!value) return undefined;
  try {
    return JSON.parse(
      value,
      (_key: string, input: unknown, context?: { source?: string }) =>
        typeof input === 'number' ? (context?.source ?? String(input)) : input,
    );
  } catch {
    return undefined;
  }
}
export function measuredFacts(json?: string) {
  const parsed = readSnapshot(json) as Factor[] | RentFacts | undefined;
  const rows = Array.isArray(parsed) ? parsed : parsed?.facts;
  const versions = new Map(
    Array.isArray(parsed)
      ? []
      : parsed?.days?.map((d) => [d.rentDate, d.revisionNo]),
  );
  return (rows ?? []).map(({ source, date, value }) => ({
    businessTime: source?.businessTime ?? date,
    revisionNo: date ? versions.get(date) : undefined,
    locJobNo: source?.jobNo,
    locoutLoadNo: source?.loadNo,
    skuCode: source?.skuCode,
    eventId: source?.eventId,
    qty: source?.qty,
    qtyUnit: source?.qtyUnit,
    costValue: value,
  }));
}
