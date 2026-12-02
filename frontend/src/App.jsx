import { InfoSections } from './components/InfoSections'
import { SearchForm } from './components/SearchForm'
import { VideoPanel } from './components/VideoPanel'
import { useDownloadJob } from './hooks/useDownloadJob'
import { useVideoSearch } from './hooks/useVideoSearch'

export default function App() {
  const { video, searching, progress, error: searchError, search } = useVideoSearch()
  const download = useDownloadJob()
  const error = searchError || download.error

  function handleSearch(url) {
    download.reset()
    search(url)
  }

  function handleDownload({ format, quality }) {
    // Usa o link buscado, não o texto atual do campo (que pode ter sido editado).
    download.start({ url: video.url, format, quality })
  }

  return (
    <main className="page">
      <header className="masthead">
        <h1 className="masthead__brand">MP Converte</h1>
        <p className="masthead__lede">Cole um link do YouTube e baixe o vídeo em MP4 ou só o áudio em MP3.</p>
      </header>

      <SearchForm
        onSearch={handleSearch}
        searching={searching}
        progress={progress}
        disabled={download.inProgress}
      />

      {error && (
        <p className="alert" role="alert">
          {error}
        </p>
      )}

      {video && (
        <VideoPanel key={video.url} info={video.info} download={download} onDownload={handleDownload} />
      )}

      <InfoSections />

      <footer className="footnote">
        MP Converte usa o{' '}
        <a href="https://github.com/yt-dlp/yt-dlp" target="_blank" rel="noreferrer">
          yt-dlp
        </a>
        , software livre de código aberto. Não temos ligação com o YouTube nem com o Google.
      </footer>
    </main>
  )
}
