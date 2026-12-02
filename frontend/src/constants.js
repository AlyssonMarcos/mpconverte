export const DOWNLOAD_POLL_INTERVAL_MS = 1000
// A busca leva poucos segundos: consultar mais vezes deixa a barra mais fluida.
export const LOOKUP_POLL_INTERVAL_MS = 300

export const FORMATS = [
  { value: 'MP4', label: 'Vídeo MP4' },
  { value: 'MP3', label: 'Áudio MP3' },
]

export const DEFAULT_QUALITY = 720

export const QUALITIES = [
  { value: null, label: 'Melhor disponível' },
  { value: 2160, label: '2160p (4K)' },
  { value: 1440, label: '1440p' },
  { value: 1080, label: '1080p' },
  { value: 720, label: '720p' },
  { value: 480, label: '480p' },
  { value: 360, label: '360p' },
]

export const FINISHED_STATUSES = ['DONE', 'ERROR']
