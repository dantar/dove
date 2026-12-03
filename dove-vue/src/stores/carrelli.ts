import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import axios from 'axios';
import { useBackendConfig } from './backend-config';
import type { OggettoObj } from '@/models/browse-item';
import type { CarrelloBrowseDto, CarrelloForm, CarrelloObj, StatoCarrello, UtenteShortObj } from '@/models/carrello';

export const useCarrelli = defineStore('carrelli', () => {

  // tutti i carrelli dell'utente loggato, attivi e inattivi
  const carrelli = ref<CarrelloObj[]>([]);

  const attivi = computed(() => carrelli.value.filter(c => c.stato === 'attivo'));

  function attiviPerRepo(repo: string): CarrelloObj[] {
    return attivi.value.filter(c => c.repo === repo);
  }

  function url(path: string = ''): string {
    const config = useBackendConfig();
    return `${config.backend}/carrello${path}`;
  }

  function aggiornaLocale(carrello: CarrelloObj): CarrelloObj {
    const index = carrelli.value.findIndex(c => c.id === carrello.id);
    if (index >= 0) {
      carrelli.value.splice(index, 1, carrello);
    } else {
      carrelli.value.push(carrello);
    }
    return carrello;
  }

  async function load(): Promise<CarrelloObj[]> {
    const response = await axios.get<CarrelloObj[]>(url());
    carrelli.value = response.data;
    return carrelli.value;
  }

  function reset() {
    carrelli.value = [];
  }

  async function crea(form: CarrelloForm): Promise<CarrelloObj> {
    const response = await axios.post<CarrelloObj>(url(), form);
    return aggiornaLocale(response.data);
  }

  async function aggiorna(id: string, form: CarrelloForm): Promise<CarrelloObj> {
    const response = await axios.post<CarrelloObj>(url(`/${id}`), form);
    return aggiornaLocale(response.data);
  }

  async function setStato(id: string, stato: StatoCarrello): Promise<CarrelloObj> {
    const response = await axios.post<CarrelloObj>(url(`/${id}/stato/${stato}`), null);
    return aggiornaLocale(response.data);
  }

  async function esci(id: string): Promise<void> {
    await axios.delete(url(`/${id}/utente`));
    carrelli.value = carrelli.value.filter(c => c.id !== id);
  }

  async function candidati(id: string): Promise<UtenteShortObj[]> {
    const response = await axios.get<UtenteShortObj[]>(url(`/${id}/candidati`));
    return response.data;
  }

  async function aggiungiUtente(id: string, idUtente: string): Promise<CarrelloObj> {
    const response = await axios.post<CarrelloObj>(url(`/${id}/utente/${idUtente}`), null);
    return aggiornaLocale(response.data);
  }

  async function browse(id: string): Promise<CarrelloBrowseDto> {
    const response = await axios.get<CarrelloBrowseDto>(url(`/${id}`));
    aggiornaLocale(response.data.carrello);
    return response.data;
  }

  async function seleziona(id: string, idOggetto: string): Promise<CarrelloObj> {
    const response = await axios.put<CarrelloObj>(url(`/${id}/oggetto/${idOggetto}`), null);
    return aggiornaLocale(response.data);
  }

  async function deseleziona(id: string, idOggetto: string): Promise<CarrelloObj> {
    const response = await axios.delete<CarrelloObj>(url(`/${id}/oggetto/${idOggetto}`));
    return aggiornaLocale(response.data);
  }

  function isSelezionato(carrello: CarrelloObj, oggetto: OggettoObj): boolean {
    return !!oggetto.carrelli?.includes(carrello.id);
  }

  // seleziona/deseleziona l'oggetto nel carrello e aggiorna oggetto.carrelli
  async function toggle(carrello: CarrelloObj, oggetto: OggettoObj): Promise<void> {
    if (isSelezionato(carrello, oggetto)) {
      await deseleziona(carrello.id, oggetto.id);
      oggetto.carrelli = (oggetto.carrelli ?? []).filter(id => id !== carrello.id);
    } else {
      await seleziona(carrello.id, oggetto.id);
      oggetto.carrelli = [...(oggetto.carrelli ?? []), carrello.id];
    }
  }

  async function sposta(id: string, idPosto: string): Promise<CarrelloBrowseDto> {
    const response = await axios.post<CarrelloBrowseDto>(url(`/${id}/sposta/${idPosto}`), null);
    aggiornaLocale(response.data.carrello);
    return response.data;
  }

  return { carrelli, attivi, attiviPerRepo,
    load, reset, crea, aggiorna, setStato, esci,
    candidati, aggiungiUtente, browse,
    seleziona, deseleziona, isSelezionato, toggle, sposta,
  }
})
