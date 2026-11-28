<script setup lang="ts">
import type { PostoObj } from '@/models/browse-item';
import { computed } from 'vue';

interface Props {
  posti?: PostoObj[],
}
const props = defineProps<Props>();

function nome(posto: PostoObj): string {
  return posto.nome || `Posto ${posto.id.split('-')[0]}`;
}

const path = computed(() => (props.posti ?? []).map(nome).join(' › '));
</script>
<template>
  <div v-if="path" class="posto-path">{{ path }}</div>
</template>
<style scoped>
.posto-path {
  font-size: 0.75rem;
  color: #555;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
