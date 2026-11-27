import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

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

export const useMusicStore = defineStore('music', () => {
  const tracks = ref<Track[]>([
    {
      id: 1,
      title: 'Fuori dal rumore',
      artist: 'Marta Lune',
      album: 'Luci lontane',
      duration: '3:42',
      durationSeconds: 222,
      cover: 'cover-coral',
      coverLabel: 'LUNE',
      addedAt: '2026-11-27',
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
      addedAt: '2026-11-25',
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
      addedAt: '2026-11-22',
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
      addedAt: '2026-11-18',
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
      addedAt: '2026-11-15',
    },
  ])
  const searchQuery = ref('')
  const selectedTrack = ref<Track | null>(null)
  const isPlaying = ref(false)
  const progress = ref(0)
  const volume = ref(72)

  const filteredTracks = computed(() => {
    const query = searchQuery.value.trim().toLocaleLowerCase()

    if (!query) return tracks.value

    return tracks.value.filter((track) =>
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

  function togglePlayback() {
    if (selectedTrack.value) isPlaying.value = !isPlaying.value
  }

  function playAdjacentTrack(direction: -1 | 1) {
    if (!selectedTrack.value || tracks.value.length === 0) return

    const currentIndex = tracks.value.findIndex((track) => track.id === selectedTrack.value?.id)
    const nextIndex = (currentIndex + direction + tracks.value.length) % tracks.value.length
    const nextTrack = tracks.value[nextIndex]
    if (!nextTrack) return

    selectedTrack.value = nextTrack
    progress.value = 0
    isPlaying.value = true
  }

  return {
    tracks,
    searchQuery,
    selectedTrack,
    isPlaying,
    progress,
    volume,
    filteredTracks,
    currentTime,
    playTrack,
    togglePlayback,
    playAdjacentTrack,
  }
})
