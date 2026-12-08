import { useCallback, useState } from 'react'
import { errorMessage, getLookup, startLookup } from '../api'
import { LOOKUP_POLL_INTERVAL_MS } from '../constants'
import type { LookupResponse, VideoInfo } from '../types/api'
import { usePoller } from './usePoller'

/** Vídeo encontrado e o link exato que foi buscado. */
export interface FoundVideo {
  url: string
  info: VideoInfo
}

export interface VideoSearch {
  video: FoundVideo | null
  searching: boolean
  progress: number
  error: string
  search: (url: string) => Promise<void>
}

/**
 * Busca as informações de um vídeo mostrando o percentual da busca, e guarda o
 * link exato que foi buscado.
 */
export function useVideoSearch(): VideoSearch {
  const [video, setVideo] = useState<FoundVideo | null>(null)
  const [searching, setSearching] = useState(false)
  const [progress, setProgress] = useState(0)
  const [error, setError] = useState('')
  const poller = usePoller(LOOKUP_POLL_INTERVAL_MS)

  const fail = useCallback((message: string) => {
    setError(message)
    setSearching(false)
  }, [])

  const search = useCallback(
    async (url: string) => {
      poller.stop()
      setVideo(null)
      setError('')
      setProgress(0)
      setSearching(true)
      /** Aplica o estado da busca; retorna true quando terminou. */
      const apply = (lookup: LookupResponse): boolean => {
        setProgress(lookup.progress)
        if (lookup.status === 'DONE' && lookup.info) {
          setVideo({ url, info: lookup.info })
          setSearching(false)
          return true
        }
        // ERROR, ou DONE sem info (não deveria acontecer).
        if (lookup.status !== 'RUNNING') {
          fail(lookup.error || 'Não encontramos esse vídeo. Tente de novo')
          return true
        }
        return false
      }

      try {
        const lookup = await startLookup(url)
        // Vídeo já buscado há pouco: o servidor responde pronto na hora (cache).
        if (apply(lookup)) return
        poller.start(() => getLookup(lookup.id), apply, (err) => fail(errorMessage(err)))
      } catch (err) {
        fail(errorMessage(err))
      }
    },
    [poller, fail],
  )

  return { video, searching, progress, error, search }
}
