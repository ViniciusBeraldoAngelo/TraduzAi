import { api } from './client'
import type { Page } from './types'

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
  unit: 'PARAGRAPH' | 'ARTICLE'
  paragraphCount: number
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
  wholeArticle: { draft: string | null; draftUpdatedAt: string | null; attempts: ApiAttempt[] }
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

export const saveArticleDraft = (articleId: number, direction: Direction, text: string) =>
  api<{ updatedAt: string | null }>('/practice/article-drafts', {
    method: 'PUT',
    body: JSON.stringify({ articleId, direction, text }),
  })

export const submitArticleAttempt = (articleId: number, direction: Direction, text: string, helpUsedCount: number) =>
  api<{ attempt: ApiAttempt; dailyGoal: DailyGoal }>('/practice/article-attempts', {
    method: 'POST',
    body: JSON.stringify({ articleId, direction, text, helpUsedCount }),
  })

export const saveVocabulary = (term: string, translation: string, attemptId?: number) =>
  api<{ id: number }>('/vocabulary', {
    method: 'POST',
    body: JSON.stringify({ term, translation, attemptId }),
  })

export interface HistoryItem {
  articleId: number | null
  articleTitle: string
  sourceText: string
  attemptNumber: number
  previousScore: number | null
  attempt: Omit<ApiAttempt, 'paragraphId'> & { paragraphId: number | null }
}

export const getHistory = (params: { direction?: Direction; page: number; size?: number }) => {
  const query = new URLSearchParams({ page: String(params.page), size: String(params.size ?? 20) })
  if (params.direction) query.set('direction', params.direction)
  return api<Page<HistoryItem>>(`/practice/attempts?${query}`)
}
