<script setup lang="ts">
import { currencyApi } from '#/api/basedata/currency';

import StandardList from '../unit/components/standard-list.vue';

defineOptions({ name: 'Currency' });
</script>

<template>
  <StandardList kind="currency" object-name="Currency" :api="currencyApi" />
</template>
