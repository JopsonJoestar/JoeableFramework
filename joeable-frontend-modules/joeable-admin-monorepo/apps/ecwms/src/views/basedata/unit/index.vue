<script setup lang="ts">
import { unitApi } from '#/api/basedata/unit';

import StandardList from './components/standard-list.vue';

defineOptions({ name: 'Unit' });
</script>

<template>
  <StandardList kind="unit" object-name="Unit" :api="unitApi" />
</template>
