import { api } from './client'
import type { CreateSourceInput, IngestionResult, Source, UpdateSourceInput } from './types'

export const listSources = () => api<Source[]>('/sources')

export const createSource = (input: CreateSourceInput) =>
  api<Source>('/sources', { method: 'POST', body: JSON.stringify(input) })

export const updateSource = (id: number, input: UpdateSourceInput) =>
  api<Source>(`/sources/${id}`, { method: 'PATCH', body: JSON.stringify(input) })

export const fetchSource = (id: number) => api<IngestionResult>(`/sources/${id}/fetch`, { method: 'POST' })

export const fetchAllSources = () => api<IngestionResult[]>('/sources/fetch', { method: 'POST' })
