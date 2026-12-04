<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import BrandMark from '../components/BrandMark.vue'
import { getAuthErrorMessage, useAuthStore } from '../stores/auth'

const email = ref('')
const password = ref('')
const showPassword = ref(false)
const remember = ref(false)
const isSubmitting = ref(false)
const message = ref('')
const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

function getPostLoginPath() {
  const redirect = route.query.redirect
  return typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('//')
    ? redirect
    : { name: 'home' }
}

async function submitLogin() {
  if (isSubmitting.value) return

  isSubmitting.value = true
  message.value = ''
  try {
    await auth.login(email.value, password.value, remember.value)
    await router.replace(getPostLoginPath())
  } catch (error) {
    message.value = getAuthErrorMessage(error)
  } finally {
    isSubmitting.value = false
  }
}
</script>

<template>
  <main class="login-page">
    <header class="login-header">
      <RouterLink class="login-brand" to="/" aria-label="Spotibyle, torna alla home">
        <span class="login-brand-mark"><BrandMark /></span>
        <span>spotibyle</span>
      </RouterLink>
      <RouterLink class="back-link" to="/"
        >Torna alla home <span aria-hidden="true">↗</span></RouterLink
      >
    </header>

    <section class="login-layout" aria-labelledby="login-title">
      <div class="login-intro">
        <p class="login-eyebrow"><span></span> IL TUO SPAZIO SONORO</p>
        <h1>La musica<br /><span>ti aspetta.</span></h1>
        <p class="login-description">
          Accedi alla tua libreria e ritrova ogni brano, esattamente dove l’avevi lasciato.
        </p>

        <div class="login-art" aria-hidden="true">
          <div class="art-glow"></div>
          <div class="art-ring art-ring-outer"></div>
          <div class="art-ring art-ring-inner"></div>
          <div class="art-disc">
            <div class="art-disc-center"><BrandMark /></div>
          </div>
          <span class="art-note art-note-one">♫</span>
          <span class="art-note art-note-two">♪</span>
          <div class="art-caption"><span></span> LA COLONNA SONORA SEI TU</div>
        </div>

        <p class="login-tagline">
          <span aria-hidden="true">✦</span> La tua libreria. Le tue regole.
        </p>
      </div>

      <div class="login-card">
        <div class="card-heading">
          <p class="card-kicker">BENTORNATO</p>
          <h2 id="login-title">Accedi al tuo account</h2>
          <p>Inserisci i tuoi dati per continuare ad ascoltare.</p>
        </div>

        <form class="login-form" @submit.prevent="submitLogin">
          <label for="login-email">Email o nome utente</label>
          <input
            id="login-email"
            v-model="email"
            name="identifier"
            type="text"
            placeholder="nome@esempio.it"
            autocomplete="username"
            required
          />

          <div class="password-label">
            <label for="login-password">Password</label>
            <button
              class="forgot-password"
              type="button"
              @click="message = 'Il recupero password sarà disponibile a breve.'"
            >
              Password dimenticata?
            </button>
          </div>
          <div class="password-field">
            <input
              id="login-password"
              v-model="password"
              name="password"
              :type="showPassword ? 'text' : 'password'"
              placeholder="Inserisci la tua password"
              autocomplete="current-password"
              required
            />
            <button
              class="password-toggle"
              type="button"
              :aria-label="showPassword ? 'Nascondi password' : 'Mostra password'"
              :aria-pressed="showPassword"
              @click="showPassword = !showPassword"
            >
              {{ showPassword ? 'Nascondi' : 'Mostra' }}
            </button>
          </div>

          <label class="remember-option">
            <input v-model="remember" type="checkbox" name="remember" />
            <span class="custom-checkbox" aria-hidden="true"></span>
            <span>Resta connesso</span>
          </label>

          <button class="submit-button" type="submit" :disabled="isSubmitting">
            {{ isSubmitting ? 'Accesso in corso…' : 'Accedi' }}
            <span v-if="!isSubmitting" aria-hidden="true">→</span>
          </button>
          <p v-if="message" class="form-message" role="status">{{ message }}</p>
        </form>

        <div class="signup-prompt">
          <span>Non hai ancora un account?</span>
          <RouterLink class="signup-note" to="/register">Registrati</RouterLink>
        </div>
      </div>
    </section>

    <footer class="login-footer">
      <span>© 2026 Spotibyle</span>
      <span><i></i> La musica, a modo tuo.</span>
    </footer>
  </main>
</template>

<style scoped>
.login-page {
  --login-accent: #b49bff;
  --login-cyan: #69e1d2;
  min-height: 100vh;
  padding: 0 clamp(24px, 7vw, 104px);
  overflow: hidden;
  background:
    radial-gradient(ellipse at 18% 53%, rgb(114 91 199 / 13%), transparent 36%),
    radial-gradient(ellipse at 91% 9%, rgb(105 225 210 / 7%), transparent 28%), #0b0c14;
}

.login-header,
.login-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.login-header {
  height: 88px;
  border-bottom: 1px solid rgb(225 226 255 / 7%);
}

.login-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: #f4f3ff;
  font-size: 20px;
  font-weight: 750;
  letter-spacing: -0.8px;
  text-decoration: none;
}

.login-brand-mark {
  display: grid;
  width: 35px;
  height: 35px;
  place-items: center;
  border-radius: 11px;
  background: linear-gradient(135deg, var(--login-accent), var(--login-cyan));
  color: #151421;
}

.login-brand-mark :deep(svg) {
  width: 24px;
  height: 24px;
}

.back-link {
  color: #a5a8bd;
  font-size: 14px;
  text-decoration: none;
  transition: color 160ms ease;
}

.back-link:hover,
.back-link:focus-visible {
  color: #f4f3ff;
}

.back-link span {
  margin-left: 5px;
  color: var(--login-cyan);
}

.login-layout {
  display: grid;
  width: min(100%, 1090px);
  min-height: calc(100vh - 152px);
  align-items: center;
  grid-template-columns: minmax(0, 1fr) minmax(360px, 450px);
  gap: clamp(50px, 9vw, 136px);
  margin: 0 auto;
  padding: 55px 0;
}

.login-intro {
  position: relative;
  min-width: 0;
}

.login-eyebrow,
.card-kicker {
  display: flex;
  align-items: center;
  gap: 9px;
  color: var(--login-cyan);
  font-size: 11px;
  font-weight: 750;
  letter-spacing: 1.65px;
}

.login-eyebrow span,
.art-caption span,
.login-footer i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--login-cyan);
  box-shadow: 0 0 13px rgb(105 225 210 / 65%);
}

.login-intro h1 {
  margin-top: 21px;
  color: #f4f3ff;
  font-size: clamp(44px, 5.3vw, 70px);
  font-weight: 750;
  letter-spacing: -4px;
  line-height: 1.04;
}

.login-intro h1 span {
  color: var(--login-accent);
}

.login-description {
  max-width: 390px;
  margin-top: 20px;
  color: #a5a8bd;
  font-size: 15px;
  line-height: 1.8;
}

.login-art {
  position: relative;
  display: grid;
  width: min(100%, 385px);
  height: 255px;
  place-items: center;
  margin: 16px 0 0 3px;
}

.art-glow {
  position: absolute;
  width: 250px;
  height: 170px;
  border-radius: 50%;
  background: rgb(129 99 235 / 20%);
  filter: blur(58px);
}

.art-ring,
.art-disc {
  position: absolute;
  border-radius: 50%;
}

.art-ring {
  border: 1px solid rgb(180 155 255 / 17%);
}

.art-ring-outer {
  width: 226px;
  height: 226px;
}

.art-ring-inner {
  width: 190px;
  height: 190px;
  border-color: rgb(105 225 210 / 22%);
}

.art-disc {
  display: grid;
  width: 164px;
  height: 164px;
  place-items: center;
  background:
    repeating-radial-gradient(circle, transparent 0 9px, rgb(255 255 255 / 6%) 10px 11px),
    linear-gradient(140deg, #30294a, #10131d 72%);
  box-shadow:
    0 20px 70px rgb(0 0 0 / 40%),
    inset 0 0 20px rgb(0 0 0 / 45%);
  animation: disc-spin 24s linear infinite;
}

.art-disc-center {
  display: grid;
  width: 52px;
  height: 52px;
  place-items: center;
  border: 1px solid rgb(255 255 255 / 18%);
  border-radius: 50%;
  background: linear-gradient(140deg, #b49bff, #69e1d2);
  color: #171522;
}

.art-disc-center :deep(svg) {
  width: 31px;
  height: 31px;
}

.art-note {
  position: absolute;
  color: var(--login-cyan);
  font-size: 30px;
  text-shadow: 0 0 24px rgb(105 225 210 / 32%);
}

.art-note-one {
  top: 31px;
  right: 56px;
}

.art-note-two {
  bottom: 40px;
  left: 47px;
  color: var(--login-accent);
  font-size: 24px;
}

.art-caption {
  position: absolute;
  right: 0;
  bottom: 3px;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #8589a2;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 1.3px;
}

.art-caption span {
  width: 5px;
  height: 5px;
}

.login-tagline {
  color: #8589a2;
  font-size: 13px;
}

.login-tagline span {
  margin-right: 7px;
  color: var(--login-accent);
}

.login-card {
  padding: 39px 38px 27px;
  border: 1px solid rgb(225 226 255 / 9%);
  border-radius: 17px;
  background: linear-gradient(145deg, rgb(28 29 44 / 96%), rgb(19 20 31 / 98%));
  box-shadow:
    0 28px 90px rgb(0 0 0 / 27%),
    inset 0 1px rgb(255 255 255 / 3%);
}

.card-kicker {
  color: var(--login-accent);
  font-size: 10px;
}

.card-heading h2 {
  margin-top: 11px;
  color: #f4f3ff;
  font-size: clamp(26px, 2.2vw, 29px);
  font-weight: 700;
  letter-spacing: -0.9px;
}

.card-heading > p:last-child {
  margin-top: 8px;
  color: #9295ab;
  font-size: 13px;
  line-height: 1.6;
}

.login-form {
  display: flex;
  flex-direction: column;
  margin-top: 29px;
}

.login-form > label,
.password-label > label {
  margin-bottom: 8px;
  color: #d7d7e5;
  font-size: 12px;
  font-weight: 600;
}

.login-form input:not([type='checkbox']) {
  width: 100%;
  height: 45px;
  padding: 0 13px;
  border: 1px solid rgb(225 226 255 / 11%);
  border-radius: 8px;
  outline: none;
  background: #11121d;
  color: #f4f3ff;
  font-size: 13px;
  transition:
    border-color 160ms ease,
    box-shadow 160ms ease;
}

.login-form input:not([type='checkbox'])::placeholder {
  color: #62667d;
}

.login-form input:not([type='checkbox']):focus {
  border-color: rgb(180 155 255 / 75%);
  box-shadow: 0 0 0 3px rgb(180 155 255 / 12%);
}

.password-label {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 20px;
}

.forgot-password,
.password-toggle {
  padding: 0;
  border: 0;
  background: none;
  color: var(--login-cyan);
  cursor: pointer;
  font-size: 11px;
}

.forgot-password:hover,
.password-toggle:hover {
  color: #a3f3e8;
}

.password-field {
  position: relative;
}

.password-field input {
  padding-right: 65px !important;
}

.password-toggle {
  position: absolute;
  top: 50%;
  right: 13px;
  transform: translateY(-50%);
}

.remember-option {
  display: inline-flex;
  width: fit-content;
  align-items: center;
  gap: 9px;
  margin-top: 17px;
  color: #a5a8bd;
  cursor: pointer;
  font-size: 12px;
}

.remember-option input {
  position: absolute;
  width: 1px;
  height: 1px;
  opacity: 0;
}

.custom-checkbox {
  display: grid;
  width: 15px;
  height: 15px;
  place-items: center;
  border: 1px solid rgb(225 226 255 / 21%);
  border-radius: 4px;
  background: #11121d;
}

.remember-option input:checked + .custom-checkbox {
  border-color: var(--login-accent);
  background: var(--login-accent);
}

.remember-option input:checked + .custom-checkbox::after {
  width: 7px;
  height: 4px;
  border-bottom: 1.5px solid #171522;
  border-left: 1.5px solid #171522;
  content: '';
  transform: translateY(-1px) rotate(-45deg);
}

.remember-option input:focus-visible + .custom-checkbox {
  outline: 2px solid var(--login-cyan);
  outline-offset: 2px;
}

.submit-button {
  display: flex;
  height: 46px;
  align-items: center;
  justify-content: center;
  gap: 10px;
  margin-top: 24px;
  border: 0;
  border-radius: 8px;
  background: linear-gradient(105deg, #b49bff, #9cbde9 65%, #69e1d2);
  color: #171522;
  cursor: pointer;
  font-size: 13px;
  font-weight: 750;
  transition:
    filter 160ms ease,
    transform 160ms ease;
}

.submit-button:hover {
  filter: brightness(1.08);
  transform: translateY(-1px);
}

.submit-button:disabled {
  cursor: wait;
  filter: saturate(0.7);
  transform: none;
}

.submit-button:focus-visible,
.forgot-password:focus-visible,
.password-toggle:focus-visible,
.back-link:focus-visible,
.login-brand:focus-visible {
  outline: 2px solid var(--login-cyan);
  outline-offset: 4px;
}

.submit-button span {
  font-size: 16px;
  font-weight: 500;
}

.form-message {
  margin-top: 12px;
  color: #e7d8a7;
  font-size: 12px;
  line-height: 1.5;
}

.signup-prompt {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 5px;
  margin-top: 24px;
  color: #9295ab;
  font-size: 12px;
}

.signup-note {
  color: var(--login-cyan);
  text-decoration: none;
}

.signup-note:hover {
  color: #a3f3e8;
  text-decoration: underline;
  text-underline-offset: 3px;
}

.signup-note:focus-visible {
  outline: 2px solid var(--login-cyan);
  outline-offset: 4px;
}

.login-footer {
  height: 64px;
  border-top: 1px solid rgb(225 226 255 / 6%);
  color: #747891;
  font-size: 11px;
}

.login-footer span:last-child {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.login-footer i {
  width: 5px;
  height: 5px;
}

@keyframes disc-spin {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 820px) {
  .login-page {
    padding: 0 30px;
  }

  .login-layout {
    width: min(100%, 520px);
    grid-template-columns: 1fr;
    gap: 30px;
  }

  .login-intro h1 {
    font-size: clamp(42px, 6vw, 56px);
    letter-spacing: -3px;
  }

  .login-art {
    width: 100%;
    height: 220px;
  }

  .login-card {
    padding: 32px 30px 24px;
  }
}

@media (max-width: 640px) {
  .login-page {
    padding: 0 20px;
  }

  .login-header {
    height: 70px;
  }

  .login-brand {
    font-size: 17px;
  }

  .login-layout {
    min-height: auto;
    grid-template-columns: 1fr;
    gap: 28px;
    padding: 46px 0 40px;
  }

  .login-intro h1 {
    margin-top: 16px;
    font-size: clamp(43px, 11vw, 58px);
  }

  .login-description {
    max-width: 350px;
    margin-top: 14px;
  }

  .login-art {
    display: none;
  }

  .login-tagline {
    margin-top: 18px;
  }

  .login-card {
    padding: 29px 23px 22px;
  }

  .login-footer {
    height: 56px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .art-disc {
    animation: none;
  }
}
</style>
