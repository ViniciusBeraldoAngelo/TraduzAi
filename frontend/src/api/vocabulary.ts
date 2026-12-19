import { api } from './client'

export interface VocabularyItem {
  id: number
  term: string
  translation: string
  exampleSentence: string | null
  createdAt: string
}

export const listVocabulary = () => api<VocabularyItem[]>('/vocabulary')

export const addVocabulary = (term: string, translation: string, exampleSentence?: string | null) =>
  api<VocabularyItem>('/vocabulary', {
    method: 'POST',
    body: JSON.stringify({ term, translation, exampleSentence: exampleSentence ?? undefined }),
  })

export const deleteVocabulary = (id: number) => api<void>(`/vocabulary/${id}`, { method: 'DELETE' })
