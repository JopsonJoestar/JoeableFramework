<script setup lang="ts">
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';
import type { JoeTableActionItem } from '@joeable/ui';

import type { ContractRow } from '#/api/cost/contract/model';
import type { RateRow } from '#/api/cost/rate/model';
import type { TermAction } from '#/api/cost/shared/terms/model';

import { computed, nextTick, onScopeDispose, shallowRef, watch } from 'vue';
import { useRouter } from 'vue-router';

import { Page } from '@vben/common-ui';
import { Plus, RotateCw } from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { formatDateTime } from '@joeable/core/utils/date-util';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, message, Modal, Tag } from 'antdv-next';

import {
  changeContract,
  contractPage,
  getContract,
  reviseContract,
} from '#/api/cost/contract';
import { changeRate, getRate, ratePage } from '#/api/cost/rate';

import ContractEditor from '../../../contract/components/cost-contract-editor.vue';
import RateEditor from '../../../rate/components/cost-rate-editor.vue';
import Trial from '../../../rate/components/cost-rate-trial-modal.vue';
import { filters, label } from '../cost-term-fields';

const props = defineProps<{ type: 'Contract' | 'Rate' }>();
const contract = props.type === 'Contract';
type Row = ContractRow | RateRow;
type Mode = 'create' | 'detail' | 'edit';
const prefix = `Ecwms:Cost:${props.type}:`;
const { hasPermission } = useSysRights();
const { isMobile } = usePreferences();
const router = useRouter();
const rateEditor = shallowRef<{ mode: Mode; row?: RateRow }>();
const contractEditor = shallowRef<{ mode: Mode; row?: ContractRow }>();
const trial = shallowRef<RateRow>();
const { actionWidth, maxVisible } = useTableActions();
const { gridClass, loadingRows, failed, proxyConfig } = usePageQuery<
  Record<string, unknown>,
  Row
>((page, filters, signal) => {
  const params = {
    ...filters,
    page: page.currentPage,
    pageSize: page.pageSize,
    enabled:
      typeof filters.enabled === 'number' ? filters.enabled === 1 : undefined,
    audited:
      typeof filters.audited === 'number' ? filters.audited === 1 : undefined,
  };
  return contract ? contractPage(params, signal) : ratePage(params, signal);
});
const columns = computed<VxeTableGridOptions<Row>['columns']>(() => [
  {
    field: contract ? 'contractName' : 'rateName',
    title: label(contract ? 'contractName' : 'rateName'),
    align: 'left',
    minWidth: 205,
    slots: { default: 'name' },
  },
  {
    field: 'enabled',
    title: $t('common.field.status'),
    width: 150,
    slots: { default: 'state' },
  },
  { field: 'warehouseName', title: label('warehouseId'), minWidth: 145 },
  {
    field: 'ieTag',
    title: label('ieTag'),
    width: 104,
    slots: { default: 'direction' },
  },
  ...(contract
    ? [
        { field: 'entrusterName', title: label('entrusterId'), minWidth: 150 },
        {
          field: 'costCustomerName',
          title: label('costCustomerId'),
          minWidth: 150,
        },
        { field: 'shipperName', title: label('shipperId'), minWidth: 125 },
        {
          field: 'settlementDay',
          title: label('settlementDay'),
          minWidth: 100,
        },
      ]
    : [
        {
          field: 'costRateCode',
          title: label('costRateCode'),
          minWidth: 130,
          slots: { default: 'code' },
        },
        {
          field: 'costBasis',
          title: label('costBasis'),
          minWidth: 100,
          slots: { default: 'basis' },
        },
        {
          field: 'chargeScope',
          title: label('chargeScope'),
          minWidth: 120,
          slots: { default: 'scope' },
        },
        {
          field: 'formulaCode',
          title: label('formulaCode'),
          minWidth: 132,
          slots: { default: 'formula' },
        },
        { field: 'price', title: label('price'), minWidth: 110 },
      ]),
  { field: 'currencyCode', title: label('currencyCode'), width: 90 },
  {
    field: 'effectiveStartTime',
    title: label('validity'),
    minWidth: 145,
    slots: { default: 'validity' },
  },
  { field: 'createName', title: $t('goods.createName'), width: 120 },
  {
    field: 'createTime',
    title: $t('common.field.createTime'),
    width: 176,
    slots: { default: 'created' },
  },
  { field: 'updateName', title: $t('goods.updateName'), width: 120 },
  {
    field: 'updateTime',
    title: $t('common.field.updateTime'),
    width: 176,
    slots: { default: 'updated' },
  },
  {
    field: 'operation',
    title: $t('common.field.operation'),
    fixed: 'right',
    width: isMobile.value ? 76 : actionWidth.value,
    slots: { default: 'actions' },
  },
]);
const [Grid, grid] = useVbenVxeGrid<Row>({
  gridClass,
  tableTitle: label(props.type),
  formOptions: { schema: filters(contract) },
  gridOptions: {
    height: 'auto',
    cellConfig: { height: 58 },
    rowConfig: {
      keyField: contract ? 'costContractId' : 'costRateId',
      isHover: true,
    },
    pagerConfig: {
      enabled: true,
      pageSize: 20,
      pageSizes: [10, 20, 50, 100],
      pagerCount: 5,
    },
    toolbarConfig: { custom: true },
    columns: columns.value,
    proxyConfig: proxyConfig((): Record<string, unknown> =>
      grid.formApi.getLatestSubmissionValues(),
    ),
  },
});
watch(loadingRows, (v) => grid.setLoading(v));
watch(columns, (v) => grid.setGridOptions({ columns: v }));
let request: AbortController | undefined;
let scroll: undefined | { scrollLeft: number; scrollTop: number };
onScopeDispose(() => request?.abort());
async function open(mode: Mode, id?: string) {
  request?.abort();
  request = new AbortController();
  const { signal } = request;
  if (!contractEditor.value) scroll = grid.grid.getScroll();
  if (contract) {
    const row = id ? await getContract(id, signal) : undefined;
    if (!signal.aborted) contractEditor.value = { mode, row };
  } else {
    const row = id ? await getRate(id, signal) : undefined;
    if (!signal.aborted) rateEditor.value = { mode, row };
  }
}
async function close(saved: boolean) {
  request?.abort();
  contractEditor.value = undefined;
  rateEditor.value = undefined;
  await nextTick();
  if (saved) await grid.query();
  if (scroll) await grid.grid.scrollTo(scroll.scrollLeft, scroll.scrollTop);
}
function change(row: Row, action: 'revise' | TermAction, text: string) {
  Modal.confirm({
    title: $t('common.message.confirmAction', {
      action: text,
      name: 'contractName' in row ? row.contractName : row.rateName,
    }),
    content:
      action === 'audit' &&
      !row.auditTime &&
      'revisionNo' in row &&
      row.revisionNo > 1
        ? label('revisionWarning')
        : undefined,
    okText: text,
    okType: action === 'delete-by-id' ? 'danger' : 'primary',
    async onOk() {
      const params = {
        version: row.version,
        ...(action === 'audit' ? { audit: !row.auditTime } : {}),
        ...(action === 'enabled' ? { enabled: !row.enabled } : {}),
      };
      let draftId: string | undefined;
      if ('costContractId' in row) {
        const data = { ...params, costContractId: row.costContractId };
        if (action === 'revise') draftId = await reviseContract(data);
        else await changeContract(action, data);
      } else if (action !== 'revise')
        await changeRate(action, { ...params, costRateId: row.costRateId });
      message.success($t('common.message.saved'));
      await grid.query();
      if (
        draftId &&
        hasPermission(`${prefix}UpdateById`) &&
        hasPermission(`${prefix}GetById`)
      )
        await open('edit', draftId);
    },
  });
}
function actions(row: Row): JoeTableActionItem[] {
  const draft = !row.auditTime;
  const id = 'costContractId' in row ? row.costContractId : row.costRateId;
  const toggle = row.enabled ? 'disable' : 'enable';
  const audit = label(draft ? 'audit' : 'withdraw');
  return [
    {
      key: 'view',
      type: 'view',
      text: $t('common.action.detail'),
      auth: `${prefix}GetById`,
      onClick: () => open('detail', id),
    },
    {
      key: 'edit',
      type: 'edit',
      text: $t('common.action.edit'),
      auth: `${prefix}UpdateById`,
      ifShow: draft && hasPermission(`${prefix}GetById`),
      onClick: () => open('edit', id),
    },
    {
      key: 'audit',
      text: audit,
      auth: `${prefix}Audit`,
      onClick: () => change(row, 'audit', audit),
    },
    {
      key: 'trial',
      text: label('trial'),
      auth: 'Ecwms:Cost:Rate:Simulate',
      ifShow: !contract,
      onClick: () => {
        if ('costRateId' in row) trial.value = row;
      },
    },
    {
      key: toggle,
      type: toggle,
      text: $t(`common.action.${toggle}`),
      auth: `${prefix}Enabled`,
      onClick: () => change(row, 'enabled', $t(`common.action.${toggle}`)),
    },
    {
      key: 'revise',
      text: label('revise'),
      auth: 'Ecwms:Cost:Contract:Revise',
      ifShow: contract && !draft,
      onClick: () => change(row, 'revise', label('revise')),
    },
    {
      key: 'history',
      text: label('history'),
      auth: 'Ecwms:Cost:Bill:Page',
      ifShow: contract,
      onClick: () =>
        void router.push({ path: '/cost/bill', query: { costContractId: id } }),
    },
    {
      key: 'delete',
      type: 'delete',
      text: $t('common.action.delete'),
      auth: `${prefix}DeleteById`,
      ifShow: draft,
      onClick: () => change(row, 'delete-by-id', $t('common.action.delete')),
    },
  ];
}
</script>
<template>
  <Page auto-content-height>
    <div v-show="!contractEditor" class="@container h-full min-h-0 min-w-0">
      <Grid>
        <template #toolbar-tools>
          <Button
            v-if="hasPermission(`${prefix}Create`)"
            type="primary"
            @click="open('create')"
          >
            <template #icon><Plus class="size-4" /></template>
            {{ $t('common.action.add') }}
          </Button>
          <Button
            type="text"
            :title="$t('common.action.refresh')"
            @click="grid.query()"
          >
            <template #icon><RotateCw class="size-4" /></template>
          </Button>
        </template>
        <template #name="{ row }">
          <div class="truncate font-medium">
            {{ 'contractName' in row ? row.contractName : row.rateName }}
          </div>
          <div class="truncate text-xs text-muted-foreground">
            {{ 'contractNo' in row ? row.contractNo : row.rateNo }}
            <span v-if="'revisionNo' in row">· V{{ row.revisionNo }}</span>
          </div>
        </template>
        <template #state="{ row }">
          <Tag :color="row.auditTime ? 'blue' : 'default'">
            {{ label(row.auditTime ? 'approved' : 'draft') }}
          </Tag>
          <Tag :color="row.enabled ? 'green' : 'default'">
            {{
              $t(
                row.enabled
                  ? 'common.status.enabled'
                  : 'common.status.disabled',
              )
            }}
          </Tag>
        </template>
        <template #validity="{ row }">
          <div>{{ row.effectiveStartTime }}</div>
          <div class="text-muted-foreground">
            {{ row.effectiveEndTime ?? label('openEnded') }}
          </div>
        </template>
        <template #direction="{ row }">
          <JoeDictTag dict-code="COST_DIRECTION" :code="row.ieTag" />
        </template>
        <template #code="{ row }">
          <JoeDictTag
            v-if="'costRateId' in row"
            dict-code="COST_RATE_CODE"
            :code="row.costRateCode"
          />
        </template>
        <template #scope="{ row }">
          <JoeDictTag
            v-if="'costRateId' in row"
            dict-code="CHARGE_SCOPE"
            :code="row.chargeScope"
          />
        </template>
        <template #basis="{ row }">
          <JoeDictTag
            v-if="'costRateId' in row"
            dict-code="COST_BASIS"
            :code="row.costBasis"
          />
        </template>
        <template #formula="{ row }">
          <JoeDictTag
            v-if="'costRateId' in row"
            dict-code="COST_FORMULA"
            :code="row.formulaCode"
          />
        </template>
        <template #created="{ row }">
          {{ formatDateTime(row.createTime) }}
        </template>
        <template #updated="{ row }">
          {{ formatDateTime(row.updateTime) }}
        </template>
        <template #actions="{ row }">
          <JoeTableAction
            :actions="actions(row)"
            :has-permission="hasPermission"
            :max-visible="maxVisible"
            :more-text="$t('common.action.more')"
            align="center"
          />
        </template>
        <template #empty>
          <Button v-if="failed" type="link" @click="grid.query()">
            {{ $t('common.message.retryHint') }}
          </Button>
          <span v-else-if="!loadingRows">{{
            $t('common.message.noMatches')
          }}</span>
        </template>
      </Grid>
    </div>
    <RateEditor v-if="rateEditor" v-bind="rateEditor" @closed="close" />
    <ContractEditor
      v-if="contractEditor"
      :key="contractEditor.row?.costContractId"
      v-bind="contractEditor"
      @closed="close"
      @version="(id) => open('detail', id)"
    />
    <Trial v-if="trial" :row="trial" @closed="trial = undefined" />
  </Page>
</template>
