-- Carrelli: carts of selected Oggetto shared among users.

CREATE TABLE IF NOT EXISTS public.carrello (
    id          uuid      NOT NULL DEFAULT gen_random_uuid(),
    repo        varchar   NOT NULL,
    nome        varchar   NOT NULL,
    descrizione varchar   NULL,
    registrato  timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modificato  timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT carrello_pk PRIMARY KEY (id),
    CONSTRAINT carrello_fk_repo FOREIGN KEY (repo) REFERENCES public.repo_schemi(id)
        ON DELETE CASCADE ON UPDATE CASCADE
);

DROP TRIGGER IF EXISTS trigger_aggiorna_modificato_carrello ON public.carrello;
CREATE TRIGGER trigger_aggiorna_modificato_carrello
BEFORE UPDATE ON public.carrello
FOR EACH ROW EXECUTE FUNCTION aggiorna_modificato();

-- users sharing a cart; stato is the user's own active/inactive state
CREATE TABLE IF NOT EXISTS public.carrello_utente (
    id_carrello uuid      NOT NULL,
    id_utente   varchar   NOT NULL,
    stato       varchar   NOT NULL DEFAULT 'attivo',
    registrato  timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT carrello_utente_pk PRIMARY KEY (id_carrello, id_utente),
    CONSTRAINT carrello_utente_stato_ck CHECK (stato IN ('attivo', 'inattivo')),
    CONSTRAINT carrello_utente_fk_carrello FOREIGN KEY (id_carrello) REFERENCES public.carrello(id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT carrello_utente_fk_utente FOREIGN KEY (id_utente) REFERENCES public.utente(id)
        ON DELETE CASCADE ON UPDATE CASCADE
);
CREATE INDEX IF NOT EXISTS carrello_utente_utente_idx ON public.carrello_utente (id_utente, stato);

-- selected items of a cart, with the user (utente.id) who selected them
CREATE TABLE IF NOT EXISTS public.carrello_oggetto (
    id_carrello uuid      NOT NULL,
    id_oggetto  varchar   NOT NULL,
    id_utente   varchar   NULL,
    registrato  timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT carrello_oggetto_pk PRIMARY KEY (id_carrello, id_oggetto),
    CONSTRAINT carrello_oggetto_fk_carrello FOREIGN KEY (id_carrello) REFERENCES public.carrello(id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT carrello_oggetto_fk_oggetto FOREIGN KEY (id_oggetto) REFERENCES public.oggetto(id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT carrello_oggetto_fk_utente FOREIGN KEY (id_utente) REFERENCES public.utente(id)
        ON DELETE SET NULL ON UPDATE CASCADE
);
CREATE INDEX IF NOT EXISTS carrello_oggetto_oggetto_idx ON public.carrello_oggetto (id_oggetto);
