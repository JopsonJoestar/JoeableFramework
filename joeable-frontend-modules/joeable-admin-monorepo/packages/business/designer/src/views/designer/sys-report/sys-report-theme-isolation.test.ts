// @vitest-environment node
import { readFileSync } from 'node:fs';

import { expect, it } from 'vitest';
import { compileStyle, parse } from 'vue/compiler-sfc';

it.each([
  ['components/sys-report-batch-fields.vue', '.warn'],
  ['components/sys-report-editor.vue', '.print-status.warning'],
  ['components/print-diagnostics.vue', '.attention'],
])('深色警告仅作用于报表内部控件 %s', (filename, target) => {
  const source = readFileSync(new URL(filename, import.meta.url), 'utf8');
  const css = parse(source)
    .descriptor.styles.map((block) => {
      const result = compileStyle({
        filename,
        id: 'data-v-report',
        scoped: block.scoped,
        source: block.content,
      });
      expect(result.errors).toEqual([]);
      return result.code;
    })
    .join('\n');
  expect(css).not.toMatch(/(?:^|[},])\s*(?:html)?\.dark\s*[{,]/m);
  expect(css).toContain(`${target}[data-v-report]`);
  expect(css).toMatch(
    /html\.dark [^{]+\[data-v-report\]\s*\{\s*color:\s*#fbbf24/,
  );
});
