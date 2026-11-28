<script setup lang="ts">
import type { PostoObj, PostoTreeNodeDto } from '@/models/browse-item';
import Heroicon from './Heroicon.vue';

interface Props {
  node: PostoTreeNodeDto,
  currentId: string,
  expanded: Set<string>,
  mode?: 'navigate' | 'pick',
}
withDefaults(defineProps<Props>(), { mode: 'navigate' });

const emit = defineEmits<{
  (e: 'toggle', id: string): void,
  (e: 'navigate', id: string): void,
  (e: 'select', posto: PostoObj): void,
}>();

function nome(node: PostoTreeNodeDto): string {
  return node.posto.nome || `Posto ${node.posto.id.split('-')[0]}`;
}
</script>
<template>
  <li class="tree-node">
    <div class="tree-row" :class="{ current: node.posto.id === currentId }">
      <button v-if="node.posti.length > 0" type="button" class="tree-toggle"
        :aria-expanded="expanded.has(node.posto.id)"
        @click="emit('toggle', node.posto.id)">
        <Heroicon :icon="expanded.has(node.posto.id) ? 'chevron-down' : 'chevron-right'" />
      </button>
      <span v-else class="tree-toggle-spacer"></span>
      <button v-if="mode === 'pick'" type="button" class="tree-link tree-pick"
        :disabled="node.posto.id === currentId"
        @click="emit('select', node.posto)">
        {{ nome(node) }}
      </button>
      <RouterLink v-else class="tree-link" :to="`/posto/${node.posto.id}`" @click="emit('navigate', node.posto.id)">
        {{ nome(node) }}
      </RouterLink>
      <span class="tree-count" :title="`${node.numeroOggetti} oggetti`">{{ node.numeroOggetti }}</span>
    </div>
    <ul v-if="node.posti.length > 0 && expanded.has(node.posto.id)" class="tree-children">
      <PostoTreeNode v-for="child in node.posti" :key="child.posto.id"
        :node="child"
        :current-id="currentId"
        :expanded="expanded"
        :mode="mode"
        @toggle="id => emit('toggle', id)"
        @navigate="id => emit('navigate', id)"
        @select="p => emit('select', p)" />
    </ul>
  </li>
</template>
<style scoped>
.tree-node {
  list-style: none;
}
.tree-children {
  margin: 0;
  padding-left: 1.2rem;
}
.tree-row {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 2px 4px;
  border-radius: 6px;
}
.tree-row.current {
  background-color: #e3ecff;
  font-weight: bold;
}
.tree-toggle {
  display: flex;
  padding: 2px;
  min-width: 0;
}
.tree-toggle svg {
  width: 1rem;
  height: 1rem;
}
.tree-toggle-spacer {
  display: inline-block;
  width: calc(1rem + 4px);
  flex-shrink: 0;
}
.tree-link {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.tree-pick {
  text-align: left;
  min-width: 0;
}
.tree-count {
  font-size: 0.8rem;
  color: gray;
  border: 1px solid #ccc;
  border-radius: 10px;
  padding: 0 6px;
}
</style>
