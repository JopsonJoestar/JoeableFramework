<script setup lang="ts">
import type { LocinJobDetail } from '#/api/locin/job/model';
import type { PlanRecord } from '#/api/locin/operation/model';

import { computed, ref } from 'vue';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { Button } from 'antdv-next';

import { permit, title } from './fields';
import ForceComplete from './force-complete.vue';
import Put from './put.vue';
import Receive from './receive.vue';
import RecordGrid from './record-grid.vue';

const props = defineProps<{
  job: LocinJobDetail;
  activeTab: 'plans' | 'puts' | 'receipts' | 'tasks';
}>();
const emit = defineEmits<{ refresh: [] }>();
const { hasPermission } = useSysRights();
const active = ref<'force' | 'plan' | 'put' | 'receive'>();
const initial = ref<PlanRecord>();
const canReceive = computed(() => [10, 35].includes(props.job.locinStatus));
const canPut = computed(
  () =>
    [35, 40, 55].includes(props.job.locinStatus) &&
    hasPermission(permit('Put', 'PendingPutaway')),
);
const canScan = computed(
  () =>
    hasPermission(permit('Act', 'ScanSku')) ||
    hasPermission(permit('Act', 'ScanPallet')),
);
const canExecute = computed(
  () => canPut.value && hasPermission(permit('Put', 'Putaway')),
);
function close() {
  active.value = undefined;
  initial.value = undefined;
}
function execute(plan: PlanRecord) {
  initial.value = plan;
  active.value = 'put';
}
</script>
<template>
  <div v-if="job.locinStatus > 0">
    <div
      v-if="job.locinStatus !== 60"
      class="mb-3 flex flex-wrap items-center gap-2"
    >
      <Button
        v-if="canReceive && canScan && hasPermission(permit('Act', 'Receive'))"
        type="primary"
        @click="active = 'receive'"
      >
        {{ title('receive') }}
      </Button>
      <Button
        v-if="canReceive && hasPermission(permit('Act', 'ForceComplete'))"
        @click="active = 'force'"
      >
        {{ title('force') }}
      </Button>
      <Button
        v-if="
          canPut &&
          hasPermission(permit('Plan', 'Recommend')) &&
          hasPermission(permit('Plan', 'Create'))
        "
        @click="active = 'plan'"
      >
        {{ title('plan') }}
      </Button>
      <Button
        v-if="canExecute"
        :type="canReceive ? 'default' : 'primary'"
        @click="active = 'put'"
      >
        {{ title('putaway') }}
      </Button>
    </div>
    <RecordGrid
      v-if="activeTab !== 'tasks'"
      :key="activeTab"
      :mode="activeTab"
      :job="job"
      :can-execute="canExecute"
      @refresh="emit('refresh')"
      @execute="execute"
    />
    <Receive
      v-if="active === 'receive'"
      :job="job"
      @saved="emit('refresh')"
      @closed="close"
    />
    <ForceComplete
      v-if="active === 'force'"
      :job="job"
      @saved="emit('refresh')"
      @closed="close"
    />
    <Put
      v-if="active === 'put' || active === 'plan'"
      :planning="active === 'plan'"
      :initial-plan="initial"
      :job="job"
      @saved="emit('refresh')"
      @closed="close"
    />
  </div>
</template>
