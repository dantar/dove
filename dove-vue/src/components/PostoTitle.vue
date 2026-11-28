<script setup lang="ts">
import type { PostoObj } from '@/models/browse-item';
import { computed } from 'vue';
import ImageThumb from './ImageThumb.vue';
import Heroicon from './Heroicon.vue';

interface Props {
  posto: PostoObj,
  breadcrumbs?: PostoObj[],
}
const props = defineProps<Props>();

const emit = defineEmits<{
  (e: 'click'): void,
}>();

function nome(posto: PostoObj): string {
  return posto.nome || `Posto ${posto.id.split('-')[0]}`;
}

const path = computed(() => (props.breadcrumbs ?? []).map(nome).join(' › '));
</script>
<template>
  <div class="posto-title" role="button" tabindex="0"
    @click="emit('click')"
    @keydown.enter="emit('click')">
    <div v-if="path" class="posto-path">{{ path }}</div>
    <div class="posto-main">
      <span class="title-short posto-box entity entity--posto">
        <ImageThumb :uuid="posto.id" :image="''"></ImageThumb>
        <span class="posto-name">{{ nome(posto) }}</span>
      </span>
      <Heroicon class="posto-map-icon" icon="map" />
    </div>
    <div class="notimportant">ID: {{ posto.id }}</div>
  </div>
</template>
<style scoped>
.posto-title {
  cursor: pointer;
  padding: 8px 10px;
  background-color: #ddd;
  font-size: 1.2em;
}
.posto-path {
  font-size: 0.75rem;
  color: #555;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.posto-main {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.posto-map-icon {
  width: 1.3rem;
  height: 1.3rem;
  color: #555;
  flex-shrink: 0;
}
</style>
