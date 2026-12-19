import { api } from './client'

export interface AppSettings {
  dailyGoal: number
}

export const getSettings = () => api<AppSettings>('/settings')

export const updateSettings = (settings: AppSettings) =>
  api<AppSettings>('/settings', { method: 'PUT', body: JSON.stringify(settings) })
