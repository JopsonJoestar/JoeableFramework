<script setup lang="ts">
import type { Kind, Trial } from '#/api/rule/shared/configuration/model';

import { computed, ref } from 'vue';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { Button, Pagination, Tag } from 'antdv-next';

import { title } from '../rule-forms';
const props = defineProps<{ kind: Kind; result: Trial }>();
const { result } = props;
const wave = props.kind === 'wave';
const candidates = ref(false);
const page = ref(1);
const stats = ['requested', 'assigned', 'remaining'] as const;
function rank(keys: string[]) {
  return (
    keys
      .map((pair) => {
        const k = pair.indexOf('=');
        const value = pair.slice(k + 1);
        return `${title(`code${pair.slice(0, k)}`)} · ${
          ['NO', 'YES'].includes(value) ? title(value) : value
        }`;
      })
      .join('  /  ') || '—'
  );
}
const accepted = wave
  ? result.waves.map((group, i) => ({
      key: `${i + 1} · ${group.ruleName}`,
      size: group.orders.length,
      groupValues: [
        result.customerNames[group.entrusterId] ?? '—',
        result.customerNames[group.carrierId] ?? '—',
        `${title('bonded')} · ${title(group.bonded ? 'YES' : 'NO')}`,
        ...Object.entries(group.attributes).map(
          ([k, v]) => `${title(`code${k}`)} · ${v}`,
        ),
      ].join(' / '),
      orders: group.orders.join(', '),
    }))
  : result.allocations.map((row) => ({
      key: props.kind === 'put' ? row.bin : row.key,
      wareBinId: row.bin,
      qty: row.qty,
      mode: title(row.mode),
      ranking: rank(row.ranking),
    }));
const all = result.candidates.map((row) => ({
  key: props.kind === 'put' ? row.bin : row.key,
  wareBinId: row.bin,
  available: row.available,
  reason: title(`r${row.reason}`),
  ranking: rank(row.ranking),
}));
const rows = computed(() => (candidates.value ? all : accepted));
const visible = computed(() =>
  rows.value.slice((page.value - 1) * 20, page.value * 20),
);
function grid(names: string[]) {
  return useVbenVxeGrid({
    gridClass: 'p-0',
    gridOptions: {
      height: 'auto',
      pagerConfig: { enabled: false },
      virtualYConfig: { enabled: false },
      showOverflow: false,
      border: true,
      columns: names.map((name) => ({
        field: name,
        title: title(name),
        minWidth: ['groupValues', 'orders', 'ranking'].includes(name)
          ? 230
          : 115,
        slots: name === 'orders' ? { default: 'orders' } : undefined,
      })),
    },
  })[0];
}
const bin = props.kind === 'pick' ? ['wareBinId'] : [];
const Recommendation = grid(
  wave
    ? ['key', 'size', 'groupValues', 'orders']
    : ['key', ...bin, 'qty', 'mode', 'ranking'],
);
const Candidates = grid(['key', ...bin, 'available', 'reason', 'ranking']);
function change(next: boolean) {
  page.value = 1;
  candidates.value = next;
}
</script>
<template>
  <section class="mt-4 border-t pt-3">
    <div class="flex flex-wrap items-center gap-2">
      <h3 class="font-semibold">{{ title('matched') }}</h3>
      <Tag v-for="(rule, i) in result.snapshots" :key="i" color="blue">
        {{ rule.ruleName }} · {{ title('rulePriority') }}
        {{ rule.rulePriority }}
      </Tag>
      <Tag v-if="!result.snapshots.length" color="orange">
        {{ title('rUNMATCHED') }}
      </Tag>
    </div>
    <div class="my-3 flex flex-wrap gap-x-8 gap-y-2 rounded-lg bg-muted p-3">
      <div v-for="s in stats" :key="s" class="min-w-24">
        <p class="text-xs text-muted-foreground">{{ title(s) }}</p>
        <strong
          class="text-lg tabular-nums"
          :class="
            s === 'remaining' && result.remaining
              ? 'text-orange-600'
              : 'text-foreground'
          "
        >
          {{ result[s] }}
        </strong>
      </div>
    </div>
    <div class="mb-3 flex flex-wrap items-center gap-1">
      <span class="me-2 text-sm font-semibold">{{ title('process') }}</span>
      <Tag
        v-for="step in result.steps"
        :key="step.reason"
        :color="step.reason === 'ELIGIBLE' ? 'green' : undefined"
      >
        {{ title(`r${step.reason}`) }} · {{ step.count }}
      </Tag>
    </div>
    <div
      v-if="result.triggers.length"
      class="mb-3 flex flex-wrap gap-1 text-xs"
    >
      {{ title('next')
      }}<Tag v-for="(time, i) in result.triggers" :key="i">{{ time }}</Tag>
    </div>
    <div class="mb-2 flex gap-2">
      <Button :type="candidates ? 'text' : 'primary'" @click="change(false)">
        {{ title(wave ? 'waves' : 'allocations') }} ({{ accepted.length }})
      </Button>
      <Button :type="candidates ? 'primary' : 'text'" @click="change(true)">
        {{ title('candidates') }} ({{ all.length }})
      </Button>
    </div>
    <div class="h-72">
      <Candidates v-if="candidates" :table-data="visible" />
      <Recommendation v-else :table-data="visible">
        <template #orders="{ row }">
          <details>
            <summary class="cursor-pointer">
              {{ title('orders') }} ({{ row.size }})
            </summary>
            <p class="break-words">{{ row.orders }}</p>
          </details>
        </template>
      </Recommendation>
    </div>
    <Pagination
      v-if="rows.length > 20"
      v-model:current="page"
      size="small"
      :total="rows.length"
      :page-size="20"
      :show-size-changer="false"
    />
  </section>
</template>
