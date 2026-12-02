import { useCallback, useEffect, useRef, useState } from 'react'
import { fileUrl, getDownload, startDownload } from '../api'
import { FINISHED_STATUSES, POLL_INTERVAL_MS } from '../constants'

/**
 * Inicia um download e acompanha o andamento até terminar. Quando fica pronto,
 * o navegador baixa o arquivo.
 *
 * O acompanhamento encadeia setTimeout (e não setInterval) para nunca haver duas
 * consultas ao mesmo tempo, e cada rodada tem um número: respostas de uma rodada
 * antiga são descartadas.
 */
export function useDownloadJob() {
  const [job, setJob] = useState(null)
  const [starting, setStarting] = useState(false)
  const [error, setError] = useState('')
  const polling = useRef({ timer: null, round: 0 })
  const startingRef = useRef(false)

  const stopPolling = useCallback(() => {
    clearTimeout(polling.current.timer)
    polling.current.round += 1
  }, [])

  useEffect(() => stopPolling, [stopPolling])

  const reset = useCallback(() => {
    stopPolling()
    setJob(null)
    setError('')
  }, [stopPolling])

  const watch = useCallback((id) => {
    const round = polling.current.round
    const isStale = () => round !== polling.current.round

    const tick = async () => {
      try {
        const current = await getDownload(id)
        if (isStale()) return
        setJob(current)
        if (current.status === 'DONE') {
          window.location.href = fileUrl(current.id)
        } else if (current.status === 'ERROR') {
          setError(current.error || 'O download falhou. Tente de novo')
        } else {
          polling.current.timer = setTimeout(tick, POLL_INTERVAL_MS)
        }
      } catch (err) {
        if (!isStale()) setError(err.message)
      }
    }
    polling.current.timer = setTimeout(tick, POLL_INTERVAL_MS)
  }, [])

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
