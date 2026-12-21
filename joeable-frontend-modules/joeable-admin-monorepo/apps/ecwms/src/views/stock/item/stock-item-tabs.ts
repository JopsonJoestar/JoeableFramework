import { stockEvents } from '#/api/stock/event';
import { stockDetails, stockSummary } from '#/api/stock/item';
import { stockOrigins } from '#/api/stock/origin';

export const stockTabs = {
  summary: { query: stockSummary, permission: 'Item:Page' },
  details: { query: stockDetails, permission: 'Item:Details' },
  origins: { query: stockOrigins, permission: 'Origin:Page' },
  events: { query: stockEvents, permission: 'Event:Page' },
} as const;
export type StockTab = keyof typeof stockTabs;
