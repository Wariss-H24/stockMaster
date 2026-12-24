<template>
  <div class="dashboard">
    <header class="entete">
      <div>
        <h1 class="page-title">Tableau de bord</h1>
        <p class="page-subtitle">Bonjour {{ auth.user?.nomComplet }}, nous sommes le {{ dateActuelle }}.</p>
      </div>
      <div class="actions">
        <button class="btn btn-outline" @click="charger" :disabled="chargement">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" aria-hidden="true" :class="{ tourne: chargement }">
            <path d="M20 11a8 8 0 10-2.3 6.300M20 4v7h-7" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
          </svg>
          Actualiser
        </button>
        <template v-if="peutSaisir">
          <router-link to="/bon-sorties" class="btn btn-outline">Bons de sortie</router-link>
          <router-link to="/bon-receptions" class="btn btn-primary">Bons de réception</router-link>
        </template>
      </div>
    </header>

    <div v-if="erreur" class="erreur" role="alert">
      {{ erreur }} <button type="button" @click="charger">Réessayer</button>
    </div>

    <div v-if="!kpis && chargement" class="grille" aria-label="Chargement">
      <div class="squelette large"></div><div class="squelette"></div>
      <div class="squelette large haut"></div><div class="squelette haut"></div>
    </div>

    <div v-if="kpis" class="grille">

      <!-- Valeur du stock -->
      <section class="valeur large">
        <SceneEntrepot class="valeur-scene" />
        <div class="valeur-contenu">
          <p class="valeur-libelle">Valeur totale du stock</p>
          <p class="valeur-montant">{{ montant(kpis.valeurTotaleStock) }}</p>
          <p class="valeur-note">Au prix d'achat des produits</p>
          <div class="indicateurs">
            <router-link v-for="i in indicateurs" :key="i.libelle" :to="i.lien" class="indicateur">
              <span class="indicateur-icone"><Icone :nom="i.icone" :taille="22" /></span>
              <span class="indicateur-texte"><strong>{{ nombre(i.valeur) }}</strong><small>{{ i.libelle }}</small></span>
            </router-link>
          </div>
        </div>
      </section>

      <!-- À traiter -->
      <section class="card bloc">
        <h2 class="titre">À traiter</h2>
        <ul class="taches">
          <li v-for="t in taches" :key="t.libelle">
            <component :is="t.lien ? 'router-link' : 'div'" :to="t.lien" class="tache">
              <span class="tache-nombre" :class="t.nombre ? t.ton : 'calme'">{{ nombre(t.nombre) }}</span>
              <span class="tache-texte"><strong>{{ t.libelle }}</strong><small>{{ t.nombre ? t.detail : t.vide }}</small></span>
              <svg v-if="t.lien" width="16" height="16" viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M9 6l6 6-6 6" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>
            </component>
          </li>
        </ul>
      </section>

      <!-- Produits à réapprovisionner -->
      <section v-if="alertes.length" class="card bloc entier">
        <div class="titre-ligne">
          <h2 class="titre">Produits à réapprovisionner</h2>
          <router-link to="/alertes" class="lien">Voir les alertes ({{ alertes.length }})</router-link>
        </div>
        <ul class="alertes">
          <li v-for="a in alertes.slice(0, 6)" :key="a.stockId">
            <div class="alerte-haut">
              <span class="alerte-nom" :title="a.produitNom">{{ a.produitNom }}</span>
              <span class="badge" :class="a.niveau === 'CRITIQUE' ? 'badge-critique' : 'badge-faible'">{{ a.niveau === 'CRITIQUE' ? 'Critique' : 'Faible' }}</span>
            </div>
            <div class="jauge" :class="a.niveau === 'CRITIQUE' ? 'jauge-critique' : 'jauge-faible'">
              <span :style="{ width: Math.min(100, a.quantiteDisponible / Math.max(1, a.stockMin) * 100) + '%' }"></span>
            </div>
            <p class="alerte-detail"><strong>{{ nombre(a.quantiteDisponible) }}</strong> sur {{ nombre(a.stockMin) }} minimum · {{ a.entrepotNom }}</p>
          </li>
        </ul>
      </section>

      <!-- Entrées et sorties -->
      <section class="card bloc large">
        <div class="titre-ligne">
          <div>
            <h2 class="titre">Entrées et sorties</h2>
            <p class="sous-titre">Nombre de mouvements par mois, sur 6 mois</p>
          </div>
          <button v-if="aDesMouvements" type="button" class="lien" @click="vueTableau = !vueTableau">
            {{ vueTableau ? 'Voir le graphique' : 'Voir en tableau' }}
          </button>
        </div>

        <template v-if="aDesMouvements">
          <div class="series">
            <div v-for="s in series" :key="s.cle">
              <span class="serie-nom"><i :class="s.cle"></i>{{ s.nom }} ce mois-ci</span>
              <span class="serie-valeur">{{ nombre(s.actuel) }}</span>
              <span class="serie-ecart">{{ s.ecart }}</span>
            </div>
          </div>

          <table v-if="vueTableau" class="tableau">
            <thead><tr><th>Mois</th><th class="droite">Entrées</th><th class="droite">Sorties</th></tr></thead>
            <tbody>
              <tr v-for="m in kpis.evolutionMensuelle" :key="m.mois">
                <td>{{ m.mois }}</td><td class="droite">{{ nombre(m.entrees) }}</td><td class="droite">{{ nombre(m.sorties) }}</td>
              </tr>
            </tbody>
          </table>

          <div v-else class="graphe">
            <div class="graphe-zone">
              <div v-for="g in graduations" :key="g" class="graduation" :style="{ bottom: g / echelle * 100 + '%' }"><span>{{ nombre(g) }}</span></div>
              <div v-for="m in kpis.evolutionMensuelle" :key="m.mois" class="mois" tabindex="0"
                   :aria-label="`${m.mois} : ${m.entrees} entrées, ${m.sorties} sorties`">
                <i class="entrees" :style="{ height: m.entrees / echelle * 100 + '%' }"></i>
                <i class="sorties" :style="{ height: m.sorties / echelle * 100 + '%' }"></i>
                <div class="bulle">
                  <strong>{{ m.mois }}</strong>
                  <span><i class="entrees"></i>Entrées<b>{{ nombre(m.entrees) }}</b></span>
                  <span><i class="sorties"></i>Sorties<b>{{ nombre(m.sorties) }}</b></span>
                </div>
              </div>
            </div>
            <div class="graphe-mois"><span v-for="m in kpis.evolutionMensuelle" :key="m.mois">{{ m.mois.split(' ')[0] }}</span></div>
          </div>
        </template>

        <div v-else class="vide">
          <strong>Aucun mouvement sur les 6 derniers mois</strong>
          <p>Le graphique apparaîtra dès qu'un bon de réception sera validé.</p>
          <router-link v-if="peutSaisir" to="/bon-receptions" class="btn btn-outline">Créer un bon de réception</router-link>
        </div>
      </section>

      <!-- Répartition -->
      <section class="card bloc">
        <h2 class="titre">Stock par entrepôt</h2>
        <p class="sous-titre">Unités disponibles</p>
        <ul v-if="totalUnites" class="barres">
          <li v-for="e in entrepots" :key="e.nom">
            <span class="barre-nom" :title="e.nom">{{ e.nom }}</span><span class="barre-valeur">{{ nombre(e.quantite) }}</span>
            <div class="barre"><span :style="{ width: e.quantite / entrepots[0].quantite * 100 + '%' }"></span></div>
          </li>
        </ul>
        <div v-else class="vide"><p>Vos entrepôts sont vides pour l'instant.</p></div>
      </section>

      <!-- Derniers mouvements -->
      <section class="card bloc large">
        <div class="titre-ligne">
          <h2 class="titre">Derniers mouvements</h2>
          <router-link v-if="mouvements.length" to="/mouvements-stock" class="lien">Tout voir</router-link>
        </div>
        <ul v-if="mouvements.length" class="journal">
          <li v-for="m in mouvements" :key="m.id">
            <span class="sens" :class="sens(m.type).classe" aria-hidden="true">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none"><path :d="sens(m.type).icone" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/></svg>
            </span>
            <span class="journal-texte"><strong>{{ m.produitNom }}</strong><small>{{ sens(m.type).nom }} · {{ m.entrepotNom }}</small></span>
            <span class="journal-quantite">{{ sens(m.type).signe }}{{ nombre(Math.abs(m.quantite)) }}</span>
            <time :datetime="m.date">{{ dateCourte(m.date) }}</time>
          </li>
        </ul>
        <div v-else class="vide"><p>{{ erreurMouvements ? 'Les mouvements n\'ont pas pu être chargés.' : 'Les réceptions, sorties et transferts validés s\'afficheront ici.' }}</p></div>
      </section>

      <!-- Produits les plus actifs -->
      <section class="card bloc">
        <h2 class="titre">Produits les plus actifs</h2>
        <p class="sous-titre">Nombre de mouvements, depuis le début</p>
        <ul v-if="kpis.topProduits?.length" class="barres">
          <li v-for="(p, n) in kpis.topProduits" :key="n">
            <span class="barre-nom" :title="p.nom">{{ p.nom }}</span><span class="barre-valeur">{{ nombre(p.mouvements) }}</span>
            <div class="barre"><span :style="{ width: p.mouvements / kpis.topProduits[0].mouvements * 100 + '%' }"></span></div>
          </li>
        </ul>
        <div v-else class="vide"><p>Aucun mouvement enregistré.</p></div>
      </section>
    </div>
  </div>
</template>

<script>
import { dashboardApi, mouvementStockApi } from '../services/api.js'
import { authStore } from '../services/authStore.js'
import SceneEntrepot from '../components/SceneEntrepot.vue'
import Icone from '../components/Icone.vue'

const SENS = {
  ENTREE: { nom: 'Entrée', signe: '+', classe: 'sens-entree', icone: 'M12 4v14M6 12l6 6 6-6' },
  SORTIE: { nom: 'Sortie', signe: '−', classe: 'sens-sortie', icone: 'M12 20V6M6 12l6-6 6 6' }
}

export default {
  name: 'TableauDeBord',
  components: { SceneEntrepot, Icone },
  data() {
    return { auth: authStore, chargement: true, erreur: '', erreurMouvements: false, vueTableau: false, kpis: null, mouvements: [] }
  },
  computed: {
    dateActuelle() {
      return new Date().toLocaleDateString('fr-FR', { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' })
    },
    peutSaisir() { return authStore.aUnRole('ADMIN', 'GESTIONNAIRE', 'MAGASINIER') },
    alertes() { return this.kpis.alertesActives || [] },
    entrepots() { return [...(this.kpis.repartitionEntrepots || [])].sort((a, b) => b.quantite - a.quantite) },
    totalUnites() { return this.entrepots.reduce((s, e) => s + e.quantite, 0) },
    indicateurs() {
      return [
        { libelle: 'Unités en stock', valeur: this.totalUnites, icone: 'piles', lien: '/stocks' },
        { libelle: 'Produits', valeur: this.kpis.nbProduits, icone: 'carton', lien: '/produits' },
        { libelle: 'Entrepôts actifs', valeur: this.kpis.nbEntrepots, icone: 'entrepot', lien: '/entrepots' }
      ]
    },
    taches() {
      const k = this.kpis
      return [
        { libelle: 'Stocks sous le minimum', nombre: k.nbStocksCritiques, ton: 'danger', detail: 'À réapprovisionner', vide: 'Aucune rupture en vue', lien: '/alertes' },
        { libelle: 'Transferts en transit', nombre: k.nbTransfertsEnCours, ton: 'info', detail: 'Réception à confirmer', vide: 'Aucun transfert en route', lien: this.peutSaisir ? '/transferts' : null },
        { libelle: 'Commandes en attente', nombre: k.nbCommandesEnAttente, ton: 'attente', detail: 'Livraison fournisseur attendue', vide: 'Aucune commande en cours', lien: authStore.aUnRole('ADMIN', 'GESTIONNAIRE') ? '/commandes-fournisseurs' : null }
      ]
    },
    aDesMouvements() { return (this.kpis.evolutionMensuelle || []).some(m => m.entrees || m.sorties) },
    series() {
      const [avant, actuel] = this.kpis.evolutionMensuelle.slice(-2)
      return [['entrees', 'Entrées'], ['sorties', 'Sorties']].map(([cle, nom]) => {
        const d = actuel[cle] - avant[cle]
        const mois = avant.mois.split(' ')[0]
        return { cle, nom, actuel: actuel[cle], ecart: d ? `${d > 0 ? '+' : '−'}${this.nombre(Math.abs(d))} par rapport à ${mois}` : `Comme en ${mois}` }
      })
    },
    // Graduations rondes : 1, 2 ou 5 × 10ⁿ
    pas() {
      const max = Math.max(1, ...this.kpis.evolutionMensuelle.flatMap(m => [m.entrees, m.sorties]))
      const brut = max / 4, dix = 10 ** Math.floor(Math.log10(brut))
      return Math.max(1, [1, 2, 5, 10].find(n => n * dix >= brut) * dix)
    },
    echelle() {
      const max = Math.max(1, ...this.kpis.evolutionMensuelle.flatMap(m => [m.entrees, m.sorties]))
      return Math.ceil(max / this.pas) * this.pas
    },
    graduations() { return Array.from({ length: Math.round(this.echelle / this.pas) + 1 }, (_, n) => n * this.pas) }
  },
  mounted() { this.charger() },
  methods: {
    async charger() {
      this.chargement = true
      this.erreur = ''
      const [kpis, mouvements] = await Promise.allSettled([dashboardApi.kpis(), mouvementStockApi.findAll()])
      if (kpis.status === 'fulfilled') this.kpis = kpis.value.data
      else this.erreur = 'Le tableau de bord n\'a pas pu être chargé.'
      this.erreurMouvements = mouvements.status !== 'fulfilled'
      if (!this.erreurMouvements) this.mouvements = mouvements.value.data.slice(0, 6)
      this.chargement = false
    },
    sens(type) {
      return SENS[type] || { nom: 'Transfert', signe: '', classe: 'sens-autre', icone: 'M4 8h15M15 4l4 4-4 4M20 16H5M9 12l-4 4 4 4' }
    },
    nombre(v) { return new Intl.NumberFormat('fr-FR').format(v || 0) },
    montant(v) {
      return new Intl.NumberFormat('fr-FR', { style: 'currency', currency: 'EUR', maximumFractionDigits: v >= 10000 ? 0 : 2 }).format(v || 0)
    },
    dateCourte(d) {
      return new Date(d).toLocaleString('fr-FR', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })
    }
  }
}
</script>

<style scoped>
.dashboard { --entrees: #2563eb; --sorties: #ea580c; max-width: 1480px; margin: 0 auto; }
ul { list-style: none; padding: 0; margin: 0; }

.entete { display: flex; align-items: flex-end; justify-content: space-between; flex-wrap: wrap; gap: 16px; margin-bottom: 24px; }
.entete .page-title { font-size: 1.7rem; letter-spacing: -.025em; line-height: 1.2; }
.entete .page-subtitle { font-size: .93rem; }
.actions { display: flex; flex-wrap: wrap; gap: 8px; }
.actions .btn { padding: 11px 16px; text-decoration: none; }
.tourne { animation: tourne .8s linear infinite; }
@keyframes tourne { to { transform: rotate(360deg); } }

.erreur { padding: 12px 16px; margin-bottom: 20px; border-radius: var(--radius); background: var(--danger-bg); color: #b91c1c; font-size: .9rem; }
.erreur button { margin-left: 8px; background: none; border: none; font-weight: 700; color: inherit; text-decoration: underline; cursor: pointer; }

.grille { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 20px; }
.large { grid-column: span 2; }
.entier { grid-column: 1 / -1; }
.bloc { padding: 24px; border-radius: var(--radius-lg); box-shadow: none; display: flex; flex-direction: column; }
.titre { font-size: 1.05rem; font-weight: 700; letter-spacing: -.01em; color: var(--gray-900); }
.sous-titre { font-size: .85rem; color: var(--gray-500); margin-top: 2px; }
.titre-ligne { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; }
.lien { flex-shrink: 0; padding: 2px 0; background: none; border: none; font-size: .87rem; font-weight: 600; color: var(--blue-dark); text-decoration: none; cursor: pointer; }
.lien:hover { text-decoration: underline; }
.squelette { min-height: 260px; border-radius: var(--radius-lg); background: var(--gray-200); animation: pouls 1.2s ease-in-out infinite alternate; }
.squelette.haut { min-height: 340px; }
@keyframes pouls { to { opacity: .5; } }

/* Valeur du stock */
.valeur { position: relative; overflow: hidden; min-height: 290px; border-radius: var(--radius-lg); color: #fff; background: linear-gradient(120deg, #1e3a5f 0%, #14305a 50%, #0d1f3d 100%); }
.valeur-scene { position: absolute; right: -7%; top: -14%; width: 58%; }
.valeur-contenu { position: relative; height: 100%; padding: 28px 30px; display: flex; flex-direction: column; }
.valeur-libelle { font-size: 1rem; font-weight: 600; color: #d5e2f5; }
.valeur-montant { font-size: clamp(2.5rem, 4.2vw, 3.9rem); font-weight: 700; letter-spacing: -.04em; line-height: 1.12; margin-top: 6px; }
.valeur-note { font-size: .87rem; color: #b4c8e6; margin-top: 4px; }
.indicateurs { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; margin-top: auto; padding-top: 26px; }
.indicateur { display: flex; align-items: center; gap: 13px; padding: 13px 15px; border-radius: 12px; color: #fff; text-decoration: none; background: rgba(20, 44, 84, .82); border: 1px solid rgba(160, 195, 245, .24); transition: background .15s, border-color .15s; }
.indicateur:hover { background: rgba(38, 74, 132, .94); border-color: rgba(160, 195, 245, .5); }
.indicateur:focus-visible { outline: 3px solid #93c5fd; outline-offset: 2px; }
.indicateur-icone { width: 42px; height: 42px; border-radius: 10px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; background: rgba(147, 190, 255, .18); color: #cfe1ff; }
.indicateur-texte { min-width: 0; }
.indicateur-texte strong { display: block; font-size: 1.5rem; font-weight: 700; letter-spacing: -.02em; line-height: 1.15; }
.indicateur-texte small { display: block; font-size: .84rem; line-height: 1.3; color: #c3d5f0; }

/* À traiter */
.taches { flex: 1; display: flex; flex-direction: column; justify-content: space-around; margin-top: 10px; }
.taches li + li { border-top: 1px solid var(--gray-100); }
.tache { display: flex; align-items: center; gap: 14px; padding: 13px 8px; margin: 0 -8px; border-radius: var(--radius); color: var(--gray-900); text-decoration: none; }
a.tache:hover { background: var(--gray-50); }
.tache > svg { color: var(--gray-400); flex-shrink: 0; }
.tache-nombre { min-width: 46px; height: 46px; padding: 0 8px; border-radius: 12px; display: flex; align-items: center; justify-content: center; font-size: 1.25rem; font-weight: 700; flex-shrink: 0; }
.tache-nombre.danger { background: var(--danger-bg); color: #b91c1c; }
.tache-nombre.info { background: var(--info-bg); color: var(--blue-dark); }
.tache-nombre.attente { background: var(--warning-bg); color: #92500a; }
.tache-nombre.calme { background: var(--gray-100); color: var(--gray-500); }
.tache-texte { flex: 1; min-width: 0; }
.tache-texte strong { display: block; font-size: .95rem; font-weight: 600; }
.tache-texte small { font-size: .84rem; color: var(--gray-500); }

/* Alertes */
.alertes { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 22px 36px; margin-top: 18px; }
.alerte-haut { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.alerte-nom { font-size: .93rem; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.badge-critique { background: var(--danger-bg); color: #b91c1c; }
.badge-faible { background: var(--warning-bg); color: #92500a; }
.jauge { height: 8px; border-radius: 99px; overflow: hidden; margin: 10px 0 7px; }
.jauge span { display: block; height: 100%; border-radius: 99px; }
.jauge-critique { background: #fbd5d5; } .jauge-critique span { background: var(--danger); }
.jauge-faible { background: #fbe6bd; } .jauge-faible span { background: var(--warning); }
.alerte-detail { font-size: .85rem; color: var(--gray-500); }
.alerte-detail strong { color: var(--gray-900); }

/* Graphique */
.series { display: flex; flex-wrap: wrap; gap: 14px 44px; margin: 20px 0 26px; }
.series > div { display: grid; }
.serie-nom { display: flex; align-items: center; gap: 8px; font-size: .87rem; color: var(--gray-700); }
.serie-nom i, .bulle span i { width: 10px; height: 10px; border-radius: 3px; }
.serie-valeur { font-size: 1.8rem; font-weight: 700; letter-spacing: -.03em; line-height: 1.25; }
.serie-ecart { font-size: .84rem; color: var(--gray-500); }
i.entrees { background: var(--entrees); }
i.sorties { background: var(--sorties); }
.graphe { margin-top: auto; padding-left: 38px; }
.graphe-zone { position: relative; height: 210px; display: flex; }
.graduation { position: absolute; left: 0; right: 0; border-top: 1px solid var(--gray-200); }
.graduation span { position: absolute; right: 100%; top: -.7em; padding-right: 10px; font-size: .8rem; line-height: 1.4; color: var(--gray-500); font-variant-numeric: tabular-nums; }
.mois { position: relative; flex: 1; display: flex; align-items: flex-end; justify-content: center; gap: 2px; border-radius: 6px 6px 0 0; outline: none; }
.mois:hover, .mois:focus-visible { background: rgba(30, 58, 95, .06); }
.mois > i { width: 32%; max-width: 24px; border-radius: 4px 4px 0 0; transition: height .4s ease-out; }
.graphe-mois { display: flex; padding-top: 9px; }
.graphe-mois span { flex: 1; text-align: center; font-size: .84rem; color: var(--gray-500); }
.bulle { position: absolute; z-index: 5; bottom: 100%; left: 50%; transform: translate(-50%, 34px); width: 148px; padding: 10px 12px; border-radius: var(--radius); background: var(--gray-900); color: #fff; font-size: .84rem; opacity: 0; pointer-events: none; transition: opacity .12s; }
.mois:hover .bulle, .mois:focus-visible .bulle { opacity: 1; }
.mois:last-child .bulle { left: auto; right: 0; transform: translateY(34px); }
.bulle span { display: flex; align-items: center; gap: 7px; margin-top: 5px; color: #dbe4f0; }
.bulle b { margin-left: auto; color: #fff; }
.tableau .droite { text-align: right; font-variant-numeric: tabular-nums; }

/* Barres horizontales */
.barres { display: grid; gap: 18px; margin-top: 22px; }
.barres li { display: grid; grid-template-columns: minmax(0, 1fr) auto; gap: 7px 12px; font-size: .92rem; }
.barre-nom { color: var(--gray-700); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.barre-valeur { font-weight: 700; font-variant-numeric: tabular-nums; }
.barre { grid-column: 1 / -1; height: 10px; }
.barre span { display: block; height: 100%; min-width: 2px; border-radius: 0 4px 4px 0; background: var(--navy); }

/* Journal */
.journal { margin-top: 12px; }
.journal li { display: flex; align-items: center; gap: 14px; padding: 11px 0; }
.journal li + li { border-top: 1px solid var(--gray-100); }
.sens { width: 36px; height: 36px; border-radius: 10px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.sens-entree { background: #e3edff; color: var(--blue-dark); }
.sens-sortie { background: #ffeadd; color: #b8420a; }
.sens-autre { background: var(--gray-100); color: var(--gray-700); }
.journal-texte { flex: 1; min-width: 0; }
.journal-texte strong { display: block; font-size: .93rem; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.journal-texte small { font-size: .84rem; color: var(--gray-500); }
.journal-quantite { font-weight: 700; font-variant-numeric: tabular-nums; }
.journal time { width: 116px; text-align: right; font-size: .84rem; color: var(--gray-500); }

.vide { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px; padding: 32px 16px; text-align: center; font-size: .9rem; color: var(--gray-500); }
.vide strong { font-size: .98rem; color: var(--gray-900); }
.vide .btn { margin-top: 12px; text-decoration: none; padding: 11px 16px; }

@media (max-width: 1150px) {
  .grille { grid-template-columns: minmax(0, 1fr); }
  .large, .entier { grid-column: auto; }
  .alertes { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 640px) {
  .grille { gap: 14px; }
  .bloc { padding: 18px; }
  .actions .btn { flex: 1 1 auto; justify-content: center; }
  .valeur-contenu { padding: 22px 20px; }
  .valeur-scene { width: 95%; right: -34%; top: 34%; opacity: .4; }
  .indicateurs { gap: 8px; }
  .indicateur { flex-direction: column; align-items: flex-start; gap: 9px; padding: 12px; }
  .indicateur-icone { width: 36px; height: 36px; }
  .alertes { grid-template-columns: minmax(0, 1fr); }
  .journal time { width: auto; max-width: 62px; }
}
@media (prefers-reduced-motion: reduce) { .tourne, .squelette { animation: none; } .mois > i { transition: none; } }
</style>
