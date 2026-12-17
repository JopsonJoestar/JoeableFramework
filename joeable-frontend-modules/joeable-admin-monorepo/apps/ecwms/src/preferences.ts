import { joeKnightAvatar } from '@vben/icons/avatar';
import { joeLogo, joeLogoWhite } from '@vben/icons/logo';
import {
  appCopyrightPreferences,
  defineOverridesPreferences,
} from '@vben/preferences';

export const brandPreferences = {
  app: { defaultAvatar: joeKnightAvatar },
  logo: { source: joeLogo, sourceDark: joeLogoWhite },
};

export const overridesPreferences = defineOverridesPreferences({
  app: {
    ...brandPreferences.app,
    accessMode: 'mixed',
    defaultHomePath: '/dashboard/workspace',
    name: import.meta.env.VITE_APP_TITLE,
  },
  copyright: appCopyrightPreferences,
  logo: brandPreferences.logo,
  theme: {
    mode: 'light',
    semiDarkHeader: false,
    semiDarkSidebar: true,
    semiDarkSidebarSub: true,
  },
  widget: {
    fullscreenButtonPosition: 'user-dropdown',
    logoutButtonPosition: 'user-dropdown',
    notification: false,
    timezoneButtonPosition: 'user-dropdown',
  },
});
