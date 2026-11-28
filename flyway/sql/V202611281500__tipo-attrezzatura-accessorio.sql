-- Tipo option trees: Articolo renamed Attrezzatura with a new Tipo tree,
-- Accessorio gets a Tipo field. Targets the production repo only; a no-op elsewhere.
-- Schede and campi order is preserved; other schede (vestiti) are untouched.
-- Idempotent: re-running sets the same values and does not duplicate the Accessorio campo.

UPDATE repo_schemi r
SET schemi = (
    SELECT jsonb_agg(
        CASE
            WHEN s->>'id' = 'articolo' THEN
                jsonb_set(
                    s || jsonb_build_object('nome', 'Attrezzatura'),
                    '{campi}',
                    (SELECT jsonb_agg(
                        CASE WHEN c->>'id' = 'tipo'
                             THEN c || jsonb_build_object('opzioni', '[
  {
    "id": "passeggiare",
    "label": "Passeggio",
    "chips": [
      {
        "id": "carrozzina",
        "label": "Carrozzina",
        "chips": [
          {
            "id": "carrozzina-gemellare",
            "label": "Gemellare",
            "chips": []
          }
        ]
      },
      {
        "id": "passeggino",
        "label": "Passeggino",
        "chips": [
          {
            "id": "passeggino-gemellare",
            "label": "Gemellare",
            "chips": []
          },
          {
            "id": "passeggino-leggero",
            "label": "Leggero",
            "chips": []
          }
        ]
      },
      {
        "id": "duo",
        "label": "Duo",
        "chips": [
          {
            "id": "duo-passeggino",
            "label": "Carrozzina + passeggino",
            "chips": []
          },
          {
            "id": "duo-ovetto",
            "label": "Carrozzina + ovetto",
            "chips": []
          }
        ]
      },
      {
        "id": "trio",
        "label": "Trio",
        "chips": [
          {
            "id": "trio-gemellare",
            "label": "Gemellare",
            "chips": []
          }
        ]
      },
      {
        "id": "zaino-portabimbi",
        "label": "Zaino portabimbi",
        "chips": []
      }
    ]
  },
  {
    "id": "dormire",
    "label": "Nanna",
    "chips": [
      {
        "id": "culla",
        "label": "Culla",
        "chips": [
          {
            "id": "culla-legno",
            "label": "In legno",
            "chips": []
          },
          {
            "id": "culla-next-to-me",
            "label": "Next to me",
            "chips": []
          }
        ]
      },
      {
        "id": "lettino",
        "label": "Lettino",
        "chips": [
          {
            "id": "lettino-sponde",
            "label": "Con sponde",
            "chips": []
          },
          {
            "id": "lettino-campeggio",
            "label": "Da campeggio",
            "chips": []
          }
        ]
      },
      {
        "id": "riduttore-lettino",
        "label": "Riduttore lettino",
        "chips": []
      },
      {
        "id": "materasso",
        "label": "Materasso",
        "chips": [
          {
            "id": "materasso-lettino",
            "label": "Per lettino",
            "chips": []
          },
          {
            "id": "materasso-carrozzina",
            "label": "Per carrozzina",
            "chips": []
          }
        ]
      }
    ]
  },
  {
    "id": "mangiare",
    "label": "Pappa",
    "chips": [
      {
        "id": "seggiolone",
        "label": "Seggiolone",
        "chips": []
      },
      {
        "id": "seggiolino-tavolo",
        "label": "Seggiolino da tavolo",
        "chips": []
      },
      {
        "id": "seggiolino-rialzo-sedia",
        "label": "Rialzo da sedia",
        "chips": []
      }
    ]
  },
  {
    "id": "auto",
    "label": "In auto",
    "chips": [
      {
        "id": "seggiolino-auto-ovetto",
        "label": "Ovetto 0–13 kg",
        "chips": []
      },
      {
        "id": "seggiolino-auto-9-18",
        "label": "Seggiolino 9–18 kg",
        "chips": []
      },
      {
        "id": "seggiolino-auto-rialzo",
        "label": "Rialzo",
        "chips": []
      }
    ]
  },
  {
    "id": "bici",
    "label": "In bici",
    "chips": [
      {
        "id": "seggiolino-bici-anteriore",
        "label": "Seggiolino anteriore",
        "chips": []
      },
      {
        "id": "seggiolino-bici-posteriore",
        "label": "Seggiolino posteriore",
        "chips": []
      }
    ]
  },
  {
    "id": "cambio",
    "label": "Cambio e bagnetto",
    "chips": [
      {
        "id": "fasciatoio",
        "label": "Fasciatoio",
        "chips": [
          {
            "id": "fasciatoio-cassetti",
            "label": "Con cassetti",
            "chips": []
          },
          {
            "id": "fasciatoio-bagnetto",
            "label": "Con bagnetto (su supporto)",
            "chips": []
          },
          {
            "id": "fasciatoio-tappetino",
            "label": "Solo tappetino",
            "chips": []
          }
        ]
      },
      {
        "id": "vaschetta-bagno",
        "label": "Vaschetta bagno",
        "chips": []
      }
    ]
  },
  {
    "id": "gioco",
    "label": "Gioco e relax",
    "chips": [
      {
        "id": "box",
        "label": "Box",
        "chips": []
      },
      {
        "id": "dondolino",
        "label": "Dondolino",
        "chips": []
      },
      {
        "id": "girello",
        "label": "Girello",
        "chips": []
      }
    ]
  },
  {
    "id": "attrezzature",
    "label": "Altre attrezzature",
    "chips": []
  }
]'::jsonb)
                             ELSE c END
                        ORDER BY ci)
                     FROM jsonb_array_elements(s->'campi') WITH ORDINALITY AS cc(c, ci)))
            WHEN s->>'id' = 'accessorio'
                 AND NOT EXISTS (SELECT 1 FROM jsonb_array_elements(s->'campi') c WHERE c->>'id' = 'tipo') THEN
                jsonb_set(s, '{campi}', (s->'campi') || jsonb_build_array('{
  "id": "tipo",
  "nome": "Tipo",
  "span": 0,
  "tipo": "chips",
  "opzioni": [
    {
      "id": "pappa",
      "label": "Pappa e allattamento",
      "chips": [
        {
          "id": "cuocipappa",
          "label": "Cuocipappa",
          "chips": []
        },
        {
          "id": "frullatore",
          "label": "Frullatore",
          "chips": []
        },
        {
          "id": "scaldabiberon",
          "label": "Scaldabiberon",
          "chips": []
        },
        {
          "id": "sterilizzatore",
          "label": "Sterilizzatore",
          "chips": [
            {
              "id": "sterilizzatore-vapore",
              "label": "Vapore",
              "chips": []
            },
            {
              "id": "sterilizzatore-microonde",
              "label": "Microonde",
              "chips": []
            }
          ]
        },
        {
          "id": "tiralatte",
          "label": "Tiralatte",
          "chips": [
            {
              "id": "tiralatte-elettrico",
              "label": "Elettrico",
              "chips": []
            },
            {
              "id": "tiralatte-manuale",
              "label": "Manuale",
              "chips": []
            }
          ]
        }
      ]
    },
    {
      "id": "igiene",
      "label": "Igiene e cura",
      "chips": [
        {
          "id": "bilancia",
          "label": "Bilancia",
          "chips": []
        },
        {
          "id": "vasino",
          "label": "Vasino da notte",
          "chips": []
        },
        {
          "id": "riduttore-wc",
          "label": "Riduttore WC",
          "chips": []
        }
      ]
    },
    {
      "id": "ambiente",
      "label": "Ambiente e sicurezza",
      "chips": [
        {
          "id": "angelcare",
          "label": "Angelcare",
          "chips": []
        },
        {
          "id": "deumidificatore",
          "label": "Deumidificatore",
          "chips": []
        },
        {
          "id": "umidificatore",
          "label": "Umidificatore",
          "chips": []
        }
      ]
    },
    {
      "id": "trasporto",
      "label": "Trasporto",
      "chips": [
        {
          "id": "borsa-carrozzina",
          "label": "Borsa carrozzina",
          "chips": []
        },
        {
          "id": "marsupio-fascia",
          "label": "Marsupio / fascia",
          "chips": []
        }
      ]
    },
    {
      "id": "gioco",
      "label": "Gioco",
      "chips": [
        {
          "id": "palestrina",
          "label": "Palestrina",
          "chips": []
        }
      ]
    }
  ]
}'::jsonb))
            ELSE s
        END
        ORDER BY si)
    FROM jsonb_array_elements(r.schemi) WITH ORDINALITY AS ss(s, si)
)
WHERE r.id = 'bbca49e1-2228-4041-93b6-cf038fc380a1';
