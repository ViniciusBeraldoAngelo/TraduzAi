import { useEffect, useMemo, useRef, useState } from 'react'
import type { FormEvent } from 'react'

import { addVocabulary, deleteVocabulary, listVocabulary } from '../api/vocabulary'
import type { VocabularyItem } from '../api/vocabulary'
import { ErrorMessage } from '../components/ErrorMessage'
import { useI18n } from '../i18n/context'

/** Busca sem diferenciar maiúsculas nem acentos. */
function normalize(text: string): string {
  return text.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase()
}

export function VocabularyPage() {
  const { t, date } = useI18n()
  const [items, setItems] = useState<VocabularyItem[] | null>(null)
  const [query, setQuery] = useState('')
  const [error, setError] = useState<unknown>(null)
  const [removed, setRemoved] = useState<VocabularyItem | null>(null)
  const [term, setTerm] = useState('')
  const [translation, setTranslation] = useState('')
  const [adding, setAdding] = useState(false)
  const [formError, setFormError] = useState<unknown>(null)
  const termInput = useRef<HTMLInputElement>(null)

  useEffect(() => {
    listVocabulary().then(setItems).catch(setError)
  }, [])

  const filtered = useMemo(() => {
    if (!items) return []
    const q = normalize(query.trim())
    if (!q) return items
    return items.filter((item) => normalize(item.term).includes(q) || normalize(item.translation).includes(q))
  }, [items, query])

  const remove = async (item: VocabularyItem) => {
    setError(null)
    try {
      await deleteVocabulary(item.id)
      setItems((current) => current?.filter((i) => i.id !== item.id) ?? null)
      setRemoved(item)
    } catch (e) {
      setError(e)
    }
  }

  const undo = async () => {
    if (!removed) return
    setError(null)
    try {
      const restored = await addVocabulary(removed.term, removed.translation, removed.exampleSentence)
      setItems((current) => [restored, ...(current ?? [])])
      setRemoved(null)
    } catch (e) {
      setError(e)
    }
  }

  const add = async (event: FormEvent) => {
    event.preventDefault()
    if (!term.trim() || !translation.trim()) {
      setFormError(new Error(t('vocab.missing')))
      return
    }
    setAdding(true)
    setFormError(null)
    try {
      const saved = await addVocabulary(term.trim(), translation.trim())
      setItems((current) => [saved, ...(current ?? []).filter((i) => i.id !== saved.id)])
      setTerm('')
      setTranslation('')
      termInput.current?.focus()
    } catch (e) {
      setFormError(e)
    } finally {
      setAdding(false)
    }
  }

  return (
    <section>
      <div className="page-header">
        <h1>{t('vocab.title')}</h1>
        {items && items.length > 0 && <span className="hint">{t('vocab.count', { n: items.length })}</span>}
      </div>

      {items && items.length > 0 && (
        <input
          type="search"
          className="search-input"
          placeholder={t('vocab.search')}
          aria-label={t('vocab.search')}
          value={query}
          onChange={(e) => setQuery(e.target.value)}
        />
      )}

      {removed && (
        <p className="notice undo-notice" role="status">
          {t('vocab.removed', { term: removed.term })}{' '}
          <button type="button" className="link-button" onClick={undo}>
            {t('vocab.undo')}
          </button>
        </p>
      )}
      <ErrorMessage error={error} />

      {items === null && !error && <p className="hint">{t('common.loading')}</p>}
      {items && items.length === 0 && (
        <div className="card muted">
          <p>{t('vocab.empty')}</p>
        </div>
      )}
      {items && items.length > 0 && filtered.length === 0 && (
        <p className="hint">{t('vocab.noMatch', { q: query.trim() })}</p>
      )}

      {filtered.length > 0 && (
        <div className="card table-wrap">
          <table className="vocab-table">
            <thead>
              <tr>
                <th>{t('vocab.term')}</th>
                <th>{t('vocab.translation')}</th>
                <th className="hide-mobile">{t('vocab.added')}</th>
                <th>
                  <span className="sr-only">{t('vocab.remove')}</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((item) => (
                <tr key={item.id}>
                  <td className="vocab-term">{item.term}</td>
                  <td>{item.translation}</td>
                  <td className="hide-mobile">{date(item.createdAt)}</td>
                  <td className="row-action">
                    <button
                      type="button"
                      className="link-button danger"
                      onClick={() => remove(item)}
                      aria-label={t('vocab.removeLabel', { term: item.term })}
                    >
                      {t('vocab.remove')}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <section className="card">
        <h2>{t('vocab.addTitle')}</h2>
        <form className="form-row" onSubmit={add} noValidate>
          <input
            ref={termInput}
            placeholder={t('vocab.term')}
            aria-label={t('vocab.term')}
            value={term}
            onChange={(e) => setTerm(e.target.value)}
          />
          <input
            placeholder={t('vocab.translation')}
            aria-label={t('vocab.translation')}
            value={translation}
            onChange={(e) => setTranslation(e.target.value)}
          />
          <button type="submit" className="primary" disabled={adding}>
            {adding ? t('common.saving') : t('vocab.add')}
          </button>
        </form>
        <ErrorMessage error={formError} />
      </section>
    </section>
  )
}
