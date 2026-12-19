import { api } from './client'
import type { DailyGoal, Direction } from './practice'
import type { ErrorType } from '../practice/types'

export interface DayStat {
  date: string
  paragraphs: number
  attempts: number
  averageScore: number | null
}

export interface ErrorStat {
  type: ErrorType
  label: string
  count: number
  latest: { excerpt: string; correction: string | null; explanation: string } | null
}

export interface StatsSummary {
  days: number
  direction: Direction | null
  today: DailyGoal
  streak: { current: number; best: number; practicedToday: boolean }
  period: { attempts: number; paragraphs: number; averageScore: number | null; practicedDays: number }
  vocabularyCount: number
  daily: DayStat[]
  errors: ErrorStat[]
}

export const getStats = (days: number, direction?: Direction) =>
  api<StatsSummary>(`/stats/summary?days=${days}${direction ? `&direction=${direction}` : ''}`)
