export interface Topic {
  id: number
  slug: string
  name: string
  selected: boolean
}

export type SourceType = 'GUARDIAN' | 'RSS' | 'MANUAL'

export interface Source {
  id: number
  name: string
  type: SourceType
  endpoint: string | null
  externalSection: string | null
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
  externalSection?: string
  topicId: number
  fetchIntervalMin?: number
}

export interface UpdateSourceInput {
  name?: string
  endpoint?: string
  externalSection?: string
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
