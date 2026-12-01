<script setup lang="ts">
import { SchedaOggettoCampoStringHandler, type SchedaOggettoCampoSearchProps, type SchedaOggettoCampoString } from '@/stores/schede-by-schema';
import { ref } from 'vue';

const props = defineProps<SchedaOggettoCampoSearchProps>()

const criteria = ref(
    SchedaOggettoCampoStringHandler.initSearch(props.campo as SchedaOggettoCampoString)
);

</script>
<template>
    <div v-if="criteria" class="string-search">
        <select v-model="criteria.operator">
            <option value="contains">contiene</option>
            <option value="equals">uguale</option>
        </select>
        <input type="text" v-model.trim="criteria.text" />
        <label>
            <input type="checkbox" v-model="criteria.case" /> Maiuscole/minuscole
        </label>
        <slot name="default" :data="criteria" :empty="criteria.text.length == 0"></slot>
    </div>
</template>
<style lang="css" scoped>
.string-search {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 4px;
}
</style>
