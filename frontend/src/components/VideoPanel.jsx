import { useState } from 'react'
import { formatDuration } from '../lib/format'
import { DownloadOptions } from './DownloadOptions'
import { FormatPicker } from './FormatPicker'

export function VideoPanel({ info, initialFormat = 'MP4', download, onDownload }) {
  const [format, setFormat] = useState(initialFormat)
  const [activeKey, setActiveKey] = useState(null)
  const duration = formatDuration(info.durationSeconds)

  function handleDownload(key, request) {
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
