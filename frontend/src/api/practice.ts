import { api } from './client'

export type Direction = 'EN_PT' | 'PT_EN'

export interface ApiTerm {
  term: string
  translation: string
}

export interface ApiAttempt {
  id: number
  paragraphId: number
  direction: Direction
  text: string
  score: number
  errors: { type: string; excerpt: string; correction: string; explanation: string }[]
  suggestedTranslation: string
  vocabulary: ApiTerm[]
  helpUsedCount: number
  createdAt: string
}

export interface DailyGoal {
  done: number
  goal: number
}

export interface PracticeSession {
  articleId: number
  title: string
  author: string | null
  sourceName: string
  externalUrl: string | null
  direction: Direction
  paragraphs: {
    id: number
    position: number
    sourceText: string
    draft: string | null
    draftUpdatedAt: string | null
    attempts: ApiAttempt[]
  }[]
  dailyGoal: DailyGoal
}

export const getPracticeSession = (articleId: number, direction: Direction) =>
  api<PracticeSession>(`/articles/${articleId}/practice?direction=${direction}`)

export const getGlossary = (articleId: number, lang: 'EN' | 'PT') =>
  api<{ paragraphId: number; terms: ApiTerm[] }[]>(`/articles/${articleId}/glossary?lang=${lang}`)

export const saveDraft = (paragraphId: number, direction: Direction, text: string) =>
  api<{ updatedAt: string | null }>('/practice/drafts', {
    method: 'PUT',
    body: JSON.stringify({ paragraphId, direction, text }),
  })

export const submitAttempt = (paragraphId: number, direction: Direction, text: string, helpUsedCount: number) =>
  api<{ attempt: ApiAttempt; dailyGoal: DailyGoal }>('/practice/attempts', {
    method: 'POST',
    body: JSON.stringify({ paragraphId, direction, text, helpUsedCount }),
  })

export const saveVocabulary = (term: string, translation: string, attemptId?: number) =>
  api<{ id: number }>('/vocabulary', {
    method: 'POST',
    body: JSON.stringify({ term, translation, attemptId }),
  })
