<script setup lang="ts">
import Heroicon from './Heroicon.vue';
import PopupDialog from './PopupDialog.vue';

interface Props {
  disabled?: boolean,
}
defineProps<Props>();

const open = defineModel<boolean>('open', { default: false });
</script>
<template>
  <button type="button" class="actions-fab" :disabled="disabled"
    aria-label="Azioni" @click="open = true">
    <Heroicon icon="pencil-plus" />
  </button>
  <PopupDialog v-if="open" @close="open = false">
    <div class="actions-title">Azioni</div>
    <div class="actions-list">
      <slot></slot>
    </div>
  </PopupDialog>
</template>
<style scoped>
.actions-fab {
  position: fixed;
  right: 16px;
  bottom: 16px;
  z-index: 9;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  box-shadow: 0 4px 10px rgba(0, 0, 0, 0.25);
}
.actions-fab svg {
  width: 1.6rem;
  height: 1.6rem;
}
.actions-title {
  font-size: 1.1rem;
}
.actions-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
@media print {
  .actions-fab {
    display: none;
  }
}
</style>
