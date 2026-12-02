async function request(path, options = {}) {
  const res = await fetch(`/api${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  })
  const body = await res.json().catch(() => null)
  if (!res.ok) {
    throw new Error(body?.detail || `Erro ${res.status}`)
  }
  return body
}

export const startLookup = (url) =>
  request('/videos/lookups', { method: 'POST', body: JSON.stringify({ url }) })

export const getLookup = (id) => request(`/videos/lookups/${id}`)

export const startDownload = (url, format, quality) =>
  request('/downloads', {
    method: 'POST',
    body: JSON.stringify({ url, format, quality: format === 'MP4' ? quality : null }),
  })

export const getDownload = (id) => request(`/downloads/${id}`)

export const fileUrl = (id) => `/api/downloads/${id}/file`
