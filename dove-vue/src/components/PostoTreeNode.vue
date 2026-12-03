<script setup lang="ts">
import type { PostoObj, PostoTreeNodeDto } from '@/models/browse-item';
import Heroicon from './Heroicon.vue';
import ImageThumb from './ImageThumb.vue';

interface Props {
  node: PostoTreeNodeDto,
  currentId: string,
  expanded: Set<string>,
  mode?: 'navigate' | 'pick',
  // radice del repo: niente toggle, sempre espansa
  root?: boolean,
  // in pick mode: posti non selezionabili come destinazione
  disabledIds?: Set<string>,
}
withDefaults(defineProps<Props>(), { mode: 'navigate', root: false });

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
      <template v-if="!root">
        <button v-if="node.posti.length > 0" type="button" class="tree-toggle"
          :aria-expanded="expanded.has(node.posto.id)"
          :aria-label="expanded.has(node.posto.id) ? 'Comprimi' : 'Espandi'"
          @click="emit('toggle', node.posto.id)">
          <Heroicon icon="chevron-right" :class="{ rotated: expanded.has(node.posto.id) }" />
        </button>
        <button v-else type="button" class="tree-toggle tree-leaf" disabled aria-hidden="true" tabindex="-1">
          <span class="tree-dot"></span>
        </button>
      </template>

      <button v-if="mode === 'pick'" type="button" class="tree-link"
        :disabled="node.posto.id === currentId || !!disabledIds?.has(node.posto.id)"
        @click="emit('select', node.posto)">
        <ImageThumb :uuid="node.posto.id" :image="''"></ImageThumb>
        <span class="tree-name">{{ nome(node) }}</span>
      </button>
      <RouterLink v-else :to="`/posto/${node.posto.id}`" custom v-slot="{ navigate }">
        <button type="button" class="tree-link" @click="navigate(); emit('navigate', node.posto.id)">
          <ImageThumb :uuid="node.posto.id" :image="''"></ImageThumb>
          <span class="tree-name">{{ nome(node) }}</span>
        </button>
      </RouterLink>

      <span class="tree-count" :title="`${node.numeroOggetti} oggetti`">{{ node.numeroOggetti }}</span>
    </div>
    <ul v-if="node.posti.length > 0 && (root || expanded.has(node.posto.id))" class="tree-children">
      <PostoTreeNode v-for="child in node.posti" :key="child.posto.id"
        :node="child"
        :current-id="currentId"
        :expanded="expanded"
        :mode="mode"
        :disabled-ids="disabledIds"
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
  padding-left: calc(0.9rem + 3px);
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
  width: 1.8rem;
  height: 1.8rem;
  min-width: 0;
  padding: 0;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}
.tree-toggle svg {
  width: 1rem;
  height: 1rem;
  transition: transform 0.2s ease;
}
.tree-toggle svg.rotated {
  transform: rotate(90deg);
}
.tree-leaf {
  opacity: 0.4;
  cursor: default;
}
.tree-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background-color: gray;
}
.tree-link {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 6px;
  text-align: left;
  font-weight: inherit;
}
.tree-link:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}
.tree-link :deep(.identicon),
.tree-link :deep(.imagethumb) {
  width: 1.4rem;
  height: 1.4rem;
  flex-shrink: 0;
}
.tree-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.tree-count {
  flex-shrink: 0;
  font-size: 0.8rem;
  color: gray;
  border: 1px solid #ccc;
  border-radius: 10px;
  padding: 0 6px;
}
</style>
