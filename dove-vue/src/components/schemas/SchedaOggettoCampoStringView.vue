<script setup lang="ts">
import type { SchedaBySchema } from '@/models/browse-item';
import { type SchedaOggettoCampoViewProps, type SchedaOggettoCampoString } from '@/stores/schede-by-schema';

const props = defineProps<SchedaOggettoCampoViewProps>()

function getValue( data: SchedaBySchema, campo: SchedaOggettoCampoString ): string {
    return data.values[campo.id] as string;
}

</script>
<template>
    <div :class="{'empty': !editable && !form.values[campo.id]}">
        <input v-if="editable" type="text" :disabled="saving" v-model.trim="form.values[campo.id]" />
        <div v-else>{{ getValue(scheda, campo as SchedaOggettoCampoString) || '' }}</div>
    </div>
</template>
<style lang="css" scoped></style>
