import type { LoadChoice } from './locout-load-selection';

import { describe, expect, it } from 'vitest';

import { loadLines, qtyForPiece } from './locout-load-selection';

const first: LoadChoice = {
  locoutJobId: 'A',
  locoutJobNo: 'OJ-A',
  locoutJobReviewItemId: 'R1',
  skuCode: 'SKU1',
  skuName: 'A',
  pieceUnit: '011',
  qtyUnit: '070',
  availablePiece: '3',
  availableQty: '60',
  plannedPiece: '2',
  plannedQty: '40',
  sourceVersion: 7,
};
describe('装车挑选', () => {
  it('按单挑选同一作业的多个复核明细只提交一个带版本的作业标识', () => {
    expect(
      loadLines([first, { ...first, locoutJobReviewItemId: 'R2' }], true),
    ).toEqual([{ id: 'A', version: 7 }]);
  });
  it('按明细提交小数件数并按余量比例折算主数量', () => {
    expect(loadLines([first], false)).toEqual([
      { id: 'R1', version: 7, piece: '2' },
    ]);
    expect(qtyForPiece(first, '2')).toBe('40');
    expect(qtyForPiece(first, '1.001')).toBe('20.02');
    expect(qtyForPiece(first, '3.001')).toBe('0');
    expect(qtyForPiece({ ...first, availableQty: '0.333333' }, 3)).toBe(
      '0.333333',
    );
  });
});
