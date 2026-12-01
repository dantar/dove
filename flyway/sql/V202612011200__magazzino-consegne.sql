-- Magazzino checkout ("consegna") options: Associazione and Utente.
-- Targets the production Magazzino repo only; a no-op elsewhere.
-- Idempotent: replaces the whole checkout array with the same value on re-run.

UPDATE repo_schemi
SET checkout = '[
  {
    "id": "associazione",
    "nome": "Associazione",
    "campi": [
      {
        "id": "nome",
        "nome": "Nome",
        "span": 0,
        "tipo": "chips",
        "opzioni": ["CAV", "San Vincenzo", "CARITAS", "Ordine di Malta", "Altro"]
      },
      {
        "id": "note",
        "nome": "Note",
        "span": 0,
        "tipo": "text"
      }
    ]
  },
  {
    "id": "utente",
    "nome": "Utente",
    "campi": [
      {
        "id": "cognome",
        "nome": "Cognome",
        "span": 0,
        "tipo": "string"
      },
      {
        "id": "nome",
        "nome": "Nome",
        "span": 0,
        "tipo": "string"
      },
      {
        "id": "codice-fiscale",
        "nome": "Codice fiscale",
        "span": 0,
        "tipo": "string"
      },
      {
        "id": "note",
        "nome": "Note",
        "span": 0,
        "tipo": "text"
      }
    ]
  }
]'::jsonb
WHERE id = 'bbca49e1-2228-4041-93b6-cf038fc380a1';
