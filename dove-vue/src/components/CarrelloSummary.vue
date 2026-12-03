<script setup lang="ts">
import { carrelloName, type CarrelloObj } from '@/models/carrello';
import { useLoggedUser } from '@/stores/logged-user';
import DicebearIdenticon from './DicebearIdenticon.vue';
import Heroicon from './Heroicon.vue';

interface Props {
  carrello: CarrelloObj,
}
defineProps<Props>();

const loggedUser = useLoggedUser();

function nomeRepo(repo: string): string {
  const access = loggedUser.user.repos.find(r => r.root.id === repo);
  return access ? (access.root.nome || `Posto ${repo.split('-')[0]}`) : `Posto ${repo.split('-')[0]}`;
}
</script>
<template>
  <div class="carrello-summary" :class="{ inattivo: carrello.stato !== 'attivo' }">
    <DicebearIdenticon class="carrello-identicon" :uuid="carrello.id" />
    <div class="carrello-info">
      <div class="carrello-nome">
        {{ carrelloName(carrello) }}
        <span class="stato-badge" :class="`stato--${carrello.stato}`">{{ carrello.stato }}</span>
      </div>
      <div v-if="carrello.descrizione" class="carrello-descrizione">{{ carrello.descrizione }}</div>
      <div class="notimportant">
        <Heroicon icon="archive-box" /> {{ nomeRepo(carrello.repo) }}
        · <Heroicon icon="cart" /> {{ carrello.numeroOggetti }} {{ carrello.numeroOggetti == 1 ? 'oggetto' : 'oggetti' }}
      </div>
      <ul class="carrello-utenti">
        <li v-for="utente in carrello.utenti" :key="utente.id" :class="`stato--${utente.stato}`"
          :title="`${utente.username}: ${utente.stato}`">
          <Heroicon icon="user" />
          <span>{{ utente.username }}<template v-if="utente.id === loggedUser.user.id"> (tu)</template></span>
          <span class="stato-badge" :class="`stato--${utente.stato}`">{{ utente.stato }}</span>
        </li>
      </ul>
      <div class="notimportant">ID: {{ carrello.id }}</div>
    </div>
  </div>
</template>
<style scoped>
.carrello-summary {
  display: flex;
  gap: 10px;
  align-items: flex-start;
  min-width: 0;
}
.carrello-identicon {
  width: 3rem;
  height: 3rem;
  flex-shrink: 0;
}
.carrello-summary.inattivo .carrello-identicon {
  opacity: 0.5;
}
.carrello-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.carrello-nome {
  font-size: 1.1rem;
  font-weight: bold;
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}
.carrello-descrizione {
  white-space: pre-wrap;
}
.notimportant svg {
  width: 0.9rem;
  height: 0.9rem;
  vertical-align: -2px;
}
.carrello-utenti {
  list-style: none;
  padding: 0;
  margin: 2px 0;
  display: flex;
  flex-wrap: wrap;
  gap: 4px 10px;
}
.carrello-utenti li {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 0.9rem;
}
.carrello-utenti svg {
  width: 1rem;
  height: 1rem;
}
.stato-badge {
  font-size: 0.7rem;
  font-weight: normal;
  padding: 0 5px;
  border-radius: 8px;
  border: 1px solid currentColor;
}
.stato--attivo.stato-badge {
  color: #1d6b2f;
}
.stato--inattivo.stato-badge {
  color: gray;
}
</style>
