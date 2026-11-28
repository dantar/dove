<script setup lang="ts">
import Heroicon from './Heroicon.vue';
import PopupDialog from './PopupDialog.vue';

interface Props {
  title: string,
  icon?: string,
}
defineProps<Props>();

const emit = defineEmits<{
  (e: 'close'): void,
}>();
</script>
<template>
  <PopupDialog @close="emit('close')">
    <div class="actions-title"><Heroicon v-if="icon" :icon="icon" /> {{ title }}</div>
    <div class="actions-list">
      <slot></slot>
    </div>
  </PopupDialog>
</template>
<style scoped>
.actions-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 1.1rem;
}
.actions-title svg {
  width: 1.3rem;
  height: 1.3rem;
}
.actions-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.actions-list :slotted(.actions-group) {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.actions-list :slotted(.actions-group-title) {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 0.85rem;
  color: gray;
}
.actions-list :slotted(.actions-group-title svg) {
  width: 1rem;
  height: 1rem;
}
.actions-list :slotted(.actions-group + .actions-group) {
  border-top: 1px solid #ddd;
  padding-top: 8px;
}
</style>
