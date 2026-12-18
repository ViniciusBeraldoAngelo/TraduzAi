import type { IngestionResult } from '../api/types'

export function formatDate(value: string | null, withTime = false): string {
  if (!value) return ''
  return new Date(value).toLocaleString('pt-BR', withTime ? { dateStyle: 'short', timeStyle: 'short' } : { dateStyle: 'medium' })
}

/** Resumo de uma busca de várias fontes, para mostrar ao usuário. */
export function describeIngestion(results: IngestionResult[]): string {
  if (results.length === 0) return 'Nenhuma fonte ativa para buscar.'
  const created = results.reduce((sum, r) => sum + r.articlesCreated, 0)
  const failed = results.filter((r) => !r.success)
  let text = `${created} ${created === 1 ? 'artigo novo' : 'artigos novos'} de ${results.length} ${results.length === 1 ? 'fonte' : 'fontes'}.`
  if (failed.length > 0) {
    text += ` Falharam: ${failed.map((r) => `${r.sourceName} (${r.error})`).join('; ')}.`
  }
  return text
}
