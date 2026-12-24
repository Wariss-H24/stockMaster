<template>
  <svg :width="taille" :height="taille" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"
       stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
    <path :d="trace"/>
  </svg>
</template>

<script>
const rond = (x, y, r) => `M${x - r} ${y}a${r} ${r} 0 1 0 ${2 * r} 0a${r} ${r} 0 1 0 ${-2 * r} 0`

// Une image par page : chaque icône doit se reconnaître sans lire le libellé
const ICONES = {
  compteur:     'M5 19a9.5 9.5 0 1114 0M12 14l4-5' + rond(12, 14, 1),
  entrepot:     'M3 20.5V9l9-5.5L21 9v11.5M7 20.5V12h10v8.5M7 16.3h10',
  plan:         'M9 4L3 6.5V20l6-2.5 6 2.5 6-2.5V4l-6 2.5L9 4zM9 4v13.5M15 6.5V20',
  carton:       'M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3zM4 7.5l8 4.5 8-4.5M12 12v9M8 5.3l8 4.5',
  etiquette:    'M3 11.5V4.5A1.5 1.5 0 014.5 3h7l8.9 8.9a2 2 0 010 2.8l-5.7 5.7a2 2 0 01-2.8 0L3 11.5z' + rond(7.5, 7.5, 1),
  camion:       'M4.5 17.5H2.5V6H14v11.5H9M14 10h4l3.5 3.5v4H20M14 17.5h1.5' + rond(6.75, 17.75, 2.25) + rond(17.75, 17.75, 2.25),
  piles:        'M12 3l9 4.5-9 4.5-9-4.5L12 3zM3 12l9 4.5 9-4.5M3 16.5L12 21l9-4.5',
  activite:     'M2.5 12H7l3-8 4 16 3-8h4.5',
  reception:    'M12 3v11.5M7.5 10l4.5 4.5 4.5-4.5M3.5 14v4.5a2 2 0 002 2h13a2 2 0 002-2V14',
  envoi:        'M21 3L10.5 13.5M21 3l-6.5 18-4-7.5L3 9.5 21 3z',
  echange:      'M4 8h16M16 4l4 4-4 4M20 16H4M8 12l-4 4 4 4',
  repere:       'M12 21.5s7-6.5 7-12a7 7 0 10-14 0c0 5.5 7 12 7 12z' + rond(12, 9.5, 2.5),
  controle:     'M9 4.5H6.5a2 2 0 00-2 2v12.5a2 2 0 002 2h11a2 2 0 002-2V6.5a2 2 0 00-2-2H15M9 3h6v4H9zM8.5 14l2.5 2.5 4.5-5',
  cloche:       'M18 8.5a6 6 0 10-12 0c0 6.5-2.5 8.5-2.5 8.5h17S18 15 18 8.5M10 20.5a2.3 2.3 0 004 0',
  graphique:    'M4 3.5v16a1 1 0 001 1h15.5M9 16v-4M13.5 16V7M18 16v-6',
  panier:       'M2.5 3.5h2.7l2.6 12h10.4l2.3-8.5H6' + rond(9, 19.5, 1.25) + rond(17, 19.5, 1.25),
  historique:   'M3.5 12a8.5 8.5 0 102.7-6.2L3.5 8.5M3.5 3.5v5h5M12 7.5V12l3.2 2',
  qr:           'M3.5 3.5h6.5V10H3.5zM14 3.5h6.5V10H14zM3.5 14h6.5v6.5H3.5zM14 14h2.5v2.5M20.5 14v2M14 20.5h2.5M20.5 19.5v1',
  // Actions et états
  plus:         'M12 5v14M5 12h14',
  recherche:    'M20.5 20.5l-4.6-4.6' + rond(11, 11, 7),
  modifier:     'M4 20h4L19.5 8.5a2.8 2.8 0 00-4-4L4 16v4zM13.5 6.5l4 4',
  supprimer:    'M4 6.5h16M9 6.5V4h6v2.5M6 6.5l1 14h10l1-14M10 11v5.5M14 11v5.5',
  fermer:       'M6 6l12 12M18 6L6 18',
  valider:      'M4.5 12.5l5 5 10-11',
  voir:         'M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z' + rond(12, 12, 3),
  telecharger:  'M12 3.5V15M7.5 10.5L12 15l4.5-4.5M4 20.5h16',
  attention:    'M12 9v4.5M12 17v.1M10.3 4L2.3 18a2 2 0 001.7 3h16a2 2 0 001.7-3l-8-14a2 2 0 00-3.4 0z',
  baisse:       'M3 6.5l6.5 6.5 4-4L21 16.5M21 11v5.5h-5.5',
  hausse:       'M3 17.5l6.5-6.5 4 4L21 7.5M21 13V7.5h-5.5',
  reglages:     'M4 7h9M19 7h1M4 17h1M11 17h9' + rond(16, 7, 3) + rond(8, 17, 3),
  brouillon:    'M13.5 3H6.5a2 2 0 00-2 2v14a2 2 0 002 2h11a2 2 0 002-2V9l-6-6zM13.5 3v6h6M8.5 14h1M12 14h.1M15 14h.5',
  prix:         'M16.5 7.5A6 6 0 007 12a6 6 0 009.5 4.5M4.5 10.5h8M4.5 13.5h7',
  desactiver:   'M6 6l12 12' + rond(12, 12, 8.5),
  telephone:    'M5 3.500h3.500l2 5-2.300 1.700a12 12 0 005.600 5.600l1.700-2.300 5 2V19a2 2 0 01-2.200 2A17 17 0 013 5.700 2 2 0 015 3.500z',
  enveloppe:    'M4.500 5h15A1.500 1.500 0 0121 6.500v11a1.500 1.500 0 01-1.500 1.500h-15A1.500 1.500 0 013 17.500v-11A1.500 1.500 0 014.500 5zM3.500 7l8.500 6 8.500-6',
  utilisateurs: 'M2.5 20v-1.5a4.5 4.5 0 014.5-4.5h4a4.5 4.5 0 014.5 4.5V20M16 3.7a4 4 0 010 7.6M18.5 14.3a4.5 4.5 0 013 4.2V20' + rond(9, 7.5, 4)
}

export default {
  name: 'Icone',
  props: { nom: { type: String, required: true }, taille: { type: Number, default: 18 } },
  computed: { trace() { return ICONES[this.nom] } }
}
</script>
