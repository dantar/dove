import { type Component } from 'vue'
import { SchedaBySchema } from '@/models/browse-item';
import type { DataChipOption } from '@/models/data-chip';
import SchedaOggettoCampoChipsView from '@/components/schemas/SchedaOggettoCampoChipsView.vue';
import SchedaOggettoCampoStarsView from '@/components/schemas/SchedaOggettoCampoStarsView.vue';
import SchedaOggettoCampoTextView from '@/components/schemas/SchedaOggettoCampoTextView.vue';
import SchedaOggettoCampoTextSearch from '@/components/schemas/SchedaOggettoCampoTextSearch.vue';
import SchedaOggettoCampoStringView from '@/components/schemas/SchedaOggettoCampoStringView.vue';
import SchedaOggettoCampoStringSearch from '@/components/schemas/SchedaOggettoCampoStringSearch.vue';
import SchedaOggettoCampoChipsSearch from '@/components/schemas/SchedaOggettoCampoChipsSearch.vue';
import SchedaOggettoCampoStarsSearch from '@/components/schemas/SchedaOggettoCampoStarsSearch.vue';
import SchedaOggettoCampoQuantityView from '@/components/schemas/SchedaOggettoCampoQuantityView.vue';
import SchedaOggettoCampoQuantitySearch from '@/components/schemas/SchedaOggettoCampoQuantitySearch.vue';

export interface RepoSchemiJson {
    id: string;
    schemi: TipoSchedaOggetto[];
}

export interface TipoSchedaOggetto {

    id: string;
    nome: string;
    campi: SchedaOggettoCampo[];

}

// component props

export interface SchedaOggettoCampoViewProps {
    // queste sono le prop richieste da ogni Componente di view
    scheda: SchedaBySchema,
    editable: boolean,
    saving: boolean,
    form: SchedaBySchema,
    campo: SchedaOggettoCampo, // da specializzare in ogni classe
}

export interface SchedaOggettoCampoSearchProps {
    // queste sono le prop richieste da ogni Componente di search
    repo: RepoSchemiJson,
    schema: TipoSchedaOggetto,
    campo: SchedaOggettoCampo, // da specializzare in ogni classe
}

// generale

export interface SchedaOggettoCampoBase {
    tipo: string;
    id: string;
    nome: string;
    span: number;
}

export interface SearchOggettoForm {
    repo: string;
    pageIndex: number;
    pageSize: number;
    query: SearchOggettoCriterio[];
}

// criteri non legati a una scheda: nome e id dell'oggetto
export interface SearchOggettoByNome {
    tipo: 'nome';
    criteria: {
        text: string;
        operator: 'equals' | 'contains';
        case: boolean;
    };
}
export interface SearchOggettoById {
    tipo: 'id';
    criteria: {
        text: string;
        operator: 'equals' | 'contains';
    };
}
export type SearchOggettoCriterio = SearchOggettoBySchemaCampo | SearchOggettoByNome | SearchOggettoById;

export interface SearchOggettoBySchemaCampo {
    tipo: 'schema';
    schema: string;
    campo: string;
    criteria: SearchOggettoBySchemaCampoCriteria;
}
export interface SearchOggettoBySchemaCampoCriteria {
}

export interface SchedaOggettoCampoHandler {
    KEY: string;
    owns(campo: SchedaOggettoCampo): boolean;
    digest(campo: SchedaOggettoCampo): SchedaOggettoCampo;
    initScheda(scheda: SchedaBySchema, campo: SchedaOggettoCampo): void;
    initSearch(campo: SchedaOggettoCampo): SearchOggettoBySchemaCampoCriteria;
    component(): Component;
    searchComponent(): Component;
    registration: boolean;
}

// stars

export interface SchedaOggettoCampoStars extends SchedaOggettoCampoBase {
    tipo: 'stars';
    span: 3;
    max: number;
}
export interface SearchOggettoBySchemaCampoCriteriaStars extends SearchOggettoBySchemaCampoCriteria {
    minValue: number;
    maxValue: number;
}
export interface SearchOggettoBySchemaCampoStars extends SearchOggettoBySchemaCampo {
    criteria: SearchOggettoBySchemaCampoCriteriaStars;
}
export class SchedaOggettoCampoStarsHandler {
    static KEY = 'stars';
    static registration = SchedaBySchema.addHandler(this);
    static owns(campo: SchedaOggettoCampo): boolean {
        return campo.tipo == SchedaOggettoCampoStarsHandler.KEY;
    }
    static digest(campo: SchedaOggettoCampo): SchedaOggettoCampoStars {
        return campo as SchedaOggettoCampoStars;
    }
    static initScheda(scheda: SchedaBySchema, campo: SchedaOggettoCampoStars): void {
        scheda.values[campo.id] = 3;
    }
    static initSearch(campo: SchedaOggettoCampoStars): SearchOggettoBySchemaCampoCriteriaStars {
        // 0 = nessuna stella selezionata (i valori salvati vanno da 1 a max)
        return {minValue: 0, maxValue: 0};
    }
    static component(): Component {
        return SchedaOggettoCampoStarsView;
    }
    static searchComponent(): Component {
        return SchedaOggettoCampoStarsSearch;
    }
}

// chips

export interface SchedaOggettoCampoChips extends SchedaOggettoCampoBase {
    tipo: 'chips';
    span: 0;
    opzioni: DataChipOption[];
}
export interface SearchOggettoBySchemaCampoCriteriaChips extends SearchOggettoBySchemaCampoCriteria {
    options: string[];
    // 'all': l'oggetto deve avere tutti i chip scelti; 'any': almeno uno
    operator: 'all' | 'any';
}
export interface SearchOggettoBySchemaCampoChips extends SearchOggettoBySchemaCampo {
    criteria: SearchOggettoBySchemaCampoCriteriaChips;
}
export class SchedaOggettoCampoChipsHandler {
    static KEY = 'chips';
    static registration = SchedaBySchema.addHandler(this);
    static owns(campo: SchedaOggettoCampo): boolean {
        return campo.tipo == SchedaOggettoCampoChipsHandler.KEY;
    }
    static digest(campo: SchedaOggettoCampo): SchedaOggettoCampoChips {
        return campo as SchedaOggettoCampoChips;
    }
    static initScheda(scheda: SchedaBySchema, campo: SchedaOggettoCampoChips): void {
        scheda.values[campo.id] = [];
    }
    static initSearch(campo: SchedaOggettoCampoChips): SearchOggettoBySchemaCampoCriteriaChips {
        return {
            options: [],
            operator: 'all',
        };
    }
    static component(): Component {
        return SchedaOggettoCampoChipsView;
    }
    static searchComponent(): Component {
        return SchedaOggettoCampoChipsSearch;
    }
}

// quantity

export interface SchedaOggettoCampoQuantity extends SchedaOggettoCampoBase {
    tipo: 'quantity';
    span: 0;
    unit: string;
}
export interface SearchOggettoBySchemaCampoCriteriaQuantity extends SearchOggettoBySchemaCampoCriteria {
    max: number;
}
export interface SearchOggettoBySchemaCampoQuantity extends SearchOggettoBySchemaCampo {
    criteria: SearchOggettoBySchemaCampoCriteriaQuantity;
}
export class SchedaOggettoCampoQuantityHandler {
    static KEY = 'quantity';
    static registration = SchedaBySchema.addHandler(this);
    static owns(campo: SchedaOggettoCampo): boolean {
        return campo.tipo == SchedaOggettoCampoQuantityHandler.KEY;
    }
    static digest(campo: SchedaOggettoCampo): SchedaOggettoCampoQuantity {
        return campo as SchedaOggettoCampoQuantity;
    }
    static initScheda(scheda: SchedaBySchema, campo: SchedaOggettoCampoQuantity): void {
        scheda.values[campo.id] = 0;
    }
    static initSearch(campo: SchedaOggettoCampoQuantity): SearchOggettoBySchemaCampoCriteriaQuantity {
        return {
            max: 0,
        };
    }
    static component(): Component {
        return SchedaOggettoCampoQuantityView;
    }
    static searchComponent(): Component {
        return SchedaOggettoCampoQuantitySearch;
    }
}

// text

export interface SchedaOggettoCampoText extends SchedaOggettoCampoBase {
    tipo: 'text';
    span: 0;
}
export interface SearchOggettoBySchemaCampoCriteriaText extends SearchOggettoBySchemaCampoCriteria {
    text: string;
    operator: 'equals' | 'contains';
    case: boolean;
}
export interface SearchOggettoBySchemaCampoText extends SearchOggettoBySchemaCampo {
    criteria: SearchOggettoBySchemaCampoCriteriaText;
}
export class SchedaOggettoCampoTextHandler {
    static KEY = 'text';
    static registration = SchedaBySchema.addHandler(this);
    static owns(campo: SchedaOggettoCampo): boolean {
        return campo.tipo == SchedaOggettoCampoTextHandler.KEY;
    }
    static digest(campo: SchedaOggettoCampo): SchedaOggettoCampoText {
        return campo as SchedaOggettoCampoText;
    }
    static initScheda(scheda: SchedaBySchema, campo: SchedaOggettoCampoText): void {
        scheda.values[campo.id] = '';
    }
    static initSearch(campo: SchedaOggettoCampoText): SearchOggettoBySchemaCampoCriteriaText {
        return {
            text: '',
            case: false,
            operator: 'contains',
        };
    }
    static component(): Component {
        return SchedaOggettoCampoTextView;
    }
    static searchComponent(): Component {
        return SchedaOggettoCampoTextSearch;
    }
}

// string (short, single-line text)

export interface SchedaOggettoCampoString extends SchedaOggettoCampoBase {
    tipo: 'string';
    span: 0;
}
export interface SearchOggettoBySchemaCampoCriteriaString extends SearchOggettoBySchemaCampoCriteria {
    text: string;
    operator: 'equals' | 'contains';
    case: boolean;
}
export interface SearchOggettoBySchemaCampoString extends SearchOggettoBySchemaCampo {
    criteria: SearchOggettoBySchemaCampoCriteriaString;
}
export class SchedaOggettoCampoStringHandler {
    static KEY = 'string';
    static registration = SchedaBySchema.addHandler(this);
    static owns(campo: SchedaOggettoCampo): boolean {
        return campo.tipo == SchedaOggettoCampoStringHandler.KEY;
    }
    static digest(campo: SchedaOggettoCampo): SchedaOggettoCampoString {
        return campo as SchedaOggettoCampoString;
    }
    static initScheda(scheda: SchedaBySchema, campo: SchedaOggettoCampoString): void {
        scheda.values[campo.id] = '';
    }
    static initSearch(campo: SchedaOggettoCampoString): SearchOggettoBySchemaCampoCriteriaString {
        return {
            text: '',
            case: false,
            operator: 'contains',
        };
    }
    static component(): Component {
        return SchedaOggettoCampoStringView;
    }
    static searchComponent(): Component {
        return SchedaOggettoCampoStringSearch;
    }
}

// generals

export type SchedaOggettoCampo =
    | SchedaOggettoCampoStars
    | SchedaOggettoCampoChips
    | SchedaOggettoCampoText
    | SchedaOggettoCampoString
    | SchedaOggettoCampoQuantity
    ;
