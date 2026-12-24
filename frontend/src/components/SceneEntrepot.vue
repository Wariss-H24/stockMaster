<template>
  <!-- Entrepôt en perspective isométrique (décor) -->
  <svg viewBox="0 0 1000 760" fill="none" aria-hidden="true">
    <path :d="sol" stroke="#7fa8e6" stroke-opacity=".13"/>
    <path :d="allees" stroke="#ffc65c" stroke-opacity=".5" stroke-width="2.5" stroke-dasharray="14 12"/>

    <g v-for="p in piles" :key="p.cle" class="pile" :style="{ animationDelay: p.delai }">
      <polygon :points="p.ombre" fill="#050d1c" fill-opacity=".35"/>
      <template v-for="(c, n) in p.cartons" :key="n">
        <polygon :points="c.gauche" :fill="p.tons[1]"/>
        <polygon :points="c.droite" :fill="p.tons[2]"/>
        <polygon :points="c.dessus" :fill="p.tons[0]"/>
        <polygon :points="c.ruban" :fill="p.tons[3]"/>
        <polygon :points="c.rubanCote" :fill="p.tons[3]" fill-opacity=".7"/>
      </template>
    </g>
  </svg>
</template>

<script>
const PAS = 62, HAUT = 40, OX = 500, OY = 150
const COS = Math.cos(Math.PI / 6)
const pt = (i, j, z = 0) => [OX + (i - j) * COS * PAS, OY + (i + j) * PAS / 2 - z * HAUT]
const poly = (...pts) => pts.map(p => pt(...p).map(v => v.toFixed(1)).join()).join(' ')
const ligne = (a, b) => `M${pt(...a).join(' ')}L${pt(...b).join(' ')}`

// Tons : dessus, face gauche, face droite, ruban adhésif
const TONS = {
  a: ['#5f93e8', '#3566b8', '#264d93', '#86b1f5'],
  b: ['#4678cb', '#2a559f', '#1f427f', '#6b9ae6'],
  c: ['#c9dcfb', '#8fb1e8', '#6c92d0', '#f1f6ff'],
  x: ['#ffc95f', '#f59e0b', '#cc7a05', '#ffe3a8']
}
// Une ligne = une rangée de l'entrepôt : hauteur et ton de chaque pile, '..' = emplacement libre
const PLAN = [
  [0,   '2b 3a 3b 2a 4b 3a 2b 3a 2b'],
  [1,   '2a 2b 3c 1a 3b 3a .. 2a 1b'],
  [3.6, '3a 2b .. 3a 2c 2b 3a 1a 2b'],
  [4.6, '2b 1a 2b 1b 1a 2x 1b 1c 1a'],
  [7.2, '2a 2b 1c 2a 1b .. 2a 1b 1a'],
  [8.2, '1b 1a 2b 1a 1a 1c 1b 1a ..']
]

function construirePile(i, j, code) {
  const h = Number(code[0]), t = code[1], m = .05, M = .95
  const cartons = Array.from({ length: h }, (_, z) => {
    const b = z + .03, s = z + 1
    return {
      dessus: poly([i + m, j + m, s], [i + M, j + m, s], [i + M, j + M, s], [i + m, j + M, s]),
      gauche: poly([i + m, j + M, s], [i + M, j + M, s], [i + M, j + M, b], [i + m, j + M, b]),
      droite: poly([i + M, j + m, s], [i + M, j + M, s], [i + M, j + M, b], [i + M, j + m, b]),
      ruban: poly([i + .43, j + m, s], [i + .57, j + m, s], [i + .57, j + M, s], [i + .43, j + M, s]),
      rubanCote: poly([i + .43, j + M, s], [i + .57, j + M, s], [i + .57, j + M, s - .32], [i + .43, j + M, s - .32])
    }
  })
  return {
    cle: `${i}-${j}`, cartons, tons: TONS[t], ordre: i + j,
    delai: `${((i + j) * 38).toFixed(0)}ms`,
    ombre: poly([i, j], [i + 1.12, j], [i + 1.12, j + 1.12], [i, j + 1.12]),
  }
}

const PILES = PLAN
  .flatMap(([j, rangee]) => rangee.split(' ').map((code, i) => code === '..' ? null : construirePile(i, j, code)))
  .filter(Boolean)
  .sort((a, b) => a.ordre - b.ordre)

const SOL = Array.from({ length: 31 }, (_, n) => n - 9)
  .flatMap(n => [ligne([n, -9], [n, 21]), ligne([-9, n], [21, n])]).join('')

export default {
  name: 'SceneEntrepot',
  created() {
    this.piles = PILES
    this.sol = SOL
    this.allees = ligne([-3, 2.8], [16, 2.8]) + ligne([-3, 6.4], [16, 6.4])
  }
}
</script>

<style scoped>
svg { overflow: visible; }
.pile { animation: poser .55s cubic-bezier(.2, .8, .3, 1) backwards; }
@keyframes poser { from { opacity: 0; transform: translateY(-26px); } }
@media (prefers-reduced-motion: reduce) { .pile { animation: none; } }
</style>
