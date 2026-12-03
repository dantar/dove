<script setup lang="ts">
import { computed, ref } from 'vue';
import Heroicon from './components/Heroicon.vue';
import LoginForm from './components/LoginForm.vue';
import QrLauncher from './components/QrLauncher.vue';
import ActionsMenu from './components/ActionsMenu.vue';
import { useLoggedUser } from './stores/logged-user';
import { useRoute, useRouter } from 'vue-router'
import { useBrowseData } from './stores/browse-data';
import { SchedaOggettoCampoStarsHandler } from './stores/schede-by-schema';
import UndoableActionsStack from './components/UndoableActionsStack.vue';
import type { RepoAccessObj } from './models/app-user';
import PwaUpdatePrompt from './components/PwaUpdatePrompt.vue';
import PostoMappa from './components/PostoMappa.vue';
import DicebearIdenticon from './components/DicebearIdenticon.vue';
import { useCarrelli } from './stores/carrelli';
import { carrelloName } from './models/carrello';

const loggedUser = useLoggedUser();
const router = useRouter();
const route = useRoute();

const popupMain = ref(false);
// repo di cui mostrare la Mappa (aperta dai pulsanti repo del menu)
const mappaRepo = ref<string>();
// Posto della pagina corrente, evidenziato nella Mappa
const currentPostoId = computed(() =>
  route.path.startsWith('/posto/') ? String(route.params.uuid) : '');

const browse = useBrowseData();
const carrelli = useCarrelli();

function apriMenu() {
  popupMain.value = true;
  // aggiorna i carrelli attivi e i conteggi, che altri utenti possono aver cambiato
  carrelli.load().catch(e => console.log(e));
}

console.log(SchedaOggettoCampoStarsHandler.KEY);

function vai(path: string) {
  popupMain.value = false;
  router.push(path);
}

function cercaQr(uuid: string) {
  popupMain.value = false;
  router.replace(`/qr/${uuid}`);
}

function cambiaRepo(access: RepoAccessObj) {
  browse.switchToRepo(access);
  popupMain.value = false;
  mappaRepo.value = access.root.id;
}

function nomeRepo(access: RepoAccessObj): string {
  return access.root.nome || `Posto ${access.root.id.split('-')[0]}`;
}

async function logout() {
  popupMain.value = false;
  await loggedUser.logout();
}

</script>

<template>
  <div v-if="loggedUser.user.username">
    <header class="app-header">
      <button type="button" class="app-menu" aria-label="Menu" @click="apriMenu()"><Heroicon icon="menu" /></button>
      <span class="app-name">Dove</span>
      <span class="app-user"><Heroicon icon="user" /> {{ loggedUser.user.username }}</span>
    </header>
    <main>
      <UndoableActionsStack></UndoableActionsStack>
      <RouterView />
      <ActionsMenu v-if="popupMain" title="Menu" icon="menu" @close="popupMain = false">
        <div v-if="browse.repo" class="actions-group">
          <div class="actions-group-title"><Heroicon icon="search" /> Ricerca</div>
          <QrLauncher mode="one" @decoded-one="cercaQr">
            <Heroicon icon="qr-code-search" /> Cerca codice QR
          </QrLauncher>
          <button type="button" @click="vai('/search')">
            <Heroicon icon="search" /> Ricerca avanzata
          </button>
        </div>
        <div v-if="loggedUser.user.repos.length > 0" class="actions-group">
          <div class="actions-group-title"><Heroicon icon="archive-box" /> Archivio</div>
          <button v-for="access in loggedUser.user.repos" :key="access.root.id" type="button"
            :class="{ 'repo-active': access.root.id == browse.repo }"
            @click="cambiaRepo(access)">
            <Heroicon :icon="access.root.id == browse.repo ? 'archive-box-check' : 'archive-box'" /> {{ nomeRepo(access) }}
          </button>
        </div>
        <div class="actions-group">
          <div class="actions-group-title"><Heroicon icon="cart" /> Carrelli</div>
          <button type="button" @click="vai('/carrelli')">
            <Heroicon icon="cart" /> I miei carrelli
          </button>
          <button v-for="carrello in carrelli.attivi" :key="carrello.id" type="button"
            class="carrello-menu" @click="vai(`/carrello/${carrello.id}`)">
            <DicebearIdenticon :uuid="carrello.id" />
            <span class="carrello-menu-nome">{{ carrelloName(carrello) }}</span>
            <span class="carrello-menu-count" :title="`${carrello.numeroOggetti} oggetti selezionati`">{{ carrello.numeroOggetti }}</span>
          </button>
        </div>
        <div class="actions-group">
          <div class="actions-group-title"><Heroicon icon="gear" /> Altro</div>
          <button type="button" @click="vai('/print')">
            <Heroicon icon="printer" /> Stampa etichette
          </button>
          <button type="button" :disabled="loggedUser.loading" @click="logout()">
            <Heroicon icon="logout" /> Logout
          </button>
        </div>
      </ActionsMenu>
      <PostoMappa v-if="mappaRepo"
        :repo="mappaRepo"
        :current-id="currentPostoId"
        expand-all
        @close="mappaRepo = undefined"></PostoMappa>
    </main>
  </div>
  <div v-else>
    <LoginForm></LoginForm>
  </div>
  <PwaUpdatePrompt></PwaUpdatePrompt>
</template>

<style scoped>
.app-header {
  position: sticky;
  top: 0;
  z-index: 5;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 10px;
  /* sotto il notch/status bar quando installata come app */
  padding-top: max(6px, env(safe-area-inset-top));
  background-color: white;
  border-bottom: 1px solid #ccc;
}
.app-menu {
  display: flex;
  padding: 4px;
}
.app-name {
  font-size: 1.2rem;
  font-weight: bold;
}
.app-user {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #555;
}
.app-user svg {
  width: 1.2rem;
  height: 1.2rem;
  flex-shrink: 0;
}
.repo-active {
  font-weight: bold;
}
.carrello-menu {
  display: flex;
  align-items: center;
  gap: 6px;
}
.carrello-menu .identicon {
  width: 1.3rem;
  height: 1.3rem;
  flex-shrink: 0;
}
.carrello-menu-nome {
  flex: 1;
  min-width: 0;
  text-align: left;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.carrello-menu-count {
  min-width: 1.5rem;
  padding: 0 6px;
  border-radius: 10px;
  background-color: #1f4e79;
  color: white;
  font-size: 0.8rem;
  text-align: center;
}
@media print {
  .app-header {
    display: none;
  }
}
</style>
