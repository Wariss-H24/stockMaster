<template>
  <div>
    <header class="entete-page">
      <div>
        <h1 class="page-title">Fournisseurs</h1>
        <p class="page-subtitle">Ceux qui vous livrent, comment les joindre et ce qu'ils ont livré.</p>
      </div>
      <button v-if="peutEcrire" class="btn btn-primary" @click="ouvrirModal()"><Icone nom="plus" :taille="16" /> Nouveau fournisseur</button>
    </header>

    <ToastErreur :message="toast" @fermer="toast = ''" />

    <ResumeCartes v-if="liste.length" v-model="filtre" :cartes="cartes" />

    <section class="card liste">
      <div v-if="liste.length" class="liste-outils">
        <label class="champ-recherche">
          <Icone nom="recherche" :taille="17" />
          <input v-model="recherche" type="search" aria-label="Rechercher" placeholder="Nom, contact, téléphone, e-mail…" />
        </label>
        <span class="liste-compte">{{ listeFiltree.length }} sur {{ liste.length }}</span>
      </div>

      <div v-if="listeFiltree.length" class="table-wrap">
        <table class="tableau-liste">
          <thead>
            <tr><th>Fournisseur</th><th>Téléphone</th><th>E-mail</th><th></th></tr>
          </thead>
          <tbody>
            <tr v-for="f in listeFiltree" :key="f.id">
              <td class="principal">
                <div class="identite">
                  <span class="identite-icone"><Icone nom="camion" :taille="20" /></span>
                  <div>
                    <span class="fort">{{ f.nom }}</span>
                    <span v-if="f.contactPrincipal" class="discret">{{ f.contactPrincipal }}</span>
                  </div>
                </div>
              </td>
              <td data-titre="Téléphone"><a v-if="f.telephone" class="lien" :href="'tel:' + f.telephone.replace(/[^+\d]/g, '')">{{ f.telephone }}</a><span v-else>—</span></td>
              <td data-titre="E-mail"><a v-if="f.email" class="lien" :href="'mailto:' + f.email">{{ f.email }}</a><span v-else>—</span></td>
              <td class="commandes">
                <div class="actions-ligne">
                  <button class="btn btn-outline" @click="voirLivraisons(f)">Livraisons</button>
                  <template v-if="peutEcrire">
                    <button class="bouton-icone" title="Modifier" :aria-label="`Modifier ${f.nom}`" @click="ouvrirModal(f)"><Icone nom="modifier" /></button>
                    <button class="bouton-icone danger" title="Désactiver" :aria-label="`Désactiver ${f.nom}`" @click="aDesactiver = f"><Icone nom="desactiver" /></button>
                  </template>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <EtatListe v-else :chargement="chargement" :erreur="erreurListe" :filtree="liste.length > 0" icone="camion"
                 titre="Aucun fournisseur" texte="Ajoutez vos fournisseurs pour pouvoir créer des bons de réception."
                 @reessayer="charger" @effacer="effacerFiltres">
        <button v-if="peutEcrire" class="btn btn-primary" @click="ouvrirModal()">Nouveau fournisseur</button>
      </EtatListe>
    </section>

    <div class="modal-overlay" v-if="modal" @click.self="modal = false">
      <form class="modal" @submit.prevent="sauvegarder" novalidate>
        <div class="modal-header">
          <h3 class="modal-title">{{ form.id ? 'Modifier le fournisseur' : 'Nouveau fournisseur' }}</h3>
          <button type="button" class="modal-close" aria-label="Fermer" @click="modal = false"><Icone nom="fermer" /></button>
        </div>
        <div class="modal-body">
          <div class="form-row">
            <div class="form-group">
              <label class="form-label" for="four-nom">Nom *</label>
              <input id="four-nom" class="form-input" v-model="form.nom" placeholder="Ex : Fournitures Pro" />
            </div>
            <div class="form-group">
              <label class="form-label" for="four-contact">Contact principal</label>
              <input id="four-contact" class="form-input" v-model="form.contactPrincipal" placeholder="Marie Durand" />
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label class="form-label" for="four-tel">Téléphone</label>
              <input id="four-tel" class="form-input" type="tel" v-model="form.telephone" placeholder="01 23 45 67 89" />
            </div>
            <div class="form-group">
              <label class="form-label" for="four-email">E-mail</label>
              <input id="four-email" class="form-input" type="email" v-model="form.email" placeholder="contact@fournisseur.fr" />
            </div>
          </div>
          <div class="form-error" v-if="erreur">{{ erreur }}</div>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-outline" @click="modal = false">Annuler</button>
          <button type="submit" class="btn btn-primary" :disabled="envoi">Enregistrer</button>
        </div>
      </form>
    </div>

    <ConfirmModal
      v-if="aDesactiver"
      :titre="`Désactiver ${aDesactiver.nom} ?`"
      message="Le fournisseur disparaîtra des listes. Ses livraisons passées sont conservées."
      type="warning"
      label-confirmer="Désactiver"
      @confirmer="desactiver"
      @annuler="aDesactiver = null"
    />

    <div class="modal-overlay" v-if="livraisonsDe" @click.self="livraisonsDe = null">
      <div class="modal fenetre-livraisons">
        <div class="modal-header">
          <h3 class="modal-title">Livraisons de {{ livraisonsDe.nom }}</h3>
          <button class="modal-close" aria-label="Fermer" @click="livraisonsDe = null"><Icone nom="fermer" /></button>
        </div>
        <EtatListe v-if="!livraisons.length" :chargement="chargementLivraisons" :erreur="erreurLivraisons" icone="reception"
                   titre="Aucune livraison" texte="Les bons de réception de ce fournisseur apparaîtront ici."
                   @reessayer="voirLivraisons(livraisonsDe)" />
        <ul v-else class="livraisons">
          <li v-for="b in livraisons" :key="b.id">
            <div>
              <strong>Bon n° {{ b.id }}</strong>
              <small>{{ b.entrepotNom }}<template v-if="b.zoneNom"> · {{ b.zoneNom }}</template></small>
            </div>
            <div class="livraison-fin">
              <span class="etiquette" :class="b.statut === 'VALIDE' ? 'vert' : 'orange'">{{ b.statut === 'VALIDE' ? 'Validé' : 'Brouillon' }}</span>
              <small>{{ b.lignes?.length || 0 }} {{ b.lignes?.length > 1 ? 'produits' : 'produit' }} · {{ formaterDate(b.date) }}</small>
            </div>
          </li>
        </ul>
        <div class="modal-footer">
          <button class="btn btn-outline" @click="livraisonsDe = null">Fermer</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { fournisseurApi } from '../services/api.js'
import { authStore } from '../services/authStore.js'
import ConfirmModal from '../components/ConfirmModal.vue'
import EtatListe from '../components/EtatListe.vue'
import Icone from '../components/Icone.vue'
import ResumeCartes from '../components/ResumeCartes.vue'
import ToastErreur from '../components/ToastErreur.vue'

export default {
  name: 'FournisseursPage',
  components: { ConfirmModal, EtatListe, Icone, ResumeCartes, ToastErreur },
  data() {
    return {
      liste: [], chargement: true, erreurListe: false, recherche: '', filtre: 'tous', toast: '',
      modal: false, erreur: '', envoi: false, aDesactiver: null, form: {},
      livraisonsDe: null, livraisons: [], chargementLivraisons: false, erreurLivraisons: false
    }
  },
  computed: {
    peutEcrire() { return authStore.aUnRole('ADMIN', 'GESTIONNAIRE') },
    cartes() {
      return [
        { cle: 'tous',      libelle: 'Fournisseurs',       valeur: this.liste.length,                           icone: 'camion',    ton: 'bleu' },
        { cle: 'telephone', libelle: 'Téléphone manquant', valeur: this.liste.filter(f => !f.telephone).length, icone: 'telephone', ton: 'orange' },
        { cle: 'email',     libelle: 'E-mail manquant',    valeur: this.liste.filter(f => !f.email).length,     icone: 'enveloppe', ton: 'orange' }
      ]
    },
    listeFiltree() {
      const q = this.recherche.trim().toLowerCase()
      return this.liste.filter(f =>
        (this.filtre === 'tous' || !f[this.filtre]) &&
        (!q || [f.nom, f.telephone, f.email, f.contactPrincipal].some(v => v?.toLowerCase().includes(q)))
      )
    }
  },
  mounted() { this.charger() },
  methods: {
    effacerFiltres() {
      this.recherche = ''
      this.filtre = 'tous'
    },
    async charger() {
      this.chargement = true
      this.erreurListe = false
      try { this.liste = (await fournisseurApi.findAll()).data }
      catch { this.erreurListe = true }
      finally { this.chargement = false }
    },
    ouvrirModal(f = null) {
      this.erreur = ''
      this.form = f ? { ...f } : { id: null, nom: '', telephone: '', email: '', contactPrincipal: '', actif: true }
      this.modal = true
    },
    async sauvegarder() {
      if (!this.form.nom?.trim()) { this.erreur = 'Le nom est obligatoire.'; return }
      this.erreur = ''
      this.envoi = true
      try {
        if (this.form.id) await fournisseurApi.modifier(this.form.id, this.form)
        else await fournisseurApi.creer(this.form)
        this.modal = false
        await this.charger()
      } catch (e) {
        const data = e.response?.data
        this.erreur = data?.erreurs ? Object.values(data.erreurs).join(' ') : data?.message || "Impossible d'enregistrer le fournisseur."
      } finally { this.envoi = false }
    },
    async desactiver() {
      const fournisseur = this.aDesactiver
      this.aDesactiver = null
      try {
        await fournisseurApi.desactiver(fournisseur.id)
        await this.charger()
      } catch (e) {
        this.toast = e.response?.data?.message || 'Impossible de désactiver le fournisseur.'
      }
    },
    async voirLivraisons(f) {
      this.livraisonsDe = f
      this.livraisons = []
      this.erreurLivraisons = false
      this.chargementLivraisons = true
      try { this.livraisons = (await fournisseurApi.livraisons(f.id)).data }
      catch { this.erreurLivraisons = true }
      finally { this.chargementLivraisons = false }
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
.lien { color: var(--blue-dark); text-decoration: none; }
.lien:hover { text-decoration: underline; }
.fenetre-livraisons { max-width: 600px; }
.livraisons { list-style: none; padding: 14px 24px; }
.livraisons li { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 8px 16px; padding: 14px 0; font-size: .92rem; color: var(--gray-900); }
.livraisons li + li { border-top: 1px solid var(--gray-200); }
.livraisons small { display: block; margin-top: 2px; font-size: .85rem; color: var(--gray-500); }
.livraison-fin { display: flex; flex-wrap: wrap; align-items: center; gap: 6px 12px; }
.livraison-fin small { margin: 0; }
</style>
