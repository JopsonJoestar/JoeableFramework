import type { Ref } from 'vue';

import type {
  Merge,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';

import { ref, watch } from 'vue';

import { useVbenForm, z } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { message } from 'antdv-next';

import { paperOptions, paperPreset, paperPresets } from '../engine/paper';

export function usePrintSettings(
  props: { selection: Merge },
  currentSheet: Ref<ReportSheet>,
  tab: Ref<string>,
  emitChange: () => void,
) {
  function patchPrint(patch: Partial<ReportSheet['print']>) {
    Object.assign(currentSheet.value.print, patch);
    emitChange();
  }
  function printValues() {
    const print = currentSheet.value.print;
    return {
      ...print,
      fitWidth: print.fitWidth !== false,
      centerHorizontally: !!print.centerHorizontally,
      printBackgroundImage: print.printBackgroundImage !== false,
      paper: paperPreset(print)?.value ?? '自定义',
      orientation: print.width > print.height ? 'landscape' : 'portrait',
      percent: print.scale * 100,
      rangeMode: print.rangeMode ?? 'AUTO',
    };
  }
  function updatePrintValues(
    values: Record<string, unknown>,
    changed: string[],
  ) {
    const patch: Partial<ReportSheet['print']> = {};
    for (const key of changed) {
      if (key === 'paper') {
        if (values.paper !== printValues().paper)
          choosePaper(String(values.paper));
      } else if (key === 'orientation') {
        if (values.orientation !== printValues().orientation)
          Object.assign(patch, {
            width: currentSheet.value.print.height,
            height: currentSheet.value.print.width,
          });
      } else if (key === 'percent') {
        if (
          typeof values.percent === 'number' &&
          values.percent / 100 !== currentSheet.value.print.scale
        )
          patch.scale = values.percent / 100;
      } else if (key === 'rangeMode') {
        if (
          values.rangeMode !== (currentSheet.value.print.rangeMode ?? 'AUTO')
        ) {
          patch.rangeMode = values.rangeMode as 'AUTO' | 'MANUAL';
          if (patch.rangeMode === 'MANUAL' && !currentSheet.value.print.range)
            patch.range = { ...props.selection };
        }
      } else if (
        [
          'centerHorizontally',
          'fitWidth',
          'footer',
          'header',
          'height',
          'marginBottom',
          'marginLeft',
          'marginRight',
          'marginTop',
          'printBackgroundImage',
          'repeatHeaderRows',
          'width',
        ].includes(key)
      ) {
        const value = values[key];
        if (
          value !== undefined &&
          value !== null &&
          value !== currentSheet.value.print[key as keyof ReportSheet['print']]
        )
          Object.assign(
            patch,
            { [key]: value },
            key === 'width' || key === 'height' ? { paper: '自定义' } : {},
          );
      }
    }
    if (Object.keys(patch).length > 0) patchPrint(patch);
  }
  let printApply = Promise.resolve(true);
  let initialPrintValues: Record<string, unknown> = {};
  function applyPrintValues(): Promise<boolean> {
    const result = printApply.then(savePrintValues);
    printApply = result.catch(() => false);
    return result;
  }
  async function savePrintValues() {
    const owner = currentSheet.value.sysReportSheetId;
    const state = JSON.stringify(currentSheet.value.print);
    const initial = { ...initialPrintValues };
    const values = await printFormApi.getValues();
    const changed = Object.keys(values).filter(
      (key) => values[key] !== initial[key],
    );
    if (changed.length === 0) return true;
    const validation = await printFormApi.validate();
    if (!validation.valid) {
      const field = Object.keys(validation.errors)[0];
      openSections.value.add(
        (() => {
          if (field?.startsWith('margin')) {
            return 'margin';
          }
          if (field === 'percent') {
            return 'scale';
          }
          if (field === 'repeatHeaderRows') {
            return 'repeat';
          }
          return 'paper';
        })(),
      );
      return false;
    }
    if (
      owner !== currentSheet.value.sysReportSheetId ||
      state !== JSON.stringify(currentSheet.value.print)
    )
      return false;
    updatePrintValues(values, changed);
    return true;
  }
  const pageSections = [
    { key: 'diagnostics', label: $t('designer.printDiagnostics') },
    { key: 'paper', label: $t('designer.paperAndOrientation') },
    { key: 'margin', label: $t('designer.margins') },
    { key: 'range', label: $t('designer.printArea') },
    { key: 'scale', label: $t('designer.scaleAndCenter') },
    { key: 'pagination', label: $t('designer.pageBreaksLabel') },
    { key: 'repeat', label: $t('designer.repeatHeader') },
    { key: 'fixed', label: $t('designer.fixedFooter') },
    { key: 'decoration', label: $t('designer.headersAndFooters') },
    { key: 'background', label: $t('designer.overlayAndBackground') },
  ];
  const openSections = ref(new Set(['paper']));
  function toggleSection(key: string) {
    if (openSections.value.has(key)) openSections.value.delete(key);
    else openSections.value.add(key);
  }
  const [PrintForm, printFormApi] = useVbenForm({
    compact: true,
    scrollToFirstError: true,
    showDefaultActions: false,
    submitOnEnter: false,
    wrapperClass: 'grid-cols-1',
    commonConfig: { componentProps: { class: 'w-full' } },
    handleValuesChange(_values, changed) {
      if (
        changed.some((key) =>
          [
            'centerHorizontally',
            'fitWidth',
            'orientation',
            'paper',
            'printBackgroundImage',
            'rangeMode',
          ].includes(key),
        )
      )
        void applyPrintValues();
    },
    schema: [
      {
        fieldName: 'paper',
        formItemClass: 'setting-paper',
        label: $t('designer.paper'),
        component: 'Select',
        componentProps: {
          options: paperOptions(),
          showSearch: true,
          optionFilterProp: 'label',
          popupMatchSelectWidth: 300,
        },
      },
      {
        fieldName: 'orientation',
        formItemClass: 'setting-paper',
        label: $t('designer.orientation'),
        component: 'Select',
        componentProps: {
          options: [
            { label: $t('designer.portrait'), value: 'portrait' },
            { label: $t('designer.landscape'), value: 'landscape' },
          ],
        },
      },
      ...(
        [
          'width',
          'height',
          'marginTop',
          'marginRight',
          'marginBottom',
          'marginLeft',
        ] as const
      ).map((key) => ({
        fieldName: key,
        formItemClass: key.startsWith('margin')
          ? 'setting-margin'
          : 'setting-paper',
        label: `${
          {
            width: $t('designer.paperWidth'),
            height: $t('designer.paperHeight'),
            marginTop: $t('designer.topMargin'),
            marginRight: $t('designer.rightMargin'),
            marginBottom: $t('designer.bottomMargin'),
            marginLeft: $t('designer.leftMargin'),
          }[key]
        }（mm）`,
        component: 'InputNumber' as const,
        componentProps: {
          min: key === 'width' || key === 'height' ? 20 : 0,
          max: key === 'width' || key === 'height' ? 1000 : 100,
        },
        rules: z
          .number({ error: $t('designer.enterAValidSize') })
          .min(
            key === 'width' || key === 'height' ? 20 : 0,
            $t('designer.sizeBelowMinimum'),
          )
          .max(
            key === 'width' || key === 'height' ? 1000 : 100,
            $t('designer.sizeAboveMaximum'),
          ),
      })),
      {
        fieldName: 'marginActions',
        formItemClass: 'setting-margin',
        hideLabel: true,
        wrapperClass: 'block w-full',
        component: 'Input',
      },

      {
        fieldName: 'rangeMode',
        formItemClass: 'setting-range',
        label: $t('designer.range'),
        component: 'Select',
        componentProps: {
          options: [
            { label: $t('designer.autoArea'), value: 'AUTO' },
            { label: $t('designer.customArea'), value: 'MANUAL' },
          ],
        },
      },
      {
        fieldName: 'rangeActions',
        formItemClass: 'setting-range',
        hideLabel: true,
        wrapperClass: 'block w-full',
        component: 'Input',
      },

      {
        fieldName: 'percent',
        formItemClass: 'setting-scale',
        label: $t('designer.printScaleLabel'),
        component: 'InputNumber',
        componentProps: { min: 10, max: 200, step: 5 },
        rules: z
          .number()
          .min(10, $t('designer.minimumScaleIs10'))
          .max(200, $t('designer.maximumScaleIs200')),
      },
      {
        fieldName: 'fitWidth',
        formItemClass: 'setting-scale',
        label: $t('designer.fitToWidth'),
        component: 'Switch',
        componentProps: { class: 'w-fit' },
      },
      {
        fieldName: 'centerHorizontally',
        formItemClass: 'setting-scale',
        label: $t('designer.centerHorizontally'),
        component: 'Switch',
        componentProps: { class: 'w-fit' },
      },
      {
        fieldName: 'repeatHeaderRows',
        formItemClass: 'setting-repeat',
        label: $t('designer.repeatedHeaderRows'),
        component: 'InputNumber',
        componentProps: { min: 0, precision: 0 },
        rules: z
          .number({ error: $t('designer.enterTheHeaderRowCount') })
          .int($t('designer.useAWholeNumberForHeaderRows'))
          .min(0, $t('designer.headerRowsCannotBeNegative'))
          .refine(
            (value) => value <= currentSheet.value.rowCount,
            $t('designer.headerExtendsBeyondTheSheet'),
          ),
      },
      {
        fieldName: 'repeatActions',
        formItemClass: 'setting-repeat',
        hideLabel: true,
        wrapperClass: 'block w-full',
        component: 'Input',
      },
      {
        fieldName: 'paginationActions',
        formItemClass: 'setting-pagination',
        hideLabel: true,
        wrapperClass: 'block w-full',
        component: 'Input',
      },
      {
        fieldName: 'footerActions',
        formItemClass: 'setting-fixed',
        hideLabel: true,
        wrapperClass: 'block w-full',
        component: 'Input',
      },

      {
        fieldName: 'header',
        formItemClass: 'setting-decoration',
        label: $t('designer.pageHeader'),
        component: 'Input',
        componentProps: { maxlength: 500 },
      },
      {
        fieldName: 'headerTokens',
        formItemClass: 'setting-decoration',
        hideLabel: true,
        wrapperClass: 'block w-full',
        component: 'Input',
      },
      {
        fieldName: 'footer',
        formItemClass: 'setting-decoration',
        label: $t('designer.pageFooter'),
        component: 'Input',
        componentProps: { maxlength: 500 },
      },
      {
        fieldName: 'footerTokens',
        formItemClass: 'setting-decoration',
        hideLabel: true,
        wrapperClass: 'block w-full',
        component: 'Input',
      },
      {
        fieldName: 'background',
        formItemClass: 'setting-background',
        hideLabel: true,
        wrapperClass: 'block w-full',
        component: 'Input',
      },
      {
        fieldName: 'printBackgroundImage',
        formItemClass: 'setting-background',
        label: $t('designer.printBackground'),
        component: 'Switch',
        componentProps: { class: 'w-fit' },
      },
    ],
  });
  watch(
    () =>
      JSON.stringify([
        tab.value,
        currentSheet.value.sysReportSheetId,
        currentSheet.value.print,
      ]),
    () => {
      if (tab.value === 'print') {
        const values = printValues();
        initialPrintValues = { ...values };
        void printFormApi.setValues(values);
      }
    },
    { immediate: true },
  );
  function useHeaderSelection() {
    const start =
      currentSheet.value.print.rangeMode === 'MANUAL'
        ? (currentSheet.value.print.range?.startRow ?? 0)
        : 0;
    if (props.selection.startRow !== start) {
      message.error($t('designer.repeatedHeadersMustStartOnTheFirst'));
      return;
    }
    patchPrint({ repeatHeaderRows: props.selection.endRow - start + 1 });
  }
  function useFooterSelection() {
    const area =
      currentSheet.value.print.rangeMode === 'MANUAL'
        ? currentSheet.value.print.range
        : null;
    patchPrint({
      fixedFooter: {
        ...props.selection,
        startColumn: area?.startColumn ?? 0,
        endColumn: area?.endColumn ?? currentSheet.value.columnCount - 1,
      },
    });
  }
  function pageBreak(add: boolean) {
    const rows = currentSheet.value.print.pageBreakBeforeRows ?? [];
    patchPrint({
      pageBreakBeforeRows: add
        ? [...new Set([...rows, props.selection.startRow])].toSorted(
            (a, b) => a - b,
          )
        : rows.filter((row) => row !== props.selection.startRow),
    });
  }
  function token(target: 'footer' | 'header', value: string) {
    patchPrint({ [target]: (currentSheet.value.print[target] ?? '') + value });
  }
  function choosePaper(value: string) {
    const preset = paperPresets.find((p) => p.value === value);
    Object.assign(
      currentSheet.value.print,
      preset
        ? { paper: value, width: preset.width, height: preset.height }
        : { paper: '自定义' },
    );
    emitChange();
  }
  function noMargins() {
    Object.assign(currentSheet.value.print, {
      marginTop: 0,
      marginRight: 0,
      marginBottom: 0,
      marginLeft: 0,
    });
    emitChange();
  }

  return {
    applyPrintValues,
    PrintForm,
    printFormApi,
    openSections,
    pageSections,
    toggleSection,
    noMargins,
    patchPrint,
    useHeaderSelection,
    pageBreak,
    useFooterSelection,
    token,
  };
}
