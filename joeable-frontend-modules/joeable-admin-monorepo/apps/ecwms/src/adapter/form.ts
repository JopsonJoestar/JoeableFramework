import type { ComponentPublicInstance } from 'vue';

import type {
  ExtendedFormApi,
  VbenFormProps as FormProps,
  VbenFormSchema as FormSchema,
  FormValues,
} from '@vben/common-ui';

import type { ComponentPropsMap, ComponentType } from './component';

import type { ValidationError, ValidationRequestConfig } from '#/api/request';

import { computed, isReactive, nextTick, shallowReactive } from 'vue';

import { setupVbenForm, useVbenForm as useForm, z } from '@vben/common-ui';
import { $t } from '@vben/locales';
import { mergeWithArrayOverride } from '@vben/utils';

// 按表单所在容器的可用宽度排列字段，避免侧栏和抽屉跟随窗口宽度分列。
const editDefaults = {
  commonConfig: { labelWidth: 'auto' },
  wrapperClass:
    'grid-cols-1 @[520px]:grid-cols-2 @[800px]:grid-cols-3 @[1080px]:grid-cols-4',
  showDefaultActions: false,
  scrollToFirstError: true,
} satisfies VbenFormProps;

export const queryFormOptions = {
  compact: true,
  commonConfig: {
    labelWidth: 'auto',
    componentProps: { class: 'w-full' },
  },
  wrapperClass:
    'grid-cols-1 @[500px]:grid-cols-2 @[740px]:grid-cols-3 @[980px]:grid-cols-4',
  submitOnEnter: true,
  showDefaultActions: true,
  showCollapseButton: false,
  actionButtonsReverse: true,
  scrollToFirstError: false,
  submitButtonOptions: { content: computed(() => $t('resource.search')) },
} satisfies VbenFormProps;

export function getEnabledFilterSchema(): VbenFormSchema {
  return {
    component: 'Select',
    fieldName: 'enabled',
    label: $t('resource.status'),
    componentProps: {
      allowClear: true,
      placeholder: $t('resource.allStatus'),
      options: [
        { label: $t('resource.enabled'), value: 1 },
        { label: $t('resource.disabled'), value: 0 },
      ],
    },
  };
}

async function initSetupVbenForm() {
  setupVbenForm<ComponentType>({
    config: {
      // ant design vue组件库默认都是 v-model:value
      baseModelPropName: 'value',

      // 一些组件是 v-model:checked 或者 v-model:fileList
      modelPropNameMap: {
        Checkbox: 'checked',
        // IconPicker uses Vue's standard modelValue/update:modelValue pair.
        IconPicker: 'modelValue',
        JoeDictSelect: 'modelValue',
        Radio: 'checked',
        // VbenTiptap uses Vue's standard modelValue/update:modelValue pair.
        RichEditor: 'modelValue',
        Switch: 'checked',
        Upload: 'fileList',
      },
    },
    rules: {
      // 输入项目必填国际化适配
      required: (value, _params, ctx) => {
        if (value === undefined || value === null || value.length === 0) {
          return $t('ui.formRules.required', [ctx.label]);
        }
        return true;
      },
      // 选择项目必填国际化适配
      selectRequired: (value, _params, ctx) => {
        if (value === undefined || value === null) {
          return $t('ui.formRules.selectRequired', [ctx.label]);
        }
        return true;
      },
    },
  });
}

function useVbenForm<
  TFormValues extends FormValues = FormValues,
  TSubmitValues extends FormValues = TFormValues,
>(options: VbenFormProps<TFormValues, TSubmitValues>) {
  const merged = mergeWithArrayOverride(options, editDefaults);
  // Vben 仅在配置为响应式对象时监听 schema 替换。
  return useForm<TFormValues, ComponentType, ComponentPropsMap, TSubmitValues>(
    isReactive(options)
      ? shallowReactive({
          ...merged,
          get schema() {
            return options.schema;
          },
        })
      : merged,
  );
}

type ValidationForm = Pick<
  ExtendedFormApi,
  'form' | 'getFieldComponentRef' | 'isMounted' | 'scrollToFirstError'
>;

// 仅按表单实例记录提交次序。不同抽屉互不影响，卸载后不保留表单。
const latestSubmission = new WeakMap<ValidationForm, symbol>();

export function formValidation(
  api: ValidationForm,
  aliases: Record<string, string> = {},
): ValidationRequestConfig {
  const submission = Symbol('formValidation');
  latestSubmission.set(api, submission);
  const { form } = api;
  const submittedValues = form.values;
  const fieldNames = new Map(Object.entries(aliases));
  const isCurrent = () =>
    api.isMounted &&
    api.form === form &&
    latestSubmission.get(api) === submission &&
    form.values === submittedValues;

  return {
    onValidationError(errors) {
      if (!isCurrent()) return [];

      const remaining: ValidationError[] = [];
      const messages = new Map<string, Set<string>>();
      for (const error of errors) {
        const { field } = error;
        if (!field) {
          remaining.push(error);
          continue;
        }
        const name = fieldNames.get(field) ?? field.replace(/\[\d+\]$/, '');
        const control = api.getFieldComponentRef<
          ComponentPublicInstance<{ disabled?: boolean }> | HTMLElement
        >(name);
        // Select、IconPicker 等复合控件可能以 Vue 片段渲染，$el 是占位节点。
        const root: Node | undefined =
          control instanceof HTMLElement ? control : control?.$el;
        const element =
          root instanceof HTMLElement ? root : root?.parentElement;
        if (
          !element?.isConnected ||
          !(element.checkVisibility?.({ checkVisibilityCSS: true }) ?? true) ||
          element.matches(':disabled, [aria-disabled="true"]') ||
          (control &&
            !(control instanceof HTMLElement) &&
            (control.$props?.disabled || control.$attrs?.disabled))
        ) {
          remaining.push(error);
          continue;
        }
        const fieldMessages = messages.get(name) ?? new Set<string>();
        fieldMessages.add(error.message);
        messages.set(name, fieldMessages);
      }

      for (const [name, details] of messages) {
        form.setFieldError(name, [...details].join(' · '));
      }
      const first = messages.keys().next().value;
      if (first) {
        void nextTick(() => {
          if (isCurrent()) api.scrollToFirstError(first);
        });
      }
      return remaining;
    },
  };
}

export { initSetupVbenForm, useVbenForm, z };

export type VbenFormSchema<TValues extends FormValues = FormValues> =
  FormSchema<ComponentType, ComponentPropsMap, TValues>;
export type VbenFormProps<
  TFormValues extends FormValues = FormValues,
  TSubmitValues extends FormValues = TFormValues,
> = FormProps<ComponentType, ComponentPropsMap, TFormValues, TSubmitValues>;
