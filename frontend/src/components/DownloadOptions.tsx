import { fileUrl } from '../api'
import { describeJob, formatApproxSize, formatResolution } from '../lib/format'
import { LevelMeter } from './LevelMeter'
import type { DownloadJob } from '../hooks/useDownloadJob'
import type { DownloadChoice, MediaFormat, VideoQuality } from '../types/api'

interface DownloadOption {
  key: string
  label: string
  detail: string | null
  request: DownloadChoice
}

interface DownloadOptionsProps {
  format: MediaFormat
  qualities: VideoQuality[]
  download: DownloadJob
  activeKey: string | null
  onDownload: (key: string, choice: DownloadChoice) => void
}

/** Linhas que podem ser baixadas no formato escolhido. */
function optionsFor(format: MediaFormat, qualities: VideoQuality[]): DownloadOption[] {
  if (format === 'MP3') {
    return [{ key: 'mp3', label: 'Áudio MP3', detail: 'Melhor qualidade', request: { format, quality: null } }]
  }
  if (qualities.length === 0) {
    return [{ key: 'best', label: 'Melhor disponível', detail: null, request: { format, quality: null } }]
  }
  return qualities.map((quality) => ({
    key: `mp4-${quality.maxHeight}`,
    label: formatResolution(quality.resolution),
    detail: formatApproxSize(quality.approxBytes),
    request: { format, quality: quality.maxHeight },
  }))
}

export function DownloadOptions({ format, qualities, download, activeKey, onDownload }: DownloadOptionsProps) {
  const { job, starting, inProgress } = download

  return (
    <ul className="options" aria-label={format === 'MP3' ? 'Áudio disponível' : 'Qualidades disponíveis'}>
      {optionsFor(format, qualities).map((option) => {
        const isActive = option.key === activeKey
        return (
          <li key={option.key} className={`options__row${isActive ? ' options__row--active' : ''}`}>
            <span className="options__label">{option.label}</span>
            <span className="options__detail">{option.detail}</span>
            <button
              className="button button--primary button--small"
              onClick={() => onDownload(option.key, option.request)}
              disabled={inProgress}
              aria-label={`Baixar ${option.label}`}
            >
              {isActive && starting ? 'Preparando…' : 'Baixar'}
            </button>

            {isActive && job && job.status !== 'ERROR' && (
              <div className="options__progress" aria-live="polite">
                <LevelMeter
                  progress={job.progress}
                  active={job.status === 'PROCESSING'}
                  label={`Andamento do download ${option.label}`}
                />
                <p className="options__status">
                  {describeJob(job)}
                  {job.status === 'DONE' && (
                    <>
                      {'. '}
                      <a href={fileUrl(job.id)}>Baixar o arquivo de novo</a>
                    </>
                  )}
                </p>
              </div>
            )}
          </li>
        )
      })}
    </ul>
  )
}
