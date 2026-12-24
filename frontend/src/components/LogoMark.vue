<template>
  <!-- Deux cartons empilés, vus en perspective, qui dessinent le S de StockMaster -->
  <svg :width="taille" :height="taille" viewBox="0 0 40 40" fill="none" aria-hidden="true">
    <defs>
      <linearGradient :id="id" x1="0" y1="0" x2="40" y2="40" gradientUnits="userSpaceOnUse">
        <stop stop-color="#3b82f6"/><stop offset="1" stop-color="#1e40af"/>
      </linearGradient>
    </defs>
    <rect width="40" height="40" rx="10" :fill="`url(#${id})`"/>
    <g stroke-width="4.4" stroke-linejoin="round" stroke-linecap="round">
      <path d="M10 26.2L20 32l10-5.8L20 20" stroke="#a9ccff"/>
      <path d="M30 13.8L20 8l-10 5.8L20 20" stroke="#fff"/>
    </g>
  </svg>
</template>

<script>
let compteur = 0
export default {
  name: 'LogoMark',
  props: { taille: { type: Number, default: 40 } },
  created() { this.id = `logo-${++compteur}` }
}
</script>
