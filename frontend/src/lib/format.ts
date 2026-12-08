import type { JobResponse } from '../types/api'

const twoDigits = (n: number): string => String(n).padStart(2, '0')

/** 75 -> "1:15", 3725 -> "1:02:05" */
export function formatDuration(totalSeconds: number | null): string | null {
  if (totalSeconds == null) return null
  const hours = Math.floor(totalSeconds / 3600)
  const minutes = Math.floor((totalSeconds % 3600) / 60)
  const seconds = totalSeconds % 60
  return hours > 0
    ? `${hours}:${twoDigits(minutes)}:${twoDigits(seconds)}`
    : `${minutes}:${twoDigits(seconds)}`
}

const NICKNAMES: Record<number, string> = { 2160: '4K', 4320: '8K' }

/** 1080 -> "1080p", 2160 -> "2160p (4K)" */
export function formatResolution(resolution: number): string {
  const nickname = NICKNAMES[resolution]
  return nickname ? `${resolution}p (${nickname})` : `${resolution}p`
}

/** Tamanho aproximado: 734003 -> "~717 KB", 52428800 -> "~50 MB", 2147483648 -> "~2,0 GB" */
export function formatApproxSize(bytes: number | null): string | null {
  if (bytes == null) return null
  const units: [size: number, unit: string, decimals: number][] = [
    [1024 ** 3, 'GB', 1],
    [1024 ** 2, 'MB', 0],
    [1024, 'KB', 0],
  ]
  const [size, unit, decimals] = units.find(([size]) => bytes >= size) ?? [1, 'B', 0]
  return `~${(bytes / size).toLocaleString('pt-BR', { maximumFractionDigits: decimals, minimumFractionDigits: decimals })} ${unit}`
}

/** Texto do andamento, com o mesmo vocabulário do botão ("Baixar" -> "Baixando"). */
export function describeJob(job: JobResponse): string {
  switch (job.status) {
    case 'QUEUED':
      return 'Na fila, já vai começar'
    case 'DOWNLOADING':
      return `Baixando ${Math.round(job.progress)}%`
    case 'PROCESSING':
      return job.format === 'MP3' ? 'Convertendo para MP3' : 'Juntando vídeo e áudio'
    case 'DONE':
      return 'Download concluído'
    default:
      return 'O download falhou'
  }
}
