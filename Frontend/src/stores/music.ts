import { computed, ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { API_BASE_URL, useAuthStore } from './auth'

export type Track = {
  id: number
  title: string
  artist: string
  album: string
  duration: string
  durationSeconds: number
  cover: string
  coverLabel: string
  addedAt: string
}

type TrackResponse = {
  id: number
  title: string
  artist: string
  album: string | null
  durationSeconds: number | null
  createdAt: string | null
}

export class TrackApiError extends Error {
  constructor(
    readonly code: string,
    readonly status?: number,
  ) {
    super(code)
    this.name = 'TrackApiError'
  }
}

const covers = ['cover-coral', 'cover-blue', 'cover-mint', 'cover-violet', 'cover-amber']

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null
}

function isTrackResponse(value: unknown): value is TrackResponse {
  return (
    isRecord(value) &&
    typeof value.id === 'number' &&
    typeof value.title === 'string' &&
    typeof value.artist === 'string' &&
    (typeof value.album === 'string' || value.album === null) &&
    (typeof value.durationSeconds === 'number' || value.durationSeconds === null) &&
    (typeof value.createdAt === 'string' || value.createdAt === null)
  )
}

function formatTime(seconds: number) {
  const safeSeconds = Math.max(0, Math.floor(seconds))
  return `${Math.floor(safeSeconds / 60)}:${String(safeSeconds % 60).padStart(2, '0')}`
}

function mapTrack(track: TrackResponse): Track {
  const durationSeconds = track.durationSeconds ?? 0
  const title = track.title.trim() || 'Brano senza titolo'

  return {
    id: track.id,
    title,
    artist: track.artist.trim() || 'Artista sconosciuto',
    album: track.album?.trim() || 'Singolo',
    duration: formatTime(durationSeconds),
    durationSeconds,
    cover: covers[track.id % covers.length] ?? covers[0]!,
    coverLabel: title.slice(0, 7).toLocaleUpperCase(),
    addedAt: track.createdAt?.slice(0, 10) ?? '',
  }
}

async function readErrorCode(response: Response) {
  try {
    const body: unknown = await response.json()
    if (isRecord(body) && typeof body.error === 'string') return body.error
  } catch {
    return `http_${response.status}`
  }

  return `http_${response.status}`
}

export function getTrackErrorMessage(error: unknown) {
  if (error instanceof TrackApiError) {
    const messages: Record<string, string> = {
      authentication_required: 'Accedi per caricare e ascoltare i tuoi brani.',
      invalid_file_extension: 'Seleziona un file con estensione .mp3.',
      invalid_mime_type: 'Il file selezionato non è un MP3 valido.',
      invalid_mp3: 'Il file non contiene un MP3 valido o leggibile.',
      empty_file: 'Il file selezionato è vuoto.',
      file_required: 'Seleziona un file MP3 da caricare.',
      file_too_large: 'Il file supera il limite di 25 MB.',
      track_not_found: 'Questo brano non è più disponibile.',
      invalid_response: 'Il server ha restituito dati non validi.',
      http_401: 'La sessione è scaduta. Accedi di nuovo per continuare.',
      http_413: 'Il file supera il limite di 25 MB.',
      http_415: 'Il server accetta solo file MP3.',
    }

    return (
      messages[error.code] ??
      (error.status && error.status >= 500
        ? 'Si è verificato un errore sul server. Riprova più tardi.'
        : 'Non è stato possibile completare l’operazione. Riprova.')
    )
  }

  if (error instanceof TypeError) {
    return 'Impossibile raggiungere il server. Controlla la connessione e riprova.'
  }

  return 'Si è verificato un errore durante la riproduzione. Riprova.'
}

export const useMusicStore = defineStore('music', () => {
  const auth = useAuthStore()
  const tracks = ref<Track[]>([])
  const searchQuery = ref('')
  const selectedTrack = ref<Track | null>(null)
  const isPlaying = ref(false)
  const isLoadingTracks = ref(false)
  const loadError = ref('')
  const isUploading = ref(false)
  const isLoadingPlayback = ref(false)
  const playbackError = ref('')
  const currentTimeSeconds = ref(0)
  const audioDurationSeconds = ref(0)
  const volume = ref(72)

  let audioElement: HTMLAudioElement | null = null
  let audioObjectUrl: string | null = null
  let playbackController: AbortController | null = null
  let playbackRequestId = 0
  let tracksRequestId = 0

  const filteredTracks = computed(() => {
    const query = searchQuery.value.trim().toLocaleLowerCase()
    if (!query) return tracks.value

    return tracks.value.filter((track) =>
      `${track.title} ${track.artist} ${track.album}`.toLocaleLowerCase().includes(query),
    )
  })

  const durationSeconds = computed(
    () => audioDurationSeconds.value || selectedTrack.value?.durationSeconds || 0,
  )
  const duration = computed(() => formatTime(durationSeconds.value))
  const currentTime = computed(() => formatTime(currentTimeSeconds.value))
  const progress = computed(() =>
    durationSeconds.value > 0
      ? Math.min((currentTimeSeconds.value / durationSeconds.value) * 100, 100)
      : 0,
  )

  watch(volume, (value) => {
    if (audioElement) audioElement.volume = value / 100
  })

  function revokeAudioUrl() {
    if (!audioObjectUrl) return
    URL.revokeObjectURL(audioObjectUrl)
    audioObjectUrl = null
  }

  function setAudioElement(element: HTMLAudioElement | null) {
    if (audioElement && audioElement !== element) {
      audioElement.pause()
      audioElement.removeAttribute('src')
      audioElement.load()
    }

    if (!element) {
      playbackController?.abort()
      playbackController = null
      isLoadingPlayback.value = false
      isPlaying.value = false
      revokeAudioUrl()
    }

    audioElement = element
    if (audioElement) audioElement.volume = volume.value / 100
  }

  function requireToken() {
    if (!auth.accessToken) throw new TrackApiError('authentication_required')
    return auth.accessToken
  }

  async function loadTracks() {
    const requestId = ++tracksRequestId
    isLoadingTracks.value = true
    loadError.value = ''

    try {
      const token = requireToken()
      const response = await fetch(`${API_BASE_URL}/tracks`, {
        headers: { Authorization: `Bearer ${token}` },
      })
      if (requestId !== tracksRequestId) return
      if (!response.ok) {
        const code = await readErrorCode(response)
        if (response.status === 401) {
          clearOnUnauthorized()
          loadError.value = getTrackErrorMessage(new TrackApiError(code, response.status))
          return
        }
        throw new TrackApiError(code, response.status)
      }

      const body: unknown = await response.json()
      if (requestId !== tracksRequestId) return
      if (!Array.isArray(body) || !body.every(isTrackResponse)) {
        throw new TrackApiError('invalid_response', response.status)
      }
      tracks.value = body.map(mapTrack)
    } catch (error) {
      if (requestId === tracksRequestId) loadError.value = getTrackErrorMessage(error)
    } finally {
      if (requestId === tracksRequestId) isLoadingTracks.value = false
    }
  }

  async function uploadTrack(file: File) {
    if (isUploading.value) return

    const token = requireToken()
    if (!file.name.toLocaleLowerCase().endsWith('.mp3')) {
      throw new TrackApiError('invalid_file_extension')
    }
    if (file.size > 25 * 1024 * 1024) throw new TrackApiError('file_too_large')

    const formData = new FormData()
    formData.append('file', file)
    isUploading.value = true

    try {
      const response = await fetch(`${API_BASE_URL}/tracks`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${token}` },
        body: formData,
      })
      if (!response.ok) {
        const code = await readErrorCode(response)
        if (response.status === 401) clearOnUnauthorized()
        throw new TrackApiError(code, response.status)
      }

      const body: unknown = await response.json()
      if (!isTrackResponse(body)) throw new TrackApiError('invalid_response', response.status)
      tracks.value = [mapTrack(body), ...tracks.value]
    } finally {
      isUploading.value = false
    }
  }

  async function playTrack(track: Track) {
    if (selectedTrack.value?.id === track.id && isLoadingPlayback.value) return

    if (selectedTrack.value?.id === track.id && audioElement?.src && !isLoadingPlayback.value) {
      await togglePlayback()
      return
    }

    if (!audioElement) {
      playbackError.value = 'Il player audio non è disponibile. Ricarica la pagina e riprova.'
      return
    }

    playbackController?.abort()
    const controller = new AbortController()
    playbackController = controller
    const requestId = ++playbackRequestId
    audioElement.pause()
    audioElement.removeAttribute('src')
    audioElement.load()
    revokeAudioUrl()
    selectedTrack.value = track
    currentTimeSeconds.value = 0
    audioDurationSeconds.value = track.durationSeconds
    isPlaying.value = false
    isLoadingPlayback.value = true
    playbackError.value = ''

    try {
      const token = requireToken()
      const response = await fetch(`${API_BASE_URL}/tracks/${track.id}/stream`, {
        headers: { Authorization: `Bearer ${token}` },
        signal: controller.signal,
      })
      if (!response.ok) {
        const code = await readErrorCode(response)
        if (response.status === 401) {
          clearOnUnauthorized()
          playbackError.value = getTrackErrorMessage(new TrackApiError(code, response.status))
          return
        }
        throw new TrackApiError(code, response.status)
      }

      const audioBlob = await response.blob()
      if (requestId !== playbackRequestId) return
      if (audioBlob.size === 0) throw new TrackApiError('invalid_response')

      audioObjectUrl = URL.createObjectURL(audioBlob)
      audioElement.src = audioObjectUrl
      audioElement.load()
      await audioElement.play()
      isPlaying.value = true
    } catch (error) {
      if (controller.signal.aborted) return
      playbackError.value =
        error instanceof DOMException && error.name === 'NotAllowedError'
          ? 'Premi play per avviare la riproduzione.'
          : getTrackErrorMessage(error)
      isPlaying.value = false
    } finally {
      if (requestId === playbackRequestId) isLoadingPlayback.value = false
    }
  }

  async function togglePlayback() {
    if (!selectedTrack.value || !audioElement || isLoadingPlayback.value) return

    if (!audioElement.src) {
      await playTrack(selectedTrack.value)
      return
    }

    if (audioElement.paused) {
      playbackError.value = ''
      try {
        await audioElement.play()
        isPlaying.value = true
      } catch (error) {
        playbackError.value = getTrackErrorMessage(error)
      }
    } else {
      audioElement.pause()
      isPlaying.value = false
    }
  }

  function syncAudioTime() {
    if (!audioElement) return
    currentTimeSeconds.value = audioElement.currentTime
  }

  function syncAudioDuration() {
    if (!audioElement || !Number.isFinite(audioElement.duration)) return
    audioDurationSeconds.value = audioElement.duration
  }

  function handleAudioPlay() {
    isPlaying.value = true
  }

  function handleAudioPause() {
    if (!audioElement?.ended) isPlaying.value = false
  }

  function seekTo(event: Event) {
    if (!audioElement) return
    const input = event.currentTarget
    if (!(input instanceof HTMLInputElement)) return
    audioElement.currentTime = input.valueAsNumber
    currentTimeSeconds.value = input.valueAsNumber
  }

  function setVolume(event: Event) {
    const input = event.currentTarget
    if (!(input instanceof HTMLInputElement)) return
    volume.value = input.valueAsNumber
  }

  function handleAudioEnded() {
    isPlaying.value = false
    currentTimeSeconds.value = durationSeconds.value
  }

  function handleAudioError() {
    if (!audioElement?.src || !selectedTrack.value) return
    isPlaying.value = false
    playbackError.value = 'Impossibile decodificare questo file MP3.'
  }

  function playAdjacentTrack(direction: -1 | 1) {
    if (!selectedTrack.value || tracks.value.length === 0) return
    const currentIndex = tracks.value.findIndex((track) => track.id === selectedTrack.value?.id)
    const nextIndex = (currentIndex + direction + tracks.value.length) % tracks.value.length
    const nextTrack = tracks.value[nextIndex]
    if (nextTrack) void playTrack(nextTrack)
  }

  function reset() {
    tracksRequestId += 1
    playbackController?.abort()
    playbackRequestId += 1
    audioElement?.pause()
    audioElement?.removeAttribute('src')
    audioElement?.load()
    revokeAudioUrl()
    tracks.value = []
    selectedTrack.value = null
    currentTimeSeconds.value = 0
    audioDurationSeconds.value = 0
    isPlaying.value = false
    isLoadingTracks.value = false
    isLoadingPlayback.value = false
    isUploading.value = false
    playbackError.value = ''
    loadError.value = ''
  }

  function clearOnUnauthorized() {
    auth.logout()
    reset()
  }

  return {
    tracks,
    searchQuery,
    selectedTrack,
    isPlaying,
    isLoadingTracks,
    loadError,
    isUploading,
    isLoadingPlayback,
    playbackError,
    currentTime,
    duration,
    currentTimeSeconds,
    durationSeconds,
    progress,
    volume,
    filteredTracks,
    loadTracks,
    uploadTrack,
    setAudioElement,
    togglePlayback,
    playTrack,
    playAdjacentTrack,
    syncAudioTime,
    syncAudioDuration,
    handleAudioPlay,
    handleAudioPause,
    seekTo,
    setVolume,
    handleAudioEnded,
    handleAudioError,
    reset,
  }
})
