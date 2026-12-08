import type { DownloadRequest, JobResponse, LookupResponse } from './types/api'

const isRecord = (value: unknown): value is Record<string, unknown> =>
  typeof value === 'object' && value !== null

// Confere o que a tela usa para decidir; o resto segue o contrato do backend (types/api.ts).
const hasProgress = (body: Record<string, unknown>): boolean =>
  typeof body.id === 'string' && typeof body.status === 'string' && typeof body.progress === 'number'

const isLookup = (body: unknown): body is LookupResponse =>
  isRecord(body) && hasProgress(body) && (body.info === null || isRecord(body.info))

const isJob = (body: unknown): body is JobResponse =>
  isRecord(body) && hasProgress(body) && typeof body.format === 'string'

async function request<T>(path: string, isValid: (body: unknown) => body is T, options: RequestInit = {}): Promise<T> {
  const res = await fetch(`/api${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  })
  const body: unknown = await res.json().catch(() => null)
  if (!res.ok) {
    const detail = isRecord(body) && typeof body.detail === 'string' ? body.detail : ''
    throw new Error(detail || `Erro ${res.status}`)
  }
  if (!isValid(body)) throw new Error('Resposta inesperada do servidor. Tente de novo')
  return body
}

/** Mensagem para mostrar ao usuário a partir de um erro capturado. */
export const errorMessage = (err: unknown): string => (err instanceof Error ? err.message : String(err))

export const startLookup = (url: string): Promise<LookupResponse> =>
  request('/videos/lookups', isLookup, { method: 'POST', body: JSON.stringify({ url }) })

export const getLookup = (id: string): Promise<LookupResponse> => request(`/videos/lookups/${id}`, isLookup)

export const startDownload = ({ url, format, quality }: DownloadRequest): Promise<JobResponse> =>
  request('/downloads', isJob, {
    method: 'POST',
    body: JSON.stringify({ url, format, quality: format === 'MP4' ? quality : null }),
  })

export const getDownload = (id: string): Promise<JobResponse> => request(`/downloads/${id}`, isJob)

export const fileUrl = (id: string): string => `/api/downloads/${id}/file`
