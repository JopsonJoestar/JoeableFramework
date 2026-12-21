/** 网络重试沿用同一个键，修改作业版本或明细后再分配新键。 */
export function submissionKey() {
  let previous = '';
  let key = '';
  return (input: object) => {
    const value = JSON.stringify(input);
    if (value !== previous) {
      key = [...crypto.getRandomValues(new Uint8Array(16))]
        .map((v) => v.toString(16).padStart(2, '0'))
        .join('');
      previous = value;
    }
    return key;
  };
}
