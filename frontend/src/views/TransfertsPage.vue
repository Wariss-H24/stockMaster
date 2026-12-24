<template>
  <div>
    <header class="entete-page">
      <div>
        <h1 class="page-title">Transferts</h1>
        <p class="page-subtitle">Les produits qui passent d'un entrepôt à l'autre.</p>
      </div>
      <button class="btn btn-primary" @click="ouvrirModal"><Icone nom="plus" :taille="16" /> Nouveau transfert</button>
    </header>

    <ToastErreur :message="toast" @fermer="toast = ''" />
    <ToastErreur succes :message="reussite" @fermer="reussite = ''" />

    <ResumeCartes v-if="liste.length" v-model="filtre" :cartes="cartes" />

    <section class="card liste">
      <div v-if="liste.length" class="liste-outils">
        <label class="champ-recherche">
          <Icone nom="recherche" :taille="17" />
          <input v-model="recherche" type="search" aria-label="Rechercher" placeholder="Référence, produit, entrepôt…" />
        </label>
        <span class="liste-compte">{{ listeFiltree.length }} sur {{ liste.length }}</span>
      </div>

      <div v-if="listeFiltree.length" class="table-wrap">
        <table class="tableau-liste">
          <thead>
            <tr><th>Produit</th><th>Départ</th><th>Arrivée</th><th class="droite">Quantité</th><th>Date</th><th>Statut</th><th></th></tr>
          </thead>
          <tbody>
            <tr v-for="t in listeFiltree" :key="t.id">
              <td class="principal">
                <div class="identite">
                  <span class="identite-icone"><Icone nom="echange" :taille="20" /></span>
                  <div>
                    <span class="fort">{{ t.produitNom }}</span>
                    <span class="discret">{{ t.reference }}</span>
                  </div>
                </div>
              </td>
              <td data-titre="Départ">
                <div>{{ t.entrepotSourceNom }}<span class="discret" :title="t.emplacementSourceCode">{{ lieu(t.zoneSourceNom, t.emplacementSourceCode) }}</span></div>
              </td>
              <td data-titre="Arrivée">
                <div>{{ t.entrepotDestinationNom }}<span class="discret" :title="t.emplacementDestinationCode">{{ lieu(t.zoneDestinationNom, t.emplacementDestinationCode) }}</span></div>
              </td>
              <td class="droite" data-titre="Quantité">{{ nombre(t.quantite) }}</td>
              <td data-titre="Date"><div>{{ etape(t).date }}<span class="discret">{{ etape(t).nom }}</span></div></td>
              <td data-titre="Statut"><span class="etiquette" :class="STATUTS[t.statut].ton">{{ STATUTS[t.statut].nom }}</span></td>
              <td class="commandes">
                <div class="actions-ligne">
                  <template v-if="t.statut === 'BROUILLON'">
                    <button class="btn btn-primary" @click="demander(t, 'expedier')">Expédier</button>
                    <button class="bouton-icone danger" title="Annuler le transfert" :aria-label="`Annuler le transfert ${t.reference}`" @click="demander(t, 'annuler')"><Icone nom="desactiver" /></button>
                  </template>
                  <button v-else-if="t.statut === 'EXPEDIE'" class="btn btn-primary" @click="demander(t, 'recevoir')">Réceptionner</button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <EtatListe v-else :chargement="chargement" :erreur="erreurListe" :filtree="liste.length > 0" icone="echange"
                 titre="Aucun transfert" texte="Créez un transfert pour déplacer un produit d'un entrepôt à un autre."
                 @reessayer="charger" @effacer="effacerFiltres">
        <button class="btn btn-primary" @click="ouvrirModal">Nouveau transfert</button>
      </EtatListe>
    </section>

    <div class="modal-overlay" v-if="modal" @click.self="modal = false">
      <form class="modal fenetre-transfert" @submit.prevent="creer" novalidate>
        <div class="modal-header">
          <h3 class="modal-title">Nouveau transfert</h3>
          <button type="button" class="modal-close" aria-label="Fermer" @click="modal = false"><Icone nom="fermer" /></button>
        </div>
        <div class="modal-body">
          <div class="form-row">
            <div class="form-group">
              <label class="form-label" for="tr-produit">Produit *</label>
              <select id="tr-produit" class="form-select" v-model="form.produitId">
                <option :value="null">Choisir un produit</option>
                <option v-for="p in produits" :key="p.id" :value="p.id">{{ p.nom }} ({{ p.reference }})</option>
              </select>
            </div>
            <div class="form-group">
              <label class="form-label" for="tr-quantite">Quantité *</label>
              <input id="tr-quantite" class="form-input" type="number" inputmode="numeric" min="1" v-model.number="form.quantite" />
              <p v-if="disponible !== null" class="note-champ" :class="{ rouge: form.quantite > disponible }">{{ nombre(disponible) }} en stock au départ</p>
            </div>
          </div>

          <div class="trajet">
            <fieldset v-for="c in COTES" :key="c.cle">
              <legend>{{ c.nom }}</legend>
              <div class="form-group">
                <label class="form-label" :for="'tr-entrepot-' + c.cle">Entrepôt *</label>
                <select :id="'tr-entrepot-' + c.cle" class="form-select" v-model="form['entrepot' + c.cle + 'Id']"
                        @change="form['zone' + c.cle + 'Id'] = null; form['emplacement' + c.cle + 'Id'] = null">
                  <option :value="null">Choisir un entrepôt</option>
                  <option v-for="e in entrepots" :key="e.id" :value="e.id">{{ e.nom }}</option>
                </select>
              </div>
              <div class="form-group">
                <label class="form-label" :for="'tr-zone-' + c.cle">Zone <span class="facultatif">(facultatif)</span></label>
                <select :id="'tr-zone-' + c.cle" class="form-select" v-model="form['zone' + c.cle + 'Id']"
                        :disabled="!form['entrepot' + c.cle + 'Id']" @change="form['emplacement' + c.cle + 'Id'] = null">
                  <option :value="null">Aucune zone</option>
                  <option v-for="z in zonesDe(c.cle)" :key="z.id" :value="z.id">{{ z.nom }}</option>
                </select>
              </div>
              <div v-if="emplacementsDe(c.cle).length" class="form-group">
                <label class="form-label" :for="'tr-emplacement-' + c.cle">Emplacement <span class="facultatif">(facultatif)</span></label>
                <select :id="'tr-emplacement-' + c.cle" class="form-select" v-model="form['emplacement' + c.cle + 'Id']">
                  <option :value="null">Aucun emplacement</option>
                  <option v-for="e in emplacementsDe(c.cle)" :key="e.id" :value="e.id">{{ e.codeComplet }}</option>
                </select>
              </div>
            </fieldset>
          </div>

          <div class="form-group">
            <label class="form-label" for="tr-commentaire">Commentaire</label>
            <textarea id="tr-commentaire" class="form-input" v-model="form.commentaire" rows="2" placeholder="Notes de transfert"></textarea>
          </div>
          <div class="form-error" v-if="erreur">{{ erreur }}</div>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-outline" @click="modal = false">Annuler</button>
          <button type="submit" class="btn btn-primary" :disabled="envoi">Créer le brouillon</button>
        </div>
      </form>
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
import { transfertApi, entrepotApi, zoneApi, produitApi, emplacementApi, stockApi } from '../services/api.js'
import ConfirmModal from '../components/ConfirmModal.vue'
import EtatListe from '../components/EtatListe.vue'
import Icone from '../components/Icone.vue'
import ResumeCartes from '../components/ResumeCartes.vue'
import ToastErreur from '../components/ToastErreur.vue'

const STATUTS = {
  BROUILLON: { nom: 'À expédier', ton: 'orange' },
  EXPEDIE:   { nom: 'En route',   ton: 'bleu' },
  RECU:      { nom: 'Reçu',       ton: 'vert' },
  ANNULE:    { nom: 'Annulé',     ton: null }
}
// Le formulaire est le même au départ et à l'arrivée ; cle complète le nom des champs (zoneSourceId…)
const COTES = [{ cle: 'Source', nom: 'Départ' }, { cle: 'Destination', nom: 'Arrivée' }]

export default {
  name: 'TransfertsPage',
  components: { ConfirmModal, EtatListe, Icone, ResumeCartes, ToastErreur },
  data() {
    return {
      liste: [], entrepots: [], zones: [], emplacements: [], produits: [], stocks: [],
      chargement: true, erreurListe: false, recherche: '', filtre: 'tous', toast: '', reussite: '',
      modal: false, erreur: '', envoi: false, form: {}, action: null
    }
  },
  computed: {
    cartes() {
      const nb = statut => this.liste.filter(t => t.statut === statut).length
      return [
        { cle: 'tous',      libelle: 'Tous les transferts', valeur: this.liste.length, icone: 'echange',   ton: 'bleu' },
        { cle: 'BROUILLON', libelle: 'À expédier',          valeur: nb('BROUILLON'),   icone: 'brouillon', ton: 'orange' },
        { cle: 'EXPEDIE',   libelle: 'En route',            valeur: nb('EXPEDIE'),     icone: 'camion',    ton: 'bleu' },
        { cle: 'RECU',      libelle: 'Reçus',               valeur: nb('RECU'),        icone: 'valider',   ton: 'vert' }
      ]
    },
    listeFiltree() {
      const q = this.recherche.trim().toLowerCase()
      return this.liste.filter(t =>
        (this.filtre === 'tous' || t.statut === this.filtre) &&
        (!q || [t.reference, t.produitNom, t.entrepotSourceNom, t.entrepotDestinationNom].some(v => v?.toLowerCase().includes(q)))
      )
    },
    // Quantité disponible dans l'entrepôt de départ (null tant que le produit ou l'entrepôt manque)
    disponible() {
      const { produitId, entrepotSourceId } = this.form
      if (!produitId || !entrepotSourceId) return null
      return this.stocks
        .filter(s => s.produitId === produitId && s.entrepotId === entrepotSourceId)
        .reduce((total, s) => total + s.quantiteDisponible, 0)
    }
  },
  created() {
    this.STATUTS = STATUTS
    this.COTES = COTES
  },
  async mounted() { await Promise.all([this.charger(), this.chargerDonnees()]) },
  methods: {
    nombre(v) { return (v || 0).toLocaleString('fr-FR') },
    lieu(zone, code) { return [zone, code?.split('/').pop()].filter(Boolean).join(' · ') },
    zonesDe(cote) { return this.zones.filter(z => z.entrepotId === this.form['entrepot' + cote + 'Id']) },
    emplacementsDe(cote) {
      const zone = this.form['zone' + cote + 'Id']
      return zone ? this.emplacements.filter(e => e.zoneId === zone && e.actif) : []
    },
    // Dernière étape franchie, avec sa date
    etape(t) {
      const [nom, date] = t.dateRecu ? ['Reçu', t.dateRecu] : t.dateExpedi ? ['Expédié', t.dateExpedi] : ['Créé', t.dateCrea]
      const d = new Date(date)
      return { nom, date: !date || isNaN(d) ? '—' : d.toLocaleString('fr-FR', { day: 'numeric', month: 'short', year: 'numeric' }) }
    },
    effacerFiltres() {
      this.recherche = ''
      this.filtre = 'tous'
    },
    async charger() {
      this.chargement = true
      this.erreurListe = false
      try { this.liste = (await transfertApi.findAll()).data }
      catch { this.erreurListe = true }
      finally { this.chargement = false }
    },
    async chargerDonnees() {
      try {
        const [e, z, p, emp, s] = await Promise.all([
          entrepotApi.findAll(), zoneApi.findAll(), produitApi.findAll(), emplacementApi.findAll(), stockApi.findAll()
        ])
        this.entrepots = e.data
        this.zones = z.data
        this.produits = p.data
        this.emplacements = emp.data
        this.stocks = s.data
      } catch { this.toast = 'Les entrepôts et les produits n\'ont pas pu être chargés. Actualisez la page.' }
    },
    ouvrirModal() {
      this.erreur = ''
      this.form = {
        produitId: null, quantite: 1, commentaire: '',
        entrepotSourceId: null, zoneSourceId: null, emplacementSourceId: null,
        entrepotDestinationId: null, zoneDestinationId: null, emplacementDestinationId: null
      }
      this.modal = true
    },
    controler() {
      const f = this.form
      if (!f.produitId) return 'Choisissez un produit.'
      if (!(f.quantite >= 1)) return 'La quantité doit être au moins 1.'
      if (!f.entrepotSourceId) return "Choisissez l'entrepôt de départ."
      if (!f.entrepotDestinationId) return "Choisissez l'entrepôt d'arrivée."
      if (f.entrepotSourceId === f.entrepotDestinationId && f.zoneSourceId === f.zoneDestinationId &&
          f.emplacementSourceId === f.emplacementDestinationId) return "Le départ et l'arrivée doivent être différents."
      return ''
    },
    async creer() {
      this.erreur = this.controler()
      if (this.erreur) return
      this.envoi = true
      try {
        await transfertApi.creer(this.form)
        this.modal = false
        this.reussite = 'Brouillon créé. Le stock changera à l\'expédition.'
        await this.charger()
      } catch (e) {
        this.erreur = e.response?.data?.message || 'Impossible de créer le transfert.'
      } finally { this.envoi = false }
    },
    demander(t, nom) {
      const quoi = `${this.nombre(t.quantite)} × ${t.produitNom}`
      this.action = {
        expedier: {
          titre: `Expédier ${t.reference} ?`, type: 'info', bouton: 'Expédier',
          message: `${quoi} quitteront le stock de ${t.entrepotSourceNom} et seront en route vers ${t.entrepotDestinationNom}. Un transfert expédié ne peut plus être annulé.`,
          reussite: `${t.reference} est en route vers ${t.entrepotDestinationNom}.`
        },
        recevoir: {
          titre: `Réceptionner ${t.reference} ?`, type: 'info', bouton: 'Réceptionner',
          message: `${quoi} seront ajoutés au stock de ${t.entrepotDestinationNom}.`,
          reussite: `${t.reference} est reçu, le stock de ${t.entrepotDestinationNom} est à jour.`
        },
        annuler: {
          titre: `Annuler ${t.reference} ?`, type: 'danger', bouton: 'Oui, annuler',
          message: 'Le stock ne change pas, mais ce transfert ne pourra plus être repris.',
          reussite: `${t.reference} est annulé.`
        }
      }[nom]
      this.action.lancer = () => transfertApi[nom](t.id)
    },
    async executer() {
      const { lancer, reussite } = this.action
      this.action = null
      this.toast = ''
      try {
        await lancer()
        this.reussite = reussite
        await Promise.all([this.charger(), this.chargerDonnees()])
      } catch (e) {
        this.toast = e.response?.data?.message || "L'opération a échoué."
      }
    }
  }
}
</script>

<style scoped>
.fenetre-transfert { max-width: 680px; }
.trajet { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; margin-bottom: 14px; }
.trajet fieldset { min-width: 0; padding: 6px 14px 0; border: 1px solid var(--gray-200); border-radius: var(--radius); }
.trajet legend { padding: 0 6px; margin-left: -6px; font-size: .92rem; font-weight: 700; color: var(--gray-900); }
@media (max-width: 600px) { .trajet { grid-template-columns: minmax(0, 1fr); } }
</style>
