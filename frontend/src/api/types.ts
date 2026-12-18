export interface Topic {
  id: number
  slug: string
  name: string
  selected: boolean
}

export type SourceType = 'RSS' | 'MANUAL'

export interface Source {
  id: number
  name: string
  type: SourceType
  endpoint: string | null
  topicId: number | null
  topicName: string | null
  active: boolean
  fetchIntervalMin: number
  lastFetchedAt: string | null
}

export interface CreateSourceInput {
  name: string
  type: Exclude<SourceType, 'MANUAL'>
  endpoint?: string
  topicId: number
  fetchIntervalMin?: number
}

export interface UpdateSourceInput {
  name?: string
  endpoint?: string
  topicId?: number
  active?: boolean
  fetchIntervalMin?: number
}

/** Formato de erro da API (RFC 9457 / ProblemDetail do Spring). */
export interface ApiProblem {
  status: number
  title?: string
  detail?: string
  fields?: Record<string, string>
}

export type ContentLevel = 'FULL' | 'SUMMARY'

export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface ArticleSummary {
  id: number
  title: string
  author: string | null
  summary: string | null
  externalUrl: string | null
  sourceName: string
  topicId: number
  topicName: string
  contentLevel: ContentLevel
  publishedAt: string | null
}

export interface Paragraph {
  id: number
  position: number
  text: string
}

export interface ArticleDetail extends ArticleSummary {
  fetchedAt: string
  paragraphs: Paragraph[]
}

export interface ManualArticleInput {
  title: string
  author?: string
  url?: string
  topicId: number
  text: string
}

export interface IngestionResult {
  sourceId: number
  sourceName: string
  success: boolean
  itemsFound: number
  articlesCreated: number
  error: string | null
}
