import type { IngestionResult } from '../api/types'
import type { MessageKey } from '../i18n/messages'

type Translate = (key: MessageKey, params?: Record<string, string | number>) => string

/** Resumo de uma busca de várias fontes, para mostrar ao usuário. */
export function describeIngestion(results: IngestionResult[], t: Translate): string {
  if (results.length === 0) return t('feed.ingest.none')
  const created = results.reduce((sum, r) => sum + r.articlesCreated, 0)
  const failed = results.filter((r) => !r.success)
  let text = t('feed.ingest.result', { created, sources: results.length })
  if (failed.length > 0) {
    text += ` ${t('feed.ingest.failed', { list: failed.map((r) => `${r.sourceName} (${r.error})`).join('; ') })}`
  }
  return text
}
