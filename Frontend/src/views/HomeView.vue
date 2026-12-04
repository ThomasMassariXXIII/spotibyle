<script setup lang="ts">
import BrandMark from '../components/BrandMark.vue'
import { useMusicStore } from '../stores/music'
import { useAuthStore } from '../stores/auth'

const music = useMusicStore()
const auth = useAuthStore()
</script>

<template>
  <section class="hero" aria-labelledby="hero-title">
    <div class="hero-copy">
      <p class="eyebrow"><span class="eyebrow-line"></span> IL TUO SPAZIO SONORO</p>
      <h1 id="hero-title">La musica,<br><span>a modo tuo.</span></h1>
      <p class="hero-description">
        Tutti i brani che ami, raccolti in un unico posto. Premi play e fai spazio al tuo prossimo
        momento preferito.
      </p>
      <RouterLink class="hero-button" to="/library">
        <span class="button-play" aria-hidden="true">▶</span>
        Esplora la tua musica
        <span aria-hidden="true">↗</span>
      </RouterLink>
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

  <section class="section recent-section" aria-labelledby="recent-title">
    <div class="section-heading">
      <div>
        <p class="section-kicker">LA TUA COLLEZIONE</p>
        <h2 id="recent-title">Aggiunti di recente</h2>
      </div>
      <RouterLink class="text-link" to="/library">
        Tutti i brani <span aria-hidden="true">↗</span>
      </RouterLink>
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

      <div v-if="music.isLoadingTracks" class="empty-search">
        <span class="empty-search-icon" aria-hidden="true">♫</span>
        <p>Caricamento dei tuoi brani</p>
        <span>Un momento, stiamo recuperando la tua libreria.</span>
      </div>
      <div v-else-if="music.loadError" class="empty-search">
        <span class="empty-search-icon" aria-hidden="true">!</span>
        <p>Non riesco a caricare la libreria</p>
        <span>{{ music.loadError }}</span>
        <RouterLink v-if="!auth.isAuthenticated" to="/login">Accedi di nuovo</RouterLink>
        <button v-else class="track-load-retry" type="button" @click="music.loadTracks()">
          Riprova
        </button>
      </div>
      <div v-else-if="music.filteredTracks.length" class="track-rows">
        <div
          v-for="(track, index) in music.filteredTracks.slice(0, 5)"
          :key="track.id"
          class="track-row"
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
          <span class="track-duration duration-column" role="cell">{{ track.duration }}</span>
        </div>
      </div>
      <div v-else class="empty-search">
        <span class="empty-search-icon" aria-hidden="true">⌕</span>
        <p>{{ music.searchQuery ? 'Nessun brano trovato' : 'La tua libreria è vuota' }}</p>
        <span>
          {{
            music.searchQuery
              ? 'Prova con un altro titolo, artista o album.'
              : 'Aggiungi i tuoi MP3 per ascoltarli qui.'
          }}
        </span>
        <RouterLink v-if="!music.searchQuery" class="text-link" to="/library">
          Aggiungi un MP3 <span aria-hidden="true">↗</span>
        </RouterLink>
      </div>
    </div>
  </section>
</template>
