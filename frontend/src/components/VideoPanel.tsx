import { useState } from 'react'
import type { DownloadJob } from '../hooks/useDownloadJob'
import { formatDuration } from '../lib/format'
import { DownloadOptions } from './DownloadOptions'
import { FormatPicker } from './FormatPicker'
import type { DownloadChoice, MediaFormat, VideoInfo } from '../types/api'

interface VideoPanelProps {
  info: VideoInfo
  initialFormat?: MediaFormat
  download: DownloadJob
  onDownload: (choice: DownloadChoice) => void
}

export function VideoPanel({ info, initialFormat = 'MP4', download, onDownload }: VideoPanelProps) {
  const [format, setFormat] = useState(initialFormat)
  const [activeKey, setActiveKey] = useState<string | null>(null)
  const duration = formatDuration(info.durationSeconds)

  function handleDownload(key: string, request: DownloadChoice) {
    setActiveKey(key)
    onDownload(request)
  }

  return (
    <section className="panel" aria-labelledby="video-title">
      <div className="panel__header">
        {info.thumbnail && <img className="panel__thumb" src={info.thumbnail} alt="" />}
        <div className="panel__heading">
          <h2 id="video-title" className="panel__title">
            {info.title}
          </h2>
          <div className="panel__meta">
            {info.uploader && <span>{info.uploader}</span>}
            {duration && <span className="panel__duration">{duration}</span>}
          </div>
          <FormatPicker format={format} onChange={setFormat} disabled={download.inProgress} />
        </div>
      </div>

      <DownloadOptions
        format={format}
        qualities={info.qualities ?? []}
        download={download}
        activeKey={activeKey}
        onDownload={handleDownload}
      />
    </section>
  )
}
