<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue';

import { autocompletion, completionKeymap } from '@codemirror/autocomplete';
import { bracketMatching } from '@codemirror/language';
import { setDiagnostics } from '@codemirror/lint';
import { EditorState } from '@codemirror/state';
import { EditorView, keymap, lineNumbers } from '@codemirror/view';
import { $t } from '@joeable/core/locales';
import { Button, message, Select } from 'antdv-next';

import { doValidateExpression } from '../../../../api/designer/sys-report';
const props = defineProps<{
  modelValue: string;
  completions: string[];
  references?: Array<{ label: string; value: string }>;
}>();
const emit = defineEmits<{ 'update:modelValue': [value: string] }>();
const functions = [
  [
    $t('designer.condition'),
    'row.amount > 0 ? row.amount : 0',
    $t('designer.conditionalHint'),
  ],
  ['SUM', 'SUM(data.items.amount)', $t('designer.sumHint')],
  ['AVG', 'AVG(data.items.amount)', $t('designer.averageHint')],
  ['COUNT', 'COUNT(data.items.amount)', $t('designer.countHint')],
  ['MIN', 'MIN(data.items.amount)', $t('designer.minHint')],
  ['MAX', 'MAX(data.items.amount)', $t('designer.maxHint')],
  ['ROUND', 'ROUND(row.amount, 2)', $t('designer.roundHint')],
  ['ABS', 'ABS(row.amount)', $t('designer.absoluteHint')],
  ['ROWNO', 'ROWNO()', $t('designer.rowNumberHint')],
  ['string.length', 'string.length(row.name)', $t('designer.lengthHint')],
  [
    'string.contains',
    $t('designer.containsExample'),
    $t('designer.containsHint'),
  ],
  [
    'string.startsWith',
    $t('designer.startsWithExample'),
    $t('designer.startsWithHint'),
  ],
  [
    'string.endsWith',
    $t('designer.endsWithExample'),
    $t('designer.endsWithHint'),
  ],
  [
    'string.substring',
    'string.substring(row.name, 0, 2)',
    $t('designer.substringHint'),
  ],
];
function insert(value: unknown) {
  if (typeof value !== 'string' || !editor) return;
  const range = editor.state.selection.main;
  editor.dispatch({
    changes: { from: range.from, to: range.to, insert: value },
    selection: { anchor: range.from + value.length },
  });
  editor.focus();
}
const host = ref<HTMLElement>();
let editor: EditorView | undefined;
const checking = ref(false);
onMounted(() => {
  editor = new EditorView({
    parent: host.value,
    state: EditorState.create({
      doc: props.modelValue,
      extensions: [
        lineNumbers(),
        bracketMatching(),
        keymap.of(completionKeymap),
        autocompletion({
          override: [
            (context) => {
              const word = context.matchBefore(/[\w.]+/);
              return {
                from: word?.from ?? context.pos,
                options: [
                  ...props.completions,
                  'SUM(',
                  'AVG(',
                  'COUNT(',
                  'MIN(',
                  'MAX(',
                  'ROUND(',
                  'ABS(',
                  'ROWNO(',
                ].map((label) => ({
                  label,
                  type: label.endsWith('(') ? 'function' : 'variable',
                })),
              };
            },
          ],
        }),
        EditorView.lineWrapping,
        EditorView.updateListener.of((update) => {
          if (update.docChanged)
            emit('update:modelValue', update.state.doc.toString());
        }),
      ],
    }),
  });
});
watch(
  () => props.modelValue,
  (value) => {
    if (editor && editor.state.doc.toString() !== value)
      editor.dispatch({
        changes: { from: 0, to: editor.state.doc.length, insert: value },
      });
  },
);
onBeforeUnmount(() => editor?.destroy());
async function validate() {
  checking.value = true;
  try {
    await doValidateExpression(props.modelValue);
    if (editor) editor.dispatch(setDiagnostics(editor.state, []));
    message.success($t('designer.expressionSyntaxAndFunctionsAreValid'));
  } catch (error) {
    if (editor)
      editor.dispatch(
        setDiagnostics(editor.state, [
          {
            from: 0,
            to: editor.state.doc.length,
            severity: 'error',
            message:
              error instanceof Error
                ? error.message
                : $t('designer.expressionValidationFailed'),
          },
        ]),
      );
  } finally {
    checking.value = false;
  }
}
</script>
<template>
  <div class="report-expression">
    <div ref="host" :aria-label="$t('designer.reportExpressionEditor')"></div>
    <Select
      :placeholder="$t('designer.insertFieldOrParameter')"
      :value="undefined"
      :options="completions.map((value) => ({ label: value, value }))"
      show-search
      class="w-full"
      @change="insert"
    />
    <Select
      v-if="references?.length"
      :placeholder="$t('designer.insertCellReference')"
      :value="undefined"
      :options="references"
      show-search
      class="w-full"
      @change="insert"
    />
    <details>
      <summary>{{ $t('designer.functionsAndExamples') }}</summary>
      <p>{{ $t('designer.clickAnExampleToInsertItReplace') }}</p>
      <div v-for="item in functions" :key="item[0]">
        <Button size="small" @click="insert(item[1])">
          {{ item[0] }}
        </Button>
        <small>
          {{ item[2] }}
        </small>
      </div>
    </details>
    <Button
      size="small"
      :loading="checking"
      :disabled="!modelValue.trim()"
      @click="validate"
    >
      {{ $t('designer.validateExpression') }}
    </Button>
  </div>
</template>
<style scoped>
.report-expression {
  border: 1px solid hsl(var(--border, 220 13% 91%));
  border-radius: 4px;
  padding: 6px;
}
.report-expression :deep(.cm-editor) {
  min-height: 72px;
  max-height: 160px;
  overflow: auto;
  font-size: 12px;
}
.report-expression :deep(.cm-content) {
  font-family: monospace;
}
</style>
