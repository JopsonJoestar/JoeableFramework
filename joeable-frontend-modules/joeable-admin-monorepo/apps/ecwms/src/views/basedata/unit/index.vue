<script setup lang="ts">
import { unitApi } from '#/api/basedata/unit';

import StandardList from '../shared/standard-data/components/standard-data-list.vue';

defineOptions({ name: 'Unit' });
</script>

<template>
  <StandardList kind="unit" object-name="Unit" :api="unitApi" />
</template>
