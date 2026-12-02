import { useEffect, useRef, useState } from 'react'
import { fileUrl, getDownload, getVideoInfo, startDownload } from './api'

const QUALITIES = [
  { value: null, label: 'Melhor disponível' },
  { value: 2160, label: '4K (2160p)' },
  { value: 1440, label: '1440p' },
  { value: 1080, label: '1080p' },
  { value: 720, label: '720p' },
  { value: 480, label: '480p' },
  { value: 360, label: '360p' },
]

const STATUS_LABEL = {
  QUEUED: 'Na fila…',
  DOWNLOADING: 'Baixando…',
  PROCESSING: 'Processando…',
  DONE: 'Pronto!',
  ERROR: 'Erro',
}

function formatDuration(seconds) {
  if (seconds == null) return ''
  const h = Math.floor(seconds / 3600)
  const m = Math.floor((seconds % 3600) / 60)
  const s = String(seconds % 60).padStart(2, '0')
  return h > 0 ? `${h}:${String(m).padStart(2, '0')}:${s}` : `${m}:${s}`
}

export default function App() {
  const [url, setUrl] = useState('')
  // Link do video mostrado no card: o campo de texto pode ter sido editado depois da busca.
  const [videoUrl, setVideoUrl] = useState('')
  const [info, setInfo] = useState(null)
  const [format, setFormat] = useState('MP4')
  const [quality, setQuality] = useState(720)
  const [job, setJob] = useState(null)
  const [starting, setStarting] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  // timer: proximo polling agendado | run: incrementa para descartar respostas de pollings antigos
  const pollRef = useRef({ timer: null, run: 0 })

  const stopPolling = () => {
    clearTimeout(pollRef.current.timer)
    pollRef.current.run += 1
  }

  useEffect(() => stopPolling, [])

  const reset = () => {
    stopPolling()
    setInfo(null)
    setVideoUrl('')
    setJob(null)
    setError('')
  }

  async function handleSearch(e) {
    e.preventDefault()
    const searched = url.trim()
    if (!searched) return
    reset()
    setLoading(true)
    try {
      setInfo(await getVideoInfo(searched))
      setVideoUrl(searched)
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  // Encadeia setTimeout (e nao setInterval) para nunca haver duas consultas ao mesmo tempo:
  // com setInterval, respostas lentas se sobrepunham e o arquivo podia ser baixado duas vezes.
  function pollJob(id) {
    const run = pollRef.current.run
    const tick = async () => {
      try {
        const current = await getDownload(id)
        if (run !== pollRef.current.run) return
        setJob(current)
        if (current.status === 'DONE') {
          window.location.href = fileUrl(current.id)
        } else if (current.status === 'ERROR') {
          setError(current.error || 'Falha no download')
        } else {
          pollRef.current.timer = setTimeout(tick, 1000)
        }
      } catch (err) {
        if (run !== pollRef.current.run) return
        setError(err.message)
      }
    }
    pollRef.current.timer = setTimeout(tick, 1000)
  }

  async function handleDownload() {
    if (starting) return
    stopPolling()
    setError('')
    setStarting(true)
    try {
      const created = await startDownload(videoUrl, format, quality)
      setJob(created)
      pollJob(created.id)
    } catch (err) {
      setError(err.message)
    } finally {
      setStarting(false)
    }
  }

  const busy = starting || (job && !['DONE', 'ERROR'].includes(job.status))

  return (
    <main className="container">
      <header>
        <h1>MP Converte</h1>
        <p className="subtitle">Baixe vídeos do YouTube em MP4 ou extraia o áudio em MP3.</p>
      </header>

      <form className="search" onSubmit={handleSearch}>
        <input
          type="url"
          placeholder="Cole o link do YouTube aqui"
          value={url}
          onChange={(e) => setUrl(e.target.value)}
          required
        />
        <button type="submit" disabled={loading || busy}>
          {loading ? 'Buscando…' : 'Buscar'}
        </button>
      </form>

      {error && <div className="alert">{error}</div>}

      {info && (
        <section className="card">
          {info.thumbnail && <img src={info.thumbnail} alt="" className="thumb" />}
          <div className="details">
            <h2>{info.title}</h2>
            <p className="meta">
              {info.uploader}
              {info.durationSeconds != null && ` · ${formatDuration(info.durationSeconds)}`}
            </p>

            <div className="options">
              <div className="toggle">
                {['MP4', 'MP3'].map((f) => (
                  <button
                    key={f}
                    type="button"
                    className={format === f ? 'active' : ''}
                    onClick={() => setFormat(f)}
                    disabled={busy}
                  >
                    {f === 'MP4' ? 'Vídeo (MP4)' : 'Áudio (MP3)'}
                  </button>
                ))}
              </div>

              {format === 'MP4' && (
                <select
                  value={quality ?? ''}
                  onChange={(e) => setQuality(e.target.value ? Number(e.target.value) : null)}
                  disabled={busy}
                >
                  {QUALITIES.map((q) => (
                    <option key={q.label} value={q.value ?? ''}>
                      {q.label}
                    </option>
                  ))}
                </select>
              )}
            </div>

            <button className="primary" onClick={handleDownload} disabled={busy}>
              {starting ? 'Iniciando…' : busy ? STATUS_LABEL[job.status] : 'Baixar'}
            </button>

            {job && (
              <div className="progress">
                <div className="bar">
                  <div className="fill" style={{ width: `${job.progress}%` }} />
                </div>
                <span>
                  {STATUS_LABEL[job.status]} {job.status === 'DOWNLOADING' && `${job.progress.toFixed(0)}%`}
                </span>
                {job.status === 'DONE' && (
                  <a href={fileUrl(job.id)} className="again">
                    Baixar novamente {job.fileName && `(${job.fileName})`}
                  </a>
                )}
              </div>
            )}
          </div>
        </section>
      )}

      <footer>
        Use apenas para conteúdo que você tem direito de baixar. Respeite os direitos autorais e os
        termos do YouTube.
      </footer>
    </main>
  )
}
