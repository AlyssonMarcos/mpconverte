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
  const [info, setInfo] = useState(null)
  const [format, setFormat] = useState('MP4')
  const [quality, setQuality] = useState(720)
  const [job, setJob] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const pollRef = useRef(null)

  useEffect(() => () => clearInterval(pollRef.current), [])

  const reset = () => {
    clearInterval(pollRef.current)
    setInfo(null)
    setJob(null)
    setError('')
  }

  async function handleSearch(e) {
    e.preventDefault()
    if (!url.trim()) return
    reset()
    setLoading(true)
    try {
      setInfo(await getVideoInfo(url.trim()))
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  async function handleDownload() {
    setError('')
    try {
      const created = await startDownload(url.trim(), format, quality)
      setJob(created)
      clearInterval(pollRef.current)
      pollRef.current = setInterval(async () => {
        try {
          const current = await getDownload(created.id)
          setJob(current)
          if (current.status === 'DONE') {
            clearInterval(pollRef.current)
            window.location.href = fileUrl(current.id)
          } else if (current.status === 'ERROR') {
            clearInterval(pollRef.current)
            setError(current.error || 'Falha no download')
          }
        } catch (err) {
          clearInterval(pollRef.current)
          setError(err.message)
        }
      }, 1000)
    } catch (err) {
      setError(err.message)
    }
  }

  const busy = job && !['DONE', 'ERROR'].includes(job.status)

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
              {busy ? STATUS_LABEL[job.status] : 'Baixar'}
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
