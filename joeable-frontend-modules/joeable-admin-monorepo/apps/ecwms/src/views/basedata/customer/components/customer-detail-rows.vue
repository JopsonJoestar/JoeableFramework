<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { ChildRow, Details, Issue } from '../customer-details';

import type { ChildTab } from '#/api/basedata/customer/model';

import { computed, nextTick, useTemplateRef } from 'vue';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeTableAction } from '@joeable/ui';

import { selectDefault } from '../customer-details';
import DetailForm from './customer-detail-form.vue';

const props = defineProps<{
  tab: ChildTab;
  readonly: boolean;
  issue?: Issue;
}>();
const details = defineModel<Details>({ required: true });
const { hasPermission } = useSysRights();
const container = useTemplateRef<HTMLDivElement>('container');
const rows = computed(() => details.value[props.tab]);
const keys = new WeakMap<object, number>();
let next = 0;
function keyFor(row: object) {
  let key = keys.get(row);
  if (key === undefined) {
    key = next++;
    keys.set(row, key);
  }
  return key;
}
function change(row: ChildRow, patch: Partial<ChildRow>) {
  Object.assign(row, patch);
  if ('defaulted' in row && 'defaulted' in patch) {
    selectDefault(details.value.banks, row, !!patch.defaulted);
  }
}
function remove(index: number): JoeTableActionItem[] {
  return [
    {
      key: 'remove',
      type: 'delete',
      text: $t('partner.remove'),
      onClick: () => {
        details.value[props.tab].splice(index, 1);
      },
    },
  ];
}
async function locate(index: number) {
  await nextTick();
  const row = container.value?.querySelector<HTMLElement>(
    `[data-row="${index}"]`,
  );
  row?.scrollIntoView({ block: 'center' });
  row
    ?.querySelector<HTMLInputElement>('input:enabled')
    ?.focus({ preventScroll: true });
}
defineExpose({ locate });
</script>
<template>
  <div ref="container" class="@container space-y-3">
    <p
      v-if="rows.length === 0"
      class="py-8 text-center text-sm text-muted-foreground"
    >
      {{ $t('partner.noDetails') }}
    </p>
    <article
      v-for="(row, index) in rows"
      :key="keyFor(row)"
      :data-row="index"
      class="@container rounded-lg border p-3 @[520px]:p-4"
      :class="{
        'border-destructive': issue?.tab === tab && issue.index === index,
      }"
    >
      <div class="mb-3 flex flex-wrap items-center gap-3">
        <span
          class="rounded bg-muted px-2 py-1 text-xs font-medium tabular-nums"
        >
          {{ String(index + 1).padStart(2, '0') }}
        </span>
        <span
          v-if="issue?.tab === tab && issue.index === index"
          role="alert"
          class="text-sm text-destructive"
        >
          {{
            $t('partner.invalidRow', {
              index: index + 1,
              reason: $t(issue.reason),
            })
          }}
        </span>
        <div v-if="!readonly" class="ms-auto">
          <JoeTableAction
            :actions="remove(index)"
            :has-permission="hasPermission"
            :more-text="$t('common.action.more')"
          />
        </div>
      </div>
      <DetailForm
        :key="readonly ? 'view' : 'edit'"
        :row="row"
        :readonly="readonly"
        @change="change(row, $event)"
      />
    </article>
  </div>
</template>
