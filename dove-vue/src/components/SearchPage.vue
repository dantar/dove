<script setup lang="ts">
import { ref } from 'vue';
import { RouterLink } from 'vue-router';
import { useSearchData } from '@/stores/search-data';
import { useBrowseData } from '@/stores/browse-data';
import ItemsGallery from './ItemsGallery.vue';
import CardFormat from './CardFormat.vue';
import OggettoShort from './OggettoShort.vue';
import CarrelloToggle from './CarrelloToggle.vue';
import ImageThumb from './ImageThumb.vue';
import SchedaOggettoView from './SchedaOggettoView.vue';
import SearchMore from './SearchMore.vue';
import Heroicon from './Heroicon.vue';
import SearchCriterio from './SearchCriterio.vue';
import SearchFilterPicker from './SearchFilterPicker.vue';

const browse = useBrowseData();
const search = useSearchData();
const repo = ref(browse.currentRepo());
// criteri e risultati restano nello store finché non si cambia repo
search.ensureRepo(repo.value.root.id);

const picker = ref(false);

async function cerca() {
  try {
    await search.doSearch();
  } catch (e) {
    console.error('Ricerca fallita', e);
  }
}
</script>
<template>
  <div class="search-page">
    <h2 class="page-title repo-title">
      <ImageThumb :uuid="repo.root.id" :image="''" />
      <span>{{ repo.root.nome || `Posto ${repo.root.id.split('-')[0]}` }}</span>
    </h2>

    <template v-if="search.view === 'build'">
      <div class="section-title">Filtri di ricerca</div>
      <CardFormat class="criterio-card" v-for="(queryitem, i) in search.draft.query" :key="i">
        <button type="button" class="top-right-button" title="Rimuovi filtro" @click="search.removeCriterio(i)">
          <Heroicon icon="trash" />
        </button>
        <div class="spacedarea">
          <SearchCriterio :criterio="queryitem" :repo="repo" />
        </div>
      </CardFormat>
      <div v-if="search.draft.query.length === 0" class="notimportant spacedarea">
        Nessun filtro: aggiungine almeno uno per cercare.
      </div>
      <div class="builder-buttons">
        <button type="button" @click="picker = true"><Heroicon icon="plus" /> Aggiungi filtro</button>
        <button type="button" :disabled="search.draft.query.length === 0" @click="search.clearCriteri()">
          <Heroicon icon="trash" /> Elimina filtri
        </button>
        <button type="button" class="cerca" :disabled="search.draft.query.length === 0" @click="cerca()">
          <Heroicon icon="magnifying-glass" /> Cerca
        </button>
      </div>
      <SearchFilterPicker v-if="picker" :repo="repo"
        @add="c => search.addCriterio(c)"
        @close="picker = false" />
    </template>

    <template v-else>
      <div class="results-header">
        <button type="button" class="back-button" aria-label="Torna ai filtri" title="Torna ai filtri" @click="search.backToBuilder()">
          <Heroicon icon="arrow-left" />
        </button>
        <span class="section-title">
          Risultati <template v-if="!search.loading && !search.error">(x{{ search.page.totalElements }})</template>
        </span>
      </div>
      <ul class="criteri-attivi">
        <li v-for="(queryitem, i) in search.form.query" :key="i">
          <SearchCriterio :criterio="queryitem" :repo="repo" />
        </li>
      </ul>
      <div v-if="search.loading" class="loading">
        <span class="spinner" aria-hidden="true"></span> Ricerca in corso…
      </div>
      <div v-else-if="search.error" class="notimportant spacedarea">
        La ricerca non è riuscita. Torna ai filtri e riprova.
      </div>
      <ItemsGallery v-else :items="search.found">
        <template #item="{ item }">
          <RouterLink :to="`/oggetto/${item.id}`">
            <CardFormat>
              <template #header>
                <div class="oggetto-header">
                  <OggettoShort :oggetto="item"></OggettoShort>
                  <CarrelloToggle :oggetto="item" />
                </div>
              </template>
              <template #image>
                <ImageThumb :uuid="item.id" :image="item.thumbnail"></ImageThumb>
              </template>
              <template #default>
                <SchedaOggettoView v-if="item.scheda"
                    :scheda="item.scheda"
                    :form="item.scheda"
                    :editable="false"
                    :saving="false"
                    :repo="item.repo"
                    ></SchedaOggettoView>
              </template>
            </CardFormat>
          </RouterLink>
        </template>
        <template #end>
          <SearchMore v-if="!search.page.last"></SearchMore>
        </template>
        <template #empty>
          <div class="notimportant">Nessun risultato trovato</div>
        </template>
      </ItemsGallery>
    </template>
  </div>
</template>
<style scoped>
.spacedarea {
  margin: 5px;
}
.repo-title {
  display: flex;
  align-items: center;
  gap: 8px;
}
.repo-title :deep(.identicon),
.repo-title :deep(.imagethumb) {
  width: 2rem;
  height: 2rem;
  flex-shrink: 0;
}
.section-title {
  font-weight: bold;
  margin: 5px;
}
.criterio-card {
  position: relative;
  padding-right: 48px;
}
.top-right-button {
  position: absolute;
  top: 5px;
  right: 5px;
}
.builder-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 10px 5px;
}
.builder-buttons .cerca {
  margin-left: auto;
}
.results-header {
  display: flex;
  align-items: center;
  gap: 6px;
}
.back-button {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 6px;
}
.back-button svg {
  width: 1.4rem;
  height: 1.4rem;
}
.criteri-attivi {
  list-style: none;
  margin: 0 5px 8px;
  padding: 4px 6px;
  border-left: 3px solid #ddd;
  font-size: 0.9rem;
}
.criteri-attivi li + li {
  margin-top: 4px;
}
.loading {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 20px 5px;
  color: gray;
}
.spinner {
  width: 1.6rem;
  height: 1.6rem;
  border: 3px solid #ddd;
  border-top-color: #555;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}
</style>
