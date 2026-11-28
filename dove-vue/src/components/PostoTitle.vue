<script setup lang="ts">
import type { PostoObj } from '@/models/browse-item';
import ImageThumb from './ImageThumb.vue';
import Heroicon from './Heroicon.vue';
import PostoPath from './PostoPath.vue';
import BackButton from './BackButton.vue';

interface Props {
  posto: PostoObj,
  breadcrumbs?: PostoObj[],
  parent?: PostoObj,
}
defineProps<Props>();

const emit = defineEmits<{
  (e: 'click'): void,
}>();

function nome(posto: PostoObj): string {
  return posto.nome || `Posto ${posto.id.split('-')[0]}`;
}
</script>
<template>
  <div class="posto-header">
    <BackButton v-if="parent" :to="`/posto/${parent.id}`" />
    <div class="posto-title" role="button" tabindex="0"
      @click="emit('click')"
      @keydown.enter="emit('click')">
      <PostoPath :posti="breadcrumbs"></PostoPath>
      <div class="posto-main">
        <span class="title-short posto-box entity entity--posto">
          <ImageThumb :uuid="posto.id" :image="''"></ImageThumb>
          <span class="posto-name">{{ nome(posto) }}</span>
        </span>
        <Heroicon class="posto-map-icon" icon="map" />
      </div>
      <div class="notimportant">ID: {{ posto.id }}</div>
    </div>
  </div>
</template>
<style scoped>
.posto-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  background-color: #ddd;
}
.posto-title {
  flex: 1;
  min-width: 0;
  cursor: pointer;
  font-size: 1.2em;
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
