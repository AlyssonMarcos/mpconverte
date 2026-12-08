import { useCallback, useRef, useState } from 'react'
import { errorMessage, fileUrl, getDownload, startDownload } from '../api'
import { DOWNLOAD_POLL_INTERVAL_MS, FINISHED_STATUSES } from '../constants'
import type { DownloadRequest, JobResponse } from '../types/api'
import { usePoller } from './usePoller'

export interface DownloadJob {
  job: JobResponse | null
  error: string
  starting: boolean
  inProgress: boolean
  start: (request: DownloadRequest) => Promise<void>
  reset: () => void
}

/** Inicia um download e acompanha o andamento. Quando fica pronto, o navegador baixa o arquivo. */
export function useDownloadJob(): DownloadJob {
  const [job, setJob] = useState<JobResponse | null>(null)
  const [starting, setStarting] = useState(false)
  const [error, setError] = useState('')
  const startingRef = useRef(false)
  const poller = usePoller(DOWNLOAD_POLL_INTERVAL_MS)

  const reset = useCallback(() => {
    poller.stop()
    setJob(null)
    setError('')
  }, [poller])

  const watch = useCallback(
    (id: string) =>
      poller.start(
        () => getDownload(id),
        (current) => {
          setJob(current)
          if (current.status === 'DONE') window.location.href = fileUrl(current.id)
          if (current.status === 'ERROR') setError(current.error || 'O download falhou. Tente de novo')
          return FINISHED_STATUSES.includes(current.status)
        },
        (err) => setError(errorMessage(err)),
      ),
    [poller],
  )

  const start = useCallback(
    async (request: DownloadRequest) => {
      if (startingRef.current) return // evita dois jobs num duplo clique
      startingRef.current = true
      reset()
      setStarting(true)
      try {
        const created = await startDownload(request)
        setJob(created)
        watch(created.id)
      } catch (err) {
        setError(errorMessage(err))
      } finally {
        startingRef.current = false
        setStarting(false)
      }
    },
    [reset, watch],
  )

  const inProgress = starting || (job != null && !FINISHED_STATUSES.includes(job.status))

  return { job, error, starting, inProgress, start, reset }
}
