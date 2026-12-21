<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';

import { bracketMatching } from '@codemirror/language';
import { EditorState } from '@codemirror/state';
import { EditorView, lineNumbers } from '@codemirror/view';
import { $t } from '@joeable/core/locales';

import { jsonTable } from '../engine/datasets';

const props = defineProps<{ modelValue: string; resultPath?: string }>();
const emit = defineEmits<{ 'update:modelValue': [value: string] }>();
const host = ref<HTMLElement>();
const table = ref(false);
const contents = computed(() =>
  table.value ? jsonTable(props.modelValue, props.resultPath) : undefined,
);
function display(value: unknown) {
  if (value === undefined) return '—';
  return typeof value === 'string' ? value : JSON.stringify(value);
}
let editor: EditorView | undefined;
onMounted(() => {
  editor = new EditorView({
    parent: host.value,
    state: EditorState.create({
      doc: props.modelValue,
      extensions: [
        lineNumbers(),
        bracketMatching(),
        EditorView.lineWrapping,
        EditorView.contentAttributes.of({
          'aria-label': $t('designer.rawJson'),
          spellcheck: 'false',
        }),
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
</script>
<template>
  <div>
    <button
      type="button"
      class="mode"
      :aria-pressed="table"
      @click="table = !table"
    >
      {{ table ? $t('designer.editSource') : $t('designer.tableView') }}
    </button>
    <div v-show="!table" ref="host" class="json-input"></div>
    <div v-if="table" class="grid-preview">
      <template v-if="contents">
        <p>{{ $t('designer.showingUpTo50RowsAnd200') }}</p>
        <table>
          <thead>
            <tr>
              <th v-for="k in contents.columns" :key="k">{{ k }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(row, i) in contents.rows" :key="i">
              <td v-for="k in contents.columns" :key="k">
                {{ Object.hasOwn(row, k) ? display(row[k]) : '—' }}
              </td>
            </tr>
          </tbody>
        </table>
      </template>
      <p v-else role="alert">
        {{ $t('designer.checkTheJsonThePathMustPoint') }}
      </p>
    </div>
  </div>
</template>
<style scoped>
.mode {
  color: hsl(var(--primary));
  margin-bottom: 4px;
  cursor: pointer;
}
.grid-preview {
  height: 260px;
  overflow: auto;
}
.grid-preview :is(th, td) {
  border: 1px solid hsl(var(--border));
  padding: 4px 8px;
  white-space: nowrap;
}
.json-input {
  border: 1px solid var(--ant-color-border, #d9d9d9);
  border-radius: 6px;
}
.json-input :deep(.cm-editor) {
  height: 260px;
  font-size: 13px;
}
.json-input :deep(.cm-scroller) {
  overflow: auto;
}
</style>
