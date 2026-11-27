<script setup lang="ts">
import { computed, ref } from 'vue'
import BrandMark from '../components/BrandMark.vue'

type Track = {
  id: number
  title: string
  artist: string
  album: string
  duration: string
  durationSeconds: number
  cover: string
  coverLabel: string
}

const tracks: Track[] = [
  {
    id: 1,
    title: 'Fuori dal rumore',
    artist: 'Marta Lune',
    album: 'Luci lontane',
    duration: '3:42',
    durationSeconds: 222,
    cover: 'cover-coral',
    coverLabel: 'LUNE',
  },
  {
    id: 2,
    title: 'Linea d’ombra',
    artist: 'Nico Vela',
    album: 'Ore blu',
    duration: '4:08',
    durationSeconds: 248,
    cover: 'cover-blue',
    coverLabel: 'ORE BLU',
  },
  {
    id: 3,
    title: 'Un posto migliore',
    artist: 'Le Stanze',
    album: 'Cartoline',
    duration: '3:16',
    durationSeconds: 196,
    cover: 'cover-mint',
    coverLabel: 'STANZE',
  },
  {
    id: 4,
    title: 'Dove finisce il mare',
    artist: 'Ada Nord',
    album: 'A piccoli passi',
    duration: '5:01',
    durationSeconds: 301,
    cover: 'cover-violet',
    coverLabel: 'ADA',
  },
  {
    id: 5,
    title: 'Senza fare rumore',
    artist: 'Marta Lune',
    album: 'Luci lontane',
    duration: '3:38',
    durationSeconds: 218,
    cover: 'cover-amber',
    coverLabel: 'LUNE',
  },
]

const searchQuery = ref('')
const selectedTrack = ref<Track | null>(null)
const isPlaying = ref(false)
const progress = ref(0)
const volume = ref(72)

const filteredTracks = computed(() => {
  const query = searchQuery.value.trim().toLocaleLowerCase()

  if (!query) return tracks

  return tracks.filter((track) =>
    `${track.title} ${track.artist} ${track.album}`.toLocaleLowerCase().includes(query),
  )
})

const currentTime = computed(() => {
  if (!selectedTrack.value) return '0:00'

  const seconds = Math.floor((progress.value / 100) * selectedTrack.value.durationSeconds)
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`
})

function playTrack(track: Track) {
  if (selectedTrack.value?.id === track.id) {
    isPlaying.value = !isPlaying.value
    return
  }

  selectedTrack.value = track
  isPlaying.value = true
  progress.value = 0
}

function playAdjacentTrack(direction: -1 | 1) {
  if (!selectedTrack.value) return

  const currentIndex = tracks.findIndex((track) => track.id === selectedTrack.value?.id)
  const nextIndex = (currentIndex + direction + tracks.length) % tracks.length
  const nextTrack = tracks[nextIndex]
  if (!nextTrack) return

  selectedTrack.value = nextTrack
  progress.value = 0
  isPlaying.value = true
}

function focusSearch() {
  document.querySelector<HTMLInputElement>('#track-search')?.focus()
}
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar">
      <a class="brand" href="#top" aria-label="Spotibyle, Home">
        <span class="brand-mark" aria-hidden="true">
          <BrandMark class="brand-mark-svg" />
        </span>
        <span class="brand-name">spotibyle</span>
      </a>

      <nav class="primary-nav" aria-label="Navigazione principale">
        <p class="nav-caption">Menu</p>
        <RouterLink class="nav-link active" to="/" aria-current="page">
          <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <path d="m3.5 10 8.5-7 8.5 7v9.5a1 1 0 0 1-1 1h-5.2v-6.2h-6v6.2H4.5a1 1 0 0 1-1-1V10Z" />
          </svg>
          <span>Home</span>
        </RouterLink>
        <button class="nav-link" type="button" @click="focusSearch">
          <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <circle cx="10.8" cy="10.8" r="6.8" />
            <path d="m16 16 4.5 4.5" />
          </svg>
          <span>Cerca</span>
        </button>
        <a class="nav-link" href="#recently-added">
          <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <path d="M4 5.5h16M4 10h16M4 14.5h10M4 19h10" />
            <path d="M18 15v6m-3-3h6" />
          </svg>
          <span>La tua musica</span>
        </a>
      </nav>

      <div class="sidebar-library">
        <div class="library-heading">
          <span>La tua libreria</span>
          <span class="library-count">{{ tracks.length }}</span>
        </div>
        <a class="library-link" href="#recently-added">
          <span class="library-icon" aria-hidden="true">♫</span>
          <span>
            <strong>Tutti i brani</strong>
            <small>{{ tracks.length }} brani</small>
          </span>
        </a>
      </div>

      <div class="sidebar-bottom">
        <div class="sidebar-note-icon" aria-hidden="true">✦</div>
        <p class="sidebar-note-title">La tua musica, a modo tuo</p>
        <p class="sidebar-note-copy">La tua collezione prende forma, un brano alla volta.</p>
        <a class="sidebar-note-link" href="#recently-added">Scopri la libreria <span>↗</span></a>
      </div>

      <div class="sidebar-footer">
        <span class="status-dot"></span>
        <span>La tua collezione musicale</span>
      </div>
    </aside>

    <div id="top" class="main-column">
      <header class="topbar">
        <div class="history-controls" aria-label="Navigazione cronologia">
          <button type="button" aria-label="Indietro" disabled>‹</button>
          <button type="button" aria-label="Avanti" disabled>›</button>
        </div>

        <label class="search-field" for="track-search">
          <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <circle cx="10.8" cy="10.8" r="6.8" />
            <path d="m16 16 4.5 4.5" />
          </svg>
          <input
            id="track-search"
            v-model="searchQuery"
            type="search"
            placeholder="Cerca nella tua musica"
            autocomplete="off"
          >
          <kbd>⌘ K</kbd>
        </label>

        <div class="topbar-actions">
          <span class="preview-badge"><span></span> Anteprima</span>
          <button class="avatar" type="button" aria-label="Profilo utente">M</button>
        </div>
      </header>

      <main class="home-content">
        <section class="hero" aria-labelledby="hero-title">
          <div class="hero-copy">
            <p class="eyebrow"><span class="eyebrow-line"></span> IL TUO SPAZIO SONORO</p>
            <h1 id="hero-title">La musica,<br><span>a modo tuo.</span></h1>
            <p class="hero-description">
              Tutti i brani che ami, raccolti in un unico posto. Premi play e fai spazio al tuo
              prossimo momento preferito.
            </p>
            <a class="hero-button" href="#recently-added">
              <span class="button-play" aria-hidden="true">▶</span>
              Esplora la tua musica
              <span aria-hidden="true">↗</span>
            </a>
            <div class="hero-footnote">
              <span class="footnote-wave" aria-hidden="true"><i></i><i></i><i></i><i></i></span>
              La tua libreria. Le tue regole.
            </div>
          </div>

          <div class="hero-art" aria-hidden="true">
            <div class="hero-ring hero-ring-one"></div>
            <div class="hero-ring hero-ring-two"></div>
            <div class="hero-disc">
              <div class="disc-label">
                <span>SPOTIBYLE</span>
                <BrandMark class="disc-brand-mark" />
              </div>
            </div>
            <div class="floating-note note-one">♫</div>
            <div class="floating-note note-two">♪</div>
            <div class="hero-art-caption"><span></span> FATTO PER I TUOI ASCOLTI</div>
          </div>
        </section>

        <section class="section recent-section" id="recently-added" aria-labelledby="recent-title">
          <div class="section-heading">
            <div>
              <p class="section-kicker">LA TUA COLLEZIONE</p>
              <h2 id="recent-title">Aggiunti di recente</h2>
            </div>
            <a class="text-link" href="#recently-added">
              Tutti i brani <span aria-hidden="true">↗</span>
            </a>
          </div>

          <div class="track-table" role="table" aria-label="Brani aggiunti di recente">
            <div class="track-header" role="row">
              <span role="columnheader">#</span>
              <span role="columnheader">Titolo</span>
              <span class="album-column" role="columnheader">Album</span>
              <span class="duration-column" role="columnheader" aria-label="Durata">
                <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
                  <circle cx="12" cy="12" r="8.5" />
                  <path d="M12 7v5l3.2 2" />
                </svg>
              </span>
            </div>

            <div v-if="filteredTracks.length" class="track-rows">
              <div
                v-for="(track, index) in filteredTracks"
                :key="track.id"
                class="track-row"
                :class="{ 'is-selected': selectedTrack?.id === track.id }"
                role="row"
              >
                <button
                  class="track-index"
                  type="button"
                  :aria-label="selectedTrack?.id === track.id && isPlaying ? `Metti in pausa ${track.title}` : `Riproduci ${track.title}`"
                  @click="playTrack(track)"
                >
                  <span v-if="selectedTrack?.id === track.id && isPlaying" class="playing-bars" aria-hidden="true">
                    <i></i><i></i><i></i>
                  </span>
                  <span v-else class="index-number">{{ String(index + 1).padStart(2, '0') }}</span>
                  <svg v-if="selectedTrack?.id !== track.id || !isPlaying" class="row-play" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                    <path d="m8 5 11 7-11 7V5Z" />
                  </svg>
                </button>

                <div class="track-main" role="cell">
                  <div class="track-cover" :class="track.cover" aria-hidden="true">
                    <span>{{ track.coverLabel }}</span>
                    <i></i>
                  </div>
                  <div class="track-details">
                    <button class="track-title" type="button" @click="playTrack(track)">
                      {{ track.title }}
                    </button>
                    <span>{{ track.artist }}</span>
                  </div>
                </div>

                <span class="track-album album-column" role="cell">{{ track.album }}</span>
                <span class="track-duration duration-column" role="cell">{{ track.duration }}</span>
              </div>
            </div>

            <div v-else class="empty-search">
              <span class="empty-search-icon" aria-hidden="true">⌕</span>
              <p>Nessun brano trovato</p>
              <span>Prova con un altro titolo, artista o album.</span>
            </div>
          </div>

          <p class="demo-caption">Esempi dimostrativi · i tuoi brani appariranno qui</p>
        </section>
      </main>
    </div>

    <footer class="player-bar" aria-label="Player musicale">
      <div class="now-playing">
        <div
          v-if="selectedTrack"
          class="player-cover"
          :class="selectedTrack.cover"
          aria-hidden="true"
        >
          <span>{{ selectedTrack.coverLabel }}</span>
          <i></i>
        </div>
        <div v-else class="player-cover player-cover-empty" aria-hidden="true">
          <span>♫</span>
        </div>
        <div class="now-playing-copy">
          <strong>{{ selectedTrack?.title ?? 'Scegli un brano' }}</strong>
          <span>{{ selectedTrack?.artist ?? 'La tua musica ti aspetta' }}</span>
        </div>
        <span class="preview-label">ANTEPRIMA</span>
      </div>

      <div class="player-center">
        <div class="player-controls">
          <button type="button" aria-label="Brano precedente" :disabled="!selectedTrack" @click="playAdjacentTrack(-1)">
            <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <path d="M6 5v14M19 6l-9 6 9 6V6Z" />
            </svg>
          </button>
          <button
            class="main-play-button"
            type="button"
            :aria-label="isPlaying ? 'Metti in pausa' : 'Riproduci'"
            :disabled="!selectedTrack"
            @click="isPlaying = !isPlaying"
          >
            <svg v-if="isPlaying" viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <path d="M8 5h3v14H8zM15 5h3v14h-3z" />
            </svg>
            <svg v-else viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <path d="m8 5 11 7-11 7V5Z" />
            </svg>
          </button>
          <button type="button" aria-label="Brano successivo" :disabled="!selectedTrack" @click="playAdjacentTrack(1)">
            <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <path d="M18 5v14M5 6l9 6-9 6V6Z" />
            </svg>
          </button>
        </div>
        <div class="progress-row">
          <span>{{ currentTime }}</span>
          <input
            v-model.number="progress"
            type="range"
            min="0"
            max="100"
            :style="{ '--progress': `${progress}%` }"
            aria-label="Avanzamento del brano"
          >
          <span>{{ selectedTrack?.duration ?? '0:00' }}</span>
        </div>
      </div>

      <div class="player-volume">
        <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
          <path d="M4 10v4h4l5 4V6l-5 4H4Z" />
          <path d="M16 9a5 5 0 0 1 0 6m2-9a9 9 0 0 1 0 12" />
        </svg>
        <input
          v-model.number="volume"
          type="range"
          min="0"
          max="100"
          :style="{ '--progress': `${volume}%` }"
          aria-label="Volume"
        >
      </div>
    </footer>
  </div>
</template>

<style scoped>
.app-shell {
  --surface: #151724;
  --surface-raised: #1d2030;
  --text-primary: #f4f3ff;
  --text-secondary: #a5a8bd;
  --text-muted: #747891;
  --accent: #b49bff;
  --accent-cyan: #69e1d2;
  min-height: 100vh;
  padding-bottom: 104px;
  color: var(--text-primary);
  background:
    radial-gradient(ellipse at 76% -15%, rgb(139 111 255 / 13%), transparent 36%),
    #0b0c14;
}

button,
a,
input {
  -webkit-tap-highlight-color: transparent;
}

button {
  color: inherit;
}

a {
  color: inherit;
  text-decoration: none;
}

.sidebar {
  position: fixed;
  z-index: 5;
  inset: 0 auto 100px 0;
  display: flex;
  width: 244px;
  flex-direction: column;
  padding: 28px 18px 20px;
  border-right: 1px solid rgb(225 226 255 / 6%);
  background: #0b0c14;
}

.brand {
  display: inline-flex;
  width: fit-content;
  align-items: center;
  gap: 10px;
  margin: 0 0 52px 7px;
}

.brand-mark {
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  border-radius: 11px;
  background: linear-gradient(135deg, var(--accent), var(--accent-cyan));
  color: #151421;
}

.brand-mark-svg {
  width: 23px;
  height: 23px;
}

.brand-name {
  font-size: 19px;
  font-weight: 750;
  letter-spacing: -0.8px;
}

.nav-caption,
.library-heading {
  padding: 0 9px;
  color: var(--text-muted);
  font-size: 10px;
  font-weight: 750;
  letter-spacing: 1.5px;
  text-transform: uppercase;
}

.nav-caption {
  margin: 0 0 12px;
}

.primary-nav {
  display: grid;
  gap: 5px;
}

.nav-link {
  display: flex;
  min-height: 45px;
  align-items: center;
  gap: 13px;
  padding: 0 10px;
  border: 0;
  border-radius: 9px;
  background: transparent;
  color: var(--text-secondary);
  cursor: pointer;
  font-size: 13px;
  font-weight: 550;
  text-align: left;
  transition:
    background 160ms ease,
    color 160ms ease;
}

.nav-link svg {
  width: 19px;
  height: 19px;
  flex: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.7;
}

.nav-link:hover,
.nav-link.active {
  background: #1b1e2c;
  color: var(--text-primary);
}

.nav-link.active svg {
  color: var(--accent);
}

.sidebar-library {
  margin-top: 40px;
}

.library-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 15px;
}

.library-count {
  display: grid;
  width: 20px;
  height: 20px;
  place-items: center;
  border-radius: 50%;
  background: #26293a;
  color: #c4c6d6;
  font-size: 10px;
  letter-spacing: 0;
}

.library-link {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 9px;
  border-radius: 9px;
  transition: background 160ms ease;
}

.library-link:hover {
  background: #191c29;
}

.library-icon {
  display: grid;
  width: 39px;
  height: 39px;
  place-items: center;
  border: 1px solid rgb(105 225 210 / 20%);
  border-radius: 7px;
  background: linear-gradient(140deg, #343052, #1a2030);
  color: var(--accent-cyan);
  font-size: 21px;
}

.library-link strong,
.library-link small {
  display: block;
}

.library-link strong {
  margin-bottom: 4px;
  font-size: 12px;
  font-weight: 600;
}

.library-link small {
  color: var(--text-muted);
  font-size: 11px;
}

.sidebar-bottom {
  margin-top: auto;
  padding: 18px 15px;
  border: 1px solid rgb(180 155 255 / 15%);
  border-radius: 13px;
  background:
    radial-gradient(circle at 100% 0, rgb(105 225 210 / 9%), transparent 50%),
    #151724;
}

.sidebar-note-icon {
  display: grid;
  width: 28px;
  height: 28px;
  margin-bottom: 13px;
  place-items: center;
  border-radius: 8px;
  background: rgb(105 225 210 / 12%);
  color: var(--accent-cyan);
}

.sidebar-note-title {
  margin-bottom: 6px;
  font-size: 12px;
  font-weight: 650;
}

.sidebar-note-copy {
  margin-bottom: 13px;
  color: var(--text-secondary);
  font-size: 11px;
  line-height: 1.5;
}

.sidebar-note-link {
  color: var(--accent);
  font-size: 11px;
  font-weight: 650;
}

.sidebar-note-link span {
  margin-left: 4px;
}

.sidebar-footer {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 18px 8px 0;
  color: var(--text-muted);
  font-size: 10px;
}

.status-dot,
.preview-badge span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--accent-cyan);
  box-shadow: 0 0 10px rgb(105 225 210 / 35%);
}

.main-column {
  min-width: 0;
  margin-left: 244px;
}

.topbar {
  position: sticky;
  z-index: 4;
  top: 0;
  display: flex;
  height: 76px;
  align-items: center;
  gap: 20px;
  padding: 0 clamp(26px, 5vw, 72px);
  border-bottom: 1px solid rgb(225 226 255 / 5%);
  background: rgb(11 12 20 / 88%);
  backdrop-filter: blur(18px);
}

.history-controls {
  display: flex;
  gap: 8px;
}

.history-controls button {
  display: grid;
  width: 30px;
  height: 30px;
  place-items: center;
  border: 1px solid rgb(225 226 255 / 9%);
  border-radius: 50%;
  background: #191c29;
  color: #969ab2;
  font-size: 22px;
  line-height: 1;
}

.history-controls button:disabled {
  opacity: 0.6;
}

.search-field {
  display: flex;
  width: min(390px, 45vw);
  height: 40px;
  align-items: center;
  gap: 10px;
  padding: 0 12px;
  border: 1px solid rgb(225 226 255 / 8%);
  border-radius: 8px;
  background: #171a27;
  color: var(--text-secondary);
  transition: border-color 160ms ease;
}

.search-field:focus-within {
  border-color: rgb(105 225 210 / 55%);
}

.search-field svg {
  width: 17px;
  flex: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-width: 1.8;
}

.search-field input {
  width: 100%;
  min-width: 0;
  border: 0;
  outline: 0;
  background: transparent;
  color: var(--text-primary);
  font-size: 12px;
}

.search-field input::placeholder {
  color: #8589a2;
}

.search-field input::-webkit-search-cancel-button {
  cursor: pointer;
}

.search-field kbd {
  flex: none;
  padding: 3px 5px;
  border: 1px solid rgb(225 226 255 / 9%);
  border-radius: 4px;
  color: #8589a2;
  font-family: inherit;
  font-size: 9px;
}

.topbar-actions {
  display: flex;
  align-items: center;
  gap: 17px;
  margin-left: auto;
}

.preview-badge {
  display: flex;
  align-items: center;
  gap: 7px;
  color: #afb1c4;
  font-size: 10px;
  font-weight: 550;
}

.preview-badge span {
  width: 5px;
  height: 5px;
}

.avatar {
  display: grid;
  width: 33px;
  height: 33px;
  place-items: center;
  border: 1px solid rgb(180 155 255 / 35%);
  border-radius: 50%;
  background: #29263d;
  color: var(--accent-cyan);
  font-size: 11px;
  font-weight: 700;
}

.home-content {
  width: min(100%, 1370px);
  margin: 0 auto;
  padding: 32px clamp(26px, 5vw, 72px) 70px;
}

.hero {
  position: relative;
  display: flex;
  min-height: 360px;
  overflow: hidden;
  align-items: center;
  justify-content: space-between;
  padding: 47px clamp(30px, 5vw, 66px);
  border: 1px solid rgb(180 155 255 / 17%);
  border-radius: 17px;
  background:
    radial-gradient(ellipse at 82% 55%, rgb(105 225 210 / 13%), transparent 41%),
    linear-gradient(112deg, #211c35 0%, #191c2d 48%, #141722 100%);
}

.hero::before {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgb(255 255 255 / 1.5%) 1px, transparent 1px);
  background-size: 100% 46px;
  content: "";
  mask-image: linear-gradient(90deg, transparent 30%, #000 100%);
  pointer-events: none;
}

.hero-copy {
  position: relative;
  z-index: 1;
  width: min(520px, 58%);
}

.eyebrow,
.section-kicker {
  display: flex;
  align-items: center;
  gap: 9px;
  color: #b6b2d1;
  font-size: 9px;
  font-weight: 750;
  letter-spacing: 1.8px;
}

.eyebrow {
  margin-bottom: 20px;
}

.eyebrow-line {
  width: 17px;
  height: 1px;
  background: var(--accent);
}

.hero h1 {
  margin-bottom: 17px;
  font-size: clamp(42px, 5.2vw, 68px);
  font-weight: 700;
  letter-spacing: -3.7px;
  line-height: 0.98;
}

.hero h1 span {
  color: var(--accent);
  font-weight: inherit;
}

.hero-description {
  max-width: 410px;
  margin-bottom: 24px;
  color: #b7bacb;
  font-size: 13px;
  line-height: 1.75;
}

.hero-button {
  display: inline-flex;
  min-height: 43px;
  align-items: center;
  gap: 11px;
  padding: 0 16px;
  border-radius: 7px;
  background: linear-gradient(110deg, var(--accent), var(--accent-cyan));
  color: #151421;
  font-size: 11px;
  font-weight: 750;
  transition:
    transform 160ms ease,
    background 160ms ease;
}

.hero-button:hover {
  transform: translateY(-2px);
  background: linear-gradient(110deg, #c8b7ff, #8bf0e2);
}

.button-play {
  font-size: 10px;
}

.hero-button > span:last-child {
  margin-left: 9px;
  font-size: 14px;
}

.hero-footnote {
  display: flex;
  align-items: center;
  gap: 9px;
  margin-top: 23px;
  color: #9295ae;
  font-size: 10px;
}

.footnote-wave {
  display: flex;
  height: 13px;
  align-items: center;
  gap: 2px;
}

.footnote-wave i {
  width: 2px;
  border-radius: 2px;
  background: var(--accent-cyan);
}

.footnote-wave i:nth-child(1),
.footnote-wave i:nth-child(4) {
  height: 6px;
}

.footnote-wave i:nth-child(2) {
  height: 12px;
}

.footnote-wave i:nth-child(3) {
  height: 9px;
}

.hero-art {
  position: relative;
  width: 300px;
  height: 280px;
  flex: none;
  margin-right: 1%;
}

.hero-ring {
  position: absolute;
  top: 50%;
  left: 50%;
  border: 1px solid rgb(180 155 255 / 13%);
  border-radius: 50%;
  transform: translate(-50%, -50%);
}

.hero-ring-one {
  width: 270px;
  height: 270px;
}

.hero-ring-two {
  width: 220px;
  height: 220px;
}

.hero-disc {
  position: absolute;
  top: 50%;
  left: 50%;
  display: grid;
  width: 184px;
  height: 184px;
  place-items: center;
  border: 1px solid rgb(225 226 255 / 14%);
  border-radius: 50%;
  background: repeating-radial-gradient(
    circle at center,
    #29263d 0,
    #29263d 2px,
    #1c1e30 3px,
    #1c1e30 5px
  );
  box-shadow:
    0 22px 65px rgb(0 0 0 / 35%),
    0 0 50px rgb(180 155 255 / 10%);
  transform: translate(-50%, -50%) rotate(-18deg);
}

.disc-label {
  display: flex;
  width: 72px;
  height: 72px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  border: 1px solid rgb(225 226 255 / 12%);
  border-radius: 50%;
  background: linear-gradient(135deg, var(--accent), var(--accent-cyan));
  color: #171525;
}

.disc-label span {
  font-size: 6px;
  font-weight: 800;
  letter-spacing: 1px;
}

.disc-brand-mark {
  width: 25px;
  height: 20px;
}

.floating-note {
  position: absolute;
  display: grid;
  width: 36px;
  height: 36px;
  place-items: center;
  border: 1px solid rgb(225 226 255 / 12%);
  border-radius: 11px;
  background: #29263d;
  box-shadow: 0 8px 24px rgb(0 0 0 / 25%);
  color: var(--accent);
  font-size: 17px;
}

.note-one {
  top: 32px;
  right: 33px;
  transform: rotate(9deg);
}

.note-two {
  bottom: 42px;
  left: 7px;
  color: #ff91b5;
  transform: rotate(-11deg);
}

.hero-art-caption {
  position: absolute;
  right: 4px;
  bottom: 8px;
  display: flex;
  align-items: center;
  gap: 7px;
  color: #9796b4;
  font-size: 7px;
  font-weight: 700;
  letter-spacing: 1.2px;
}

.hero-art-caption span {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--accent);
}

.section {
  margin-top: 52px;
}

.section-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  margin-bottom: 20px;
}

.section-kicker {
  margin-bottom: 8px;
  color: #8589a2;
  font-size: 8px;
  letter-spacing: 1.6px;
}

.section-heading h2 {
  font-size: 22px;
  font-weight: 650;
  letter-spacing: -0.7px;
}

.text-link {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding-bottom: 3px;
  color: #afb1c4;
  font-size: 10px;
  transition: color 160ms ease;
}

.text-link:hover {
  color: var(--accent);
}

.text-link span {
  color: var(--accent);
  font-size: 13px;
}

.track-table {
  overflow: hidden;
  border: 1px solid rgb(225 226 255 / 6%);
  border-radius: 11px;
  background: rgb(21 23 36 / 78%);
}

.track-header,
.track-row {
  display: grid;
  grid-template-columns: 52px minmax(220px, 1.6fr) minmax(120px, 1fr) 56px;
  align-items: center;
  column-gap: 13px;
  padding: 0 19px;
}

.track-header {
  min-height: 43px;
  border-bottom: 1px solid rgb(225 226 255 / 6%);
  color: #8589a2;
  font-size: 9px;
  font-weight: 650;
  letter-spacing: 0.8px;
  text-transform: uppercase;
}

.duration-column {
  justify-self: end;
}

.track-header svg {
  width: 15px;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-width: 1.6;
}

.track-rows {
  padding: 5px 0;
}

.track-row {
  min-height: 62px;
  border-radius: 5px;
  color: #afb1c4;
  transition:
    background 150ms ease,
    color 150ms ease;
}

.track-row:hover,
.track-row.is-selected {
  background: #222538;
}

.track-index {
  position: relative;
  display: grid;
  width: 26px;
  height: 28px;
  place-items: center;
  border: 0;
  background: transparent;
  color: #8589a2;
  cursor: pointer;
  font-size: 10px;
}

.row-play {
  position: absolute;
  width: 14px;
  fill: var(--accent);
  opacity: 0;
  transition: opacity 130ms ease;
}

.track-row:hover .index-number,
.track-row.is-selected .index-number {
  opacity: 0;
}

.track-row:hover .row-play {
  opacity: 1;
}

.track-row.is-selected .track-index {
  color: var(--accent);
}

.playing-bars {
  display: flex;
  height: 15px;
  align-items: center;
  gap: 2px;
}

.playing-bars i {
  width: 2px;
  border-radius: 2px;
  background: var(--accent);
  animation: equalize 700ms ease-in-out infinite alternate;
}

.playing-bars i:nth-child(1) {
  height: 7px;
}

.playing-bars i:nth-child(2) {
  height: 13px;
  animation-delay: 180ms;
}

.playing-bars i:nth-child(3) {
  height: 9px;
  animation-delay: 360ms;
}

@keyframes equalize {
  to {
    transform: scaleY(0.45);
  }
}

.track-main {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 12px;
}

.track-cover,
.player-cover {
  position: relative;
  display: grid;
  overflow: hidden;
  flex: none;
  place-items: center;
  border-radius: 6px;
  color: rgb(255 255 255 / 88%);
  isolation: isolate;
}

.track-cover {
  width: 39px;
  height: 39px;
}

.track-cover::before,
.player-cover::before {
  position: absolute;
  z-index: -1;
  inset: 0;
  background:
    radial-gradient(circle at 28% 22%, rgb(255 255 255 / 35%), transparent 33%),
    linear-gradient(145deg, transparent 30%, rgb(0 0 0 / 30%));
  content: "";
}

.track-cover span,
.player-cover span {
  font-size: 6px;
  font-weight: 800;
  letter-spacing: 1px;
  text-shadow: 0 1px 5px rgb(0 0 0 / 35%);
}

.track-cover i,
.player-cover i {
  position: absolute;
  right: -9px;
  bottom: -16px;
  width: 38px;
  height: 38px;
  border: 1px solid rgb(255 255 255 / 35%);
  border-radius: 50%;
}

.cover-coral {
  background: linear-gradient(140deg, #e78062, #863c55 75%);
}

.cover-blue {
  background: linear-gradient(140deg, #72b5c2, #304d79 75%);
}

.cover-mint {
  background: linear-gradient(140deg, #82ddd0, #3c6174 75%);
}

.cover-violet {
  background: linear-gradient(140deg, #ba8dd1, #604b86 75%);
}

.cover-amber {
  background: linear-gradient(140deg, #e9b367, #9e6042 75%);
}

.track-details {
  display: grid;
  min-width: 0;
  gap: 4px;
}

.track-title {
  overflow: hidden;
  width: fit-content;
  max-width: 100%;
  padding: 0;
  border: 0;
  background: transparent;
  color: #ecebfa;
  cursor: pointer;
  font-size: 11px;
  font-weight: 600;
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.track-title:hover,
.is-selected .track-title {
  color: var(--accent);
}

.track-details > span,
.track-album,
.track-duration {
  overflow: hidden;
  color: #9599b0;
  font-size: 10px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.track-duration {
  color: #a7aac0;
  font-variant-numeric: tabular-nums;
}

.empty-search {
  display: grid;
  min-height: 190px;
  place-content: center;
  justify-items: center;
  text-align: center;
}

.empty-search-icon {
  margin-bottom: 10px;
  color: var(--accent);
  font-size: 31px;
}

.empty-search p {
  margin-bottom: 5px;
  color: var(--text-primary);
  font-size: 13px;
  font-weight: 600;
}

.empty-search > span:last-child {
  color: var(--text-secondary);
  font-size: 11px;
}

.demo-caption {
  margin-top: 11px;
  color: #8589a2;
  font-size: 9px;
  text-align: right;
}

.player-bar {
  position: fixed;
  z-index: 10;
  right: 16px;
  bottom: 14px;
  left: 16px;
  display: grid;
  min-height: 76px;
  grid-template-columns: minmax(220px, 1fr) minmax(280px, 1.2fr) minmax(160px, 1fr);
  align-items: center;
  gap: 20px;
  padding: 10px 24px;
  border: 1px solid rgb(225 226 255 / 10%);
  border-radius: 13px;
  background: rgb(22 24 38 / 95%);
  box-shadow: 0 14px 50px rgb(0 0 0 / 38%);
  backdrop-filter: blur(20px);
}

.now-playing {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 11px;
}

.player-cover {
  width: 44px;
  height: 44px;
}

.player-cover-empty {
  border: 1px solid rgb(105 225 210 / 15%);
  background: #24253a;
  color: var(--accent-cyan);
  font-size: 20px;
}

.player-cover-empty span {
  font-size: 21px;
}

.now-playing-copy {
  display: grid;
  min-width: 0;
  gap: 5px;
}

.now-playing-copy strong,
.now-playing-copy span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.now-playing-copy strong {
  color: #ecebfa;
  font-size: 10px;
  font-weight: 600;
}

.now-playing-copy span {
  color: #969ab2;
  font-size: 9px;
}

.preview-label {
  margin-left: 5px;
  padding: 4px 6px;
  border: 1px solid rgb(105 225 210 / 20%);
  border-radius: 4px;
  color: #82d8cb;
  font-size: 7px;
  font-weight: 750;
  letter-spacing: 0.8px;
}

.player-center {
  display: grid;
  gap: 5px;
}

.player-controls {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 20px;
}

.player-controls button,
.player-volume > svg {
  display: grid;
  width: 25px;
  height: 25px;
  place-items: center;
  padding: 3px;
  border: 0;
  background: transparent;
  color: #a6a8bf;
  cursor: pointer;
  transition: color 130ms ease;
}

.player-controls button:hover:not(:disabled) {
  color: var(--accent);
}

.player-controls button:disabled {
  cursor: default;
  opacity: 0.35;
}

.player-controls svg,
.player-volume > svg {
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.7;
}

.player-controls svg {
  width: 100%;
  height: 100%;
}

.player-controls .main-play-button {
  width: 30px;
  height: 30px;
  padding: 7px;
  border-radius: 50%;
  background: #e7e5f5;
  color: #191827;
}

.player-controls .main-play-button:hover:not(:disabled) {
  background: var(--accent);
  color: #191827;
  transform: scale(1.05);
}

.player-controls .main-play-button:disabled {
  opacity: 0.55;
}

.main-play-button svg {
  fill: currentColor;
}

.progress-row {
  display: flex;
  align-items: center;
  gap: 9px;
  color: #898da5;
  font-size: 8px;
  font-variant-numeric: tabular-nums;
}

.progress-row input,
.player-volume input {
  width: 100%;
  height: 3px;
  appearance: none;
  border-radius: 4px;
  background: linear-gradient(
    to right,
    var(--accent) 0,
    var(--accent) var(--progress),
    #46495d var(--progress),
    #46495d 100%
  );
  cursor: pointer;
}

.progress-row input::-webkit-slider-thumb,
.player-volume input::-webkit-slider-thumb {
  width: 8px;
  height: 8px;
  appearance: none;
  border: 0;
  border-radius: 50%;
  background: #e7e5f5;
  opacity: 0;
  transition: opacity 130ms ease;
}

.progress-row input:hover::-webkit-slider-thumb,
.player-volume input:hover::-webkit-slider-thumb {
  opacity: 1;
}

.progress-row input::-moz-range-thumb,
.player-volume input::-moz-range-thumb {
  width: 8px;
  height: 8px;
  border: 0;
  border-radius: 50%;
  background: #e7e5f5;
  opacity: 0;
}

.progress-row input:hover::-moz-range-thumb,
.player-volume input:hover::-moz-range-thumb {
  opacity: 1;
}

.player-volume {
  display: flex;
  max-width: 155px;
  align-items: center;
  justify-self: end;
  gap: 10px;
}

.player-volume > svg {
  flex: none;
  color: #a6a8bf;
}

@media (max-width: 1100px) {
  .sidebar {
    width: 218px;
  }

  .main-column {
    margin-left: 218px;
  }

  .hero-art {
    width: 240px;
    transform: scale(0.88);
    transform-origin: center right;
  }

  .player-bar {
    grid-template-columns: minmax(190px, 1fr) minmax(240px, 1.2fr) minmax(90px, 0.6fr);
    gap: 15px;
    padding-right: 18px;
    padding-left: 18px;
  }
}

@media (max-width: 820px) {
  .sidebar {
    width: 74px;
    align-items: center;
    padding-right: 10px;
    padding-left: 10px;
  }

  .brand {
    margin: 0 0 47px;
  }

  .brand-name,
  .nav-caption,
  .nav-link span,
  .sidebar-library,
  .sidebar-bottom,
  .sidebar-footer {
    display: none;
  }

  .primary-nav {
    width: 100%;
  }

  .nav-link {
    justify-content: center;
    padding: 0;
  }

  .nav-link svg {
    width: 21px;
    height: 21px;
  }

  .main-column {
    margin-left: 74px;
  }

  .topbar {
    gap: 13px;
    padding-right: 25px;
    padding-left: 25px;
  }

  .history-controls {
    display: none;
  }

  .search-field {
    width: min(420px, 60vw);
  }

  .hero {
    min-height: 340px;
    padding: 40px 32px;
  }

  .hero-art {
    width: 210px;
    margin-right: -15px;
    transform: scale(0.78);
  }

  .hero-copy {
    width: 63%;
  }

  .player-bar {
    grid-template-columns: minmax(170px, 1fr) minmax(220px, 1.2fr);
  }

  .player-volume {
    display: none;
  }
}

@media (max-width: 620px) {
  .app-shell {
    padding-bottom: 88px;
  }

  .sidebar {
    position: sticky;
    z-index: 7;
    top: 0;
    inset: auto;
    display: flex;
    width: 100%;
    height: 58px;
    flex-direction: row;
    justify-content: space-between;
    padding: 0 17px;
    border-right: 0;
    border-bottom: 1px solid rgb(255 255 255 / 5%);
  }

  .brand {
    margin: 0;
  }

  .brand-mark {
    width: 30px;
    height: 30px;
  }

  .brand-name {
    display: inline;
    font-size: 16px;
  }

  .primary-nav {
    display: flex;
    width: auto;
    gap: 3px;
  }

  .nav-link {
    min-height: 36px;
    padding: 0 9px;
    font-size: 10px;
  }

  .nav-link span {
    display: inline;
  }

  .nav-link svg {
    width: 16px;
    height: 16px;
  }

  .main-column {
    margin-left: 0;
  }

  .topbar {
    position: relative;
    height: 64px;
    gap: 12px;
    padding: 0 17px;
  }

  .search-field {
    width: 100%;
    height: 38px;
  }

  .search-field kbd,
  .preview-badge,
  .avatar {
    display: none;
  }

  .home-content {
    padding: 20px 17px 45px;
  }

  .hero {
    min-height: 330px;
    padding: 30px 24px;
  }

  .hero-copy {
    width: 100%;
  }

  .hero h1 {
    font-size: clamp(43px, 12vw, 58px);
    letter-spacing: -2.8px;
  }

  .hero-description {
    max-width: 320px;
    font-size: 12px;
  }

  .hero-art {
    position: absolute;
    right: -102px;
    bottom: -72px;
    width: 240px;
    opacity: 0.32;
    transform: scale(0.82);
  }

  .hero-button,
  .hero-footnote {
    position: relative;
    z-index: 1;
  }

  .section {
    margin-top: 37px;
  }

  .section-heading {
    margin-bottom: 15px;
  }

  .section-heading h2 {
    font-size: 19px;
  }

  .track-header,
  .track-row {
    grid-template-columns: 29px minmax(0, 1fr) 40px;
    column-gap: 8px;
    padding-right: 11px;
    padding-left: 11px;
  }

  .album-column {
    display: none;
  }

  .track-header {
    min-height: 38px;
  }

  .track-row {
    min-height: 59px;
  }

  .track-main {
    gap: 9px;
  }

  .track-cover {
    width: 36px;
    height: 36px;
  }

  .player-bar {
    right: 0;
    bottom: 0;
    left: 0;
    min-height: 70px;
    grid-template-columns: minmax(0, 1fr) auto;
    gap: 10px;
    padding: 9px 14px;
    border-right: 0;
    border-bottom: 0;
    border-left: 0;
    border-radius: 0;
  }

  .player-cover {
    width: 39px;
    height: 39px;
  }

  .preview-label {
    display: none;
  }

  .player-center {
    display: flex;
    align-items: center;
  }

  .player-controls {
    gap: 9px;
  }

  .player-controls button {
    width: 23px;
    height: 23px;
  }

  .player-controls .main-play-button {
    width: 29px;
    height: 29px;
  }

  .progress-row {
    display: none;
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
