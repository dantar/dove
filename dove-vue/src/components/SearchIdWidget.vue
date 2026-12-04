<script setup lang="ts">
import type { SearchOggettoById } from '@/stores/schede-by-schema';
import { ref } from 'vue';

const criteria = ref<SearchOggettoById['criteria']>({ text: '', operator: 'contains' });
</script>
<template>
  <div class="text-search">
    <select v-model="criteria.operator">
      <option value="contains">contiene</option>
      <option value="equals">uguale</option>
    </select>
    <input type="text" v-model.trim="criteria.text" placeholder="es. 1a2b3c4d" />
    <slot name="default" :data="criteria" :empty="criteria.text.length == 0"></slot>
  </div>
</template>
<style scoped>
.text-search {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
}
</style>
