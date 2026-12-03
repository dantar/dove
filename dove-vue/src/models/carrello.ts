import type { OggettoObj } from "./browse-item";

export type StatoCarrello = 'attivo' | 'inattivo';

export interface UtenteShortObj {
    id: string;
    username: string;
}

export interface CarrelloUtenteObj extends UtenteShortObj {
    stato: StatoCarrello;
}

export interface CarrelloObj {
    id: string;
    repo: string;
    nome: string;
    descrizione: string | null;
    registrato: string;
    /** stato del carrello per l'utente loggato */
    stato: StatoCarrello;
    utenti: CarrelloUtenteObj[];
    numeroOggetti: number;
}

export interface CarrelloForm {
    repo: string;
    nome: string;
    descrizione: string;
}

export interface CarrelloOggettoObj {
    oggetto: OggettoObj;
    /** utente che ha selezionato l'oggetto, null se l'account non esiste più */
    utente: UtenteShortObj | null;
    registrato: string;
}

export interface CarrelloBrowseDto {
    carrello: CarrelloObj;
    oggetti: CarrelloOggettoObj[];
}

export function carrelloName(carrello: CarrelloObj): string {
    return carrello.nome || `Carrello ${carrello.id.split('-')[0]}`;
}
