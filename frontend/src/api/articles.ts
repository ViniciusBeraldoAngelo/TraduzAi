import { api } from './client'
import type { ArticleDetail, ArticleSummary, ManualArticleInput, Page } from './types'

export function listArticles(params: { topicId?: number; page?: number; size?: number }) {
  const query = new URLSearchParams()
  if (params.topicId) query.set('topicId', String(params.topicId))
  query.set('page', String(params.page ?? 0))
  query.set('size', String(params.size ?? 20))
  return api<Page<ArticleSummary>>(`/articles?${query}`)
}

export const getArticle = (id: number) => api<ArticleDetail>(`/articles/${id}`)

export const createManualArticle = (input: ManualArticleInput) =>
  api<ArticleDetail>('/articles/manual', { method: 'POST', body: JSON.stringify(input) })

export const replaceArticleContent = (id: number, text: string) =>
  api<ArticleDetail>(`/articles/${id}/content`, { method: 'PUT', body: JSON.stringify({ text }) })
