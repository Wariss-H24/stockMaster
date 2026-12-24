<template>
  <div>
    <header class="entete-page">
      <div>
        <h1 class="page-title">Bons de réception</h1>
        <p class="page-subtitle">Les marchandises qui arrivent. Valider un bon ajoute ses quantités au stock.</p>
      </div>
      <button v-if="peutEcrire" class="btn btn-primary" @click="ouvrirModal()"><Icone nom="plus" :taille="16" /> Nouveau bon</button>
    </header>

    <ToastErreur :message="toast" @fermer="toast = ''" />

    <ResumeCartes v-if="liste.length" v-model="filtre" :cartes="cartes" />

    <section class="card liste">
      <div v-if="liste.length" class="liste-outils">
        <label class="champ-recherche">
          <Icone nom="recherche" :taille="17" />
          <input v-model="recherche" type="search" aria-label="Rechercher" placeholder="Numéro, fournisseur, produit…" />
        </label>
        <span class="liste-compte">{{ listeFiltree.length }} sur {{ liste.length }}</span>
      </div>

      <div v-if="listeFiltree.length" class="table-wrap">
        <table class="tableau-liste">
          <thead>
            <tr><th>Fournisseur</th><th>Entrepôt</th><th>Contenu</th><th>Date</th><th>Statut</th><th></th></tr>
          </thead>
          <tbody>
            <tr v-for="b in listeFiltree" :key="b.id">
              <td class="principal">
                <div class="identite">
                  <span class="identite-icone"><Icone nom="reception" :taille="20" /></span>
                  <div>
                    <span class="fort">{{ b.fournisseurNom }}</span>
                    <span class="discret">Bon n° {{ b.id }}</span>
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
      <EtatListe v-else :chargement="chargement" :erreur="erreurListe" :filtree="liste.length > 0" icone="reception"
                 titre="Aucun bon de réception" texte="Créez un bon à l'arrivée d'une livraison, puis validez-le pour remplir le stock."
                 @reessayer="charger" @effacer="effacerFiltres">
        <button v-if="peutEcrire" class="btn btn-primary" @click="ouvrirModal()">Nouveau bon</button>
      </EtatListe>
    </section>

    <ConfirmModal
      v-if="aValider"
      :titre="`Valider le bon n° ${aValider.id} ?`"
      :message="`${nombre(unites(aValider))} unité(s) seront ajoutées au stock de ${aValider.entrepotNom}. Un bon validé ne peut plus être modifié ni supprimé.`"
      type="info"
      label-confirmer="Valider le bon"
      @confirmer="valider"
      @annuler="aValider = null"
    />

    <!-- Modal formulaire -->
    <div class="modal-overlay" v-if="modal" @click.self="modal = false">
      <div class="modal fenetre-bon">
        <div class="modal-header">
          <h3 class="modal-title">{{ !modifiable ? 'Bon de réception n° ' + form.id : form.id ? 'Modifier le bon de réception' : 'Nouveau bon de réception' }}</h3>
          <button class="modal-close" aria-label="Fermer" @click="modal = false"><Icone nom="fermer" /></button>
        </div>
        <fieldset class="modal-body" :disabled="!modifiable">
          <div class="form-row">
            <div class="form-group">
              <label class="form-label">Fournisseur *</label>
              <select class="form-select" v-model.number="form.fournisseurId">
                <option value="">Sélectionner</option>
                <option v-for="f in fournisseurs" :key="f.id" :value="f.id">{{ f.nom }}</option>
              </select>
            </div>
            <div class="form-group">
              <label class="form-label">Entrepôt *</label>
              <select class="form-select" v-model.number="form.entrepotId"
                @change="form.zoneId = null; form.rayonId = null; form.etagereId = null; form.emplacementId = null">
                <option value="">Sélectionner</option>
                <option v-for="e in entrepots" :key="e.id" :value="e.id">{{ e.nom }}</option>
              </select>
            </div>
          </div>
          <h4 class="partie-titre">Rangement <span class="facultatif">(facultatif)</span></h4>
          <div class="form-row">
            <div class="form-group">
              <label class="form-label">Zone</label>
              <select class="form-select" v-model.number="form.zoneId" @change="form.rayonId = null; form.etagereId = null; form.emplacementId = null">
                <option :value="null">— Aucune zone —</option>
                <option v-for="z in zonesEntrepot" :key="z.id" :value="z.id">{{ z.nom }}</option>
              </select>
            </div>
            <div class="form-group">
              <label class="form-label">Rayon</label>
              <select class="form-select" v-model.number="form.rayonId" :disabled="!form.zoneId"
                @change="form.etagereId = null; form.emplacementId = null">
                <option :value="null">— Aucun rayon —</option>
                <option v-for="r in rayonsZone" :key="r.id" :value="r.id">{{ r.code }} — {{ r.nom }}</option>
              </select>
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label class="form-label">Étagère</label>
              <select class="form-select" v-model.number="form.etagereId" :disabled="!form.rayonId"
                @change="form.emplacementId = null">
                <option :value="null">— Aucune étagère —</option>
                <option v-for="e in etagereRayon" :key="e.id" :value="e.id">{{ e.code }} — {{ e.nom }}</option>
              </select>
            </div>
            <div class="form-group">
              <label class="form-label">Emplacement</label>
              <select class="form-select" v-model.number="form.emplacementId" :disabled="!form.etagereId">
                <option :value="null">— Aucun emplacement —</option>
                <option v-for="emp in emplacementsEtagere" :key="emp.id" :value="emp.id">
                  {{ emp.code }} — {{ emp.nom }}
                  <template v-if="emp.capaciteMax">
                    ({{ emp.capaciteMax - emp.capaciteUtilisee }} places dispo)
                  </template>
                </option>
              </select>
            </div>
          </div>
          <!-- Affichage du chemin complet sélectionné -->
          <div v-if="form.emplacementId" class="emplacement-recap">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none"><path d="M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7z" stroke="currentColor" stroke-width="1.8"/><circle cx="12" cy="9" r="2.5" stroke="currentColor" stroke-width="1.8"/></svg>
            <span>Emplacement : <strong>{{ emplacementSelectionne?.codeComplet || cheminEmplacement }}</strong></span>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label class="form-label">Contrôle qualité</label>
              <label class="form-check">
                <input type="checkbox" v-model="form.controleQualiteOk" />
                <span>Contrôle validé</span>
              </label>
            </div>
          </div>
          <div class="form-group">
            <label class="form-label">Commentaire</label>
            <textarea class="form-input" v-model="form.commentaire" rows="3" placeholder="Notes d'arrivée"></textarea>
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
              </div>
              <div class="form-group">
                <label class="form-label">Quantité</label>
                <input class="form-input" type="number" min="1" v-model.number="ligne.quantite" />
              </div>
              <div class="form-group">
                <label class="form-label">Prix d'achat (€)</label>
                <input class="form-input" type="number" min="0" step="0.01" v-model.number="ligne.prixAchat" />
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

    <ConfirmModal
      v-if="confirm.visible"
      titre="Supprimer le bon de réception"
      :message="`Voulez-vous supprimer le bon #${confirm.cible?.id} (${confirm.cible?.fournisseurNom}) ? Cette action est irréversible.`"
      type="danger"
      label-confirmer="Supprimer"
      @confirmer="confirmerSuppression"
      @annuler="confirm.visible = false"
    />
  </div>
</template>

<script>
import { receptionApi, fournisseurApi, entrepotApi, zoneApi, produitApi, rayonApi, etagereApi, emplacementApi } from '../services/api.js'
import { authStore } from '../services/authStore.js'
import ConfirmModal from '../components/ConfirmModal.vue'
import EtatListe from '../components/EtatListe.vue'
import Icone from '../components/Icone.vue'
import ResumeCartes from '../components/ResumeCartes.vue'
import ToastErreur from '../components/ToastErreur.vue'

export default {
  name: 'BonReceptionsPage',
  components: { ConfirmModal, EtatListe, Icone, ResumeCartes, ToastErreur },
  data() {
    return {
      liste: [], fournisseurs: [], entrepots: [], zones: [], produits: [],
      rayons: [], etageres: [], emplacements: [],
      recherche: '', chargement: true, modal: false, erreur: '',
      form: {
        id: null, fournisseurId: '', entrepotId: '', zoneId: null,
        rayonId: null, etagereId: null, emplacementId: null,
        commentaire: '', controleQualiteOk: false, lignes: []
      },
      confirm: { visible: false, cible: null },
      filtre: 'tous', erreurListe: false, aValider: null, toast: ''
    }
  },
  computed: {
    peutEcrire()    { return authStore.aUnRole('ADMIN', 'GESTIONNAIRE', 'MAGASINIER') },
    peutSupprimer() { return authStore.aUnRole('ADMIN', 'GESTIONNAIRE') },
    zonesEntrepot() {
      if (!this.form.entrepotId) return this.zones
      return this.zones.filter(z => z.entrepotId === this.form.entrepotId)
    },
    rayonsZone() {
      return this.rayons.filter(r => r.zoneId === this.form.zoneId)
    },
    etagereRayon() {
      return this.etageres.filter(e => e.rayonId === this.form.rayonId)
    },
    emplacementsEtagere() {
      return this.emplacements.filter(e => e.etagereId === this.form.etagereId && e.actif)
    },
    emplacementSelectionne() {
      return this.emplacements.find(e => e.id === this.form.emplacementId)
    },
    cheminEmplacement() {
      if (!this.form.emplacementId) return ''
      const emp = this.emplacementSelectionne
      return emp ? emp.codeComplet : ''
    },
    // Un bon validé ne se modifie plus : la fenêtre passe en lecture seule
    modifiable() { return this.peutEcrire && (!this.form.id || this.form.statut === 'BROUILLON') },
    cartes() {
      const nb = statut => this.liste.filter(b => b.statut === statut).length
      return [
        { cle: 'tous',      libelle: 'Tous les bons', valeur: this.liste.length, icone: 'reception', ton: 'bleu' },
        { cle: 'BROUILLON', libelle: 'À valider',     valeur: nb('BROUILLON'),   icone: 'brouillon', ton: 'orange' },
        { cle: 'VALIDE',    libelle: 'Validés',       valeur: nb('VALIDE'),      icone: 'valider',   ton: 'vert' }
      ]
    },
    listeFiltree() {
      const q = this.recherche.trim().toLowerCase()
      return this.liste.filter(b =>
        (this.filtre === 'tous' || b.statut === this.filtre) &&
        (!q || [String(b.id), b.fournisseurNom, b.entrepotNom, b.zoneNom, b.emplacementCodeComplet, this.contenu(b)].some(v => v?.toLowerCase().includes(q)))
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
      try { this.liste = (await receptionApi.findAll()).data }
      catch { this.erreurListe = true }
      finally { this.chargement = false }
    },
    async chargerDonnees() {
      const [f, e, z, p, r, et] = await Promise.all([
        fournisseurApi.findAll(), entrepotApi.findAll(), zoneApi.findAll(),
        produitApi.findAll(), rayonApi.findAll(), etagereApi.findAll()
      ])
      this.fournisseurs = f.data
      this.entrepots    = e.data
      this.zones        = z.data
      this.produits     = p.data
      this.rayons       = r.data
      this.etageres     = et.data
      // Emplacements chargés à la demande quand une étagère est sélectionnée
      const empRes = await emplacementApi.findAll()
      this.emplacements = empRes.data
    },
    ouvrirModal(b = null) {
      this.erreur = ''
      if (b) {
        this.form = {
          id:               b.id,
          statut:           b.statut,
          fournisseurId:    b.fournisseurId,
          entrepotId:       b.entrepotId,
          zoneId:           b.zoneId           || null,
          rayonId:          b.rayonId           || null,
          etagereId:        b.etagereId         || null,
          emplacementId:    b.emplacementId     || null,
          commentaire:      b.commentaire       || '',
          controleQualiteOk: b.controleQualiteOk || false,
          lignes: (b.lignes || []).map(l => ({
            produitId:  l.produitId,
            quantite:   l.quantite,
            prixAchat:  l.prixAchat || 0
          }))
        }
      } else {
        this.form = {
          id: null, fournisseurId: '', entrepotId: '',
          zoneId: null, rayonId: null, etagereId: null, emplacementId: null,
          commentaire: '', controleQualiteOk: false, lignes: []
        }
      }
      this.modal = true
    },
    ajouterLigne() { this.form.lignes.push({ produitId: '', quantite: 1, prixAchat: 0 }) },
    supprimerLigne(index) { this.form.lignes.splice(index, 1) },
    async sauvegarder() {
      this.erreur = ''
      try {
        if (!this.form.fournisseurId) throw new Error('Le fournisseur est requis.')
        if (!this.form.entrepotId) throw new Error("L'entrepôt est requis.")
        if (this.form.lignes.length === 0) throw new Error('Ajoutez au moins une ligne de réception.')
        if (this.form.lignes.some(l => !l.produitId || l.quantite < 1))
          throw new Error('Chaque ligne doit contenir un produit et une quantité valide.')
        if (this.form.id) await receptionApi.modifier(this.form.id, this.form)
        else await receptionApi.creer(this.form)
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
        await receptionApi.valider(bon.id)
        await this.charger()
      } catch (e) {
        this.toast = e.response?.data?.message || 'Impossible de valider le bon.'
      }
    },
    demanderSuppression(bon) { this.confirm = { visible: true, cible: bon } },
    async confirmerSuppression() {
      try {
        await receptionApi.supprimer(this.confirm.cible.id)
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
.emplacement-recap { display: flex; align-items: center; gap: 9px; padding: 11px 14px; margin-bottom: 14px; border-radius: var(--radius); background: var(--navy-xlight); font-size: .9rem; color: var(--navy); }
</style>
