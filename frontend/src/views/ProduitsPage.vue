<template>
  <div>
    <header class="entete-page">
      <div>
        <h1 class="page-title">Produits</h1>
        <p class="page-subtitle">Les articles que vous stockez, avec leurs prix et leur marge.</p>
      </div>
      <button v-if="peutEcrire" class="btn btn-primary" @click="ouvrirModal()"><Icone nom="plus" :taille="16" /> Nouveau produit</button>
    </header>

    <ResumeCartes v-if="liste.length" v-model="filtre" :cartes="cartes" />

    <section class="card liste">
      <div v-if="liste.length" class="liste-outils">
        <label class="champ-recherche">
          <Icone nom="recherche" :taille="17" />
          <input v-model="recherche" type="search" aria-label="Rechercher" placeholder="Nom, référence ou code-barres" />
        </label>
        <select v-model="categorie" aria-label="Catégorie">
          <option value="">Toutes les catégories</option>
          <option v-for="n in nomsCategories" :key="n" :value="n">{{ n }}</option>
        </select>
        <span class="liste-compte">{{ listeFiltree.length }} sur {{ liste.length }}</span>
      </div>

      <div v-if="listeFiltree.length" class="table-wrap">
        <table class="tableau-liste">
          <thead>
            <tr>
              <th>Produit</th><th>Catégorie</th><th class="droite">Prix d'achat</th><th class="droite">Prix de vente</th>
              <th class="droite">Marge</th><th v-if="peutEcrire || peutSupprimer"></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="p in listeFiltree" :key="p.id">
              <td class="principal">
                <div class="identite">
                  <span class="identite-icone"><Icone nom="carton" :taille="20" /></span>
                  <div>
                    <span class="fort">{{ p.nom }}</span>
                    <span class="discret">{{ p.reference }}<template v-if="p.description"> · {{ p.description }}</template></span>
                  </div>
                </div>
              </td>
              <td data-titre="Catégorie">
                <span v-if="p.categorieNom" class="etiquette">{{ p.categorieNom }}</span>
                <span v-else class="discret">Sans catégorie</span>
              </td>
              <td class="droite" data-titre="Prix d'achat">{{ prix(p.prixAchat) }}</td>
              <td class="droite fort" data-titre="Prix de vente">{{ prix(p.prixVente) }}</td>
              <td class="droite" data-titre="Marge">
                <span v-if="marge(p) !== null" class="etiquette" :class="marge(p) >= 20 ? 'vert' : marge(p) >= 10 ? 'orange' : 'rouge'">{{ marge(p) }} %</span>
                <span v-else>—</span>
              </td>
              <td v-if="peutEcrire || peutSupprimer" class="commandes">
                <div class="actions-ligne">
                  <button class="bouton-icone" title="QR code" :aria-label="`QR code de ${p.nom}`" @click="ouvrirQr(p)"><Icone nom="qr" /></button>
                  <button v-if="peutEcrire" class="bouton-icone" title="Modifier" :aria-label="`Modifier ${p.nom}`" @click="ouvrirModal(p)"><Icone nom="modifier" /></button>
                  <button v-if="peutSupprimer" class="bouton-icone danger" title="Supprimer" :aria-label="`Supprimer ${p.nom}`" @click="demanderSuppression(p)"><Icone nom="supprimer" /></button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <EtatListe v-else :chargement="chargement" :erreur="erreurListe" :filtree="liste.length > 0" icone="carton"
                 titre="Aucun produit pour l'instant" texte="Ajoutez votre premier produit pour commencer à suivre son stock."
                 @reessayer="charger" @effacer="effacerFiltres">
        <button v-if="peutEcrire" class="btn btn-primary" @click="ouvrirModal()">Nouveau produit</button>
      </EtatListe>
    </section>

    <!-- Modal formulaire -->
    <div class="modal-overlay" v-if="modal" @click.self="modal = false">
      <div class="modal">
        <div class="modal-header">
          <h3 class="modal-title">{{ form.id ? 'Modifier le produit' : 'Nouveau produit' }}</h3>
          <button class="modal-close" @click="modal = false">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none">
              <path d="M6 6l12 12M18 6L6 18" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>
            </svg>
          </button>
        </div>
        <div class="modal-body">
          <div class="form-row">
            <div class="form-group">
              <label class="form-label">Référence *</label>
              <input class="form-input" v-model="form.reference" placeholder="PRD-001" />
            </div>
            <div class="form-group">
              <label class="form-label">Code-barres</label>
              <input class="form-input" v-model="form.codeBarre" placeholder="1234567890123" />
            </div>
          </div>
          <div class="form-group">
            <label class="form-label">Nom *</label>
            <input class="form-input" v-model="form.nom" placeholder="Laptop Dell XPS" />
          </div>
          <div class="form-row">
            <div class="form-group">
              <label class="form-label">Catégorie</label>
              <select class="form-select" v-model.number="form.categorieId">
                <option :value="null">— Sans catégorie —</option>
                <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.nom }}</option>
              </select>
            </div>
            <div class="form-group">
              <label class="form-label">Description</label>
              <input class="form-input" v-model="form.description" placeholder="Description courte" />
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label class="form-label">Prix d'achat (€)</label>
              <input class="form-input" type="number" step="0.01" min="0" v-model.number="form.prixAchat" />
            </div>
            <div class="form-group">
              <label class="form-label">Prix de vente (€)</label>
              <input class="form-input" type="number" step="0.01" min="0" v-model.number="form.prixVente" />
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label class="form-label">Poids (kg)</label>
              <input class="form-input" type="number" step="0.01" min="0" v-model.number="form.poids" />
            </div>
            <div class="form-group">
              <label class="form-label">Volume (m³)</label>
              <input class="form-input" type="number" step="0.0001" min="0" v-model.number="form.volume" />
            </div>
          </div>
          <div class="form-group">
            <label class="form-label">
              Stock minimum
              <span style="font-weight:400;color:var(--gray-400);font-size:.78rem;margin-left:4px;">
                — une alerte se déclenche quand le stock passe en dessous
              </span>
            </label>
            <input class="form-input" type="number" min="0" v-model.number="form.stockMinDefaut"
              placeholder="0 = pas d'alerte" style="max-width:180px;" />
          </div>
          <div class="form-error" v-if="erreur">{{ erreur }}</div>
        </div>
        <div class="modal-footer">
          <button class="btn btn-outline" @click="modal = false">Annuler</button>
          <button class="btn btn-primary" @click="sauvegarder">Sauvegarder</button>
        </div>
      </div>
    </div>

    <ConfirmModal
      v-if="confirm.visible"
      titre="Supprimer le produit"
      :message="`Voulez-vous supprimer « ${confirm.cible?.nom} » (réf. ${confirm.cible?.reference}) ? Cette action est irréversible.`"
      type="danger"
      label-confirmer="Supprimer"
      @confirmer="confirmerSuppression"
      @annuler="confirm.visible = false"
    />

    <!-- Modal QR Code -->
    <div class="modal-overlay" v-if="modalQr" @click.self="modalQr = false">
      <div class="modal" style="max-width:380px;">
        <div class="modal-header">
          <h3 class="modal-title">QR Code — {{ produitQr?.nom }}</h3>
          <button class="modal-close" @click="modalQr = false">✕</button>
        </div>
        <div class="modal-body" style="text-align:center;">
          <p v-if="erreurQr" class="form-error">{{ erreurQr }}</p>
          <img v-else-if="urlQr" :src="urlQr" :alt="`QR code de ${produitQr.nom}`"
            style="width:240px;height:240px;border:1px solid var(--gray-200);border-radius:8px;" />
          <p style="margin-top:10px;font-size:.84rem;color:var(--gray-600);">
            <code style="background:var(--gray-100);padding:2px 6px;border-radius:4px;">{{ produitQr?.reference }}</code>
          </p>
          <p style="font-size:.78rem;color:var(--gray-400);margin-top:6px;">
            Scannez avec l'appareil photo ou l'onglet Scanner
          </p>
        </div>
        <div class="modal-footer">
          <button class="btn btn-outline" @click="modalQr = false">Fermer</button>
          <button class="btn btn-primary" :disabled="!urlQr" @click="imprimerQrProduit">Imprimer</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { produitApi, categoryApi, qrApi } from '../services/api.js'
import { imprimerQr } from '../services/impression.js'
import { authStore } from '../services/authStore.js'
import ConfirmModal from '../components/ConfirmModal.vue'
import EtatListe from '../components/EtatListe.vue'
import Icone from '../components/Icone.vue'
import ResumeCartes from '../components/ResumeCartes.vue'

export default {
  name: 'ProduitsPage',
  components: { ConfirmModal, EtatListe, Icone, ResumeCartes },
  data() {
    return {
      liste: [], categories: [], chargement: true, modal: false, erreur: '', recherche: '',
      filtre: 'tous', categorie: '', erreurListe: false,
      confirm: { visible: false, cible: null },
      form: { id: null, reference: '', codeBarre: '', nom: '', categorieId: null, description: '', prixAchat: null, prixVente: null, poids: null, volume: null, stockMinDefaut: 0 },
      // QR Code
      modalQr: false,
      produitQr: null,
      urlQr: null,
      erreurQr: ''
    }
  },
  computed: {
    peutEcrire()    { return authStore.aUnRole('ADMIN', 'GESTIONNAIRE') },
    peutSupprimer() { return authStore.aRole('ADMIN') },
    // Chaque carte du haut est aussi un filtre
    filtres() {
      return {
        tous:   () => true,
        marge:  p => this.marge(p) !== null && this.marge(p) < 10,
        prix:   p => !p.prixAchat || !p.prixVente,
        classe: p => !p.categorieNom
      }
    },
    cartes() {
      const nb = cle => this.liste.filter(this.filtres[cle]).length
      return [
        { cle: 'tous',   libelle: 'Produits au catalogue', valeur: nb('tous'),   icone: 'carton',    ton: 'bleu' },
        { cle: 'marge',  libelle: 'Marge sous 10 %',       valeur: nb('marge'),  icone: 'baisse',    ton: 'rouge' },
        { cle: 'prix',   libelle: 'Prix à compléter',      valeur: nb('prix'),   icone: 'prix',      ton: 'orange' },
        { cle: 'classe', libelle: 'Sans catégorie',        valeur: nb('classe'), icone: 'etiquette', ton: 'orange' }
      ]
    },
    nomsCategories() {
      return [...new Set(this.liste.map(p => p.categorieNom).filter(Boolean))].sort((a, b) => a.localeCompare(b))
    },
    listeFiltree() {
      const q = this.recherche.trim().toLowerCase()
      return this.liste.filter(p =>
        this.filtres[this.filtre](p) &&
        (!this.categorie || p.categorieNom === this.categorie) &&
        (!q || [p.nom, p.reference, p.codeBarre, p.categorieNom].some(v => v?.toLowerCase().includes(q)))
      )
    }
  },
  async mounted() {
    await Promise.all([this.charger(), this.chargerCategories()])
  },
  beforeUnmount() { this.libererQr() },
  methods: {
    // Le QR passe par axios : une balise <img> n'enverrait pas le token JWT
    async ouvrirQr(p) {
      this.libererQr()
      this.erreurQr = ''
      this.produitQr = p
      this.modalQr = true
      try {
        const res = await qrApi.getProduitPng(p.id)
        if (this.produitQr === p) this.urlQr = URL.createObjectURL(res.data)
      } catch {
        this.erreurQr = 'Impossible de générer le QR code.'
      }
    },
    libererQr() {
      if (this.urlQr) URL.revokeObjectURL(this.urlQr)
      this.urlQr = null
    },
    imprimerQrProduit() {
      const ouvert = imprimerQr({ url: this.urlQr, titre: this.produitQr.nom, detail: this.produitQr.reference })
      if (!ouvert) this.erreurQr = "Le navigateur a bloqué la fenêtre d'impression."
    },
    marge(p) {
      return p.prixAchat && p.prixVente ? Math.round(((p.prixVente - p.prixAchat) / p.prixVente) * 100) : null
    },
    prix(v) { return v != null ? v.toLocaleString('fr-FR', { style: 'currency', currency: 'EUR' }) : '—' },
    effacerFiltres() {
      this.recherche = ''
      this.filtre = 'tous'
      this.categorie = ''
    },
    async charger() {
      this.chargement = true
      this.erreurListe = false
      try { this.liste = (await produitApi.findAll()).data }
      catch { this.erreurListe = true }
      finally { this.chargement = false }
    },
    async chargerCategories() {
      const r = await categoryApi.findAll()
      this.categories = r.data.filter(c => c.actif)
    },
    ouvrirModal(p = null) {
      this.erreur = ''
      this.form = p
        ? { id: p.id, reference: p.reference, codeBarre: p.codeBarre, nom: p.nom, categorieId: p.categorieId || null, description: p.description, prixAchat: p.prixAchat, prixVente: p.prixVente, poids: p.poids, volume: p.volume, stockMinDefaut: p.stockMinDefaut || 0 }
        : { id: null, reference: '', codeBarre: '', nom: '', categorieId: null, description: '', prixAchat: null, prixVente: null, poids: null, volume: null, stockMinDefaut: 0 }
      this.modal = true
    },
    async sauvegarder() {
      this.erreur = ''
      try {
        if (this.form.id) await produitApi.modifier(this.form.id, this.form)
        else await produitApi.creer(this.form)
        this.modal = false
        this.charger()
      } catch (e) {
        this.erreur = e.response?.data?.message || 'Erreur lors de la sauvegarde.'
      }
    },
    demanderSuppression(p) { this.confirm = { visible: true, cible: p } },
    async confirmerSuppression() {
      await produitApi.supprimer(this.confirm.cible.id)
      this.confirm = { visible: false, cible: null }
      this.charger()
    }
  }
}
</script>
