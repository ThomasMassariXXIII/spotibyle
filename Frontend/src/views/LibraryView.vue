<script setup lang="ts">
import { computed, ref } from 'vue'
import { useAuthStore } from '../stores/auth'
import { getTrackErrorMessage, useMusicStore } from '../stores/music'

const music = useMusicStore()
const auth = useAuthStore()
const sortBy = ref<'recent' | 'title' | 'artist'>('recent')
const uploadMessage = ref('')
const uploadInput = ref<HTMLInputElement | null>(null)

const sortedTracks = computed(() => {
  const tracks = [...music.filteredTracks]

  if (sortBy.value === 'title') return tracks.sort((a, b) => a.title.localeCompare(b.title))
  if (sortBy.value === 'artist') return tracks.sort((a, b) => a.artist.localeCompare(b.artist))

  return tracks.sort((a, b) => b.addedAt.localeCompare(a.addedAt))
})

const artistCount = computed(() => new Set(music.tracks.map((track) => track.artist)).size)
const albumCount = computed(() => new Set(music.tracks.map((track) => track.album)).size)
const totalDuration = computed(() => {
  const seconds = music.tracks.reduce((total, track) => total + track.durationSeconds, 0)
  return `${Math.floor(seconds / 60)} min`
})

function formatAddedDate(date: string) {
  if (!date) return '—'

  return new Intl.DateTimeFormat('it-IT', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  }).format(new Date(`${date}T12:00:00`))
}

function chooseFile() {
  uploadInput.value?.click()
}

async function uploadSelectedFile(event: Event) {
  const input = event.currentTarget
  if (!(input instanceof HTMLInputElement)) return

  const file = input.files?.[0]
  input.value = ''
  if (!file) return

  uploadMessage.value = ''
  try {
    await music.uploadTrack(file)
    uploadMessage.value = `${file.name} è stato aggiunto alla libreria.`
  } catch (error) {
    uploadMessage.value = getTrackErrorMessage(error)
  }
}
</script>

<template>
  <div class="library-view">
    <header class="library-intro">
      <div>
        <p class="library-eyebrow"><span></span> LA TUA COLLEZIONE</p>
        <h1>La tua musica</h1>
        <p class="library-description">
          Tutti i tuoi brani, pronti da ritrovare e ascoltare.
        </p>
      </div>
      <input
        ref="uploadInput"
        class="upload-input"
        type="file"
        accept=".mp3,audio/mpeg"
        aria-label="Seleziona un file MP3"
        @change="uploadSelectedFile"
      >
      <button
        class="upload-button"
        type="button"
        :disabled="music.isUploading"
        @click="chooseFile"
      >
        <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
          <path d="M12 16V4m0 0L7.5 8.5M12 4l4.5 4.5M5 14v5h14v-5" />
        </svg>
        {{ music.isUploading ? 'Caricamento…' : 'Aggiungi brano' }}
      </button>
    </header>

    <section class="library-overview" aria-label="Riepilogo libreria">
      <article class="overview-card overview-card-featured">
        <span class="overview-icon" aria-hidden="true">♫</span>
        <div>
          <span class="overview-label">BRANI IN LIBRERIA</span>
          <strong>{{ music.tracks.length }}</strong>
        </div>
        <span class="overview-decoration" aria-hidden="true">♫</span>
      </article>
      <article class="overview-card">
        <span class="overview-icon overview-icon-cyan" aria-hidden="true">◉</span>
        <div>
          <span class="overview-label">ARTISTI</span>
          <strong>{{ artistCount }}</strong>
        </div>
      </article>
      <article class="overview-card">
        <span class="overview-icon overview-icon-pink" aria-hidden="true">▧</span>
        <div>
          <span class="overview-label">ALBUM</span>
          <strong>{{ albumCount }}</strong>
        </div>
      </article>
      <article class="overview-card">
        <span class="overview-icon overview-icon-blue" aria-hidden="true">◷</span>
        <div>
          <span class="overview-label">DURATA TOTALE</span>
          <strong>{{ totalDuration }}</strong>
        </div>
      </article>
    </section>

    <section class="library-tracks-section" aria-labelledby="library-tracks-title">
      <p v-if="uploadMessage" class="library-feedback" role="status">
        {{ uploadMessage }}
      </p>
      <div class="library-section-heading">
        <div>
          <p class="library-eyebrow">IL TUO ARCHIVIO AUDIO</p>
          <h2 id="library-tracks-title">Tutti i brani</h2>
        </div>
        <label class="sort-control">
          <span>Ordina per</span>
          <select v-model="sortBy" aria-label="Ordina i brani">
            <option value="recent">Aggiunti di recente</option>
            <option value="title">Titolo</option>
            <option value="artist">Artista</option>
          </select>
        </label>
      </div>

      <div class="library-table track-table" role="table" aria-label="Tutti i brani">
        <div class="library-table-header track-header" role="row">
          <span role="columnheader">#</span>
          <span role="columnheader">Brano</span>
          <span class="album-column" role="columnheader">Album</span>
          <span class="added-column" role="columnheader">Aggiunto il</span>
          <span class="duration-column" role="columnheader" aria-label="Durata">
            <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <circle cx="12" cy="12" r="8.5" />
              <path d="M12 7v5l3.2 2" />
            </svg>
          </span>
        </div>

        <div v-if="music.isLoadingTracks" class="library-empty-state">
          <span aria-hidden="true">♫</span>
          <h3>Caricamento della libreria</h3>
          <p>Un momento, stiamo recuperando i tuoi brani.</p>
        </div>
        <div v-else-if="music.loadError" class="library-empty-state">
          <span aria-hidden="true">!</span>
          <h3>Non riesco a caricare la libreria</h3>
          <p>{{ music.loadError }}</p>
          <RouterLink v-if="!auth.isAuthenticated" to="/login">Accedi di nuovo</RouterLink>
          <button v-else class="library-retry" type="button" @click="music.loadTracks()">
            Riprova
          </button>
        </div>
        <div v-else-if="sortedTracks.length" class="track-rows">
          <div
            v-for="(track, index) in sortedTracks"
            :key="track.id"
            class="library-track-row track-row"
            :class="{ 'is-selected': music.selectedTrack?.id === track.id }"
            role="row"
          >
            <button
              class="track-index"
              type="button"
              :aria-label="music.selectedTrack?.id === track.id && music.isPlaying ? `Metti in pausa ${track.title}` : `Riproduci ${track.title}`"
              @click="music.playTrack(track)"
            >
              <span
                v-if="music.selectedTrack?.id === track.id && music.isPlaying"
                class="playing-bars"
                aria-hidden="true"
              >
                <i></i><i></i><i></i>
              </span>
              <span v-else class="index-number">{{ String(index + 1).padStart(2, '0') }}</span>
              <svg
                v-if="music.selectedTrack?.id !== track.id || !music.isPlaying"
                class="row-play"
                viewBox="0 0 24 24"
                fill="none"
                aria-hidden="true"
              >
                <path d="m8 5 11 7-11 7V5Z" />
              </svg>
            </button>

            <div class="track-main" role="cell">
              <div class="track-cover" :class="track.cover" aria-hidden="true">
                <span>{{ track.coverLabel }}</span>
                <i></i>
              </div>
              <div class="track-details">
                <button class="track-title" type="button" @click="music.playTrack(track)">
                  {{ track.title }}
                </button>
                <span>{{ track.artist }}</span>
              </div>
            </div>

            <span class="track-album album-column" role="cell">{{ track.album }}</span>
            <span class="track-added added-column" role="cell">{{ formatAddedDate(track.addedAt) }}</span>
            <span class="track-duration duration-column" role="cell">{{ track.duration }}</span>
          </div>
        </div>

        <div v-else class="library-empty-state">
          <span aria-hidden="true">⌕</span>
          <h3>{{ music.searchQuery ? 'Nessun brano trovato' : 'La libreria è vuota' }}</h3>
          <p>
            {{
              music.searchQuery
                ? 'Prova a cercare un altro titolo, artista o album.'
                : 'Aggiungi un MP3 per iniziare a creare la tua collezione.'
            }}
          </p>
        </div>
      </div>

    </section>
  </div>
</template>

<style scoped>
.library-view {
  padding-top: 5px;
}

.upload-input {
  display: none;
}

.library-feedback {
  margin-bottom: 15px;
  color: var(--accent-cyan);
  font-size: 12px;
}

.library-intro,
.library-section-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 20px;
}

.library-intro {
  margin-bottom: 25px;
}

.library-eyebrow {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
  color: #8589a2;
  font-size: 9px;
  font-weight: 750;
  letter-spacing: 1.6px;
}

.library-eyebrow > span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--accent-cyan);
  box-shadow: 0 0 10px rgb(105 225 210 / 35%);
}

.library-intro h1 {
  margin-bottom: 8px;
  color: var(--text-primary);
  font-size: clamp(32px, 4vw, 46px);
  font-weight: 700;
  letter-spacing: -2px;
}

.library-description {
  color: var(--text-secondary);
  font-size: 12px;
}

.upload-button {
  display: inline-flex;
  min-height: 41px;
  flex: none;
  align-items: center;
  gap: 9px;
  padding: 0 14px;
  border: 1px solid rgb(180 155 255 / 28%);
  border-radius: 8px;
  background: linear-gradient(120deg, rgb(180 155 255 / 12%), rgb(105 225 210 / 8%));
  color: #e0d9ff;
  cursor: pointer;
  font-size: 11px;
  font-weight: 650;
  transition:
    border-color 150ms ease,
    background 150ms ease,
    transform 150ms ease;
}

.upload-button:hover {
  transform: translateY(-1px);
  border-color: rgb(180 155 255 / 55%);
  background: linear-gradient(120deg, rgb(180 155 255 / 19%), rgb(105 225 210 / 12%));
}

.upload-button:disabled {
  cursor: wait;
  opacity: 0.65;
  transform: none;
}

.upload-button svg {
  width: 16px;
  stroke: var(--accent-cyan);
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.8;
}

.library-overview {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 41px;
}

.overview-card {
  position: relative;
  display: flex;
  min-height: 98px;
  overflow: hidden;
  align-items: center;
  gap: 13px;
  padding: 16px;
  border: 1px solid rgb(225 226 255 / 7%);
  border-radius: 11px;
  background: linear-gradient(140deg, #171a29, #141622);
}

.overview-card-featured {
  border-color: rgb(180 155 255 / 20%);
  background:
    radial-gradient(circle at 100% 0, rgb(180 155 255 / 11%), transparent 57%),
    linear-gradient(140deg, #211d35, #171927);
}

.overview-icon {
  display: grid;
  width: 38px;
  height: 38px;
  flex: none;
  place-items: center;
  border: 1px solid rgb(180 155 255 / 20%);
  border-radius: 10px;
  background: rgb(180 155 255 / 10%);
  color: var(--accent);
  font-size: 18px;
}

.overview-icon-cyan {
  border-color: rgb(105 225 210 / 18%);
  background: rgb(105 225 210 / 9%);
  color: var(--accent-cyan);
}

.overview-icon-pink {
  border-color: rgb(255 145 181 / 18%);
  background: rgb(255 145 181 / 8%);
  color: #ff91b5;
}

.overview-icon-blue {
  border-color: rgb(125 174 255 / 18%);
  background: rgb(125 174 255 / 8%);
  color: #8eb6ff;
}

.overview-card > div {
  display: grid;
  gap: 5px;
}

.overview-label {
  color: #9295ae;
  font-size: 8px;
  font-weight: 700;
  letter-spacing: 1px;
}

.overview-card strong {
  color: var(--text-primary);
  font-size: 20px;
  font-weight: 650;
  letter-spacing: -0.5px;
}

.overview-decoration {
  position: absolute;
  right: 12px;
  bottom: -16px;
  color: rgb(180 155 255 / 8%);
  font-size: 62px;
  transform: rotate(-15deg);
}

.library-tracks-section {
  padding-bottom: 20px;
}

.library-section-heading {
  margin-bottom: 17px;
}

.library-section-heading .library-eyebrow {
  margin-bottom: 6px;
}

.library-section-heading h2 {
  color: var(--text-primary);
  font-size: 21px;
  font-weight: 650;
  letter-spacing: -0.6px;
}

.sort-control {
  display: flex;
  align-items: center;
  gap: 9px;
  color: #898da5;
  font-size: 10px;
}

.sort-control select {
  min-height: 34px;
  padding: 0 29px 0 10px;
  border: 1px solid rgb(225 226 255 / 9%);
  border-radius: 7px;
  outline: none;
  background: #171a27;
  color: #d7d6e8;
  cursor: pointer;
  font-size: 10px;
}

.sort-control select:focus {
  border-color: rgb(105 225 210 / 50%);
}

.library-table .library-table-header,
.library-table .library-track-row {
  grid-template-columns: 38px minmax(190px, 1.7fr) minmax(125px, 1fr) minmax(105px, 0.8fr) 54px;
}

.library-table .library-table-header {
  padding-right: 22px;
  padding-left: 17px;
}

.library-track-row {
  padding-right: 22px;
  padding-left: 17px;
}

.track-added {
  overflow: hidden;
  color: #9599b0;
  font-size: 10px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.library-empty-state {
  display: grid;
  min-height: 220px;
  place-content: center;
  justify-items: center;
  text-align: center;
}

.library-empty-state > span {
  margin-bottom: 8px;
  color: var(--accent-cyan);
  font-size: 32px;
}

.library-empty-state h3 {
  margin-bottom: 6px;
  color: var(--text-primary);
  font-size: 14px;
  font-weight: 600;
}

.library-empty-state p {
  color: var(--text-secondary);
  font-size: 11px;
}

.library-empty-state :is(a, .library-retry) {
  margin-top: 12px;
  color: var(--accent-cyan);
  font-size: 11px;
  text-decoration: underline;
  text-underline-offset: 3px;
}

.library-retry {
  padding: 0;
  border: 0;
  background: transparent;
  cursor: pointer;
}

@media (max-width: 1000px) {
  .library-overview {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 620px) {
  .library-intro {
    align-items: start;
  }

  .library-intro h1 {
    font-size: 32px;
  }

  .library-description {
    max-width: 240px;
    line-height: 1.5;
  }

  .upload-button {
    min-height: 36px;
    gap: 6px;
    padding: 0 9px;
    font-size: 9px;
  }

  .upload-button svg {
    width: 14px;
  }

  .library-overview {
    gap: 8px;
    margin-bottom: 31px;
  }

  .overview-card {
    min-height: 79px;
    gap: 9px;
    padding: 11px;
  }

  .overview-icon {
    width: 32px;
    height: 32px;
    border-radius: 8px;
    font-size: 15px;
  }

  .overview-label {
    font-size: 7px;
    letter-spacing: 0.6px;
  }

  .overview-card strong {
    font-size: 17px;
  }

  .library-section-heading {
    align-items: start;
    flex-direction: column;
    gap: 12px;
  }

  .sort-control {
    width: 100%;
    justify-content: space-between;
  }

  .sort-control select {
    flex: 1;
    max-width: 190px;
  }

  .library-table .library-table-header,
  .library-table .library-track-row {
    grid-template-columns: 27px minmax(0, 1fr) 42px;
    column-gap: 8px;
    padding-right: 11px;
    padding-left: 11px;
  }

  .library-table .album-column,
  .library-table .added-column {
    display: none;
  }

  .library-track-row {
    min-height: 59px;
  }
}
</style>
