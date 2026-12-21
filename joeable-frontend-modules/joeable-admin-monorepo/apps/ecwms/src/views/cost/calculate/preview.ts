import type {
  CalculateSource,
  ContractPreview,
  ContractRequest,
} from '#/api/cost/calculate/model';

import { submissionKey } from '../../locin/operations/measure';

export function readyContracts(
  rows: ContractPreview[],
  date: string,
): ContractRequest[] {
  const ready: ContractRequest[] = [];
  for (const row of rows) {
    if (
      !row.fingerprint ||
      !row.closed ||
      row.errors.length > 0 ||
      (row.lines.length === 0 && !row.costNo)
    )
      continue;
    const contract = {
      costContractId: row.costContractId,
      date,
      fingerprint: row.fingerprint,
    };
    ready.push({ ...contract, eventKey: submissionKey()(contract) });
  }
  return ready;
}

export function unmatched(row: CalculateSource) {
  return !row.error && !row.pending && row.matched.length === 0;
}

export function basisCounts(rows: CalculateSource[]) {
  const groups = new Map<string, { jobs: Set<string>; events: Set<string> }>();
  for (const row of rows) {
    const node = row.businessNode;
    const group = groups.get(node) ?? {
      jobs: new Set<string>(),
      events: new Set<string>(),
    };
    group.jobs.add(row.locJobNo);
    group.events.add(row.eventId);
    groups.set(node, group);
  }
  return [...groups].map(([businessNode, { jobs, events }]) => ({
    businessNode,
    jobs: jobs.size,
    events: events.size,
  }));
}
