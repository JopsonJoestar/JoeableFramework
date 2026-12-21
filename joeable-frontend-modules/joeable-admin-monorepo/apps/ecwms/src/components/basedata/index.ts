import type { FunctionalComponent } from 'vue';

import type { getBaseOptions } from '#/api/basedata/shared/options';
import type {
  BaseOption,
  OptionFilters,
  OptionSource,
} from '#/api/basedata/shared/options/model';

import { h, reactive } from 'vue';

import RemoteSelect from './remote-select.vue';

export type { BaseOption } from '#/api/basedata/shared/options/model';

interface SelectProps extends OptionFilters {
  loadOptions?: typeof getBaseOptions;
  optionAuth?: string;
  allowClear?: boolean;
  disabled?: boolean;
  params?: OptionFilters;
  placeholder?: string;
  value?: null | string;
  onChange?: (value: string | undefined, option?: BaseOption) => void;
  onSelect?: (option: BaseOption) => void;
  'onUpdate:value'?: (value: string | undefined) => void;
}

// 导入后让其他已打开页面重新查询当前选项，保留表单绑定的业务值。
const revisions = reactive<Partial<Record<OptionSource, number>>>({});
export function refreshBaseOptions(source: OptionSource) {
  revisions[source] = (revisions[source] ?? 0) + 1;
}

function selector(source: OptionSource): FunctionalComponent<SelectProps> {
  return (props) =>
    h(RemoteSelect, { ...props, source, key: revisions[source] });
}

export const UnitSelect = selector('unit');
export const CountrySelect = selector('country');
export const CurrencySelect = selector('currency');
export const OrgSelect = selector('org');
export const CustomerSelect = selector('customer');
export const WarehouseSelect = selector('warehouse');
export const WareZoneSelect = selector('ware-zone');
export const WareBinSelect = selector('ware-bin');
export const VehicleSelect = selector('vehicle');
export const PackSelect = selector('pack');
export const SkuSelect = selector('sku');
