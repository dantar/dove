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
  ancestors: string[],
  mode?: 'navigate' | 'pick',
  title?: string,
}
const props = withDefaults(defineProps<Props>(), { mode: 'navigate', title: 'Mappa' });

const emit = defineEmits<{
  (e: 'close'): void,
  (e: 'select', posto: PostoObj): void,
}>();

const browse = useBrowseData();
const tree = ref<PostoTreeNodeDto>();
const error = ref(false);
const expanded = ref(new Set<string>(props.ancestors));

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
    tree.value = await browse.fetchRepoTree(props.repo);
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
