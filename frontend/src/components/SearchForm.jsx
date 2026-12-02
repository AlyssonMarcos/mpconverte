import { useState } from 'react'

export function SearchForm({ onSearch, loading, disabled }) {
  const [url, setUrl] = useState('')

  function handleSubmit(event) {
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
          placeholder="https://www.youtube.com/watch?v=…"
          value={url}
          onChange={(event) => setUrl(event.target.value)}
          required
        />
        <button className="button button--ink" type="submit" disabled={loading || disabled}>
          {loading ? 'Buscando…' : 'Buscar vídeo'}
        </button>
      </div>
    </form>
  )
}
