<template>
  <!-- Ce qui remplace la liste : chargement, erreur, aucun résultat, ou liste encore vide -->
  <div class="etat" :aria-busy="chargement">
    <p v-if="chargement">Chargement…</p>
    <template v-else>
      <span class="etat-icone"><Icone :nom="erreur ? 'attention' : filtree ? 'recherche' : icone" :taille="26" /></span>
      <template v-if="erreur">
        <strong>La liste n'a pas pu être chargée</strong>
        <button type="button" class="btn btn-outline" @click="$emit('reessayer')">Réessayer</button>
      </template>
      <template v-else-if="filtree">
        <strong>Aucun résultat</strong>
        <p>Rien ne correspond à votre recherche ou à votre filtre.</p>
        <button type="button" class="btn btn-outline" @click="$emit('effacer')">Tout afficher</button>
      </template>
      <template v-else>
        <strong>{{ titre }}</strong>
        <p>{{ texte }}</p>
        <slot />
      </template>
    </template>
  </div>
</template>

<script>
import Icone from './Icone.vue'

export default {
  name: 'EtatListe',
  components: { Icone },
  props: { chargement: Boolean, erreur: Boolean, filtree: Boolean, icone: String, titre: String, texte: String },
  emits: ['reessayer', 'effacer']
}
</script>

<style scoped>
.etat { display: flex; flex-direction: column; align-items: center; gap: 6px; padding: 52px 20px; text-align: center; font-size: .92rem; color: var(--gray-500); }
.etat-icone { width: 56px; height: 56px; margin-bottom: 8px; border-radius: 16px; display: flex; align-items: center; justify-content: center; background: var(--navy-xlight); color: var(--navy); }
.etat strong { font-size: 1.02rem; color: var(--gray-900); }
.etat .btn { margin-top: 14px; padding: 11px 16px; }
</style>
