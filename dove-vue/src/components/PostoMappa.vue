<script setup lang="ts">
import type { PostoObj, PostoTreeNodeDto } from '@/models/browse-item';
import { useBrowseData } from '@/stores/browse-data';
import { onMounted, ref } from 'vue';
import PopupDialog from './PopupDialog.vue';
import PostoTreeNode from './PostoTreeNode.vue';
import Heroicon from './Heroicon.vue';

interface Props {
  repo: string,
  currentId: string,
  ancestors?: string[],
  mode?: 'navigate' | 'pick',
  title?: string,
  expandAll?: boolean,
  // in pick mode: id del posto da spostare; lui, il suo sottoalbero e il genitore attuale non sono selezionabili
  excludeSubtree?: string,
}
const props = withDefaults(defineProps<Props>(), {
  ancestors: () => [],
  mode: 'navigate',
  title: 'Mappa',
  expandAll: false,
});

const emit = defineEmits<{
  (e: 'close'): void,
  (e: 'select', posto: PostoObj): void,
}>();

const browse = useBrowseData();
const tree = ref<PostoTreeNodeDto>();
const error = ref(false);
const expanded = ref(new Set<string>(props.ancestors));
const disabled = ref(new Set<string>());

function subtreeIds(node: PostoTreeNodeDto): string[] {
  return [node.posto.id, ...node.posti.flatMap(subtreeIds)];
}

// id dei posti non selezionabili quando si sposta il posto `id`
function excludedIds(node: PostoTreeNodeDto, id: string): string[] {
  for (const child of node.posti) {
    if (child.posto.id === id) {
      return [node.posto.id, ...subtreeIds(child)];
    }
    const found = excludedIds(child, id);
    if (found.length > 0) {
      return found;
    }
  }
  return [];
}

function idsWithChildren(node: PostoTreeNodeDto): string[] {
  return node.posti.length === 0
    ? []
    : [node.posto.id, ...node.posti.flatMap(idsWithChildren)];
}

function toggle(id: string) {
  const next = new Set(expanded.value);
  if (next.has(id)) {
    next.delete(id);
  } else {
    next.add(id);
  }
  expanded.value = next;
}

onMounted(async () => {
  try {
    const loaded = await browse.fetchRepoTree(props.repo);
    if (props.expandAll) {
      expanded.value = new Set(idsWithChildren(loaded));
    }
    if (props.excludeSubtree) {
      disabled.value = new Set(excludedIds(loaded, props.excludeSubtree));
    }
    tree.value = loaded;
  } catch (e) {
    console.log(e);
    error.value = true;
  }
});
</script>
<template>
  <PopupDialog @close="emit('close')">
    <div class="mappa-title"><Heroicon icon="map" /> {{ title }}</div>
    <ul v-if="tree" class="mappa-tree">
      <PostoTreeNode
        :node="tree"
        :current-id="currentId"
        :expanded="expanded"
        :mode="mode"
        :disabled-ids="disabled"
        root
        @toggle="toggle"
        @navigate="emit('close')"
        @select="p => emit('select', p)" />
    </ul>
    <div v-else-if="error" class="notimportant">Impossibile caricare la mappa</div>
    <div v-else>Loading...</div>
  </PopupDialog>
</template>
<style scoped>
.mappa-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 1.1rem;
}
.mappa-title svg {
  width: 1.3rem;
  height: 1.3rem;
}
.mappa-tree {
  margin: 0;
  padding: 0;
}
</style>
