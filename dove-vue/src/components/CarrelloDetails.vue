<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import type { PostoObj } from '@/models/browse-item';
import type { CarrelloBrowseDto, CarrelloForm, CarrelloOggettoObj, UtenteShortObj } from '@/models/carrello';
import { carrelloName } from '@/models/carrello';
import { useCarrelli } from '@/stores/carrelli';
import { useBrowseData } from '@/stores/browse-data';
import { useLoggedUser } from '@/stores/logged-user';
import BackButton from './BackButton.vue';
import CarrelloSummary from './CarrelloSummary.vue';
import CarrelloToggle from './CarrelloToggle.vue';
import ItemsGallery from './ItemsGallery.vue';
import CardFormat from './CardFormat.vue';
import ImageThumb from './ImageThumb.vue';
import OggettoShort from './OggettoShort.vue';
import SchedaOggettoView from './SchedaOggettoView.vue';
import PostoMappa from './PostoMappa.vue';
import ActionsFab from './ActionsFab.vue';
import PopupDialog from './PopupDialog.vue';
import QrLauncher from './QrLauncher.vue';
import Heroicon from './Heroicon.vue';

interface Props {
  uuid: string,
}
const props = defineProps<Props>();

const carrelli = useCarrelli();
const browse = useBrowseData();
const loggedUser = useLoggedUser();
const router = useRouter();

const browsed = ref<CarrelloBrowseDto>();
const error = ref(false);
// oggetti elencati nella pagina: restano visibili anche se deselezionati,
// così possono essere riselezionati finché non si lascia la pagina
const entries = ref<CarrelloOggettoObj[]>([]);
const selezionati = ref(new Set<string>());
const pending = ref(new Set<string>());

const freeze = ref(false);
const actions = ref(false);
const pickDestinazione = ref(false);
const editForm = ref<CarrelloForm>();
const candidati = ref<UtenteShortObj[]>();
const confermaEsci = ref(false);
const messaggio = ref('');

const carrello = computed(() => browsed.value?.carrello);

async function loadCarrello(uuid: string) {
  actions.value = false;
  pickDestinazione.value = false;
  editForm.value = undefined;
  candidati.value = undefined;
  confermaEsci.value = false;
  messaggio.value = '';
  error.value = false;
  browsed.value = undefined;
  try {
    applica(await carrelli.browse(uuid), []);
  } catch (e) {
    console.log(e);
    error.value = true;
  }
}
loadCarrello(props.uuid);
watch(() => props.uuid, loadCarrello);

// mostra il contenuto del carrello, mantenendo in coda gli oggetti deselezionati in questa pagina
function applica(dto: CarrelloBrowseDto, deselezionati: CarrelloOggettoObj[]) {
  browsed.value = dto;
  const ids = new Set(dto.oggetti.map(e => e.oggetto.id));
  entries.value = [...dto.oggetti, ...deselezionati.filter(e => !ids.has(e.oggetto.id))];
  selezionati.value = ids;
}

function aggiuntoDa(entry: CarrelloOggettoObj): string | undefined {
  if (!entry.utente) {
    return 'utente rimosso';
  }
  return entry.utente.id !== loggedUser.user.id ? entry.utente.username : undefined;
}

async function toggleOggetto(entry: CarrelloOggettoObj) {
  const c = carrello.value;
  if (!c) {
    return;
  }
  const id = entry.oggetto.id;
  pending.value = new Set(pending.value).add(id);
  try {
    const next = new Set(selezionati.value);
    let aggiornato;
    if (next.has(id)) {
      aggiornato = await carrelli.deseleziona(c.id, id);
      next.delete(id);
      entry.oggetto.carrelli = (entry.oggetto.carrelli ?? []).filter(x => x !== c.id);
    } else {
      aggiornato = await carrelli.seleziona(c.id, id);
      next.add(id);
      entry.utente = { id: loggedUser.user.id, username: loggedUser.user.username };
      if (c.stato === 'attivo') {
        entry.oggetto.carrelli = [...(entry.oggetto.carrelli ?? []), c.id];
      }
    }
    selezionati.value = next;
    (browsed.value as CarrelloBrowseDto).carrello = aggiornato;
  } catch (e) {
    console.log(e);
  } finally {
    const p = new Set(pending.value);
    p.delete(id);
    pending.value = p;
  }
}

function azione(f: () => void) {
  actions.value = false;
  f();
}

async function spostaIn(posto: PostoObj) {
  const c = carrello.value;
  if (!c) {
    return;
  }
  pickDestinazione.value = false;
  actions.value = false;
  freeze.value = true;
  try {
    const numero = selezionati.value.size;
    const deselezionati = entries.value.filter(e => !selezionati.value.has(e.oggetto.id));
    applica(await carrelli.sposta(c.id, posto.id), deselezionati);
    messaggio.value = `${numero} ${numero == 1 ? 'oggetto spostato' : 'oggetti spostati'} in ${posto.nome || `Posto ${posto.id.split('-')[0]}`}`;
  } catch (e) {
    console.log(e);
    messaggio.value = 'Spostamento non riuscito';
  } finally {
    freeze.value = false;
  }
}

async function spostaConQr(code: string) {
  freeze.value = true;
  try {
    const destination = await browse.getAnyObj(code);
    if (destination.posto && !destination.oggetto) {
      await spostaIn(destination.posto);
    } else {
      actions.value = false;
      messaggio.value = 'Il codice non è un posto';
    }
  } finally {
    freeze.value = false;
  }
}

async function cambiaStato() {
  const c = carrello.value;
  if (!c) {
    return;
  }
  actions.value = false;
  freeze.value = true;
  try {
    const nuovoStato = c.stato === 'attivo' ? 'inattivo' : 'attivo';
    (browsed.value as CarrelloBrowseDto).carrello = await carrelli.setStato(c.id, nuovoStato);
    // aggiorna lo stato di selezione per i pulsanti degli altri carrelli
    entries.value.forEach(e => {
      const altri = (e.oggetto.carrelli ?? []).filter(x => x !== c.id);
      e.oggetto.carrelli = nuovoStato === 'attivo' && selezionati.value.has(e.oggetto.id) ? [...altri, c.id] : altri;
    });
  } finally {
    freeze.value = false;
  }
}

function iniziaModifica() {
  const c = carrello.value;
  if (!c) {
    return;
  }
  actions.value = false;
  editForm.value = { repo: c.repo, nome: c.nome, descrizione: c.descrizione ?? '' };
}

async function salvaModifica() {
  const c = carrello.value;
  const f = editForm.value;
  if (!c || !f || !f.nome.trim()) {
    return;
  }
  freeze.value = true;
  try {
    (browsed.value as CarrelloBrowseDto).carrello = await carrelli.aggiorna(c.id, f);
    editForm.value = undefined;
  } finally {
    freeze.value = false;
  }
}

async function apriCandidati() {
  const c = carrello.value;
  if (!c) {
    return;
  }
  actions.value = false;
  freeze.value = true;
  try {
    candidati.value = await carrelli.candidati(c.id);
  } finally {
    freeze.value = false;
  }
}

async function aggiungiUtente(utente: UtenteShortObj) {
  const c = carrello.value;
  if (!c) {
    return;
  }
  freeze.value = true;
  try {
    (browsed.value as CarrelloBrowseDto).carrello = await carrelli.aggiungiUtente(c.id, utente.id);
    candidati.value = undefined;
  } finally {
    freeze.value = false;
  }
}

async function esci() {
  const c = carrello.value;
  if (!c) {
    return;
  }
  freeze.value = true;
  try {
    await carrelli.esci(c.id);
    confermaEsci.value = false;
    router.replace('/carrelli');
  } finally {
    freeze.value = false;
  }
}
</script>
<template>
  <div v-if="browsed && carrello" class="carrello-page">
    <div class="carrello-header">
      <BackButton to="/carrelli" />
      <CarrelloSummary :carrello="carrello" />
    </div>

    <div v-if="messaggio" class="messaggio" @click="messaggio = ''">{{ messaggio }}</div>

    <h3 class="section-title">
      Oggetti selezionati <template v-if="selezionati.size > 0">(x{{ selezionati.size }})</template>
    </h3>
    <ItemsGallery :items="entries">
      <template #item="{ item }">
        <RouterLink :to="`/oggetto/${item.oggetto.id}`" :class="{ deselezionato: !selezionati.has(item.oggetto.id) }">
          <CardFormat>
            <template #header>
              <div class="oggetto-header">
                <OggettoShort :oggetto="item.oggetto"></OggettoShort>
                <button type="button" class="carrello-toggle"
                  :class="{ selected: selezionati.has(item.oggetto.id) }"
                  :disabled="pending.has(item.oggetto.id)"
                  :aria-pressed="selezionati.has(item.oggetto.id)"
                  :title="selezionati.has(item.oggetto.id) ? `Togli da ${carrelloName(carrello)}` : `Riseleziona in ${carrelloName(carrello)}`"
                  @click.prevent.stop="toggleOggetto(item)">
                  <Heroicon :icon="selezionati.has(item.oggetto.id) ? 'checked' : 'unchecked'" />
                  {{ selezionati.has(item.oggetto.id) ? 'Selezionato' : 'Deselezionato' }}
                </button>
                <div v-if="selezionati.has(item.oggetto.id) && aggiuntoDa(item)" class="aggiunto-da notimportant">
                  <Heroicon icon="user" /> Aggiunto da {{ aggiuntoDa(item) }}
                </div>
                <CarrelloToggle :oggetto="item.oggetto" :exclude="carrello.id" />
              </div>
            </template>
            <template #image>
              <ImageThumb :uuid="item.oggetto.id" :image="item.oggetto.thumbnail"></ImageThumb>
            </template>
            <template #default>
              <SchedaOggettoView v-if="item.oggetto.scheda"
                  :scheda="item.oggetto.scheda"
                  :form="item.oggetto.scheda"
                  :editable="false"
                  :saving="false"
                  :repo="item.oggetto.repo"
                  ></SchedaOggettoView>
            </template>
          </CardFormat>
        </RouterLink>
      </template>
      <template #empty>
        <div class="notimportant empty">
          Nessun oggetto nel carrello.
          <template v-if="carrello.stato === 'attivo'">Selezionali dai posti, dalla ricerca o dalla pagina dell'oggetto.</template>
          <template v-else>Attiva il carrello per selezionare oggetti.</template>
        </div>
      </template>
    </ItemsGallery>

    <PostoMappa v-if="pickDestinazione"
      mode="pick"
      title="Sposta tutti in…"
      :repo="carrello.repo"
      current-id=""
      @select="p => spostaIn(p)"
      @close="pickDestinazione = false"></PostoMappa>

    <ActionsFab v-model:open="actions" :disabled="freeze">
      <div class="actions-group">
        <div class="actions-group-title"><Heroicon icon="cart" /> Azioni sugli oggetti ({{ selezionati.size }})</div>
        <button type="button" :disabled="freeze || selezionati.size === 0" @click="azione(() => pickDestinazione = true)">
          <Heroicon icon="map" /> Sposta (Mappa)
        </button>
        <QrLauncher mode="one" :disabled="freeze || selezionati.size === 0" @decoded-one="code => spostaConQr(code)">
          <Heroicon icon="qr-code" /> Sposta (QR)
        </QrLauncher>
      </div>
      <div class="actions-group">
        <div class="actions-group-title"><Heroicon icon="gear" /> Carrello</div>
        <button type="button" :disabled="freeze" @click="cambiaStato()">
          <Heroicon :icon="carrello.stato === 'attivo' ? 'unchecked' : 'checked'" />
          {{ carrello.stato === 'attivo' ? 'Disattiva' : 'Attiva' }}
        </button>
        <button type="button" :disabled="freeze" @click="iniziaModifica()">
          <Heroicon icon="pencil" /> Modifica
        </button>
        <button type="button" :disabled="freeze" @click="apriCandidati()">
          <Heroicon icon="user" /> Aggiungi utente
        </button>
        <button type="button" :disabled="freeze" @click="azione(() => confermaEsci = true)">
          <Heroicon icon="logout" /> Esci dal carrello
        </button>
      </div>
    </ActionsFab>

    <PopupDialog v-if="editForm" @close="editForm = undefined">
      <form class="edit-form" @submit.prevent="salvaModifica()">
        <label class="data-panel">
          <span class="data-panel-header">Nome</span>
          <input type="text" v-model="editForm.nome" required :disabled="freeze" />
        </label>
        <label class="data-panel">
          <span class="data-panel-header">Descrizione (facoltativa)</span>
          <textarea v-model="editForm.descrizione" rows="3" :disabled="freeze"></textarea>
        </label>
        <div class="edit-buttons">
          <button type="button" :disabled="freeze" @click="editForm = undefined"><Heroicon icon="cancel" /> Annulla</button>
          <button type="submit" :disabled="freeze || !editForm.nome.trim()"><Heroicon icon="check" /> Salva</button>
        </div>
      </form>
    </PopupDialog>

    <PopupDialog v-if="candidati" @close="candidati = undefined">
      <div class="popup-title"><Heroicon icon="user" /> Aggiungi utente</div>
      <div class="notimportant">L'utente aggiunto troverà il carrello disattivato.</div>
      <div class="candidati">
        <button v-for="utente in candidati" :key="utente.id" type="button" :disabled="freeze" @click="aggiungiUtente(utente)">
          <Heroicon icon="user" /> {{ utente.username }}
        </button>
        <div v-if="candidati.length === 0" class="notimportant">
          Nessun altro utente ha accesso a questo archivio.
        </div>
      </div>
    </PopupDialog>

    <PopupDialog v-if="confermaEsci" @close="confermaEsci = false">
      <div class="popup-title"><Heroicon icon="logout" /> Esci dal carrello</div>
      <p>
        Uscire da «{{ carrelloName(carrello) }}»?
        <template v-if="carrello.utenti.length <= 1">Sei l'unico utente: il carrello verrà eliminato.</template>
      </p>
      <div class="edit-buttons">
        <button type="button" :disabled="freeze" @click="confermaEsci = false"><Heroicon icon="cancel" /> Annulla</button>
        <button type="button" :disabled="freeze" @click="esci()"><Heroicon icon="logout" /> Esci</button>
      </div>
    </PopupDialog>
  </div>
  <div v-else-if="error" class="notimportant empty">Carrello non trovato.</div>
  <div v-else>Loading...</div>
</template>
<style scoped>
.carrello-page {
  /* spazio per il pulsante azioni flottante */
  padding-bottom: 88px;
}
.carrello-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  background-color: #ddd;
}
.carrello-header > :last-child {
  flex: 1;
  min-width: 0;
}
.messaggio {
  margin: 8px 10px;
  padding: 6px 10px;
  border-radius: 6px;
  background-color: #e6f0f8;
  cursor: pointer;
}
.section-title {
  font-size: 0.9rem;
  font-weight: normal;
  color: gray;
  margin: 1rem 10px 0.5rem;
}
.empty {
  margin: 10px;
}
.oggetto-header {
  text-align: center;
  font-size: 1.1em;
}
.card-image .identicon,
.card-image .imagethumb {
  width: 100px;
}
.card-image .identicon {
  padding: 15%;
}
.deselezionato {
  opacity: 0.45;
}
.carrello-toggle {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  margin: 4px 0;
  padding: 2px 8px;
  font-size: 0.8rem;
}
.carrello-toggle.selected {
  font-weight: bold;
  outline: 2px solid #1f4e79;
}
.carrello-toggle svg {
  width: 1.1rem;
  height: 1.1rem;
}
.aggiunto-da {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 3px;
}
.aggiunto-da svg {
  width: 0.9rem;
  height: 0.9rem;
}
.popup-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 1.1rem;
}
.popup-title svg {
  width: 1.3rem;
  height: 1.3rem;
}
.candidati {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 8px;
}
.edit-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.edit-form input[type="text"] {
  width: 100%;
  box-sizing: border-box;
}
.edit-buttons {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
