<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { LoadRow } from '#/api/locout/load/model';

import { onScopeDispose, shallowRef } from 'vue';
import { useRoute } from 'vue-router';

import { Page } from '@vben/common-ui';
import { Plus } from '@vben/icons';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button } from 'antdv-next';

import { cancelLoad, getLoad, loadPage } from '#/api/locout/load';

import {
  actionsColumn,
  ask,
  col,
  label,
  permit,
  useLocoutExecutionGrid,
} from '../shared/execution/use-locout-execution-grid';
import Editor from './components/locout-load-editor.vue';

defineOptions({ name: 'LocoutLoad' });
const route = useRoute();
const { hasPermission } = useSysRights();
const editor = shallowRef<{
  warehouseId: string;
  detail?: LoadRow;
  readOnly?: boolean;
}>();
let request: AbortController | undefined;
const {
  Grid,
  warehouse,
  refresh,
  failed,
  loadingRows,
  appliedFilters,
  maxVisible,
} = useLocoutExecutionGrid<LoadRow>({
  initialWarehouse:
    typeof route.query.warehouseId === 'string'
      ? route.query.warehouseId
      : undefined,

  title: 'load',
  query: loadPage,
  keyField: 'locoutLoadId',
  dict: 'LOCOUT_STATUS',
  columns: [
    col('locoutLoadNo', 236),
    col('locoutStatus', 128, 'status'),
    col('selectionMode', 130, 'mode'),
    col('vehicleNo'),
    col('driverName'),
    col('loadTime', 190),
    col('totalQty'),
    col('qtyUnit', 90),
    col('totalPiece'),
    col('pieceUnit', 90),
    col('remark', 167),
    actionsColumn,
  ],
});
async function open(row?: LoadRow, readOnly = false) {
  request?.abort();
  const warehouseId = row?.warehouseId ?? (await warehouse());
  if (!warehouseId) return;
  request = new AbortController();
  const { signal } = request;
  const detail = row
    ? await getLoad(warehouseId, row.locoutLoadId, signal)
    : undefined;
  if (!signal.aborted)
    editor.value = {
      warehouseId,
      detail,
      readOnly: readOnly || !!(detail && detail.locoutStatus !== 0),
    };
}
onScopeDispose(() => request?.abort());
function actions(row: LoadRow): JoeTableActionItem[] {
  return [
    {
      key: 'detail',
      type: 'view',
      text: $t('common.action.detail'),
      auth: permit('Load', 'GetById'),
      onClick: () => open(row, true),
    },
    {
      key: 'edit',
      text: label('process'),
      auth: permit('Load', 'GetById'),
      ifShow:
        row.locoutStatus === 0 &&
        (hasPermission(permit('Load', 'UpdateById')) ||
          hasPermission(permit('Load', 'Confirm'))),
      onClick: () => open(row),
    },
    {
      key: 'cancel',
      text: label('void'),
      auth: permit('Load', 'Cancel'),
      ifShow: row.locoutStatus === 0,
      onClick: () =>
        ask(label('void'), row.locoutLoadNo, async () => {
          await cancelLoad(row);
          await refresh();
        }),
    },
  ];
}
</script>
<template>
  <Page auto-content-height>
    <Grid>
      <template #toolbar-tools>
        <Button
          v-if="
            hasPermission(permit('Load', 'Candidates')) &&
            (hasPermission(permit('Load', 'Create')) ||
              hasPermission(permit('Load', 'Confirm')))
          "
          type="primary"
          :disabled="loadingRows"
          @click="open()"
        >
          <template #icon><Plus class="size-4" /></template>
          <span>{{ label('newLoad') }}</span>
        </Button>
      </template>
      <template #status="{ row }">
        <JoeDictTag dict-code="LOCOUT_STATUS" :code="row.locoutStatus" />
      </template>
      <template #mode="{ row }">
        <JoeDictTag dict-code="LOAD_SELECTION" :code="row.selectionMode" />
      </template>
      <template #actions="{ row }">
        <JoeTableAction
          :actions="actions(row)"
          :has-permission="hasPermission"
          :more-text="$t('common.action.more')"
          :max-visible="maxVisible ?? 2"
          align="center"
        />
      </template>
      <template #empty>
        <Button v-if="failed" type="link" @click="refresh">
          {{ $t('common.message.retryHint') }}
        </Button>
        <span v-else-if="!loadingRows">{{
          appliedFilters?.warehouseId
            ? $t('common.message.noMatches')
            : label('selectWarehouse')
        }}</span>
      </template>
    </Grid>
    <Editor
      v-if="editor"
      v-bind="editor"
      @closed="editor = undefined"
      @success="refresh"
    />
  </Page>
</template>
