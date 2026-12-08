import type { JobStatus, MediaFormat } from './types/api'

export const DOWNLOAD_POLL_INTERVAL_MS = 1000
// A busca leva poucos segundos: consultar mais vezes deixa a barra mais fluida.
export const LOOKUP_POLL_INTERVAL_MS = 300

export const FORMATS = [
  { value: 'MP4', label: 'Vídeo MP4' },
  { value: 'MP3', label: 'Áudio MP3' },
] as const satisfies readonly { value: MediaFormat; label: string }[]

export const FINISHED_STATUSES: readonly JobStatus[] = ['DONE', 'ERROR']
