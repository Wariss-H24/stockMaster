<template>
  <div>
    <header class="entete-page">
      <div>
        <h1 class="page-title">Inventaires</h1>
        <p class="page-subtitle">Comptez ce qui est en rayon, puis clôturez pour corriger le stock.</p>
      </div>
      <button v-if="peutEcrire" class="btn btn-primary" @click="ouvrirCreation"><Icone nom="plus" :taille="16" /> Nouvel inventaire</button>
    </header>

    <ToastErreur :message="toast" @fermer="toast = ''" />
    <ToastErreur succes :message="reussite" @fermer="reussite = ''" />

    <ResumeCartes v-if="liste.length" v-model="filtre" :cartes="cartes" />

    <section class="card liste">
      <div v-if="liste.length" class="liste-outils">
        <label class="champ-recherche">
          <Icone nom="recherche" :taille="17" />
          <input v-model="recherche" type="search" aria-label="Rechercher" placeholder="Référence, entrepôt, responsable…" />
        </label>
        <span class="liste-compte">{{ listeFiltree.length }} sur {{ liste.length }}</span>
      </div>

      <div v-if="listeFiltree.length" class="table-wrap">
        <table class="tableau-liste">
          <thead>
            <tr><th>Inventaire</th><th>Entrepôt</th><th>Responsable</th><th>Écarts</th><th>Date</th><th>Statut</th><th></th></tr>
          </thead>
          <tbody>
            <tr v-for="inv in listeFiltree" :key="inv.id">
              <td class="principal">
                <div class="identite">
                  <span class="identite-icone"><Icone nom="controle" :taille="20" /></span>
                  <div>
                    <span class="fort">{{ inv.reference }}</span>
                    <span class="discret">{{ inv.type === 'COMPLET' ? 'Complet' : 'Partiel' }}</span>
                  </div>
                </div>
              </td>
              <td data-titre="Entrepôt"><div>{{ inv.entrepotNom }}<span class="discret">{{ inv.zoneNom || 'Toutes les zones' }}</span></div></td>
              <td data-titre="Responsable">{{ inv.responsableNom || '—' }}</td>
              <td data-titre="Écarts"><div>{{ nbEcarts(inv) || 'Aucun' }}<span class="discret">sur {{ pluriel(inv.nbLignes, 'ligne') }}</span></div></td>
              <td data-titre="Date">{{ formaterDate(inv.dateDebut) }}</td>
              <td data-titre="Statut"><span class="etiquette" :class="STATUTS[inv.statut].ton">{{ STATUTS[inv.statut].nom }}</span></td>
              <td class="commandes">
                <div class="actions-ligne">
                  <template v-if="inv.statut === 'EN_COURS' && peutEcrire">
                    <button class="btn btn-primary" @click="ouvrirSaisie(inv)">Compter</button>
                    <button class="bouton-icone" title="Clôturer" :aria-label="`Clôturer ${inv.reference}`" @click="demander(inv, 'cloturer')"><Icone nom="valider" /></button>
                    <button class="bouton-icone danger" title="Annuler l'inventaire" :aria-label="`Annuler ${inv.reference}`" @click="demander(inv, 'annuler')"><Icone nom="desactiver" /></button>
                  </template>
                  <button v-else class="bouton-icone" title="Voir le détail" :aria-label="`Voir ${inv.reference}`" @click="ouvrirSaisie(inv)"><Icone nom="voir" /></button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <EtatListe v-else :chargement="chargement" :erreur="erreurListe" :filtree="liste.length > 0" icone="controle"
                 titre="Aucun inventaire" texte="Lancez un inventaire pour comparer le stock réel à celui de l'application."
                 @reessayer="charger" @effacer="effacerFiltres">
        <button v-if="peutEcrire" class="btn btn-primary" @click="ouvrirCreation">Nouvel inventaire</button>
      </EtatListe>
    </section>

    <div class="modal-overlay" v-if="modal" @click.self="modal = false">
      <form class="modal" @submit.prevent="creer" novalidate>
        <div class="modal-header">
          <h3 class="modal-title">Nouvel inventaire</h3>
          <button type="button" class="modal-close" aria-label="Fermer" @click="modal = false"><Icone nom="fermer" /></button>
        </div>
        <div class="modal-body">
          <div class="form-row">
            <div class="form-group">
              <label class="form-label" for="inv-entrepot">Entrepôt *</label>
              <select id="inv-entrepot" class="form-select" v-model="form.entrepotId" @change="form.zoneId = null">
                <option :value="null">Choisir un entrepôt</option>
                <option v-for="e in entrepots" :key="e.id" :value="e.id">{{ e.nom }}</option>
              </select>
            </div>
            <div class="form-group">
              <label class="form-label" for="inv-zone">Zone</label>
              <select id="inv-zone" class="form-select" v-model="form.zoneId" :disabled="!form.entrepotId">
                <option :value="null">Toutes les zones</option>
                <option v-for="z in zonesFiltrees" :key="z.id" :value="z.id">{{ z.nom }}</option>
              </select>
            </div>
          </div>
          <div class="form-group">
            <label class="form-label" for="inv-type">Type</label>
            <select id="inv-type" class="form-select" v-model="form.type">
              <option value="COMPLET">Complet</option>
              <option value="PARTIEL">Partiel</option>
            </select>
          </div>
          <div class="form-group">
            <label class="form-label" for="inv-commentaire">Commentaire</label>
            <textarea id="inv-commentaire" class="form-input" v-model="form.commentaire" rows="3" placeholder="Observations, contexte"></textarea>
          </div>
          <div class="form-error" v-if="erreur">{{ erreur }}</div>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-outline" @click="modal = false">Annuler</button>
          <button type="submit" class="btn btn-primary" :disabled="envoi">Créer l'inventaire</button>
        </div>
      </form>
    </div>

    <!-- Comptage. Un clic à côté ne ferme pas la fenêtre : il ferait perdre les quantités saisies -->
    <div class="modal-overlay" v-if="saisie">
      <div class="modal fenetre-comptage">
        <div class="modal-header">
          <h3 class="modal-title">{{ modifiable ? 'Comptage' : 'Détail' }} de {{ saisie.reference }}</h3>
          <button class="modal-close" aria-label="Fermer" @click="saisie = null"><Icone nom="fermer" /></button>
        </div>
        <div class="comptage liste-modale">
          <EtatListe v-if="!lignes.length" icone="carton" titre="Aucun produit à compter" texte="Il n'y avait pas de stock ici à la création de l'inventaire." />
          <table v-else class="tableau-liste">
            <thead>
              <tr><th>Produit</th><th class="droite">Attendu</th><th class="droite">Compté</th><th class="droite">Écart</th><th>Note</th></tr>
            </thead>
            <tbody>
              <tr v-for="l in lignes" :key="l.id">
                <td class="principal">
                  <div>
                    <span class="fort">{{ l.produitNom }}</span>
                    <span class="discret" :title="l.emplacementCodeComplet">{{ [l.produitReference, l.emplacementCodeComplet?.split('/').pop()].filter(Boolean).join(' · ') }}</span>
                  </div>
                </td>
                <td class="droite" data-titre="Attendu">{{ nombre(l.quantiteSysteme) }}</td>
                <td class="droite" data-titre="Compté">
                  <input v-if="modifiable" class="form-input compte" type="number" inputmode="numeric" min="0" :aria-label="`Quantité comptée pour ${l.produitNom}`" v-model.number="l.quantitePhysique" />
                  <span v-else>{{ nombre(l.quantitePhysique) }}</span>
                </td>
                <td class="droite" data-titre="Écart"><span class="ecart" :class="{ plus: ecart(l) > 0, moins: ecart(l) < 0 }">{{ texteEcart(l) }}</span></td>
                <td data-titre="Note">
                  <input v-if="modifiable" class="form-input" type="text" :aria-label="`Note pour ${l.produitNom}`" v-model="l.commentaire" placeholder="Ex : carton abîmé" />
                  <span v-else>{{ l.commentaire || '—' }}</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div class="modal-footer pied-comptage">
          <span>{{ pluriel(lignes.filter(l => ecart(l)).length, 'écart') }} sur {{ pluriel(lignes.length, 'ligne') }}</span>
          <div class="form-error" v-if="erreur">{{ erreur }}</div>
          <button class="btn btn-outline" @click="saisie = null">{{ modifiable ? 'Annuler' : 'Fermer' }}</button>
          <button v-if="modifiable && lignes.length" class="btn btn-primary" :disabled="envoi" @click="enregistrer">Enregistrer</button>
        </div>
      </div>
    </div>

    <ConfirmModal
      v-if="action"
      :titre="action.titre"
      :message="action.message"
      :type="action.type"
      :label-confirmer="action.bouton"
      @confirmer="executer"
      @annuler="action = null"
    />
  </div>
</template>

<script>
import { inventaireApi, entrepotApi, zoneApi } from '../services/api.js'
import { authStore } from '../services/authStore.js'
import ConfirmModal from '../components/ConfirmModal.vue'
import EtatListe from '../components/EtatListe.vue'
import Icone from '../components/Icone.vue'
import ResumeCartes from '../components/ResumeCartes.vue'
import ToastErreur from '../components/ToastErreur.vue'

const STATUTS = {
  EN_COURS: { nom: 'En cours', ton: 'orange' },
  CLOTURE:  { nom: 'Clôturé',  ton: 'vert' },
  ANNULE:   { nom: 'Annulé',   ton: null }
}

export default {
  name: 'InventairesPage',
  components: { ConfirmModal, EtatListe, Icone, ResumeCartes, ToastErreur },
  data() {
    return {
      liste: [], entrepots: [], zones: [],
      chargement: true, erreurListe: false, recherche: '', filtre: 'tous', toast: '', reussite: '',
      modal: false, erreur: '', envoi: false, form: {},
      saisie: null, lignes: [], action: null
    }
  },
  computed: {
    peutEcrire() { return authStore.aUnRole('ADMIN', 'GESTIONNAIRE') },
    modifiable() { return this.peutEcrire && this.saisie?.statut === 'EN_COURS' },
    cartes() {
      const nb = cle => this.liste.filter(i => this.correspond(i, cle)).length
      return [
        { cle: 'tous',     libelle: 'Tous les inventaires', valeur: this.liste.length, icone: 'controle',  ton: 'bleu' },
        { cle: 'EN_COURS', libelle: 'En cours',             valeur: nb('EN_COURS'),    icone: 'brouillon', ton: 'orange' },
        { cle: 'CLOTURE',  libelle: 'Clôturés',             valeur: nb('CLOTURE'),     icone: 'valider',   ton: 'vert' },
        { cle: 'ecarts',   libelle: 'Avec écarts',          valeur: nb('ecarts'),      icone: 'attention', ton: 'rouge' }
      ]
    },
    listeFiltree() {
      const q = this.recherche.trim().toLowerCase()
      return this.liste.filter(i =>
        this.correspond(i, this.filtre) &&
        (!q || [i.reference, i.entrepotNom, i.zoneNom, i.responsableNom].some(v => v?.toLowerCase().includes(q)))
      )
    },
    zonesFiltrees() { return this.zones.filter(z => z.entrepotId === this.form.entrepotId) }
  },
  created() { this.STATUTS = STATUTS },
  async mounted() { await Promise.all([this.charger(), this.chargerDonnees()]) },
  methods: {
    nombre(v) { return (v || 0).toLocaleString('fr-FR') },
    pluriel(n, mot) { return `${this.nombre(n)} ${mot}${n > 1 ? 's' : ''}` },
    nbEcarts(inv) { return inv.nbEcartsPositifs + inv.nbEcartsNegatifs },
    correspond(inv, filtre) {
      return filtre === 'tous' || (filtre === 'ecarts' ? this.nbEcarts(inv) > 0 : inv.statut === filtre)
    },
    // Un champ vide n'est pas un comptage : pas d'écart tant que rien n'est saisi
    ecart(l) { return l.quantitePhysique === '' ? 0 : l.quantitePhysique - l.quantiteSysteme },
    texteEcart(l) {
      const e = this.ecart(l)
      return (e > 0 ? '+' : '') + this.nombre(e)
    },
    effacerFiltres() {
      this.recherche = ''
      this.filtre = 'tous'
    },
    async charger() {
      this.chargement = true
      this.erreurListe = false
      try { this.liste = (await inventaireApi.findAll()).data }
      catch { this.erreurListe = true }
      finally { this.chargement = false }
    },
    async chargerDonnees() {
      try {
        const [e, z] = await Promise.all([entrepotApi.findAll(), zoneApi.findAll()])
        this.entrepots = e.data
        this.zones = z.data
      } catch { this.toast = 'Les entrepôts n\'ont pas pu être chargés. Actualisez la page.' }
    },
    ouvrirCreation() {
      this.erreur = ''
      this.form = { type: 'COMPLET', entrepotId: null, zoneId: null, commentaire: '' }
      this.modal = true
    },
    async creer() {
      if (!this.form.entrepotId) { this.erreur = 'Choisissez un entrepôt.'; return }
      this.erreur = ''
      this.envoi = true
      try {
        const { data } = await inventaireApi.creer(this.form)
        this.modal = false
        this.reussite = `${data.reference} est créé. Vous pouvez commencer à compter.`
        await this.charger()
      } catch (e) {
        this.erreur = e.response?.data?.message || "Impossible de créer l'inventaire."
      } finally { this.envoi = false }
    },
    async ouvrirSaisie(inv) {
      this.erreur = ''
      try {
        const { data } = await inventaireApi.findById(inv.id)
        this.lignes = data.lignes.map(l => ({ ...l, quantitePhysique: l.quantitePhysique ?? l.quantiteSysteme }))
        this.saisie = data
      } catch (e) {
        this.toast = e.response?.data?.message || "Impossible d'ouvrir cet inventaire."
      }
    },
    async enregistrer() {
      const invalide = this.lignes.find(l => !Number.isInteger(l.quantitePhysique) || l.quantitePhysique < 0)
      if (invalide) { this.erreur = `Indiquez la quantité comptée pour ${invalide.produitNom} (0 s'il n'y en a plus).`; return }
      this.erreur = ''
      this.envoi = true
      try {
        await inventaireApi.mettreAJourLignes(this.saisie.id, this.lignes)
        this.reussite = `Comptage de ${this.saisie.reference} enregistré. Clôturez-le pour corriger le stock.`
        this.saisie = null
        await this.charger()
      } catch (e) {
        this.erreur = e.response?.data?.message || "Impossible d'enregistrer le comptage."
      } finally { this.envoi = false }
    },
    demander(inv, nom) {
      const n = this.nbEcarts(inv)
      this.action = {
        cloturer: {
          titre: `Clôturer ${inv.reference} ?`, type: 'info', bouton: 'Clôturer',
          message: (n
            ? `Le stock de ${inv.entrepotNom} sera corrigé selon ${n > 1 ? `les ${n} écarts constatés` : "l'écart constaté"}.`
            : 'Aucun écart enregistré : le stock ne changera pas.') + ' Un inventaire clôturé ne peut plus être modifié.',
          reussite: `${inv.reference} est clôturé${n ? ', le stock est corrigé' : ''}.`
        },
        annuler: {
          titre: `Annuler ${inv.reference} ?`, type: 'danger', bouton: 'Oui, annuler',
          message: 'Le stock ne change pas, mais ce comptage ne pourra plus être repris.',
          reussite: `${inv.reference} est annulé.`
        }
      }[nom]
      this.action.lancer = () => inventaireApi[nom](inv.id)
    },
    async executer() {
      const { lancer, reussite } = this.action
      this.action = null
      this.toast = ''
      try {
        await lancer()
        this.reussite = reussite
        await this.charger()
      } catch (e) {
        this.toast = e.response?.data?.message || "L'opération a échoué."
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
.fenetre-comptage { max-width: 940px; display: flex; flex-direction: column; overflow: hidden; }
.comptage { margin-top: 18px; overflow-y: auto; }
.compte { width: 110px; text-align: right; }
.ecart { font-weight: 600; }
.ecart.plus { color: #15703a; }
.ecart.moins { color: #b91c1c; }
.pied-comptage { flex-wrap: wrap; align-items: center; }
.pied-comptage > span { margin-right: auto; font-size: .9rem; color: var(--gray-500); }
.pied-comptage .form-error { order: -1; flex-basis: 100%; margin: 0; }
@media (max-width: 767px) { .pied-comptage > span { flex-basis: 100%; } }
</style>
