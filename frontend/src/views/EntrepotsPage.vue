<template>
  <div>
    <header class="entete-page">
      <div>
        <h1 class="page-title">Entrepôts</h1>
        <p class="page-subtitle">Vos lieux de stockage et la place qu'il y reste.</p>
      </div>
      <button v-if="peutEcrire" class="btn btn-primary" @click="ouvrirModal()"><Icone nom="plus" :taille="16" /> Nouvel entrepôt</button>
    </header>

    <ToastErreur :message="toast" @fermer="toast = ''" />

    <ResumeCartes v-if="liste.length" v-model="filtre" :cartes="cartes" />

    <section class="card liste">
      <div v-if="liste.length" class="liste-outils">
        <label class="champ-recherche">
          <Icone nom="recherche" :taille="17" />
          <input v-model="recherche" type="search" aria-label="Rechercher" placeholder="Nom, adresse, responsable…" />
        </label>
        <span class="liste-compte">{{ listeFiltree.length }} sur {{ liste.length }}</span>
      </div>

      <div v-if="listeFiltree.length" class="table-wrap">
        <table class="tableau-liste">
          <thead>
            <tr><th>Entrepôt</th><th>Responsable</th><th>Occupation</th><th v-if="peutEcrire"></th></tr>
          </thead>
          <tbody>
            <tr v-for="e in listeFiltree" :key="e.id">
              <td class="principal">
                <div class="identite">
                  <span class="identite-icone"><Icone nom="entrepot" :taille="20" /></span>
                  <div>
                    <span class="fort">{{ e.nom }}</span>
                    <span class="discret">{{ e.adresse }}</span>
                  </div>
                </div>
              </td>
              <td data-titre="Responsable">{{ e.responsable || '—' }}</td>
              <td data-titre="Occupation">
                <div v-if="e.capaciteTotale" class="occupation">
                  <strong>{{ e.tauxOccupation }} %</strong>
                  <span class="discret">{{ nombre(e.capaciteUtilisee) }} sur {{ nombre(e.capaciteTotale) }}</span>
                  <div class="progress-bar"><div class="progress-fill" :class="niveau(e)" :style="{ width: Math.min(e.tauxOccupation, 100) + '%' }"></div></div>
                </div>
                <span v-else class="discret">Capacité non renseignée</span>
              </td>
              <td v-if="peutEcrire" class="commandes">
                <div class="actions-ligne">
                  <button class="bouton-icone" title="Modifier" :aria-label="`Modifier ${e.nom}`" @click="ouvrirModal(e)"><Icone nom="modifier" /></button>
                  <button class="bouton-icone danger" title="Désactiver" :aria-label="`Désactiver ${e.nom}`" @click="aDesactiver = e"><Icone nom="desactiver" /></button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <EtatListe v-else :chargement="chargement" :erreur="erreurListe" :filtree="liste.length > 0" icone="entrepot"
                 titre="Aucun entrepôt" texte="Créez votre premier entrepôt pour commencer à y ranger des produits."
                 @reessayer="charger" @effacer="effacerFiltres">
        <button v-if="peutEcrire" class="btn btn-primary" @click="ouvrirModal()">Nouvel entrepôt</button>
      </EtatListe>
    </section>

    <div class="modal-overlay" v-if="modal" @click.self="modal = false">
      <form class="modal" @submit.prevent="sauvegarder" novalidate>
        <div class="modal-header">
          <h3 class="modal-title">{{ form.id ? "Modifier l'entrepôt" : 'Nouvel entrepôt' }}</h3>
          <button type="button" class="modal-close" aria-label="Fermer" @click="modal = false"><Icone nom="fermer" /></button>
        </div>
        <div class="modal-body">
          <div class="form-group">
            <label class="form-label" for="ent-nom">Nom *</label>
            <input id="ent-nom" class="form-input" v-model="form.nom" placeholder="Ex : ENT-Paris" />
          </div>
          <div class="form-group">
            <label class="form-label" for="ent-adresse">Adresse *</label>
            <input id="ent-adresse" class="form-input" v-model="form.adresse" placeholder="12 rue de la Logistique, Paris" />
          </div>
          <div class="form-row">
            <div class="form-group">
              <label class="form-label" for="ent-responsable">Responsable</label>
              <input id="ent-responsable" class="form-input" v-model="form.responsable" placeholder="Jean Dupont" />
            </div>
            <div class="form-group">
              <label class="form-label" for="ent-capacite">Capacité totale</label>
              <input id="ent-capacite" class="form-input" type="number" inputmode="numeric" min="0" v-model.number="form.capaciteTotale" />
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
      message="L'entrepôt disparaîtra des listes. Son historique est conservé."
      type="warning"
      label-confirmer="Désactiver"
      @confirmer="desactiver"
      @annuler="aDesactiver = null"
    />
  </div>
</template>

<script>
import { entrepotApi } from '../services/api.js'
import { authStore } from '../services/authStore.js'
import ConfirmModal from '../components/ConfirmModal.vue'
import EtatListe from '../components/EtatListe.vue'
import Icone from '../components/Icone.vue'
import ResumeCartes from '../components/ResumeCartes.vue'
import ToastErreur from '../components/ToastErreur.vue'

export default {
  name: 'EntrepotsPage',
  components: { ConfirmModal, EtatListe, Icone, ResumeCartes, ToastErreur },
  data() {
    return {
      liste: [], chargement: true, erreurListe: false, recherche: '', filtre: 'tous', toast: '',
      modal: false, erreur: '', envoi: false, aDesactiver: null,
      form: {}
    }
  },
  computed: {
    // Le serveur réserve la création, la modification et la désactivation à l'administrateur
    peutEcrire() { return authStore.aRole('ADMIN') },
    cartes() {
      return [
        { cle: 'tous',     libelle: 'Entrepôts',            valeur: this.liste.length,                      icone: 'entrepot',  ton: 'bleu' },
        { cle: 'pleins',   libelle: 'Presque pleins',       valeur: this.liste.filter(this.estPlein).length, icone: 'attention', ton: 'rouge' },
        { cle: 'capacite', libelle: 'Capacité à compléter', valeur: this.liste.filter(e => !e.capaciteTotale).length, icone: 'reglages', ton: 'orange' }
      ]
    },
    listeFiltree() {
      const q = this.recherche.trim().toLowerCase()
      return this.liste.filter(e =>
        (this.filtre === 'tous' || (this.filtre === 'pleins' ? this.estPlein(e) : !e.capaciteTotale)) &&
        (!q || [e.nom, e.adresse, e.responsable].some(v => v?.toLowerCase().includes(q)))
      )
    }
  },
  mounted() { this.charger() },
  methods: {
    nombre(v) { return (v || 0).toLocaleString('fr-FR') },
    estPlein(e) { return !!e.capaciteTotale && e.tauxOccupation >= 80 },
    niveau(e) { return this.estPlein(e) ? 'progress-high' : e.tauxOccupation >= 50 ? 'progress-mid' : 'progress-low' },
    effacerFiltres() {
      this.recherche = ''
      this.filtre = 'tous'
    },
    async charger() {
      this.chargement = true
      this.erreurListe = false
      try { this.liste = (await entrepotApi.findAll()).data }
      catch { this.erreurListe = true }
      finally { this.chargement = false }
    },
    ouvrirModal(e = null) {
      this.erreur = ''
      this.form = e ? { ...e } : { id: null, nom: '', adresse: '', responsable: '', capaciteTotale: null, actif: true }
      this.modal = true
    },
    async sauvegarder() {
      if (!this.form.nom?.trim())     { this.erreur = 'Le nom est obligatoire.'; return }
      if (!this.form.adresse?.trim()) { this.erreur = "L'adresse est obligatoire."; return }
      this.erreur = ''
      this.envoi = true
      const dto = { ...this.form, capaciteTotale: this.form.capaciteTotale || 0 }
      try {
        if (dto.id) await entrepotApi.modifier(dto.id, dto)
        else await entrepotApi.creer(dto)
        this.modal = false
        await this.charger()
      } catch (e) {
        const data = e.response?.data
        this.erreur = data?.erreurs ? Object.values(data.erreurs).join(' ') : data?.message || "Impossible d'enregistrer l'entrepôt."
      } finally { this.envoi = false }
    },
    async desactiver() {
      const entrepot = this.aDesactiver
      this.aDesactiver = null
      try {
        await entrepotApi.desactiver(entrepot.id)
        await this.charger()
      } catch (e) {
        this.toast = e.response?.data?.message || "Impossible de désactiver l'entrepôt."
      }
    }
  }
}
</script>

<style scoped>
.occupation { width: 210px; display: grid; grid-template-columns: auto 1fr; align-items: baseline; gap: 6px 10px; text-align: left; }
.occupation strong { color: var(--gray-900); }
.occupation .discret { margin: 0; text-align: right; }
.occupation .progress-bar { grid-column: 1 / -1; height: 7px; }
</style>
