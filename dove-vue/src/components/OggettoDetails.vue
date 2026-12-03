<script setup lang="ts">
import { useBrowseData } from '@/stores/browse-data';
import { ref, watch } from 'vue';
import { oggettoName, SchedaBySchema, SchedaOggetto, type OggettoBrowseDto, type OggettoObj } from '@/models/browse-item';
import AddPhotosButton from './AddPhotosButton.vue';
import PostoPath from './PostoPath.vue';
import PostoMappa from './PostoMappa.vue';
import ActionsFab from './ActionsFab.vue';
import BackButton from './BackButton.vue';
import SchedaOggettoView from './SchedaOggettoView.vue';
import ItemsGallery from './ItemsGallery.vue';
import ImageThumb from './ImageThumb.vue';
import Heroicon from './Heroicon.vue';
import QrLauncher from './QrLauncher.vue';
import CardFormat from './CardFormat.vue';
import OggettoShort from './OggettoShort.vue';
import PopupDialog from './PopupDialog.vue';
import { useRouter } from 'vue-router';
import { UndoableAction, useUndoableActions } from '@/stores/undoable-actions';
import type { TipoSchedaOggetto } from '@/stores/schede-by-schema';
import SchedaBySchemaView from './SchedaBySchemaView.vue';
import CarrelloToggle from './CarrelloToggle.vue';

interface Props {
  uuid: string,
}
const props = defineProps<Props>();

const browse = useBrowseData();
const router = useRouter();

const selectedImage = ref('');

const browsed = ref<OggettoBrowseDto>();
const editing = ref(false);
const freeze = ref(false);
const mappa = ref(false);
const pickDestinazione = ref(false);
const actions = ref(false);

const undoables = useUndoableActions();

async function loadOggetto(uuid: string) {
    freeze.value = true;
    const bo = await browse.browseOggettoDetails(uuid);
    setOggetto(bo.oggetto);
    browsed.value = bo;
    freeze.value = false;
}
loadOggetto(props.uuid)

watch(() => props.uuid, (uuid) => {
    mappa.value = false;
    pickDestinazione.value = false;
    actions.value = false;
    loadOggetto(uuid);
});

function setOggetto(o: OggettoObj) {
    form.value = JSON.parse(JSON.stringify(o));
}

function iniziaModifica() {
    if (browsed.value) {
        setOggetto(browsed.value.oggetto);
    }
    editing.value = true;
}

function annullaModifica() {
    if (browsed.value) {
        setOggetto(browsed.value.oggetto);
    }
    editing.value = false;
}

const saveData = async () => {
  freeze.value = true;
  const browse = useBrowseData();
  const updated = await browse.updateOggetto(form.value as OggettoObj);
  await loadOggetto(updated.id);
  freeze.value = false;
  editing.value = false;
}

const form = ref<OggettoObj>();

async function refreshThumbnail() {
    if (browsed.value && !browsed.value.oggetto.thumbnail && browsed.value.oggetto.immagini) {
        browsed.value.oggetto.thumbnail = browsed.value.oggetto.immagini[0] as string;
        if (form.value) {
            form.value.thumbnail = browsed.value.oggetto.thumbnail;
        }
    }
}

async function spostaInPosto(idPosto: string) {
    pickDestinazione.value = false;
    actions.value = false;
    const o = (form.value as OggettoObj);
    o.idPosto = idPosto;
    await saveData();
}

async function spostaOggettoIn(code: string) {
    freeze.value = true;
    const destination = await browse.getAnyObj(code);
    if (destination.posto && !destination.oggetto) {
        await spostaInPosto(destination.id);
    } else {
        freeze.value = false;
    }
}

function azione(f: () => void) {
    actions.value = false;
    f();
}

function clickImage(id: string) {
    if (selectedImage.value == id) {
        selectedImage.value = '';
    } else {
        selectedImage.value = id;
    }
}

function deleteOggetto() {
    freeze.value = true;
    const b = browsed.value as OggettoBrowseDto;
    const undoable = undoables.newUndoable( async () => {
        const deleted = await browse.deleteOggetto(b.oggetto.id);
        freeze.value = false;
    });
    undoable.text = `Eliminazione ${oggettoName(b.oggetto)}`;
    UndoableAction.start(undoable)
    .then((done: string) => {
        console.log(`Done: ${done}`);
    })
    .catch(error => {
        console.log(error);
    })
    ;
    router.replace(`/posto/${b.posto.id}`);
}

async function toggleThumbnail(uuid: string) {
    freeze.value = true;
    if (form.value || form.value == '') {
        form.value.thumbnail = form.value.thumbnail == uuid ? '' : uuid;
        const updated = await browse.updateOggetto(form.value as OggettoObj);
        await loadOggetto(updated.id);
    }
    freeze.value = false;
}

async function trashThumbnail(uuid: string) {
    freeze.value = true;
    if (form.value || form.value == '') {
        form.value.thumbnail = form.value.thumbnail == uuid ? '' : form.value.thumbnail;
        await browse.deletePicture(form.value.id, uuid);
        await loadOggetto(form.value.id);
    }
    freeze.value = false;
}

const checkoutSchema = ref<TipoSchedaOggetto>();
const checkoutData = ref<SchedaBySchema>();

function iniziaCheckout(schema: TipoSchedaOggetto) {
    if (checkoutSchema.value) {
        annullaCheckout();
    } else {
        checkoutSchema.value = schema;
        const scheda: SchedaBySchema = new SchedaOggetto(SchedaBySchema.KEY) as SchedaBySchema;
        const proto = SchedaOggetto.protos[SchedaBySchema.KEY];
        if (proto) {
            proto(scheda);
            SchedaBySchema.init(scheda);
            SchedaBySchema.initWithSchema(schema, scheda);
        }
        checkoutData.value = scheda;
    }
}

function annullaCheckout() {
    checkoutSchema.value = undefined;
    checkoutData.value = undefined;
}

function saveCheckout() {
    freeze.value = true;
    const b = browsed.value as OggettoBrowseDto;
    const undoable = undoables.newUndoable( async () => {
        const deleted = await browse.checkoutOggetto(b.oggetto.id, checkoutData.value as SchedaBySchema);
        freeze.value = false;
    });
    undoable.text = `Consegna ${oggettoName(b.oggetto)}`;
    UndoableAction.start(undoable)
    .then((done: string) => {
        console.log(`Done: ${done}`);
    })
    .catch(error => {
        console.log(error);
    })
    ;
    router.replace(`/posto/${b.posto.id}`);
}

</script>

<template>
    <div v-if="browsed" class="oggetto-page">
        <div class="oggetto-header">
            <BackButton v-if="browsed.posto" :to="`/posto/${browsed.posto.id}`" />
            <div class="oggetto-title" role="button" tabindex="0"
                @click="mappa = !!browsed.posto"
                @keydown.enter.self="mappa = !!browsed.posto">
                <PostoPath v-if="browsed.posto" :posti="browsed.breadcrumbs.concat(browsed.posto)"></PostoPath>
                <form class="oggetto-main" @submit.prevent="saveData()">
                    <OggettoShort :oggetto="browsed.oggetto">
                        <template #nome v-if="browsed.oggetto.nome == ''">
                            <input type="text" @click.stop.prevent :placeholder="`Oggetto ${browsed.oggetto.id.split('-')[0]}`" v-model="(form as OggettoObj).nome" :disabled="freeze"/>
                        </template>
                    </OggettoShort>
                    <button v-if="!editing && browsed.oggetto.nome == '' && form?.nome != ''"
                        type="submit" :disabled="freeze" @click.stop><Heroicon icon="check"/> Salva</button>
                    <Heroicon v-if="browsed.posto" class="oggetto-map-icon" icon="map" />
                </form>
                <div class="notimportant">ID: {{ browsed.oggetto.id }}</div>
                <CarrelloToggle :oggetto="browsed.oggetto" />
            </div>
        </div>

        <CardFormat class="oggetto-details">
            <template #image>
            </template>
            <div class="oggetto-img">
                <ImageThumb @click="selectedImage = browsed.oggetto.thumbnail" class="mainthumb" :uuid="browsed.oggetto.id" :image="browsed.oggetto.thumbnail"></ImageThumb>
            </div>
            <SchedaOggettoView v-if="form?.scheda"
                :scheda="browsed.oggetto.scheda"
                :form="form?.scheda"
                :editable="false"
                :saving="freeze"
                :repo="browsed.repo"
                ></SchedaOggettoView>
        </CardFormat>

        <h3 class="section-title">
            Galleria <template v-if="browsed.oggetto.immagini.length > 0">(x{{ browsed.oggetto.immagini.length }})</template>
        </h3>
        <ItemsGallery :items="browsed.oggetto.immagini.filter(
            item => item != browsed?.oggetto.thumbnail
        )">
            <template #item="{ item }">
                <div style="position: relative;">
                    <ImageThumb @click="clickImage(item)" :uuid="`${uuid}`" :image="`${item}`" :class="{expanded: selectedImage == item}"></ImageThumb>
                </div>
            </template>
            <template #empty>
                <div class="notimportant">Questo oggetto non ha foto.</div>
            </template>
        </ItemsGallery>

        <PostoMappa v-if="mappa && browsed.posto"
            :repo="browsed.repo"
            :current-id="browsed.posto.id"
            :ancestors="browsed.breadcrumbs.map(p => p.id)"
            @close="mappa = false"></PostoMappa>
        <PostoMappa v-if="pickDestinazione && browsed.posto"
            mode="pick"
            title="Sposta in…"
            :repo="browsed.repo"
            :current-id="browsed.posto.id"
            :ancestors="browsed.breadcrumbs.map(p => p.id)"
            @select="p => spostaInPosto(p.id)"
            @close="pickDestinazione = false"></PostoMappa>

        <ActionsFab v-model:open="actions" :disabled="freeze">
            <div class="actions-group">
                <div class="actions-group-title"><Heroicon icon="archive" /> Oggetto</div>
                <button type="button" :disabled="freeze" @click="azione(iniziaModifica)">
                    <Heroicon icon="pencil"/> Modifica
                </button>
                <AddPhotosButton @upload="refreshThumbnail(); actions = false" :uuid="browsed.oggetto.id" :gallery="browsed.oggetto.immagini" :freeze="freeze"></AddPhotosButton>
            </div>
            <div class="actions-group">
                <div class="actions-group-title"><Heroicon icon="arrow-path" /> Sposta</div>
                <button v-if="browsed.posto" type="button" :disabled="freeze" @click="azione(() => pickDestinazione = true)">
                    <Heroicon icon="map"/> Sposta (Mappa)
                </button>
                <QrLauncher mode="one" :disabled="freeze" @decoded-one="(code) => spostaOggettoIn(code)">
                    <Heroicon icon="qr-code"></Heroicon> Sposta (QR)
                </QrLauncher>
            </div>
            <div class="actions-group">
                <div class="actions-group-title"><Heroicon icon="archive-checkout" /> Consegne</div>
                <button v-for="schema in browse.currentRepo().checkout ?? []" :key="schema.id" type="button" :disabled="freeze" @click="azione(() => iniziaCheckout(schema))">
                    <Heroicon icon="archive-checkout"></Heroicon> Consegna {{ schema.nome }}
                </button>
                <button type="button" :disabled="freeze" @click="azione(deleteOggetto)">
                    <Heroicon icon="trash"></Heroicon> Elimina
                </button>
            </div>
        </ActionsFab>
        <PopupDialog @click="selectedImage = ''" v-if="selectedImage != ''">
            <ImageThumb :uuid="`${uuid}`" :image="`${selectedImage}`"" style="width: 100%;"></ImageThumb>
            <div class="img-buttons">
                <button @click="toggleThumbnail(selectedImage)" :disabled="freeze">
                    <Heroicon icon="photo" /> Copertina
                </button>
                <button @click="trashThumbnail(selectedImage)" :disabled="freeze">
                    <Heroicon icon="trash" /> Elimina
                </button>
            </div>
        </PopupDialog>
        <PopupDialog v-if="editing && form" @close="annullaModifica()">
            <form class="edit-form" @submit.prevent="saveData()">
                <label class="data-panel">
                    <span class="data-panel-header">Nome</span>
                    <input type="text" :placeholder="`Oggetto ${browsed.oggetto.id.split('-')[0]}`" v-model="form.nome" :disabled="freeze"/>
                </label>
                <SchedaOggettoView v-if="form.scheda"
                    :scheda="form.scheda"
                    :form="form.scheda"
                    :editable="true"
                    :saving="freeze"
                    :repo="browsed.repo"
                    ></SchedaOggettoView>
                <div class="edit-buttons">
                    <button @click="annullaModifica()" type="button" :disabled="freeze"><Heroicon icon="cancel"/> Annulla</button>
                    <button type="submit" :disabled="freeze"><Heroicon icon="check"/> Salva</button>
                </div>
            </form>
        </PopupDialog>
        <PopupDialog v-if="checkoutSchema && checkoutData" @close="checkoutSchema = undefined">
            <SchedaBySchemaView 
                :scheda="checkoutData" 
                :form="checkoutData" 
                :editable="true"
                :saving="false"
                :schema="checkoutSchema"></SchedaBySchemaView>
            <div>
                <button @click="saveCheckout()" :disabled="freeze">
                    <Heroicon icon="archive-checkout" /> Consegna
                </button>
            </div>
        </PopupDialog>
    </div>
    <div v-else="">Loading...</div>
</template>

<style scoped>

.img-buttons {
  position: absolute;
  bottom: 16px;
  left: 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  pointer-events: none;
  z-index: 1000;
}

.img-buttons button {
  pointer-events: auto;
  position: relative;
}

.oggetto-page {
    /* spazio per il pulsante azioni flottante */
    padding-bottom: 88px;
}
.oggetto-header {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px 10px;
    background-color: #ddd;
}
.oggetto-title {
    flex: 1;
    min-width: 0;
    cursor: pointer;
    font-size: 1.2em;
}
.oggetto-main {
    display: flex;
    align-items: center;
    gap: 8px;
}
.oggetto-main > :first-child {
    flex: 1;
    min-width: 0;
}
.oggetto-map-icon {
    width: 1.3rem;
    height: 1.3rem;
    color: #555;
    flex-shrink: 0;
}
.section-title {
    font-size: 0.9rem;
    font-weight: normal;
    color: gray;
    margin: 1rem 10px 0.5rem;
}
.oggetto-img {
    text-align: center;
}
.slot-grid {
    background-color: green;
}
.oggetto-details {
    padding: 5px;
    margin: 5px;
}
.expanded .imagethumb {
    width:200px;
}
.imagethumb {
    width:100px;
}
.mainthumb {
    width: 100%;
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
