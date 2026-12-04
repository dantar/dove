<script setup lang="ts">
import { computed } from 'vue';
import type { RepoAccessObj } from '@/models/app-user';
import type { SchedaOggettoCampo, SchedaOggettoCampoChips, SearchOggettoCriterio } from '@/stores/schede-by-schema';
import DataChipsShow from './forms/DataChipsShow.vue';

interface Props {
  criterio: SearchOggettoCriterio,
  repo: RepoAccessObj,
}
const props = defineProps<Props>();

const schemaCriterio = computed(() => props.criterio.tipo === 'schema' ? props.criterio : undefined);
const schema = computed(() => props.repo.schemi.find(s => s.id === schemaCriterio.value?.schema));
const campo = computed<SchedaOggettoCampo | undefined>(() => schema.value?.campi.find(c => c.id === schemaCriterio.value?.campo));
// i criteri hanno una forma diversa per ogni tipo di campo
// eslint-disable-next-line @typescript-eslint/no-explicit-any
const c = computed<any>(() => props.criterio.criteria ?? {});
</script>
<template>
  <div class="criterio">
    <div v-if="criterio.tipo === 'nome'" class="criterio-campo">Nome</div>
    <div v-else-if="criterio.tipo === 'id'" class="criterio-campo">ID</div>
    <div v-else class="criterio-campo">
      <span class="criterio-schema">{{ schema?.nome ?? criterio.schema }} ·</span>
      {{ campo?.nome ?? criterio.campo }}
    </div>
    <div class="criterio-valore">
      <template v-if="criterio.tipo === 'nome' || criterio.tipo === 'id'">
        <span class="criterio-op">{{ c.operator === 'equals' ? 'è uguale a' : 'contiene' }}</span>
        «{{ c.text }}»
        <span v-if="c.case" class="notimportant">(maiuscole/minuscole esatte)</span>
      </template>
      <template v-else-if="campo?.tipo === 'chips'">
        <span class="criterio-op">{{ c.operator === 'any' ? 'almeno uno di:' : 'tutti:' }}</span>
        <DataChipsShow :options="(campo as SchedaOggettoCampoChips).opzioni" :chips="c.options ?? []" />
      </template>
      <template v-else-if="campo?.tipo === 'text' || campo?.tipo === 'string'">
        <span class="criterio-op">{{ c.operator === 'equals' ? 'è uguale a' : 'contiene' }}</span>
        «{{ c.text }}»
        <span v-if="c.case" class="notimportant">(maiuscole/minuscole esatte)</span>
      </template>
      <template v-else-if="campo?.tipo === 'stars'">
        <template v-if="c.minValue === c.maxValue">
          <span class="criterio-op">esattamente</span> {{ c.minValue }} {{ c.minValue === 1 ? 'stella' : 'stelle' }}
        </template>
        <template v-else>
          <span class="criterio-op">da</span> {{ c.minValue }} <span class="criterio-op">a</span> {{ c.maxValue }} stelle
        </template>
      </template>
      <template v-else-if="campo?.tipo === 'quantity'">
        <span class="criterio-op">fino a</span> {{ c.max }}
      </template>
      <code v-else>{{ c }}</code>
    </div>
  </div>
</template>
<style scoped>
.criterio-campo {
  font-weight: bold;
}
.criterio-schema {
  font-weight: normal;
  color: gray;
}
.criterio-valore {
  margin-top: 2px;
}
.criterio-op {
  color: gray;
  font-size: 0.9rem;
}
.criterio-valore :deep(.data-chip-tree) {
  margin-left: 4px;
}
</style>
