<script setup lang="ts">
import { countryApi } from '#/api/basedata/country';

import StandardList from '../unit/components/standard-list.vue';

defineOptions({ name: 'Country' });
</script>

<template>
  <StandardList kind="country" object-name="Country" :api="countryApi" />
</template>
