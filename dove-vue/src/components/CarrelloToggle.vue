<script setup lang="ts">
import { computed, ref } from 'vue';
import type { OggettoObj } from '@/models/browse-item';
import { carrelloName, type CarrelloObj } from '@/models/carrello';
import { useCarrelli } from '@/stores/carrelli';
import DicebearIdenticon from './DicebearIdenticon.vue';
import Heroicon from './Heroicon.vue';

interface Props {
  oggetto: OggettoObj,
  // id di un carrello da non mostrare (es. il carrello della pagina corrente)
  exclude?: string,
}
const props = defineProps<Props>();

const carrelli = useCarrelli();
const pending = ref(new Set<string>());

const visibili = computed(() => carrelli
  .attiviPerRepo(props.oggetto.repo)
  .filter(c => c.id !== props.exclude));

async function toggle(carrello: CarrelloObj) {
  pending.value = new Set(pending.value).add(carrello.id);
  try {
    await carrelli.toggle(carrello, props.oggetto);
  } catch (e) {
    console.log(e);
  } finally {
    const next = new Set(pending.value);
    next.delete(carrello.id);
    pending.value = next;
  }
}
</script>
<template>
  <div v-if="visibili.length > 0" class="carrello-toggles">
    <button v-for="carrello in visibili" :key="carrello.id" type="button"
      class="carrello-toggle"
      :class="{ selected: carrelli.isSelezionato(carrello, oggetto) }"
      :disabled="pending.has(carrello.id)"
      :title="`${carrelli.isSelezionato(carrello, oggetto) ? 'Togli da' : 'Aggiungi a'} ${carrelloName(carrello)}`"
      :aria-pressed="carrelli.isSelezionato(carrello, oggetto)"
      @click.prevent.stop="toggle(carrello)">
      <DicebearIdenticon :uuid="carrello.id" />
      <Heroicon :icon="carrelli.isSelezionato(carrello, oggetto) ? 'checked' : 'unchecked'" />
      <span class="carrello-toggle-name">{{ carrelloName(carrello) }}</span>
    </button>
  </div>
</template>
<style scoped>
.carrello-toggles {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 4px;
  margin: 4px 0;
}
.carrello-toggle {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  max-width: 100%;
  padding: 2px 6px;
  font-size: 0.8rem;
  font-weight: normal;
  opacity: 0.7;
}
.carrello-toggle.selected {
  opacity: 1;
  font-weight: bold;
  outline: 2px solid #1f4e79;
}
.carrello-toggle .identicon,
.carrello-toggle svg {
  width: 1.1rem;
  height: 1.1rem;
  flex-shrink: 0;
}
.carrello-toggle-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 8rem;
}
</style>
