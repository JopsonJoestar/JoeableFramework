import type { ButtonColorType } from 'antdv-next/dist/button/index';

export const actionPresets = {
  view: { color: 'cyan', icon: 'lucide:eye' },
  add: { color: 'green', icon: 'lucide:plus' },
  addChild: { color: 'green', icon: 'lucide:plus' },
  edit: { color: 'blue', icon: 'lucide:pencil' },
  delete: { color: 'red', icon: 'lucide:trash' },
  identity: { color: 'purple', icon: 'lucide:shield-user' },
  grant: { color: 'purple', icon: 'lucide:shield-check' },
  enable: { color: 'green', icon: 'lucide:circle-check' },
  disable: { color: 'orange', icon: 'lucide:circle-pause' },
  resetPassword: { color: 'orange', icon: 'lucide:key-round' },
  preview: { color: 'cyan', icon: 'lucide:eye' },
  download: { color: 'blue', icon: 'lucide:download' },
} as const satisfies Record<string, { color: ButtonColorType; icon: string }>;
