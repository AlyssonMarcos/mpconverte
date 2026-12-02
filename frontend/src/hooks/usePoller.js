import { useCallback, useEffect, useMemo, useRef } from 'react'

/**
 * Consulta algo periodicamente até terminar.
 *
 * Encadeia setTimeout (e não setInterval) para nunca haver duas consultas ao mesmo
 * tempo, e cada rodada tem um número: respostas de uma rodada antiga são descartadas.
 */
export function usePoller(intervalMs) {
  const state = useRef({ timer: null, round: 0 })

  const stop = useCallback(() => {
    clearTimeout(state.current.timer)
    state.current.round += 1
  }, [])

  useEffect(() => stop, [stop])

  /**
   * @param fetchNext função que busca o estado atual
   * @param onResult recebe o estado; retorna true quando terminou
   * @param onError recebe o erro da consulta (e a consulta para)
   */
  const start = useCallback(
    (fetchNext, onResult, onError) => {
      stop()
      const round = state.current.round
      const isStale = () => round !== state.current.round

      const tick = async () => {
        try {
          const result = await fetchNext()
          if (isStale()) return
          if (!onResult(result)) state.current.timer = setTimeout(tick, intervalMs)
        } catch (err) {
          if (!isStale()) onError(err)
        }
      }
      state.current.timer = setTimeout(tick, intervalMs)
    },
    [intervalMs, stop],
  )

  return useMemo(() => ({ start, stop }), [start, stop])
}
