import { useCallback, useRef, useState } from 'react'
import { fileUrl, getDownload, startDownload } from '../api'
import { DOWNLOAD_POLL_INTERVAL_MS, FINISHED_STATUSES } from '../constants'
import { usePoller } from './usePoller'

/** Inicia um download e acompanha o andamento. Quando fica pronto, o navegador baixa o arquivo. */
export function useDownloadJob() {
  const [job, setJob] = useState(null)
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
    (id) =>
      poller.start(
        () => getDownload(id),
        (current) => {
          setJob(current)
          if (current.status === 'DONE') window.location.href = fileUrl(current.id)
          if (current.status === 'ERROR') setError(current.error || 'O download falhou. Tente de novo')
          return FINISHED_STATUSES.includes(current.status)
        },
        (err) => setError(err.message),
      ),
    [poller],
  )

  const start = useCallback(
    async ({ url, format, quality }) => {
      if (startingRef.current) return // evita dois jobs num duplo clique
      startingRef.current = true
      reset()
      setStarting(true)
      try {
        const created = await startDownload(url, format, quality)
        setJob(created)
        watch(created.id)
      } catch (err) {
        setError(err.message)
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
