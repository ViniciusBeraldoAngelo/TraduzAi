import { ApiError } from '../api/client'

/** Texto amigável para um erro da API (ou de validação local). */
export function errorText(error: unknown): string {
  if (error instanceof ApiError) {
    const fields = error.problem.fields
    if (fields && Object.keys(fields).length > 0) {
      return Object.entries(fields)
        .map(([field, message]) => `${field}: ${message}`)
        .join(' · ')
    }
    return error.message
  }
  if (error instanceof Error) {
    return error.message
  }
  return 'Algo deu errado. Tente de novo.'
}
