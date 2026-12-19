import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'

import { createSource, fetchSource, listSources, updateSource } from '../api/sources'
import { listTopics } from '../api/topics'
import type { Source, Topic } from '../api/types'
import { ErrorMessage } from '../components/ErrorMessage'
import { useI18n } from '../i18n/context'

export function SourcesSection() {
  const { t, date } = useI18n()
  const [sources, setSources] = useState<Source[]>([])
  const [topics, setTopics] = useState<Topic[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<unknown>(null)

  const [name, setName] = useState('')
  const [url, setUrl] = useState('')
  const [topicId, setTopicId] = useState('')
  const [creating, setCreating] = useState(false)
  const [formError, setFormError] = useState<unknown>(null)
  const [fetchingId, setFetchingId] = useState<number | null>(null)
  const [fetchStatus, setFetchStatus] = useState<Record<number, string>>({})

  useEffect(() => {
    Promise.all([listSources(), listTopics()])
      .then(([sourceData, topicData]) => {
        setSources(sourceData)
        setTopics(topicData)
      })
      .catch(setError)
      .finally(() => setLoading(false))
  }, [])

  const toggleActive = async (source: Source) => {
    setError(null)
    try {
      const updated = await updateSource(source.id, { active: !source.active })
      setSources((current) => current.map((s) => (s.id === updated.id ? updated : s)))
    } catch (e) {
      setError(e)
    }
  }

  const fetchNow = async (source: Source) => {
    setFetchingId(source.id)
    setError(null)
    try {
      const result = await fetchSource(source.id)
      setFetchStatus((current) => ({
        ...current,
        [source.id]: result.success
          ? t('sources.fetched', { created: result.articlesCreated, found: result.itemsFound })
          : t('sources.failed', { error: result.error ?? '' }),
      }))
      setSources(await listSources())
    } catch (e) {
      setError(e)
    } finally {
      setFetchingId(null)
    }
  }

  const addRssSource = async (event: FormEvent) => {
    event.preventDefault()
    if (!name.trim() || !url.trim() || !topicId) {
      setFormError(new Error(t('sources.add.missing')))
      return
    }
    setCreating(true)
    setFormError(null)
    try {
      const created = await createSource({
        name: name.trim(),
        type: 'RSS',
        endpoint: url.trim(),
        topicId: Number(topicId),
      })
      setSources((current) => [...current, created].sort((a, b) => a.name.localeCompare(b.name)))
      setName('')
      setUrl('')
      setTopicId('')
    } catch (e) {
      setFormError(e)
    } finally {
      setCreating(false)
    }
  }

  return (
    <section className="card">
      <h2>{t('sources.title')}</h2>
      <p className="hint">{t('sources.hint')}</p>

      {loading ? (
        <p className="hint">{t('sources.loading')}</p>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>{t('sources.col.source')}</th>
                <th>{t('sources.col.type')}</th>
                <th>{t('sources.col.topic')}</th>
                <th>{t('sources.col.last')}</th>
                <th>{t('sources.col.active')}</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {sources.map((source) => (
                <tr key={source.id}>
                  <td>{source.name}</td>
                  <td>{t(`sources.type.${source.type}`)}</td>
                  <td>{source.topicName ?? '—'}</td>
                  <td>{source.type === 'MANUAL' ? '—' : date(source.lastFetchedAt, 'withTime') || t('sources.never')}</td>
                  <td>
                    {source.type === 'MANUAL' ? (
                      '—'
                    ) : (
                      <input
                        type="checkbox"
                        checked={source.active}
                        onChange={() => toggleActive(source)}
                        aria-label={t('sources.toggle', { name: source.name })}
                      />
                    )}
                  </td>
                  <td className="row-action">
                    {source.type !== 'MANUAL' && (
                      <>
                        <button
                          type="button"
                          className="link-button"
                          onClick={() => fetchNow(source)}
                          disabled={fetchingId !== null}
                        >
                          {fetchingId === source.id ? t('feed.fetching') : t('sources.fetch')}
                        </button>
                        {fetchStatus[source.id] && <span className="row-status">{fetchStatus[source.id]}</span>}
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <ErrorMessage error={error} />

      <h3>{t('sources.add.title')}</h3>
      <form className="form-row" onSubmit={addRssSource} noValidate>
        <input placeholder={t('sources.add.name')} value={name} onChange={(e) => setName(e.target.value)} />
        <input
          placeholder={t('sources.add.url')}
          value={url}
          onChange={(e) => setUrl(e.target.value)}
          type="url"
        />
        <select value={topicId} onChange={(e) => setTopicId(e.target.value)}>
          <option value="">{t('sources.add.topic')}</option>
          {topics.map((topic) => (
            <option key={topic.id} value={topic.id}>
              {topic.name}
            </option>
          ))}
        </select>
        <button type="submit" className="primary" disabled={creating}>
          {creating ? t('sources.add.adding') : t('sources.add.submit')}
        </button>
      </form>
      <ErrorMessage error={formError} />
    </section>
  )
}
