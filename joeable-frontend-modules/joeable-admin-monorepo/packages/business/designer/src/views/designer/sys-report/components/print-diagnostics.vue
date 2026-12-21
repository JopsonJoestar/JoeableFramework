<script setup lang="ts">
import type {
  ReportDefinition,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';
import type {
  Diagnostics,
  PrintFinding,
  PrintFix,
} from '../engine/print-diagnostics';

import { computed } from 'vue';

import { $t } from '@joeable/core/locales';
import { Button } from 'antdv-next';

import { rangeAddress } from '../engine/grid';
import {
  checkStaticText,
  mm,
  percent,
  proposePrintFix,
} from '../engine/print-diagnostics';

const props = defineProps<{
  info: Diagnostics;
  sheet: ReportSheet;
  definition: ReportDefinition;
}>();
defineEmits<{ locate: [item: PrintFinding]; fix: [fix: PrintFix] }>();
const findings = computed(() => {
  const ctx = document.createElement('canvas').getContext('2d');
  return ctx
    ? [...props.info.findings, ...checkStaticText(props.sheet, props.info, ctx)]
    : props.info.findings;
});
const options = computed(() =>
  props.info.fixes.map((fix) => {
    const title = (() => {
      if (fix.kind === 'trim') {
        return $t('designer.trimAreaAndSyncFooter');
      }
      if (fix.kind === 'fit') {
        return $t('designer.fitDetailColumns');
      }
      return $t('designer.switchToLandscape');
    })();
    try {
      const { after } = proposePrintFix(
        props.definition,
        props.sheet,
        fix,
        props.info,
      );
      return {
        fix,
        title,
        hint: `${percent(props.info.scale)} → ${percent(
          after.scale,
        )}${after.split ? $t('designer.horizontalPageBreak') : ''}`,
        disabled: false,
      };
    } catch (error) {
      return {
        fix,
        title,
        hint:
          error instanceof Error ? error.message : $t('designer.checkManually'),
        disabled: true,
      };
    }
  }),
);
</script>
<template>
  <div class="diagnosis">
    <dl>
      <dt>{{ $t('designer.availableWidth') }}</dt>
      <dd>{{ mm(info.available) }}</dd>
      <dt>{{ $t('designer.printWidth') }}</dt>
      <dd>{{ mm(info.total) }}</dd>
      <template v-if="info.excess > 0">
        <dt>{{ $t('designer.overflow') }}</dt>
        <dd class="attention">{{ mm(info.excess * sheet.print.scale) }}</dd>
      </template>
      <dt>{{ $t('designer.configuredEstimated') }}</dt>
      <dd>
        {{ percent(sheet.print.scale) }} /
        {{ info.blank ? $t('designer.noContent') : percent(info.scale) }}
      </dd>
    </dl>
    <p v-if="info.shrunk || info.split" class="attention">
      {{
        info.split
          ? $t('designer.fitToWidthIsOffExpectHorizontal')
          : info.scale < 0.8
            ? $t('designer.textMayBeTooSmallAfterScaling')
            : $t('designer.reducedToFitThePaperWidth')
      }}
    </p>
    <p v-if="info.uncertain">
      {{ $t('designer.checkOverlaysOrDynamicContentInPreview') }}
    </p>
    <p v-if="!findings.length && !info.warning && !info.blank">
      {{ $t('designer.noLayoutIssuesInTheCurrentArea') }}
    </p>
    <div v-for="(item, i) in findings" :key="i" class="finding">
      <div>
        <strong>{{ item.title }}</strong>
        <Button
          type="link"
          size="small"
          :aria-label="
            $t('designer.locateFinding', [item.title, rangeAddress(item.range)])
          "
          @click="$emit('locate', item)"
        >
          {{ $t('designer.locateLabel') }}
        </Button>
      </div>
      <span>{{ item.reason }}</span>
    </div>
    <p v-if="info.omitted > 4">
      {{ $t('designer.total') }} {{ info.omitted }}
      {{ $t('designer.itemsOutsideTheAreaShowingTheFirst') }}
    </p>
    <div
      v-for="({ fix, title, hint, disabled }, i) in options"
      :key="i"
      class="proposal"
    >
      <Button
        size="small"
        block
        :disabled="disabled"
        @click="$emit('fix', fix)"
      >
        {{ title }}<template v-if="!disabled"> · {{ hint }}</template>
      </Button>
      <span v-if="disabled">{{ hint }}</span>
    </div>
    <p v-if="info.warning || findings.length">
      {{ $t('designer.confirmToApplyChangesCheckTheActual') }}
    </p>
  </div>
</template>
<style scoped>
.diagnosis {
  padding: 0 0 10px;
  font-size: 12px;
  line-height: 1.55;
  overflow-wrap: anywhere;
}
.diagnosis dl {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 4px;
  margin: 8px 0;
}
.diagnosis dd {
  margin: 0;
  font-variant-numeric: tabular-nums;
  text-align: right;
  font-weight: 600;
}
.diagnosis span,
.diagnosis p,
.diagnosis dt {
  color: hsl(var(--muted-foreground));
}
.diagnosis p {
  margin: 6px 0;
}
.diagnosis .attention {
  color: #a35407;
}
html.dark .diagnosis .attention {
  color: #fbbf24;
}
.finding {
  padding: 6px 0;
  border-top: 1px solid hsl(var(--border));
}
.finding > div {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.proposal {
  margin-top: 6px;
}
.proposal :deep(button) {
  font-size: 12px;
}
</style>
