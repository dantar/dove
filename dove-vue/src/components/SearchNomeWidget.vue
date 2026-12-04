<script setup lang="ts">
import type { SearchOggettoByNome } from '@/stores/schede-by-schema';
import { ref } from 'vue';

const criteria = ref<SearchOggettoByNome['criteria']>({ text: '', operator: 'contains', case: false });
</script>
<template>
  <div class="text-search">
    <select v-model="criteria.operator">
      <option value="contains">contiene</option>
      <option value="equals">uguale</option>
    </select>
    <input type="text" v-model.trim="criteria.text" placeholder="Nome dell'oggetto" />
    <label>
      <input type="checkbox" v-model="criteria.case" /> Maiuscole/minuscole
    </label>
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
