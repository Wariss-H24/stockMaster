<template>
  <div class="auth-layout">

    <!-- Présentation (masquée sur mobile) -->
    <aside class="auth-aside">
      <div class="brand brand-light">
        <svg width="36" height="36" viewBox="0 0 36 36" fill="none" aria-hidden="true">
          <rect width="36" height="36" rx="8" fill="#fff" fill-opacity=".14"/>
          <path d="M8 13h20M8 18h13M8 23h16" stroke="#fff" stroke-width="2.2" stroke-linecap="round"/>
        </svg>
        <span>StockMaster</span>
      </div>

      <div class="aside-text">
        <h2>Vos entrepôts,<br>sous contrôle.</h2>
        <p>Réceptions, sorties, transferts et inventaires : suivez chaque produit, de son arrivée à son départ.</p>
      </div>

      <!-- Rayonnage -->
      <svg class="rack" viewBox="8 0 504 300" preserveAspectRatio="xMinYMax meet" fill="none" aria-hidden="true">
        <g v-for="b in cartons" :key="b.x + '-' + b.y">
          <rect :x="b.x" :y="b.y - b.h" :width="b.w" :height="b.h" rx="3" :fill="b.couleur"/>
          <rect :x="b.x + b.w / 2 - 5" :y="b.y - b.h" width="10" :height="b.h * .38" fill="#0f172a" fill-opacity=".16"/>
        </g>
        <path d="M12 96h496M12 192h496M12 288h496" stroke="#8fb0d9" stroke-width="6" stroke-linecap="round"/>
        <path d="M16 8v292M260 8v292M504 8v292" stroke="#5f86b8" stroke-width="6" stroke-linecap="round"/>
        <!-- Lecture du carton orange -->
        <g class="scan">
          <path d="M288 128v-10h10M372 118h10v10M382 180v10h-10M298 190h-10v-10" stroke="#fff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>
          <path class="scan-line" d="M294 124h82" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/>
        </g>
      </svg>
    </aside>

    <!-- Formulaire -->
    <main class="auth-main">
      <div class="auth-form">
        <div class="brand brand-mobile">
          <svg width="36" height="36" viewBox="0 0 36 36" fill="none" aria-hidden="true">
            <rect width="36" height="36" rx="8" fill="#1e3a5f"/>
            <path d="M8 13h20M8 18h13M8 23h16" stroke="#fff" stroke-width="2.2" stroke-linecap="round"/>
          </svg>
          <span>StockMaster</span>
        </div>

        <h1 class="auth-title">{{ mode === 'login' ? 'Connexion' : 'Créer un compte' }}</h1>
        <p class="auth-subtitle">
          {{ mode === 'login' ? 'Connectez-vous à votre espace de gestion.' : 'Remplissez le formulaire pour créer un compte.' }}
        </p>

        <form @submit.prevent="soumettre" novalidate>
          <div class="field" v-if="mode === 'register'">
            <label for="nomComplet">Nom complet</label>
            <div class="control">
              <svg class="lead" width="18" height="18" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                <rect x="3" y="5" width="18" height="14" rx="2" stroke="currentColor" stroke-width="1.8"/>
                <path d="M7 15c.6-1.6 1.7-2.3 3-2.3s2.4.7 3 2.300M15.5 10H18M15.5 14H18" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>
                <circle cx="10" cy="10" r="1.7" stroke="currentColor" stroke-width="1.6"/>
              </svg>
              <input id="nomComplet" v-model="form.nomComplet" placeholder="Jean Dupont" autocomplete="name" />
            </div>
          </div>

          <div class="field">
            <label for="username">Nom d'utilisateur</label>
            <div class="control">
              <svg class="lead" width="18" height="18" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                <circle cx="12" cy="8" r="4" stroke="currentColor" stroke-width="1.8"/>
                <path d="M4 20c1-4 4-6 8-6s7 2 8 6" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>
              </svg>
              <input id="username" ref="username" v-model="form.username" placeholder="Votre identifiant"
                     autocomplete="username" autocapitalize="none" spellcheck="false" />
            </div>
          </div>

          <div class="field">
            <label for="motDePasse">Mot de passe</label>
            <div class="control">
              <svg class="lead" width="18" height="18" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                <rect x="4" y="10" width="16" height="11" rx="2" stroke="currentColor" stroke-width="1.8"/>
                <path d="M8 10V7a4 4 0 018 0v3" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>
              </svg>
              <input id="motDePasse" class="with-eye" :type="voirMdp ? 'text' : 'password'" v-model="form.motDePasse"
                     placeholder="Votre mot de passe" :autocomplete="mode === 'login' ? 'current-password' : 'new-password'"
                     @keydown="verifierMaj" @keyup="verifierMaj" @blur="majActive = false" />
              <button type="button" class="eye-btn" @click="voirMdp = !voirMdp"
                      :aria-label="voirMdp ? 'Masquer le mot de passe' : 'Afficher le mot de passe'">
                <!-- Oeil ouvert -->
                <svg v-if="!voirMdp" width="17" height="17" viewBox="0 0 24 24" fill="none">
                  <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" stroke="currentColor" stroke-width="1.8"/>
                  <circle cx="12" cy="12" r="3" stroke="currentColor" stroke-width="1.8"/>
                </svg>
                <!-- Oeil barré -->
                <svg v-else width="17" height="17" viewBox="0 0 24 24" fill="none">
                  <path d="M17.94 17.94A10.07 10.07 0 0112 20c-7 0-11-8-11-8a18.45 18.45 0 015.06-5.94" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>
                  <path d="M9.9 4.24A9.12 9.12 0 0112 4c7 0 11 8 11 8a18.5 18.5 0 01-2.16 3.19" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>
                  <line x1="1" y1="1" x2="23" y2="23" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>
                </svg>
              </button>
            </div>
            <p class="hint" v-if="majActive">La touche Verr. Maj est activée.</p>
          </div>

          <div class="auth-error" v-if="erreur" role="alert">
            <svg width="17" height="17" viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <circle cx="12" cy="12" r="9" stroke="currentColor" stroke-width="1.8"/>
              <path d="M12 7.5v5.500M12 16.300v.1" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>
            </svg>
            <span>{{ erreur }}</span>
          </div>

          <button type="submit" class="submit" :disabled="chargement">
            <span class="spinner" v-if="chargement" aria-hidden="true"></span>
            {{ chargement ? (mode === 'login' ? 'Connexion en cours…' : 'Création en cours…') : (mode === 'login' ? 'Se connecter' : 'Créer le compte') }}
          </button>
        </form>

        <p class="auth-switch">
          {{ mode === 'login' ? 'Pas encore de compte ?' : 'Déjà un compte ?' }}
          <button type="button" @click="basculer">{{ mode === 'login' ? "S'inscrire" : 'Se connecter' }}</button>
        </p>
      </div>
    </main>
  </div>
</template>

<script>
import { authApi } from '../services/api.js'
import { authStore } from '../services/authStore.js'

// Cartons du rayonnage décoratif : [x, base, largeur, hauteur, couleur]
const CARTONS = [
  [34, 93, 62, 48, '#d9b48a'], [102, 93, 44, 62, '#c79a6b'], [152, 93, 78, 40, '#e6c9a5'],
  [284, 93, 70, 56, '#c79a6b'], [362, 93, 52, 38, '#d9b48a'], [422, 93, 60, 64, '#e6c9a5'],
  [34, 189, 84, 58, '#e6c9a5'], [126, 189, 52, 40, '#c79a6b'], [184, 189, 48, 66, '#d9b48a'],
  [300, 189, 70, 58, '#f59e0b'], [402, 189, 76, 44, '#d9b48a'],
  [34, 285, 56, 64, '#c79a6b'], [98, 285, 70, 46, '#d9b48a'],
  [284, 285, 88, 60, '#e6c9a5'], [380, 285, 46, 42, '#c79a6b'], [434, 285, 48, 62, '#d9b48a']
].map(([x, y, w, h, couleur]) => ({ x, y, w, h, couleur }))

export default {
  name: 'LoginPage',
  data() {
    return {
      mode: 'login',
      voirMdp: false,
      majActive: false,
      chargement: false,
      erreur: '',
      form: { username: '', motDePasse: '', nomComplet: '' }
    }
  },
  created() { this.cartons = CARTONS },
  mounted() { this.$refs.username.focus() },
  methods: {
    verifierMaj(e) {
      this.majActive = e.getModifierState?.('CapsLock') || false
    },
    basculer() {
      this.mode = this.mode === 'login' ? 'register' : 'login'
      this.erreur = ''
      this.form = { username: '', motDePasse: '', nomComplet: '' }
    },
    async soumettre() {
      // Validation minimale côté client avant d'envoyer
      if (!this.form.username.trim()) { this.erreur = 'Le nom d\'utilisateur est obligatoire'; return }
      if (!this.form.motDePasse.trim()) { this.erreur = 'Le mot de passe est obligatoire'; return }
      if (this.mode === 'register' && !this.form.nomComplet.trim()) { this.erreur = 'Le nom complet est obligatoire'; return }

      this.erreur = ''
      this.chargement = true

      const payload = this.mode === 'login'
        ? { username: this.form.username.trim(), motDePasse: this.form.motDePasse }
        : { username: this.form.username.trim(), motDePasse: this.form.motDePasse, nomComplet: this.form.nomComplet.trim() }

      try {
        const res = await authApi[this.mode === 'login' ? 'login' : 'register'](payload)
        authStore.login(res.data.token, {
          username: res.data.username,
          nomComplet: res.data.nomComplet,
          roles: Array.isArray(res.data.roles) ? res.data.roles : Array.from(res.data.roles || [])
        })
        // Rediriger vers la page initiale si un QR a été scanné
        const redirect = sessionStorage.getItem('sm_redirect_after_login')
        sessionStorage.removeItem('sm_redirect_after_login')
        this.$router.push(redirect || '/tableau-de-bord')
      } catch (e) {
        const data = e.response?.data
        if (data?.erreurs) {
          this.erreur = Object.values(data.erreurs).join(' — ')
        } else {
          this.erreur = data?.message || (e.response
            ? 'Une erreur est survenue. Réessayez dans un instant.'
            : 'Le serveur ne répond pas. Vérifiez que le backend est démarré.')
        }
      } finally {
        this.chargement = false
      }
    }
  }
}
</script>

<style scoped>
.auth-layout { min-height: 100vh; display: grid; grid-template-columns: minmax(0, 1.1fr) minmax(0, 1fr); background: var(--white); }

/* Présentation */
.auth-aside {
  background: var(--navy);
  color: #fff;
  padding: 44px 56px 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.brand { display: flex; align-items: center; gap: 11px; font-size: 1.15rem; font-weight: 700; }
.brand-mobile { display: none; color: var(--navy); margin-bottom: 36px; }
.aside-text { margin: auto 0; padding: 40px 0; }
.aside-text h2 { font-size: clamp(2rem, 3.2vw, 3.1rem); line-height: 1.12; letter-spacing: -.025em; font-weight: 700; margin-bottom: 18px; }
.aside-text p { font-size: 1.05rem; line-height: 1.6; color: #c9d8ec; max-width: 44ch; }
.rack { width: 100%; max-width: 680px; max-height: 44vh; display: block; flex-shrink: 0; }

.scan-line { animation: scan 2.8s ease-in-out infinite alternate; }
@keyframes scan { from { transform: translateY(0); } to { transform: translateY(60px); } }

/* Formulaire */
.auth-main { display: flex; align-items: center; justify-content: center; padding: 40px 28px; }
.auth-form { width: 100%; max-width: 400px; }
.auth-title { font-size: 1.9rem; font-weight: 700; letter-spacing: -.02em; line-height: 1.2; color: var(--gray-900); margin-bottom: 8px; }
.auth-subtitle { font-size: .98rem; color: var(--gray-500); margin-bottom: 32px; }

.field { margin-bottom: 20px; }
.field label { display: block; font-size: .9rem; font-weight: 600; color: var(--gray-700); margin-bottom: 7px; }
.control { position: relative; }
.lead { position: absolute; left: 14px; top: 50%; transform: translateY(-50%); color: var(--gray-500); pointer-events: none; }
.control input {
  width: 100%;
  height: 48px;
  padding: 0 14px 0 43px;
  font-size: 1.067rem; /* 16px : évite le zoom automatique sur iPhone */
  color: var(--gray-900);
  background: var(--white);
  border: 1px solid var(--gray-300);
  border-radius: var(--radius);
  outline: none;
  transition: border-color .15s, box-shadow .15s;
}
.control input.with-eye { padding-right: 50px; }
.control input::placeholder { color: #74839a; }
.control input:hover { border-color: var(--gray-400); }
.control input:focus { border-color: var(--blue); box-shadow: 0 0 0 3px rgba(37,99,235,.15); }
.control:focus-within .lead { color: var(--blue); }

.eye-btn {
  position: absolute; right: 4px; top: 4px; width: 40px; height: 40px;
  display: flex; align-items: center; justify-content: center;
  background: none; border: none; border-radius: var(--radius-sm); color: var(--gray-500); cursor: pointer;
}
.eye-btn:hover { color: var(--gray-900); background: var(--gray-100); }

.hint { margin-top: 7px; font-size: .85rem; color: #a15c07; }
.auth-error {
  display: flex; align-items: flex-start; gap: 9px;
  padding: 11px 13px; margin-bottom: 20px;
  font-size: .9rem; line-height: 1.45; color: #b91c1c;
  background: var(--danger-bg); border-radius: var(--radius);
}
.auth-error svg { flex-shrink: 0; margin-top: 2px; }

.submit {
  width: 100%; height: 48px; margin-top: 6px;
  display: flex; align-items: center; justify-content: center; gap: 10px;
  font-size: 1rem; font-weight: 600; color: #fff;
  background: var(--navy); border: none; border-radius: var(--radius);
  cursor: pointer; transition: background .15s;
}
.submit:hover:not(:disabled) { background: var(--navy-light); }
.submit:disabled { opacity: .75; cursor: progress; }
.submit:focus-visible, .eye-btn:focus-visible, .auth-switch button:focus-visible { outline: 3px solid rgba(37,99,235,.45); outline-offset: 2px; }
.spinner { width: 17px; height: 17px; border: 2px solid rgba(255,255,255,.35); border-top-color: #fff; border-radius: 50%; animation: tourne .7s linear infinite; }
@keyframes tourne { to { transform: rotate(360deg); } }

.auth-switch { margin-top: 26px; text-align: center; font-size: .93rem; color: var(--gray-500); }
.auth-switch button { background: none; border: none; padding: 4px; font-size: inherit; font-weight: 600; color: var(--blue-dark); cursor: pointer; border-radius: 4px; }
.auth-switch button:hover { text-decoration: underline; }

@media (max-width: 900px) {
  .auth-layout { grid-template-columns: minmax(0, 1fr); }
  .auth-aside { display: none; }
  .brand-mobile { display: flex; }
  .auth-main { padding: 32px 22px; }
}
@media (prefers-reduced-motion: reduce) {
  .scan-line { animation: none; transform: translateY(30px); }
  .spinner { animation-duration: 2s; }
}
</style>
