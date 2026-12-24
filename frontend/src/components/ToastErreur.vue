<template>
  <transition name="toast">
    <div v-if="message" class="toast" role="alert">
      <Icone nom="attention" :taille="20" />
      <p>{{ message }}</p>
      <button type="button" aria-label="Fermer" @click="$emit('fermer')"><Icone nom="fermer" :taille="16" /></button>
    </div>
  </transition>
</template>

<script>
import Icone from './Icone.vue'

export default {
  name: 'ToastErreur',
  components: { Icone },
  props: { message: { type: String, default: '' } },
  emits: ['fermer'],
  watch: {
    message(texte) {
      clearTimeout(this.minuteur)
      if (texte) this.minuteur = setTimeout(() => this.$emit('fermer'), 10000)
    }
  },
  beforeUnmount() { clearTimeout(this.minuteur) }
}
</script>

<style scoped>
.toast { position: fixed; top: 20px; right: 20px; z-index: 9999; display: flex; align-items: flex-start; gap: 12px; width: min(420px, calc(100vw - 40px)); padding: 15px 16px; border-radius: var(--radius); background: #7f1d1d; color: #fff; font-size: .92rem; line-height: 1.45; box-shadow: var(--shadow-lg); }
.toast p { flex: 1; }
.toast svg { flex-shrink: 0; margin-top: 1px; }
.toast button { padding: 3px; background: none; border: none; color: #fecaca; cursor: pointer; display: flex; }
.toast button:hover { color: #fff; }
.toast-enter-active, .toast-leave-active { transition: opacity .2s, transform .2s; }
.toast-enter-from, .toast-leave-to { opacity: 0; transform: translateY(-12px); }
</style>
