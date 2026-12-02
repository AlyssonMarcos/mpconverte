import { useCallback, useState } from 'react'
import { getVideoInfo } from '../api'

/** Busca as informações de um vídeo e guarda o link exato que foi buscado. */
export function useVideoSearch() {
  const [video, setVideo] = useState(null) // { url, info }
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const search = useCallback(async (url) => {
    setVideo(null)
    setError('')
    setLoading(true)
    try {
      setVideo({ url, info: await getVideoInfo(url) })
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }, [])

  return { video, loading, error, search }
}
