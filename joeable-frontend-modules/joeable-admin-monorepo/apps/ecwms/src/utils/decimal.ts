import type { Amount } from '#/api/shared/amount';
export const scale = 1_000_000n;

export function scaled(value?: Amount | null) {
  const [whole = '0', fraction = ''] = String(value ?? 0).split('.');
  return (
    BigInt(whole || '0') * scale + BigInt(fraction.slice(0, 6).padEnd(6, '0'))
  );
}

export function decimal(value: bigint) {
  const whole = value / scale;
  const fraction = (value % scale)
    .toString()
    .padStart(6, '0')
    .replace(/0+$/u, '');
  return fraction ? `${whole}.${fraction}` : String(whole);
}

export function left(scan: Amount, recorded: Amount) {
  const balance = scaled(scan) - scaled(recorded);
  return decimal(balance > 0n ? balance : 0n);
}
