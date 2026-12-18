import { api } from './client'
import type { CreateSourceInput, Source, UpdateSourceInput } from './types'

export const listSources = () => api<Source[]>('/sources')

export const createSource = (input: CreateSourceInput) =>
  api<Source>('/sources', { method: 'POST', body: JSON.stringify(input) })

export const updateSource = (id: number, input: UpdateSourceInput) =>
  api<Source>(`/sources/${id}`, { method: 'PATCH', body: JSON.stringify(input) })
