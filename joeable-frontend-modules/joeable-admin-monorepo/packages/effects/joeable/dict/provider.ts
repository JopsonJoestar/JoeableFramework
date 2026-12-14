import type { InjectionKey } from 'vue';

import type { JoeDictSource } from './types';

export const joeDictKey: InjectionKey<JoeDictSource> = Symbol('joe-dict');
