const twoDigits = (n) => String(n).padStart(2, '0')

/** 75 -> "1:15", 3725 -> "1:02:05" */
export function formatDuration(totalSeconds) {
  if (totalSeconds == null) return null
  const hours = Math.floor(totalSeconds / 3600)
  const minutes = Math.floor((totalSeconds % 3600) / 60)
  const seconds = totalSeconds % 60
  return hours > 0
    ? `${hours}:${twoDigits(minutes)}:${twoDigits(seconds)}`
    : `${minutes}:${twoDigits(seconds)}`
}

/** Texto do andamento, com o mesmo vocabulário do botão ("Baixar" -> "Baixando"). */
export function describeJob(job) {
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
