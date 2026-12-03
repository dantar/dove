<script setup lang="ts">
import { useBrowseData } from '@/stores/browse-data';
import QrLauncher from './QrLauncher.vue';
import { ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import type { PostoBrowseDto, PostoObj } from '@/models/browse-item';
import ItemsGallery from './ItemsGallery.vue';
import SchedaOggettoView from './SchedaOggettoView.vue';
import Heroicon from './Heroicon.vue';
import CardFormat from './CardFormat.vue';
import ImageThumb from './ImageThumb.vue';
import OggettoShort from './OggettoShort.vue';
import PostoTitle from './PostoTitle.vue';
import PostoMappa from './PostoMappa.vue';
import ActionsFab from './ActionsFab.vue';
import PopupDialog from './PopupDialog.vue';
import CarrelloToggle from './CarrelloToggle.vue';

interface Props {
  uuid: string,
}
const props = defineProps<Props>();

const browse = useBrowseData();
const router = useRouter();

const browsed = ref<PostoBrowseDto>();
const mappa = ref(false);
const actions = ref(false);
const editing = ref(false);
const freeze = ref(false);
const form = ref<PostoObj>();

async function loadPosto(uuid: string) {
  mappa.value = false;
  actions.value = false;
  editing.value = false;
  browsed.value = await browse.browsePostoDetails(uuid);
}
loadPosto(props.uuid)
watch(() => props.uuid, loadPosto);

async function addPosto(code: string) {
  const b = browsed.value as PostoBrowseDto;
  freeze.value = true;
  try {
    const created = await browse.addPosto(b.posto.id, code);
    actions.value = false;
    router.push(`/posto/${created.id}`);
  } finally {
    freeze.value = false;
  }
}

async function addOggetto(codes: string[]) {
  const b = browsed.value as PostoBrowseDto;
  freeze.value = true;
  try {
    const os = await browse.addCodes(b.posto.id, codes);
    b.oggetti.push(...os);
    actions.value = false;
  } finally {
    freeze.value = false;
  }
}

function iniziaModifica() {
  const b = browsed.value as PostoBrowseDto;
  form.value = { ...b.posto };
  actions.value = false;
  editing.value = true;
}

function annullaModifica() {
  editing.value = false;
  form.value = undefined;
}

async function saveData() {
  const b = browsed.value as PostoBrowseDto;
  freeze.value = true;
  try {
    const updated = await browse.updatePosto(form.value as PostoObj);
    b.posto.nome = updated.nome;
    editing.value = false;
  } finally {
    freeze.value = false;
  }
}

</script>
<template>
  <div v-if="browsed && browsed.posto" class="posto-details">
    <PostoTitle :posto="browsed.posto" :breadcrumbs="browsed.breadcrumbs" :parent="browsed.breadcrumbs[browsed.breadcrumbs.length - 1]" @click="mappa = true"></PostoTitle>

    <h3 class="section-title">
      Oggetti <template v-if="browsed.oggetti.length > 0">(x{{ browsed.oggetti.length }})</template>
    </h3>
    <ItemsGallery :items="browsed.oggetti">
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
      <template #empty>
        <div class="notimportant">Nessun oggetto in questo posto</div>
      </template>
    </ItemsGallery>

    <PostoMappa v-if="mappa"
      :repo="browsed.repo"
      :current-id="browsed.posto.id"
      :ancestors="browsed.breadcrumbs.map(p => p.id)"
      @close="mappa = false"></PostoMappa>

    <ActionsFab v-model:open="actions" :disabled="freeze">
      <button type="button" :disabled="freeze" @click="iniziaModifica()">
        <Heroicon icon="pencil" /> Modifica posto
      </button>
      <QrLauncher mode="many" :disabled="freeze" @decoded-many="codes => addOggetto(codes)">
        <Heroicon icon="qr-code-add" /> Aggiungi oggetti
      </QrLauncher>
      <QrLauncher mode="one" :disabled="freeze" @decoded-one="code => addPosto(code)">
        <Heroicon icon="qr-code-add" /> Aggiungi posto
      </QrLauncher>
    </ActionsFab>

    <PopupDialog v-if="editing && form" @close="annullaModifica()">
      <form class="edit-form" @submit.prevent="saveData()">
        <label class="data-panel">
          <span class="data-panel-header">Nome</span>
          <input type="text" :placeholder="`Posto ${browsed.posto.id.split('-')[0]}`" v-model="form.nome" :disabled="freeze"/>
        </label>
        <div class="edit-buttons">
          <button @click="annullaModifica()" type="button" :disabled="freeze"><Heroicon icon="cancel"/> Annulla</button>
          <button type="submit" :disabled="freeze"><Heroicon icon="check"/> Salva</button>
        </div>
      </form>
    </PopupDialog>
  </div>
  <div v-else>Loading...</div>
</template>
<style scoped>
.posto-details {
  /* spazio per il pulsante azioni flottante */
  padding-bottom: 88px;
}
.section-title {
  font-size: 0.9rem;
  font-weight: normal;
  color: gray;
  margin: 1rem 10px 0.5rem;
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
