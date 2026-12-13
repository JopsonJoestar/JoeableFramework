<script lang="ts" setup>
import type { VbenFormSchema } from '#/adapter/form';

import { computed, onMounted, ref } from 'vue';

import { ProfileBaseSetting } from '@vben/common-ui';
import { useUserStore } from '@vben/stores';

import { $t } from '#/locales';

const userStore = useUserStore();
const profileBaseSettingRef = ref();

const formSchema = computed((): VbenFormSchema[] =>
  ['realName', 'username', 'sysOrgName', 'sysRoleName'].map((fieldName) => ({
    component: 'Input',
    componentProps: { disabled: true },
    fieldName,
    label: $t(`login.${fieldName}`),
  })),
);

onMounted(() => {
  profileBaseSettingRef.value.getFormApi().setValues(userStore.userInfo);
});
</script>

<template>
  <ProfileBaseSetting ref="profileBaseSettingRef" :form-schema="formSchema" />
</template>
