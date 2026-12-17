<script lang="ts" setup>
import { computed } from 'vue';

import { AuthPageLayout } from '@vben/layouts';
import { preferences } from '@vben/preferences';

import { $t } from '#/locales';

const appName = computed(() => preferences.app.name);
const logo = computed(() => preferences.logo.source);
const logoDark = computed(() => preferences.logo.sourceDark);
</script>

<template>
  <AuthPageLayout
    :copyright="false"
    :app-name="appName"
    :logo="logo"
    :logo-dark="logoDark"
    :page-description="$t('ecwms.app.description')"
    :page-title="$t('ecwms.app.name')"
  />
</template>
