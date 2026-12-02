import { useCallback, useState } from 'react'
import { getLookup, startLookup } from '../api'
import { LOOKUP_POLL_INTERVAL_MS } from '../constants'
import { usePoller } from './usePoller'

/**
 * Busca as informações de um vídeo mostrando o percentual da busca, e guarda o
 * link exato que foi buscado.
 */
export function useVideoSearch() {
  const [video, setVideo] = useState(null) // { url, info }
  const [searching, setSearching] = useState(false)
  const [progress, setProgress] = useState(0)
  const [error, setError] = useState('')
  const poller = usePoller(LOOKUP_POLL_INTERVAL_MS)

  const fail = useCallback((message) => {
    setError(message)
    setSearching(false)
  }, [])

  const search = useCallback(
    async (url) => {
      poller.stop()
      setVideo(null)
      setError('')
      setProgress(0)
      setSearching(true)
      try {
        const lookup = await startLookup(url)
        setProgress(lookup.progress)
        poller.start(
          () => getLookup(lookup.id),
          (current) => {
            setProgress(current.progress)
            if (current.status === 'DONE') {
              setVideo({ url, info: current.info })
              setSearching(false)
              return true
            }
            if (current.status === 'ERROR') {
              fail(current.error || 'Não encontramos esse vídeo. Tente de novo')
              return true
            }
            return false
          },
          (err) => fail(err.message),
        )
      } catch (err) {
        fail(err.message)
      }
    },
    [poller, fail],
  )

  return { video, searching, progress, error, search }
}
