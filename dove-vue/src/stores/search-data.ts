import { ref } from 'vue'
import { defineStore } from 'pinia'
import { useBackendConfig } from './backend-config';
import type { SearchOggettoCriterio, SearchOggettoForm } from './schede-by-schema';
import axios from 'axios';
import type { OggettoObj } from '@/models/browse-item';

export interface PageData {
  pageNumber: number;
  pageSize: number;
  sort: {
    sorted: boolean;
    unsorded: boolean;
    empty: boolean;
  }
  offset: number;
}

export interface SearchPage<T> {
  content: T[];
  pageable: PageData;
  totalPages: number;
  totalElements: number;
  last: boolean;
  first: boolean;
  size: number;
  number: number;
  numberOfElements: number;
  empty: boolean;
}

const PAGE_SIZE = 5;

function makeEmptySearchForm(): SearchOggettoForm {
  return {
    repo: '',
    query: [],
    pageIndex: 0,
    pageSize: PAGE_SIZE,
  };
}

function makeEmptySearchPage(): SearchPage<OggettoObj> {
  return {
    content: [],
    pageable: {
      pageNumber: 0,
      pageSize: 0,
      sort: {
        sorted: false,
        unsorded: true,
        empty: true,
      },
      offset: 0,
    },
    totalPages: 0,
    totalElements: 0,
    last: true,
    first: true,
    size: 0,
    number: 0,
    numberOfElements: 0,
    empty: true
  };
}

export const useSearchData = defineStore('searchData', () => {
  const config = useBackendConfig();
  // ultima ricerca eseguita
  const form = ref<SearchOggettoForm>(makeEmptySearchForm());
  const found = ref<OggettoObj[]>([]);
  const page = ref<SearchPage<OggettoObj>>(makeEmptySearchPage());
  // ricerca in costruzione e stato della pagina: nello store per ritrovarli tornando indietro
  const draft = ref<SearchOggettoForm>(makeEmptySearchForm());
  const view = ref<'build' | 'results'>('build');
  const loading = ref(false);
  const error = ref(false);

  function ensureRepo(repo: string) {
    if (draft.value.repo !== repo) {
      draft.value = makeEmptySearchForm();
      draft.value.repo = repo;
      form.value = makeEmptySearchForm();
      found.value = [];
      page.value = makeEmptySearchPage();
      view.value = 'build';
    }
  }
  function addCriterio(c: SearchOggettoCriterio) {
    draft.value.query.push(JSON.parse(JSON.stringify(c)));
  }
  function removeCriterio(i: number) {
    draft.value.query.splice(i, 1);
  }
  function clearCriteri() {
    draft.value.query = [];
  }
  function backToBuilder() {
    view.value = 'build';
  }

  async function doSearch(): Promise<void> {
    form.value = JSON.parse(JSON.stringify(draft.value));
    form.value.pageIndex = 0;
    form.value.pageSize = PAGE_SIZE;
    found.value = [];
    page.value = makeEmptySearchPage();
    view.value = 'results';
    loading.value = true;
    error.value = false;
    try {
      const response = await axios
      .post<SearchPage<OggettoObj>>(`${config.backend}/search/oggetto`, form.value);
      page.value = response.data;
      found.value = response.data.content;
    } catch (e) {
      error.value = true;
      throw e;
    } finally {
      loading.value = false;
    }
  }
  async function oneMorePage(): Promise<SearchPage<OggettoObj>> {
    form.value.pageIndex++;
    const response = await axios
    .post<SearchPage<OggettoObj>>(`${config.backend}/search/oggetto`, form.value);
    page.value = response.data;
    found.value.splice(found.value.length, 0, ...response.data.content);
    return response.data;
  }
  return { form, found, page, draft, view, loading, error,
    ensureRepo, addCriterio, removeCriterio, clearCriteri, backToBuilder, doSearch, oneMorePage }
})
