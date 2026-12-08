import { SearchForm } from './components/SearchForm'
import { VideoPanel } from './components/VideoPanel'
import { useDownloadJob } from './hooks/useDownloadJob'
import { useVideoSearch } from './hooks/useVideoSearch'
import type { DownloadChoice, MediaFormat } from './types/api'

interface AppProps {
  initialFormat: MediaFormat
}

/** A ferramenta (busca, qualidades e download). O conteúdo da página vem do HTML estático. */
export default function App({ initialFormat }: AppProps) {
  const { video, searching, progress, error: searchError, search } = useVideoSearch()
  const download = useDownloadJob()
  const error = searchError || download.error

  function handleSearch(url: string) {
    download.reset()
    search(url)
  }

  function handleDownload({ format, quality }: DownloadChoice) {
    // Usa o link buscado, não o texto atual do campo (que pode ter sido editado).
    if (video) download.start({ url: video.url, format, quality })
  }

  return (
    <>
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
        <VideoPanel
          key={video.url}
          info={video.info}
          initialFormat={initialFormat}
          download={download}
          onDownload={handleDownload}
        />
      )}
    </>
  )
}
