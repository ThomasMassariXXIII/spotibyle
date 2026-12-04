<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import BrandMark from '../components/BrandMark.vue'
import { getAuthErrorMessage, useAuthStore } from '../stores/auth'

const name = ref('')
const email = ref('')
const password = ref('')
const confirmPassword = ref('')
const showPasswords = ref(false)
const isSubmitting = ref(false)
const message = ref('')
const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

function getPostRegistrationPath() {
  const redirect = route.query.redirect
  return typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('//')
    ? redirect
    : { name: 'home' }
}

async function submitRegistration() {
  if (isSubmitting.value) return

  if (password.value !== confirmPassword.value) {
    message.value = 'Le password non coincidono.'
    return
  }

  isSubmitting.value = true
  message.value = ''
  try {
    await auth.register(name.value, email.value, password.value)
    await router.replace(getPostRegistrationPath())
  } catch (error) {
    message.value = getAuthErrorMessage(error)
  } finally {
    isSubmitting.value = false
  }
}
</script>

<template>
  <main class="register-page">
    <header class="register-header">
      <RouterLink class="register-brand" to="/" aria-label="Spotibyle, torna alla home">
        <span class="register-brand-mark"><BrandMark /></span>
        <span>spotibyle</span>
      </RouterLink>
      <RouterLink class="login-link" to="/login">
        Hai già un account. <span>Accedi <i aria-hidden="true">↗</i></span>
      </RouterLink>
    </header>

    <section class="register-layout" aria-labelledby="register-title">
      <div class="register-intro">
        <p class="register-eyebrow"><span></span> LA MUSICA, A MODO TUO</p>
        <h1>Ogni ascolto<br />inizia da <span>qui.</span></h1>
        <p class="register-description">
          Crea il tuo account e prepara il tuo spazio per tutta la musica che ami.
        </p>
        <div class="register-art" aria-hidden="true">
          <div class="register-glow"></div>
          <div class="register-ring register-ring-outer"></div>
          <div class="register-ring register-ring-inner"></div>
          <div class="register-disc"><BrandMark /></div>
          <span class="register-note register-note-one">♫</span>
          <span class="register-note register-note-two">♪</span>
        </div>
        <p class="register-tagline">
          <span aria-hidden="true">✦</span> La tua libreria. Le tue regole.
        </p>
      </div>

      <div class="register-card">
        <div class="card-heading">
          <p class="card-kicker">UNISCITI A SPOTIBYLE</p>
          <h2 id="register-title">Crea il tuo account</h2>
          <p>Bastano pochi dati per iniziare.</p>
        </div>

        <form class="register-form" @submit.prevent="submitRegistration">
          <label for="register-name">Nome utente</label>
          <input
            id="register-name"
            v-model="name"
            name="name"
            type="text"
            placeholder="Scegli un nome utente"
            autocomplete="username"
            minlength="3"
            maxlength="50"
            required
          />

          <label for="register-email">Email</label>
          <input
            id="register-email"
            v-model="email"
            name="email"
            type="email"
            placeholder="nome@esempio.it"
            autocomplete="email"
            required
          />

          <label for="register-password">Password</label>
          <div class="register-password-field">
            <input
              id="register-password"
              v-model="password"
              name="password"
              :type="showPasswords ? 'text' : 'password'"
              placeholder="Almeno 8 caratteri"
              autocomplete="new-password"
              minlength="8"
              required
              @input="message = ''"
            />
          </div>

          <div class="confirm-label">
            <label for="register-confirm-password">Conferma password</label>
            <button
              class="password-toggle"
              type="button"
              :aria-label="showPasswords ? 'Nascondi password' : 'Mostra password'"
              :aria-pressed="showPasswords"
              @click="showPasswords = !showPasswords"
            >
              {{ showPasswords ? 'Nascondi' : 'Mostra' }}
            </button>
          </div>
          <input
            id="register-confirm-password"
            v-model="confirmPassword"
            name="confirm-password"
            :type="showPasswords ? 'text' : 'password'"
            placeholder="Ripeti la password"
            autocomplete="new-password"
            minlength="8"
            required
            @input="message = ''"
          />

          <button class="submit-button" type="submit" :disabled="isSubmitting">
            {{ isSubmitting ? 'Registrazione in corso…' : 'Crea account' }}
            <span v-if="!isSubmitting" aria-hidden="true">→</span>
          </button>
          <p v-if="message" class="form-message" role="status">{{ message }}</p>
        </form>

        <p class="login-prompt">
          Hai già un account.
          <RouterLink to="/login">Accedi</RouterLink>
        </p>
      </div>
    </section>

    <footer class="register-footer">
      <span>© 2026 Spotibyle</span>
      <span><i></i> La musica, a modo tuo.</span>
    </footer>
  </main>
</template>

<style scoped>
.register-page {
  --register-accent: #b49bff;
  --register-cyan: #69e1d2;
  min-height: 100vh;
  padding: 0 clamp(24px, 7vw, 104px);
  overflow: hidden;
  background:
    radial-gradient(ellipse at 18% 53%, rgb(114 91 199 / 13%), transparent 36%),
    radial-gradient(ellipse at 91% 9%, rgb(105 225 210 / 7%), transparent 28%), #0b0c14;
}

.register-header,
.register-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.register-header {
  min-height: 88px;
  border-bottom: 1px solid rgb(225 226 255 / 7%);
}

.register-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: #f4f3ff;
  font-size: 20px;
  font-weight: 750;
  letter-spacing: -0.8px;
  text-decoration: none;
}

.register-brand-mark {
  display: grid;
  width: 35px;
  height: 35px;
  place-items: center;
  border-radius: 11px;
  background: linear-gradient(135deg, var(--register-accent), var(--register-cyan));
  color: #151421;
}

.register-brand-mark :deep(svg) {
  width: 24px;
  height: 24px;
}

.login-link {
  color: #a5a8bd;
  font-size: 13px;
  text-decoration: none;
}

.login-link span,
.login-prompt a {
  margin-left: 5px;
  color: var(--register-cyan);
}

.login-link i {
  margin-left: 3px;
  font-style: normal;
}

.register-layout {
  display: grid;
  width: min(100%, 1090px);
  min-height: calc(100vh - 152px);
  align-items: center;
  grid-template-columns: minmax(0, 1fr) minmax(360px, 450px);
  gap: clamp(50px, 9vw, 136px);
  margin: 0 auto;
  padding: 45px 0;
}

.register-intro {
  position: relative;
  min-width: 0;
}

.register-eyebrow,
.card-kicker {
  display: flex;
  align-items: center;
  gap: 9px;
  color: var(--register-cyan);
  font-size: 11px;
  font-weight: 750;
  letter-spacing: 1.5px;
}

.register-eyebrow span,
.register-footer i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--register-cyan);
  box-shadow: 0 0 13px rgb(105 225 210 / 65%);
}

.register-intro h1 {
  margin-top: 21px;
  color: #f4f3ff;
  font-size: clamp(44px, 5.3vw, 70px);
  font-weight: 750;
  letter-spacing: -4px;
  line-height: 1.04;
}

.register-intro h1 span {
  color: var(--register-accent);
}

.register-description {
  max-width: 390px;
  margin-top: 20px;
  color: #a5a8bd;
  font-size: 15px;
  line-height: 1.8;
}

.register-art {
  position: relative;
  display: grid;
  width: min(100%, 385px);
  height: 240px;
  place-items: center;
  margin: 10px 0 0 3px;
}

.register-glow {
  position: absolute;
  width: 250px;
  height: 170px;
  border-radius: 50%;
  background: rgb(129 99 235 / 20%);
  filter: blur(58px);
}

.register-ring,
.register-disc {
  position: absolute;
  border-radius: 50%;
}

.register-ring {
  border: 1px solid rgb(180 155 255 / 17%);
}

.register-ring-outer {
  width: 218px;
  height: 218px;
}

.register-ring-inner {
  width: 181px;
  height: 181px;
  border-color: rgb(105 225 210 / 22%);
}

.register-disc {
  display: grid;
  width: 155px;
  height: 155px;
  place-items: center;
  background:
    repeating-radial-gradient(circle, transparent 0 9px, rgb(255 255 255 / 6%) 10px 11px),
    linear-gradient(140deg, #30294a, #10131d 72%);
  box-shadow:
    0 20px 70px rgb(0 0 0 / 40%),
    inset 0 0 20px rgb(0 0 0 / 45%);
}

.register-disc :deep(svg) {
  width: 48px;
  height: 48px;
  padding: 9px;
  border: 1px solid rgb(255 255 255 / 18%);
  border-radius: 50%;
  background: linear-gradient(140deg, #b49bff, #69e1d2);
  color: #171522;
}

.register-note {
  position: absolute;
  color: var(--register-cyan);
  font-size: 30px;
  text-shadow: 0 0 24px rgb(105 225 210 / 32%);
}

.register-note-one {
  top: 28px;
  right: 56px;
}

.register-note-two {
  bottom: 30px;
  left: 47px;
  color: var(--register-accent);
  font-size: 24px;
}

.register-tagline {
  color: #8589a2;
  font-size: 13px;
}

.register-tagline span {
  margin-right: 7px;
  color: var(--register-accent);
}

.register-card {
  padding: 34px 38px 28px;
  border: 1px solid rgb(225 226 255 / 9%);
  border-radius: 17px;
  background: linear-gradient(145deg, rgb(28 29 44 / 96%), rgb(19 20 31 / 98%));
  box-shadow:
    0 28px 90px rgb(0 0 0 / 27%),
    inset 0 1px rgb(255 255 255 / 3%);
}

.card-kicker {
  color: var(--register-accent);
  font-size: 10px;
}

.card-heading h2 {
  margin-top: 10px;
  color: #f4f3ff;
  font-size: clamp(26px, 2.2vw, 29px);
  font-weight: 700;
  letter-spacing: -0.9px;
}

.card-heading > p:last-child {
  margin-top: 7px;
  color: #9295ab;
  font-size: 13px;
  line-height: 1.6;
}

.register-form {
  display: flex;
  flex-direction: column;
  margin-top: 22px;
}

.register-form > label,
.confirm-label > label {
  margin-bottom: 7px;
  color: #d7d7e5;
  font-size: 12px;
  font-weight: 600;
}

.register-form input {
  width: 100%;
  height: 44px;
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

.register-form input::placeholder {
  color: #62667d;
}

.register-form input:focus {
  border-color: rgb(180 155 255 / 75%);
  box-shadow: 0 0 0 3px rgb(180 155 255 / 12%);
}

.register-form > label:not(:first-child) {
  margin-top: 14px;
}

.register-password-field + .confirm-label {
  margin-top: 14px;
}

.register-password-field {
  position: relative;
}

.confirm-label {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.confirm-label > label {
  margin-bottom: 7px;
}

.password-toggle {
  margin-bottom: 7px;
  padding: 0;
  border: 0;
  background: none;
  color: var(--register-cyan);
  cursor: pointer;
  font-size: 11px;
}

.password-toggle:hover {
  color: #a3f3e8;
}

.submit-button {
  display: flex;
  height: 48px;
  align-items: center;
  justify-content: center;
  gap: 10px;
  margin-top: 21px;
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
.password-toggle:focus-visible,
.login-link:focus-visible,
.register-brand:focus-visible,
.login-prompt a:focus-visible {
  outline: 2px solid var(--register-cyan);
  outline-offset: 4px;
}

.submit-button span {
  font-size: 17px;
  font-weight: 500;
}

.form-message {
  margin-top: 11px;
  color: #e7d8a7;
  font-size: 12px;
  line-height: 1.5;
}

.login-prompt {
  margin-top: 22px;
  color: #9295ab;
  font-size: 12px;
  text-align: center;
}

.login-prompt a {
  font-weight: 650;
  text-decoration: none;
}

.login-prompt a:hover,
.login-link:hover {
  color: #a3f3e8;
}

.register-footer {
  min-height: 64px;
  border-top: 1px solid rgb(225 226 255 / 6%);
  color: #747891;
  font-size: 11px;
}

.register-footer span:last-child {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.register-footer i {
  width: 5px;
  height: 5px;
}

@media (max-width: 820px) {
  .register-page {
    padding: 0 30px;
  }

  .register-layout {
    width: min(100%, 520px);
    min-height: auto;
    grid-template-columns: 1fr;
    gap: 26px;
    padding: 42px 0;
  }

  .register-intro h1 {
    font-size: clamp(42px, 6vw, 56px);
    letter-spacing: -3px;
  }

  .register-art {
    display: none;
  }

  .register-card {
    padding: 31px 30px 26px;
  }
}

@media (max-width: 520px) {
  .register-page {
    padding: 0 20px;
  }

  .register-header {
    min-height: 70px;
  }

  .register-brand {
    font-size: 17px;
  }

  .login-link {
    font-size: 11px;
  }

  .register-layout {
    gap: 23px;
    padding: 35px 0;
  }

  .register-intro h1 {
    margin-top: 16px;
    font-size: clamp(40px, 10vw, 52px);
  }

  .register-description {
    margin-top: 14px;
    font-size: 14px;
  }

  .register-tagline {
    margin-top: 16px;
  }

  .register-card {
    padding: 27px 22px 23px;
  }
}

@media (prefers-reduced-motion: reduce) {
  *,
  *::before,
  *::after {
    scroll-behavior: auto !important;
    animation-duration: 0.01ms !important;
    animation-iteration-count: 1 !important;
    transition-duration: 0.01ms !important;
  }
}
</style>
