<template>
  <!-- Chiffres clés de la page ; un clic filtre la liste en dessous -->
  <div class="resume" role="group" aria-label="Filtrer la liste">
    <button v-for="c in cartes" :key="c.cle" type="button" class="resume-carte"
            :class="{ active: modelValue === c.cle }" :aria-pressed="modelValue === c.cle"
            @click="$emit('update:modelValue', c.cle)">
      <span class="resume-icone" :class="c.valeur ? c.ton : null"><Icone :nom="c.icone" :taille="22" /></span>
      <span>
        <strong>{{ c.valeur.toLocaleString('fr-FR') }}</strong>
        <small>{{ c.libelle }}</small>
      </span>
    </button>
  </div>
</template>

<script>
import Icone from './Icone.vue'

export default {
  name: 'ResumeCartes',
  components: { Icone },
  // cartes : [{ cle, libelle, valeur, icone, ton: 'bleu' | 'rouge' | 'orange' | 'vert' }]
  props: { cartes: { type: Array, required: true }, modelValue: { type: String, required: true } },
  emits: ['update:modelValue']
}
</script>

<style scoped>
.resume { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: 14px; margin-bottom: 20px; }
.resume-carte { display: flex; align-items: center; gap: 14px; padding: 16px 18px; text-align: left; background: var(--white); border: 1px solid var(--gray-200); border-radius: var(--radius-lg); cursor: pointer; transition: border-color .15s, box-shadow .15s; }
.resume-carte:hover { border-color: var(--gray-400); }
.resume-carte.active { border-color: var(--navy); box-shadow: inset 0 0 0 1px var(--navy); }
.resume-carte:focus-visible { outline: 3px solid rgba(37,99,235,.4); outline-offset: 2px; }
.resume-icone { width: 46px; height: 46px; border-radius: 12px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; background: var(--gray-100); color: var(--gray-500); }
.bleu   { background: var(--navy-xlight); color: var(--navy); }
.rouge  { background: var(--danger-bg);   color: #b91c1c; }
.orange { background: var(--warning-bg);  color: #92500a; }
.vert   { background: var(--success-bg);  color: #15703a; }
strong { display: block; font-size: 1.55rem; font-weight: 700; letter-spacing: -.02em; line-height: 1.15; color: var(--gray-900); }
small { font-size: .87rem; color: var(--gray-500); }
/* Deux par rangée, et la dernière prend toute la largeur si elle se retrouve seule */
@media (max-width: 1230px) {
  .resume { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .resume-carte:last-child:nth-child(odd) { grid-column: 1 / -1; }
}
@media (max-width: 640px) {
  .resume { gap: 10px; }
  .resume-carte { flex-direction: column; align-items: flex-start; gap: 10px; padding: 14px; }
  .resume-carte:last-child:nth-child(odd) { flex-direction: row; align-items: center; }
  .resume-icone { width: 38px; height: 38px; }
}
</style>
