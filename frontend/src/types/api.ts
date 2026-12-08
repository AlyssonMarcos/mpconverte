// Tipos da API, iguais aos DTOs do backend (api/dto, ytdlp/VideoInfo, ytdlp/VideoQuality).
// O Jackson envia campos nulos como null.

/** media/MediaFormat */
export type MediaFormat = 'MP4' | 'MP3'

/** lookup/LookupStatus */
export type LookupStatus = 'RUNNING' | 'DONE' | 'ERROR'

/** download/JobStatus */
export type JobStatus = 'QUEUED' | 'DOWNLOADING' | 'PROCESSING' | 'DONE' | 'ERROR'

/** ytdlp/VideoQuality */
export interface VideoQuality {
  /** Lado menor do vídeo, como se fala ("1080" em 1080p). */
  resolution: number
  /** Altura a pedir no download. */
  maxHeight: number
  /** Tamanho aproximado do MP4 final, ou null se o site não informar. */
  approxBytes: number | null
}

/** ytdlp/VideoInfo */
export interface VideoInfo {
  id: string
  title: string
  uploader: string | null
  thumbnail: string | null
  durationSeconds: number | null
  /** Da maior para a menor; pode ser vazia. */
  qualities: VideoQuality[]
  /** Transmissão ao vivo, agendada ou que acabou de terminar. */
  live: boolean
}

/** api/dto/LookupResponse */
export interface LookupResponse {
  id: string
  status: LookupStatus
  progress: number
  /** Preenchido quando status é DONE. */
  info: VideoInfo | null
  error: string | null
}

/** api/dto/JobResponse */
export interface JobResponse {
  id: string
  status: JobStatus
  progress: number
  format: MediaFormat
  fileName: string | null
  error: string | null
}

/** api/dto/DownloadRequest. quality = altura máxima; null = melhor qualidade (e sempre null em MP3). */
export interface DownloadRequest {
  url: string
  format: MediaFormat
  quality: number | null
}

/** O que o usuário escolhe na tela; o link vem da busca. */
export type DownloadChoice = Omit<DownloadRequest, 'url'>
