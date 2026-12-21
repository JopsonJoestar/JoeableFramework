import type { RentEvent, RentRow, RentStatus } from '#/api/cost/rent/model';

import { $t } from '@joeable/core/locales';

export const label = (key: string) => $t(`costRent.${key}`);
export const permission = (key: string) => `Ecwms:Cost:Rent:${key}`;

export function status(
  row: Pick<RentRow, 'changed' | 'costRentDayId'>,
): RentStatus {
  if (row.costRentDayId) return 'stored';
  if (typeof row.changed !== 'boolean') return 'new';
  return row.changed ? 'changed' : 'same';
}

export function trend(
  row: Pick<
    RentRow,
    | 'billableClosing'
    | 'billableOpening'
    | 'closingValue'
    | 'maturedValue'
    | 'openingValue'
  >,
  events: RentEvent[],
) {
  const points = events.map((event) => ({
    label: event.businessTime.slice(11, 19),
    physical: Number(event.physical),
    billable: Number(event.billable),
    stockEventId: event.stockEventId,
  }));
  points.unshift({
    label: '00:00:00',
    physical: Number(row.openingValue),
    billable: Number(row.billableOpening) + Number(row.maturedValue),
    stockEventId: '',
  });
  points.push({
    label: '24:00:00',
    physical: Number(row.closingValue),
    billable: Number(row.billableClosing),
    stockEventId: '',
  });
  return points;
}

export function column(field: string, minWidth = 115, slot?: string) {
  return {
    field,
    title: label(field),
    minWidth,
    slots: slot ? { default: slot } : undefined,
  };
}
