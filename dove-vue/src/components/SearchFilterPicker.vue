<script setup lang="ts">
import { ref } from 'vue';
import { SchedaBySchema } from '@/models/browse-item';
import type { RepoAccessObj } from '@/models/app-user';
import type { SchedaOggettoCampo, SearchOggettoBySchemaCampoCriteria, SearchOggettoCriterio, TipoSchedaOggetto } from '@/stores/schede-by-schema';
import PopupDialog from './PopupDialog.vue';
import Heroicon from './Heroicon.vue';
import SearchNomeWidget from './SearchNomeWidget.vue';
import SearchIdWidget from './SearchIdWidget.vue';

interface Props {
  repo: RepoAccessObj,
}
defineProps<Props>();

const emit = defineEmits<{
  (e: 'close'): void,
  (e: 'add', criterio: SearchOggettoCriterio): void,
}>();

// tipi di campo che il backend sa cercare (SearchService)
const RICERCABILI = new Set(['text', 'string', 'chips', 'stars']);

// popup 2: campi della scheda scelta
const schema = ref<TipoSchedaOggetto>();
// popup 3: widget del filtro scelto
type Widget = { tipo: 'nome' } | { tipo: 'id' } | { tipo: 'schema', schema: TipoSchedaOggetto, campo: SchedaOggettoCampo };
const widget = ref<Widget>();

function conferma(data: unknown) {
  const w = widget.value;
  if (!w) {
    return;
  }
  // copia: il widget continua a modificare il proprio oggetto
  const criteria = JSON.parse(JSON.stringify(data));
  if (w.tipo === 'schema') {
    emit('add', { tipo: 'schema', schema: w.schema.id, campo: w.campo.id, criteria: criteria as SearchOggettoBySchemaCampoCriteria });
  } else {
    emit('add', { tipo: w.tipo, criteria });
  }
  emit('close');
}

function titoloWidget(w: Widget): string {
  if (w.tipo === 'nome') return 'Nome';
  if (w.tipo === 'id') return 'ID';
  return `${w.schema.nome} · ${w.campo.nome}`;
}
</script>
<template>
  <PopupDialog @close="emit('close')">
    <div class="popup-title"><Heroicon icon="plus" /> Aggiungi filtro</div>
    <div class="picker-buttons">
      <button type="button" @click="widget = { tipo: 'nome' }">Nome</button>
      <button type="button" @click="widget = { tipo: 'id' }">ID</button>
      <button v-for="s in repo.schemi" :key="s.id" type="button" @click="schema = s">
        Campo di scheda «{{ s.nome }}»
      </button>
    </div>
  </PopupDialog>

  <PopupDialog v-if="schema" @close="schema = undefined">
    <div class="popup-title">Campo di scheda «{{ schema.nome }}»</div>
    <div class="picker-buttons">
      <button v-for="campo in schema.campi" :key="campo.id" type="button"
        :disabled="!RICERCABILI.has(campo.tipo) || !SchedaBySchema.handler[campo.tipo]"
        @click="widget = { tipo: 'schema', schema: schema, campo }">
        {{ campo.nome }}
        <span v-if="!RICERCABILI.has(campo.tipo)" class="notimportant">(non ricercabile)</span>
      </button>
      <div v-if="schema.campi.length === 0" class="notimportant">Questa scheda non ha campi.</div>
    </div>
  </PopupDialog>

  <PopupDialog v-if="widget" @close="widget = undefined">
    <div class="popup-title">{{ titoloWidget(widget) }}</div>
    <SearchNomeWidget v-if="widget.tipo === 'nome'">
      <template #default="{ data, empty }">
        <Teleport defer to="#conferma-filtro">
          <button type="button" :disabled="empty" @click="conferma(data)"><Heroicon icon="check" /> Conferma filtro</button>
        </Teleport>
      </template>
    </SearchNomeWidget>
    <SearchIdWidget v-else-if="widget.tipo === 'id'">
      <template #default="{ data, empty }">
        <Teleport defer to="#conferma-filtro">
          <button type="button" :disabled="empty" @click="conferma(data)"><Heroicon icon="check" /> Conferma filtro</button>
        </Teleport>
      </template>
    </SearchIdWidget>
    <component v-else :is="SchedaBySchema.handler[widget.campo.tipo]?.searchComponent()"
      v-bind="{ repo, schema: widget.schema, campo: widget.campo }">
      <template #default="{ data, empty }">
        <Teleport defer to="#conferma-filtro">
          <button type="button" :disabled="empty" @click="conferma(data)"><Heroicon icon="check" /> Conferma filtro</button>
        </Teleport>
      </template>
    </component>
    <!-- il pulsante del widget viene portato qui, sempre sotto il widget -->
    <div id="conferma-filtro" class="conferma-row"></div>
  </PopupDialog>
</template>
<style scoped>
.popup-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: bold;
}
.popup-title svg {
  width: 1.2rem;
  height: 1.2rem;
}
.picker-buttons {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.picker-buttons button {
  text-align: left;
}
.conferma-row {
  display: flex;
}
</style>
