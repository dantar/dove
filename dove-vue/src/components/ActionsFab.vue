<script setup lang="ts">
import Heroicon from './Heroicon.vue';
import ActionsMenu from './ActionsMenu.vue';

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
  <ActionsMenu v-if="open" title="Azioni" @close="open = false">
    <slot></slot>
  </ActionsMenu>
</template>
<style scoped>
.actions-fab {
  position: fixed;
  right: 16px;
  bottom: calc(16px + env(safe-area-inset-bottom));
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
@media print {
  .actions-fab {
    display: none;
  }
}
</style>
