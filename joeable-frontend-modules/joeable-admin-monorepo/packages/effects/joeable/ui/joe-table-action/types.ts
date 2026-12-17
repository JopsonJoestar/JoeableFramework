import type { ButtonColorType } from 'antdv-next/dist/button/index';

import type { actionPresets } from './presets';

export type JoeTableActionType = keyof typeof actionPresets;

export interface JoeTableActionItem {
  key: string;
  text: string;
  type?: JoeTableActionType;
  icon?: string;
  color?: ButtonColorType;
  auth?: string | string[];
  ifShow?: (() => boolean) | boolean;
  disabled?: boolean;
  loading?: boolean;
  danger?: boolean;
  tooltip?: string;
  onClick?: () => Promise<void> | void;
}

export interface JoeTableActionProps {
  actions?: JoeTableActionItem[];
  dropdownActions?: JoeTableActionItem[];
  maxVisible?: number;
  moreText?: string;
  align?: 'center' | 'end' | 'start';
  hasPermission?: (auth: string | string[]) => boolean;
}
