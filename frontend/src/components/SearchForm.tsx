import { useState } from 'react'
import type { FormEvent } from 'react'
import { LevelMeter } from './LevelMeter'

interface SearchFormProps {
  onSearch: (url: string) => void
  searching: boolean
  progress: number
  disabled: boolean
}

export function SearchForm({ onSearch, searching, progress, disabled }: SearchFormProps) {
  const [url, setUrl] = useState('')

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const trimmed = url.trim()
    if (trimmed) onSearch(trimmed)
  }

  return (
    <form className="search" onSubmit={handleSubmit}>
      <label className="search__label" htmlFor="video-url">
        Link do vídeo
      </label>
      <div className="search__slot">
        <input
          id="video-url"
          className="search__input"
          type="url"
          inputMode="url"
          autoComplete="off"
          placeholder="https://…"
          value={url}
          onChange={(event) => setUrl(event.target.value)}
          readOnly={searching}
          required
        />
        <button className="button button--primary" type="submit" disabled={searching || disabled}>
          Buscar vídeo
        </button>
      </div>

      {searching && (
        <div className="search__progress" aria-live="polite">
          <LevelMeter progress={progress} label="Andamento da busca" />
          <p className="search__status">Buscando vídeo {Math.round(progress)}%</p>
        </div>
      )}
    </form>
  )
}
