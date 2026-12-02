import { useState } from 'react'
import { fileUrl } from '../api'
import { DEFAULT_QUALITY } from '../constants'
import { describeJob, formatDuration } from '../lib/format'
import { FormatPicker } from './FormatPicker'
import { LevelMeter } from './LevelMeter'

export function VideoPanel({ info, download, onDownload }) {
  const [format, setFormat] = useState('MP4')
  const [quality, setQuality] = useState(DEFAULT_QUALITY)
  const { job, starting, inProgress } = download
  const duration = formatDuration(info.durationSeconds)

  return (
    <section className="panel" aria-labelledby="video-title">
      {info.thumbnail && <img className="panel__thumb" src={info.thumbnail} alt="" />}

      <div className="panel__body">
        <h2 id="video-title" className="panel__title">
          {info.title}
        </h2>
        <div className="panel__meta">
          {info.uploader && <span>{info.uploader}</span>}
          {duration && <span className="panel__duration">{duration}</span>}
        </div>

        <FormatPicker
          format={format}
          quality={quality}
          onFormatChange={setFormat}
          onQualityChange={setQuality}
          disabled={inProgress}
        />

        <button
          className="button button--primary panel__action"
          onClick={() => onDownload({ format, quality: format === 'MP4' ? quality : null })}
          disabled={inProgress}
        >
          {starting ? 'Preparando…' : `Baixar ${format}`}
        </button>

        {job && job.status !== 'ERROR' && (
          <div className="panel__progress" aria-live="polite">
            <LevelMeter progress={job.progress} active={job.status === 'PROCESSING'} label="Andamento do download" />
            <p className="panel__status">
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
      </div>
    </section>
  )
}
