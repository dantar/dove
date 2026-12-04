<script setup lang="ts">
import { computed, ref } from 'vue';
import { SchedaOggettoCampoStarsHandler, type SchedaOggettoCampoSearchProps, type SchedaOggettoCampoStars } from '@/stores/schede-by-schema';

const props = defineProps<SchedaOggettoCampoSearchProps>();

const campoStars = computed(() => props.campo as SchedaOggettoCampoStars);
const stelle = computed(() => Array.from({ length: campoStars.value.max }, (_, i) => i + 1));

// minValue = maxValue = 0: nessuna stella selezionata
const criteria = ref(SchedaOggettoCampoStarsHandler.initSearch(campoStars.value));

function selezionata(s: number): boolean {
  return criteria.value.minValue > 0 && s >= criteria.value.minValue && s <= criteria.value.maxValue;
}

function click(s: number) {
  const c = criteria.value;
  if (c.minValue > 0 && c.minValue === c.maxValue && !selezionata(s)) {
    // una sola stella selezionata: seleziona l'intervallo fino a quella cliccata
    c.minValue = Math.min(s, c.minValue);
    c.maxValue = Math.max(s, c.maxValue);
  } else {
    // prima selezione, stella già selezionata, o nuovo inizio fuori da un intervallo
    c.minValue = s;
    c.maxValue = s;
  }
}

const descrizione = computed(() => {
  const c = criteria.value;
  if (c.minValue === 0) return 'Nessuna stella selezionata';
  if (c.minValue === c.maxValue) return `${c.minValue} ${c.minValue === 1 ? 'stella' : 'stelle'}`;
  return `da ${c.minValue} a ${c.maxValue} stelle`;
});

const STAR_PATH = 'M11.48 3.499a.562.562 0 0 1 1.04 0l2.125 5.111a.563.563 0 0 0 .475.345l5.518.442c.499.04.701.663.321.988l-4.204 3.602a.563.563 0 0 0-.182.557l1.285 5.385a.562.562 0 0 1-.84.61l-4.725-2.885a.562.562 0 0 0-.586 0L6.982 20.54a.562.562 0 0 1-.84-.61l1.285-5.386a.562.562 0 0 0-.182-.557l-4.204-3.602a.562.562 0 0 1 .321-.988l5.518-.442a.563.563 0 0 0 .475-.345L11.48 3.5Z';
</script>
<template>
  <div class="stars-search">
    <div class="stelle" role="group" :aria-label="campo.nome">
      <button v-for="s in stelle" :key="s" type="button" class="stella"
        :class="{ selezionata: selezionata(s) }"
        :aria-pressed="selezionata(s)"
        :aria-label="`${s} ${s === 1 ? 'stella' : 'stelle'}`"
        @click="click(s)">
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" stroke-width="1.5" stroke="currentColor"
          :fill="selezionata(s) ? 'currentColor' : 'none'">
          <path stroke-linecap="round" stroke-linejoin="round" :d="STAR_PATH" />
        </svg>
      </button>
    </div>
    <div class="notimportant">{{ descrizione }}</div>
    <slot name="default" :data="criteria" :empty="criteria.minValue === 0"></slot>
  </div>
</template>
<style scoped>
.stars-search {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.stelle {
  display: flex;
  gap: 2px;
}
.stella {
  padding: 4px;
  min-width: 0;
  border: none;
  background: transparent;
  color: #999;
}
.stella.selezionata {
  color: #e0a800;
}
.stella svg {
  width: 28px;
  height: 28px;
}
</style>
