<script setup lang="ts">
import { useRegisterSW } from 'virtual:pwa-register/vue';
import Heroicon from './Heroicon.vue';

// un'app installata resta aperta a lungo: controlla gli aggiornamenti ogni ora
// e quando torna visibile
const UPDATE_INTERVAL_MS = 60 * 60 * 1000;

const { needRefresh, updateServiceWorker } = useRegisterSW({
  onRegisteredSW(_swUrl, registration) {
    if (!registration) return;
    const check = () => {
      if (navigator.onLine) {
        registration.update().catch(() => undefined);
      }
    };
    setInterval(check, UPDATE_INTERVAL_MS);
    document.addEventListener('visibilitychange', () => {
      if (document.visibilityState === 'visible') check();
    });
  },
});

function aggiorna() {
  updateServiceWorker(true);
}
</script>
<template>
  <div v-if="needRefresh" class="pwa-update" role="status">
    <span>Nuova versione disponibile</span>
    <button type="button" @click="aggiorna()"><Heroicon icon="refresh" /> Aggiorna</button>
    <button type="button" @click="needRefresh = false">Più tardi</button>
  </div>
</template>
<style scoped>
.pwa-update {
  position: fixed;
  left: 16px;
  right: 88px; /* lascia libero il pulsante azioni */
  bottom: calc(16px + env(safe-area-inset-bottom));
  z-index: 9;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background-color: white;
  border: 1px solid #ccc;
  border-radius: 8px;
  box-shadow: 0 4px 10px rgba(0, 0, 0, 0.2);
}
.pwa-update span {
  flex: 1 1 auto;
}
.pwa-update button {
  display: flex;
  align-items: center;
  gap: 4px;
}
.pwa-update svg {
  width: 1.1rem;
  height: 1.1rem;
}
@media print {
  .pwa-update {
    display: none;
  }
}
</style>
