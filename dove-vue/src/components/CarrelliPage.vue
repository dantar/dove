<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import type { CarrelloForm } from '@/models/carrello';
import type { RepoAccessObj } from '@/models/app-user';
import { useCarrelli } from '@/stores/carrelli';
import { useBrowseData } from '@/stores/browse-data';
import { useLoggedUser } from '@/stores/logged-user';
import CardFormat from './CardFormat.vue';
import CarrelloSummary from './CarrelloSummary.vue';
import ActionsFab from './ActionsFab.vue';
import PopupDialog from './PopupDialog.vue';
import Heroicon from './Heroicon.vue';

const carrelli = useCarrelli();
const browse = useBrowseData();
const loggedUser = useLoggedUser();
const router = useRouter();

const loading = ref(true);
const actions = ref(false);
const freeze = ref(false);
const form = ref<CarrelloForm>();

onMounted(async () => {
  try {
    await carrelli.load();
  } catch (e) {
    console.log(e);
  } finally {
    loading.value = false;
  }
});

function nomeRepo(access: RepoAccessObj): string {
  return access.root.nome || `Posto ${access.root.id.split('-')[0]}`;
}

function nuovoCarrello() {
  actions.value = false;
  form.value = { repo: browse.repo, nome: '', descrizione: '' };
}

async function creaCarrello() {
  const f = form.value as CarrelloForm;
  if (!f.nome.trim() || !f.repo) {
    return;
  }
  freeze.value = true;
  try {
    const creato = await carrelli.crea(f);
    form.value = undefined;
    router.push(`/carrello/${creato.id}`);
  } finally {
    freeze.value = false;
  }
}
</script>
<template>
  <div class="carrelli-page">
    <h2 class="page-title"><Heroicon icon="cart" /> Carrelli</h2>
    <div v-if="loading" class="notimportant">Loading...</div>
    <div v-else-if="carrelli.carrelli.length === 0" class="notimportant empty">
      Nessun carrello. Creane uno dal pulsante azioni.
    </div>
    <div v-else class="carrelli-list">
      <RouterLink v-for="carrello in carrelli.carrelli" :key="carrello.id" :to="`/carrello/${carrello.id}`">
        <CardFormat>
          <div class="carrello-card">
            <CarrelloSummary :carrello="carrello" />
          </div>
        </CardFormat>
      </RouterLink>
    </div>

    <ActionsFab v-model:open="actions" :disabled="freeze">
      <button type="button" :disabled="freeze || !browse.repo" @click="nuovoCarrello()">
        <Heroicon icon="cart" /> Nuovo carrello
      </button>
    </ActionsFab>

    <PopupDialog v-if="form" @close="form = undefined">
      <form class="edit-form" @submit.prevent="creaCarrello()">
        <div class="form-title"><Heroicon icon="cart" /> Nuovo carrello</div>
        <label class="data-panel">
          <span class="data-panel-header">Nome</span>
          <input type="text" v-model="form.nome" required :disabled="freeze" />
        </label>
        <label class="data-panel">
          <span class="data-panel-header">Descrizione (facoltativa)</span>
          <textarea v-model="form.descrizione" rows="3" :disabled="freeze"></textarea>
        </label>
        <label class="data-panel">
          <span class="data-panel-header">Archivio</span>
          <select v-model="form.repo" :disabled="freeze || loggedUser.user.repos.length < 2">
            <option v-for="access in loggedUser.user.repos" :key="access.root.id" :value="access.root.id">
              {{ nomeRepo(access) }}
            </option>
          </select>
        </label>
        <div class="edit-buttons">
          <button type="button" :disabled="freeze" @click="form = undefined"><Heroicon icon="cancel" /> Annulla</button>
          <button type="submit" :disabled="freeze || !form.nome.trim()"><Heroicon icon="check" /> Crea</button>
        </div>
      </form>
    </PopupDialog>
  </div>
</template>
<style scoped>
.carrelli-page {
  /* spazio per il pulsante azioni flottante */
  padding-bottom: 88px;
}
.page-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 1.2rem;
  margin: 10px;
}
.page-title svg {
  width: 1.4rem;
  height: 1.4rem;
}
.empty {
  margin: 10px;
}
.carrelli-list {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}
.carrelli-list a {
  color: inherit;
  text-decoration: none;
}
.carrello-card {
  padding: 8px;
}
.form-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 1.1rem;
}
.form-title svg {
  width: 1.3rem;
  height: 1.3rem;
}
.edit-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.edit-form input[type="text"],
.edit-form select {
  width: 100%;
  box-sizing: border-box;
}
.edit-buttons {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
