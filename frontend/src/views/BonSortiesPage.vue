<template>
  <div>
    <header class="entete-page">
      <div>
        <h1 class="page-title">Bons de sortie</h1>
        <p class="page-subtitle">Les marchandises qui partent. Valider un bon retire ses quantités du stock.</p>
      </div>
      <button v-if="peutEcrire" class="btn btn-primary" @click="ouvrirModal()"><Icone nom="plus" :taille="16" /> Nouveau bon</button>
    </header>

    <ToastErreur :message="toast" @fermer="toast = ''" />

    <ResumeCartes v-if="liste.length" v-model="filtre" :cartes="cartes" />

    <section class="card liste">
      <div v-if="liste.length" class="liste-outils">
        <label class="champ-recherche">
          <Icone nom="recherche" :taille="17" />
          <input v-model="recherche" type="search" aria-label="Rechercher" placeholder="Numéro, destination, produit…" />
        </label>
        <span class="liste-compte">{{ listeFiltree.length }} sur {{ liste.length }}</span>
      </div>

      <div v-if="listeFiltree.length" class="table-wrap">
        <table class="tableau-liste">
          <thead>
            <tr><th>Destination</th><th>Entrepôt</th><th>Contenu</th><th>Date</th><th>Statut</th><th></th></tr>
          </thead>
          <tbody>
            <tr v-for="b in listeFiltree" :key="b.id">
              <td class="principal">
                <div class="identite">
                  <span class="identite-icone"><Icone nom="envoi" :taille="20" /></span>
                  <div>
                    <span class="fort">{{ b.destination }}</span>
                    <span class="discret">Bon n° {{ b.id }}<template v-if="b.bordereauReference"> · {{ b.bordereauReference }}</template></span>
                  </div>
                </div>
              </td>
              <td data-titre="Entrepôt">
                <div>{{ b.entrepotNom }}<span class="discret">{{ b.emplacementCodeComplet || b.zoneNom }}</span></div>
              </td>
              <td data-titre="Contenu">
                <div>{{ nombre(unites(b)) }} {{ unites(b) > 1 ? 'unités' : 'unité' }}<span class="discret" :title="contenu(b)">{{ b.lignes.length > 1 ? b.lignes.length + ' produits' : contenu(b) }}</span></div>
              </td>
              <td data-titre="Date">{{ formaterDate(b.date) }}</td>
              <td data-titre="Statut"><span class="etiquette" :class="b.statut === 'VALIDE' ? 'vert' : 'orange'">{{ b.statut === 'VALIDE' ? 'Validé' : 'Brouillon' }}</span></td>
              <td class="commandes">
                <div class="actions-ligne">
                  <template v-if="b.statut === 'BROUILLON' && peutEcrire">
                    <button class="btn btn-primary" @click="aValider = b">Valider</button>
                    <button class="bouton-icone" title="Modifier" :aria-label="`Modifier le bon n° ${b.id}`" @click="ouvrirModal(b)"><Icone nom="modifier" /></button>
                    <button v-if="peutSupprimer" class="bouton-icone danger" title="Supprimer" :aria-label="`Supprimer le bon n° ${b.id}`" @click="demanderSuppression(b)"><Icone nom="supprimer" /></button>
                  </template>
                  <button v-else class="bouton-icone" title="Voir le détail" :aria-label="`Voir le bon n° ${b.id}`" @click="ouvrirModal(b)"><Icone nom="voir" /></button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <EtatListe v-else :chargement="chargement" :erreur="erreurListe" :filtree="liste.length > 0" icone="envoi"
                 titre="Aucun bon de sortie" texte="Créez un bon quand des produits quittent l'entrepôt, puis validez-le."
                 @reessayer="charger" @effacer="effacerFiltres">
        <button v-if="peutEcrire" class="btn btn-primary" @click="ouvrirModal()">Nouveau bon</button>
      </EtatListe>
    </section>

    <ConfirmModal
      v-if="aValider"
      :titre="`Valider le bon n° ${aValider.id} ?`"
      :message="`${nombre(unites(aValider))} unité(s) seront retirées du stock de ${aValider.entrepotNom}. Un bon validé ne peut plus être modifié ni supprimé.`"
      type="info"
      label-confirmer="Valider le bon"
      @confirmer="valider"
      @annuler="aValider = null"
    />

    <ConfirmModal
      v-if="confirm.visible"
      titre="Supprimer le bon de sortie"
      :message="`Voulez-vous supprimer le bon #${confirm.cible?.id} (${confirm.cible?.destination}) ? Cette action est irréversible.`"
      type="danger"
      label-confirmer="Supprimer"
      @confirmer="confirmerSuppression"
      @annuler="confirm.visible = false"
    />

    <div class="modal-overlay" v-if="modal" @click.self="modal = false">
      <div class="modal fenetre-bon">
        <div class="modal-header">
          <h3 class="modal-title">{{ !modifiable ? 'Bon de sortie n° ' + form.id : form.id ? 'Modifier le bon de sortie' : 'Nouveau bon de sortie' }}</h3>
          <button class="modal-close" aria-label="Fermer" @click="modal = false"><Icone nom="fermer" /></button>
        </div>
        <fieldset class="modal-body" :disabled="!modifiable">
          <div class="form-row">
            <div class="form-group">
              <label class="form-label">Entrepôt *</label>
              <select class="form-select" v-model.number="form.entrepotId">
                <option value="">Sélectionner</option>
                <option v-for="e in entrepots" :key="e.id" :value="e.id">{{ e.nom }}</option>
              </select>
            </div>
            <div class="form-group">
              <label class="form-label">Destination *</label>
              <input class="form-input" v-model="form.destination" placeholder="Ex: Client X / Site Y" />
            </div>
          </div>
          <div class="form-group">
            <label class="form-label">Commentaire</label>
            <textarea class="form-input" v-model="form.commentaire" rows="3" placeholder="Notes de sortie"></textarea>
          </div>
          <h4 class="partie-titre">Produits</h4>
          <div class="lignes-bon">
            <div v-if="!form.lignes.length" class="lignes-vides">Aucun produit. Ajoutez au moins une ligne.</div>
            <div v-for="(ligne, index) in form.lignes" :key="index" class="ligne-bon">
              <div class="form-group">
                <label class="form-label">Produit</label>
                <select class="form-select" v-model.number="ligne.produitId">
                  <option value="">Choisir un produit</option>
                  <option v-for="p in produits" :key="p.id" :value="p.id">{{ p.nom }} ({{ p.reference }})</option>
                </select>
                <p v-if="ligne.emplacementCodeComplet" class="note-champ">À prendre en {{ ligne.emplacementCodeComplet }}</p>
              </div>
              <div class="form-group">
                <label class="form-label">Quantité</label>
                <input class="form-input" type="number" min="1" v-model.number="ligne.quantite" />
              </div>
              <div class="form-group">
                <label class="form-label">En stock</label>
                <p class="en-stock" :class="{ insuffisant: modifiable && disponible(ligne) !== null && ligne.quantite > disponible(ligne) }">{{ disponible(ligne) === null ? '—' : nombre(disponible(ligne)) }}</p>
              </div>
              <button v-if="modifiable" type="button" class="bouton-icone danger" title="Retirer la ligne" aria-label="Retirer la ligne" @click="supprimerLigne(index)"><Icone nom="supprimer" /></button>
            </div>
            <div class="lignes-pied">
              <span>{{ nombre(unites(form)) }} {{ unites(form) > 1 ? 'unités' : 'unité' }} au total</span>
              <button v-if="modifiable" type="button" class="btn btn-outline" @click="ajouterLigne"><Icone nom="plus" :taille="15" /> Ajouter une ligne</button>
            </div>
          </div>
          <div class="form-error" v-if="erreur">{{ erreur }}</div>
        </fieldset>
        <div class="modal-footer">
          <button class="btn btn-outline" @click="modal = false">{{ modifiable ? 'Annuler' : 'Fermer' }}</button>
          <button v-if="modifiable" class="btn btn-primary" @click="sauvegarder">Enregistrer le brouillon</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { sortieApi, entrepotApi, produitApi, stockApi } from '../services/api.js'
import { authStore } from '../services/authStore.js'
import ConfirmModal from '../components/ConfirmModal.vue'
import EtatListe from '../components/EtatListe.vue'
import Icone from '../components/Icone.vue'
import ResumeCartes from '../components/ResumeCartes.vue'
import ToastErreur from '../components/ToastErreur.vue'

export default {
  name: 'BonSortiesPage',
  components: { ConfirmModal, EtatListe, Icone, ResumeCartes, ToastErreur },
  data() {
    return {
      liste: [], entrepots: [], produits: [], stocks: [], recherche: '', chargement: true,
      modal: false, erreur: '',
      form: { id: null, entrepotId: '', destination: '', commentaire: '', lignes: [] },
      confirm: { visible: false, cible: null },
      filtre: 'tous', erreurListe: false, aValider: null, toast: ''
    }
  },
  computed: {
    peutEcrire()    { return authStore.aUnRole('ADMIN', 'GESTIONNAIRE', 'MAGASINIER') },
    peutSupprimer() { return authStore.aUnRole('ADMIN', 'GESTIONNAIRE') },
    // Un bon validé ne se modifie plus : la fenêtre passe en lecture seule
    modifiable() { return this.peutEcrire && (!this.form.id || this.form.statut === 'BROUILLON') },
    cartes() {
      const nb = statut => this.liste.filter(b => b.statut === statut).length
      return [
        { cle: 'tous',      libelle: 'Tous les bons', valeur: this.liste.length, icone: 'envoi', ton: 'bleu' },
        { cle: 'BROUILLON', libelle: 'À valider',     valeur: nb('BROUILLON'),   icone: 'brouillon', ton: 'orange' },
        { cle: 'VALIDE',    libelle: 'Validés',       valeur: nb('VALIDE'),      icone: 'valider',   ton: 'vert' }
      ]
    },
    listeFiltree() {
      const q = this.recherche.trim().toLowerCase()
      return this.liste.filter(b =>
        (this.filtre === 'tous' || b.statut === this.filtre) &&
        (!q || [String(b.id), b.destination, b.entrepotNom, b.bordereauReference, this.contenu(b)].some(v => v?.toLowerCase().includes(q)))
      )
    }
  },
  async mounted() {
    await Promise.all([this.charger(), this.chargerDonnees()])
  },
  methods: {
    unites(bon) { return bon.lignes.reduce((total, l) => total + (l.quantite || 0), 0) },
    contenu(bon) { return bon.lignes.map(l => l.produitNom).join(', ') },
    nombre(v) { return (v || 0).toLocaleString('fr-FR') },
    effacerFiltres() {
      this.recherche = ''
      this.filtre = 'tous'
    },
    async charger() {
      this.chargement = true
      this.erreurListe = false
      try { this.liste = (await sortieApi.findAll()).data }
      catch { this.erreurListe = true }
      finally { this.chargement = false }
    },
    async chargerDonnees() {
      const [e, p, s] = await Promise.all([entrepotApi.findAll(), produitApi.findAll(), stockApi.findAll()])
      this.entrepots = e.data
      this.produits = p.data
      this.stocks = s.data
    },
    ouvrirModal(b = null) {
      this.erreur = ''
      if (b) {
        this.form = {
          id:          b.id,
          statut:      b.statut,
          entrepotId:  b.entrepotId,
          destination: b.destination,
          commentaire: b.commentaire || '',
          lignes: (b.lignes || []).map(l => ({
            produitId:             l.produitId,
            quantite:              l.quantite,
            emplacementCodeComplet: l.emplacementCodeComplet || null  // lecture seule, affiché seulement
          }))
        }
      } else {
        this.form = { id: null, entrepotId: '', destination: '', commentaire: '', lignes: [] }
      }
      this.modal = true
    },
    // Quantité disponible dans l'entrepôt choisi (null tant que l'entrepôt ou le produit manque)
    disponible(ligne) {
      if (!ligne.produitId || !this.form.entrepotId) return null
      return this.stocks
        .filter(s => s.produitId === ligne.produitId && s.entrepotId === this.form.entrepotId)
        .reduce((total, s) => total + s.quantiteDisponible, 0)
    },
    ajouterLigne() {
      this.form.lignes.push({ produitId: '', quantite: 1 })
    },
    supprimerLigne(index) {
      this.form.lignes.splice(index, 1)
    },
    async sauvegarder() {
      this.erreur = ''
      try {
        if (!this.form.entrepotId) throw new Error('L’entrepôt est requis.')
        if (!this.form.destination?.trim()) throw new Error('La destination est requise.')
        if (this.form.lignes.length === 0) throw new Error('Ajoutez au moins une ligne de sortie.')
        if (this.form.lignes.some(l => !l.produitId || l.quantite < 1)) {
          throw new Error('Chaque ligne doit contenir un produit et une quantité valide.')
        }
        if (this.form.id) await sortieApi.modifier(this.form.id, {
            entrepotId: this.form.entrepotId, destination: this.form.destination,
            commentaire: this.form.commentaire || '',
            lignes: this.form.lignes.map(l => ({ produitId: l.produitId, quantite: l.quantite }))
          })
        else await sortieApi.creer({
            entrepotId: this.form.entrepotId, destination: this.form.destination,
            commentaire: this.form.commentaire || '',
            lignes: this.form.lignes.map(l => ({ produitId: l.produitId, quantite: l.quantite }))
          })
        this.modal = false
        await this.charger()
      } catch (e) {
        this.erreur = e.response?.data?.message || e.message || 'Impossible de sauvegarder le bon.'
      }
    },
    async valider() {
      const bon = this.aValider
      this.aValider = null
      try {
        await sortieApi.valider(bon.id)
        await Promise.all([this.charger(), this.chargerDonnees()])
      } catch (e) {
        this.toast = e.response?.data?.message || 'Impossible de valider le bon.'
      }
    },
    demanderSuppression(bon) {
      this.confirm = { visible: true, cible: bon }
    },
    async confirmerSuppression() {
      try {
        await sortieApi.supprimer(this.confirm.cible.id)
        this.confirm = { visible: false, cible: null }
        await this.charger()
      } catch (e) {
        this.confirm = { visible: false, cible: null }
        this.toast = e.response?.data?.message || 'Impossible de supprimer le bon.'
      }
    },
    formaterDate(date) {
      if (!date) return '—'
      const d = new Date(date)
      return isNaN(d) ? '—' : d.toLocaleString('fr-FR', { day: 'numeric', month: 'short', year: 'numeric' })
    }
  }
}
</script>

<style scoped>
.en-stock { padding: 8px 0; font-size: .93rem; font-weight: 600; }
.en-stock.insuffisant { color: #b91c1c; }
</style>
