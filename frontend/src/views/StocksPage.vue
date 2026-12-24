<template>
  <div>
    <header class="entete-page">
      <div>
        <h1 class="page-title">Stocks</h1>
        <p class="page-subtitle">Ce que vous avez, où cela se trouve, et ce qu'il faut recommander.</p>
      </div>
      <button v-if="liste.length" class="btn btn-outline" :disabled="!listeFiltree.length" @click="exporter"><Icone nom="telecharger" :taille="16" /> Exporter en CSV</button>
    </header>

    <ResumeCartes v-if="liste.length" v-model="filtre" :cartes="cartes" />

    <section class="card liste">
      <div v-if="liste.length" class="liste-outils">
        <label class="champ-recherche">
          <Icone nom="recherche" :taille="17" />
          <input v-model="recherche" type="search" aria-label="Rechercher" placeholder="Produit, référence ou zone" />
        </label>
        <select v-model="entrepot" aria-label="Entrepôt">
          <option value="">Tous les entrepôts</option>
          <option v-for="n in nomsEntrepots" :key="n" :value="n">{{ n }}</option>
        </select>
        <span class="liste-compte">{{ listeFiltree.length }} sur {{ liste.length }}</span>
      </div>

      <div v-if="listeFiltree.length" class="table-wrap">
        <table class="tableau-liste">
          <thead>
            <tr>
              <th>Produit</th><th>Où</th><th>Disponible</th><th class="droite">Réservé</th><th class="droite">En transit</th>
              <th>État</th><th v-if="peutEcrire"></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="s in listeFiltree" :key="s.id">
              <td class="principal">
                <span class="fort">{{ s.produitNom }}</span>
                <span class="discret">{{ s.produitReference }}</span>
              </td>
              <td data-titre="Où">
                <div>
                  {{ s.entrepotNom }}
                  <span class="discret" :title="s.emplacementCodeComplet">{{ lieu(s) }}</span>
                </div>
              </td>
              <td data-titre="Disponible">
                <div class="niveau">
                  <span class="fort">{{ nombre(s.quantiteDisponible) }}</span>
                  <span v-if="s.stockMin || s.stockMax" class="discret">{{ seuils(s) }}</span>
                  <div v-if="s.stockMin || s.stockMax" class="jauge" :class="etat(s).ton">
                    <span :style="{ width: part(s, s.quantiteDisponible) }"></span>
                    <i v-if="s.stockMin" :style="{ left: part(s, s.stockMin) }"></i>
                  </div>
                </div>
              </td>
              <td class="droite" data-titre="Réservé">{{ nombre(s.quantiteReservee) }}</td>
              <td class="droite" data-titre="En transit">{{ nombre(s.quantiteTransit) }}</td>
              <td data-titre="État"><span class="etiquette" :class="etat(s).ton">{{ etat(s).nom }}</span></td>
              <td v-if="peutEcrire" class="commandes">
                <div class="actions-ligne">
                  <button class="bouton-icone" title="Régler les seuils" :aria-label="`Régler les seuils de ${s.produitNom}`" @click="ouvrirSeuils(s)"><Icone nom="reglages" /></button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <EtatListe v-else :chargement="chargement" :erreur="erreurListe" :filtree="liste.length > 0" icone="piles"
                 titre="Aucun stock pour l'instant" texte="Le stock se remplit quand vous validez un bon de réception."
                 @reessayer="charger" @effacer="effacerFiltres">
        <router-link to="/bon-receptions" class="btn btn-primary" style="text-decoration:none;">Aller aux bons de réception</router-link>
      </EtatListe>
    </section>

    <div class="modal-overlay" v-if="form" @click.self="form = null">
      <form class="modal" @submit.prevent="sauvegarderSeuils">
        <div class="modal-header">
          <h3 class="modal-title">Seuils : {{ form.produitNom }}</h3>
          <button type="button" class="modal-close" aria-label="Fermer" @click="form = null">✕</button>
        </div>
        <div class="modal-body">
          <p class="aide">{{ form.entrepotNom }}, {{ form.quantiteDisponible }} en stock. Mettez 0 pour ne pas fixer de seuil.</p>
          <div class="form-row">
            <div class="form-group">
              <label class="form-label" for="stock-min">Stock minimum</label>
              <input id="stock-min" class="form-input" type="number" min="0" step="1" required v-model.number="form.stockMin" />
            </div>
            <div class="form-group">
              <label class="form-label" for="stock-max">Stock maximum</label>
              <input id="stock-max" class="form-input" type="number" min="0" step="1" required v-model.number="form.stockMax" />
            </div>
          </div>
          <div class="form-error" v-if="erreur">{{ erreur }}</div>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-outline" @click="form = null">Annuler</button>
          <button class="btn btn-primary">Enregistrer</button>
        </div>
      </form>
    </div>
  </div>
</template>

<script>
import { stockApi } from '../services/api.js'
import { exporterCsv } from '../services/csv.js'
import { authStore } from '../services/authStore.js'
import EtatListe from '../components/EtatListe.vue'
import Icone from '../components/Icone.vue'
import ResumeCartes from '../components/ResumeCartes.vue'

const ETATS = {
  critique: { nom: 'À réapprovisionner', ton: 'rouge' },
  bas:      { nom: 'Bientôt bas',        ton: 'orange' },
  excedent: { nom: 'Excédent',           ton: 'bleu' },
  normal:   { nom: 'Normal',             ton: 'vert' }
}

export default {
  name: 'StocksPage',
  components: { EtatListe, Icone, ResumeCartes },
  data() {
    return { liste: [], recherche: '', filtre: 'tous', entrepot: '', chargement: true, erreurListe: false, form: null, erreur: '' }
  },
  computed: {
    peutEcrire() { return authStore.aUnRole('ADMIN', 'GESTIONNAIRE') },
    cartes() {
      const nb = cle => this.liste.filter(s => this.cleEtat(s) === cle).length
      return [
        { cle: 'tous',     libelle: 'Lignes de stock',    valeur: this.liste.length, icone: 'piles',     ton: 'bleu' },
        { cle: 'critique', libelle: 'À réapprovisionner', valeur: nb('critique'),    icone: 'attention', ton: 'rouge' },
        { cle: 'bas',      libelle: 'Bientôt bas',        valeur: nb('bas'),         icone: 'baisse',    ton: 'orange' },
        { cle: 'excedent', libelle: 'En excédent',        valeur: nb('excedent'),    icone: 'hausse',    ton: 'bleu' }
      ]
    },
    nomsEntrepots() { return [...new Set(this.liste.map(s => s.entrepotNom))].sort((a, b) => a.localeCompare(b)) },
    listeFiltree() {
      const q = this.recherche.trim().toLowerCase()
      return this.liste.filter(s =>
        (this.filtre === 'tous' || this.cleEtat(s) === this.filtre) &&
        (!this.entrepot || s.entrepotNom === this.entrepot) &&
        (!q || [s.produitNom, s.produitReference, s.entrepotNom, s.zoneNom, s.emplacementCodeComplet].some(v => v?.toLowerCase().includes(q)))
      )
    }
  },
  async mounted() { await this.charger() },
  methods: {
    ouvrirSeuils(s) {
      this.erreur = ''
      this.form = { ...s }
    },
    async sauvegarderSeuils() {
      this.erreur = ''
      try {
        await stockApi.majSeuils(this.form.id, this.form.stockMin, this.form.stockMax)
        this.form = null
        await this.charger()
      } catch (e) {
        this.erreur = e.response?.data?.message || "Impossible d'enregistrer les seuils."
      }
    },
    exporter() {
      exporterCsv('stocks', [
        { titre: 'Référence', valeur: s => s.produitReference },
        { titre: 'Produit', valeur: s => s.produitNom },
        { titre: 'Entrepôt', valeur: s => s.entrepotNom },
        { titre: 'Zone', valeur: s => s.zoneNom },
        { titre: 'Emplacement', valeur: s => s.emplacementCodeComplet },
        { titre: 'Disponible', valeur: s => s.quantiteDisponible },
        { titre: 'Réservé', valeur: s => s.quantiteReservee },
        { titre: 'En transit', valeur: s => s.quantiteTransit },
        { titre: 'Stock minimum', valeur: s => s.stockMin },
        { titre: 'Stock maximum', valeur: s => s.stockMax }
      ], this.listeFiltree)
    },
    // Même règle que les alertes et le tableau de bord : atteindre le minimum suffit à alerter
    cleEtat(s) {
      const dispo = s.quantiteDisponible
      if (s.stockMin > 0 && dispo <= s.stockMin) return 'critique'
      if (s.stockMin > 0 && dispo <= s.stockMin * 1.2) return 'bas'
      if (s.stockMax > 0 && dispo > s.stockMax) return 'excedent'
      return 'normal'
    },
    etat(s) { return ETATS[this.cleEtat(s)] },
    nombre(v) { return (v || 0).toLocaleString('fr-FR') },
    lieu(s) { return [s.zoneNom, s.emplacementCodeComplet?.split('/').pop()].filter(Boolean).join(' · ') },
    seuils(s) {
      return [s.stockMin && `min. ${this.nombre(s.stockMin)}`, s.stockMax && `max. ${this.nombre(s.stockMax)}`].filter(Boolean).join(' · ')
    },
    // Position sur la jauge, dont la fin est le maximum (ou deux fois le minimum s'il n'est pas fixé)
    part(s, valeur) { return Math.min(100, valeur / (s.stockMax || s.stockMin * 2) * 100) + '%' },
    effacerFiltres() {
      this.recherche = ''
      this.filtre = 'tous'
      this.entrepot = ''
    },
    async charger() {
      this.chargement = true
      this.erreurListe = false
      try { this.liste = (await stockApi.findAll()).data }
      catch { this.erreurListe = true }
      finally { this.chargement = false }
    }
  }
}
</script>

<style scoped>
.aide { font-size: .9rem; color: var(--gray-500); margin-bottom: 16px; }
.niveau { width: 190px; display: grid; grid-template-columns: auto 1fr; align-items: baseline; gap: 6px 10px; text-align: left; }
.niveau .discret { margin: 0; text-align: right; }
.jauge { grid-column: 1 / -1; position: relative; height: 7px; border-radius: 4px; background: var(--gray-200); }
.jauge span { display: block; height: 100%; border-radius: 4px; background: var(--success); }
.jauge.rouge span { background: var(--danger); }
.jauge.orange span { background: var(--warning); }
.jauge.bleu span { background: var(--blue); }
/* Repère du stock minimum */
.jauge i { position: absolute; top: -3px; bottom: -3px; width: 2px; margin-left: -1px; background: var(--gray-900); box-shadow: 0 0 0 1px var(--white); }
</style>
