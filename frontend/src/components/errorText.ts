import { ApiError } from '../api/client'

/**
 * Texto amigável para um erro da API (ou de validação local). As mensagens do
 * back-end vêm em português; as genéricas usam o texto passado pelo idioma.
 */
export function errorText(error: unknown, fallback = 'Algo deu errado. Tente de novo.', offline?: string): string {
  if (error instanceof ApiError) {
    const fields = error.problem.fields
    if (fields && Object.keys(fields).length > 0) {
      return Object.entries(fields)
        .map(([field, message]) => `${field}: ${message}`)
        .join(' · ')
    }
    if (error.problem.status === 0 && offline) return offline
    return error.message
  }
  if (error instanceof Error) {
    return error.message
  }
  return fallback
}
