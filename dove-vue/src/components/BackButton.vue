<script setup lang="ts">
import Heroicon from './Heroicon.vue';

interface Props {
  to: string,
}
defineProps<Props>();
</script>
<template>
  <RouterLink :to="to" custom v-slot="{ navigate }">
    <button type="button" class="back-button" aria-label="Indietro" title="Indietro" @click="navigate">
      <Heroicon icon="arrow-left" />
    </button>
  </RouterLink>
</template>
<style scoped>
.back-button {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  padding: 6px;
}
.back-button svg {
  width: 1.4rem;
  height: 1.4rem;
}
</style>
