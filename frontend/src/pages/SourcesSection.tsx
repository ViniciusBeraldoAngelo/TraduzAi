import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'

import { createSource, fetchSource, listSources, updateSource } from '../api/sources'
import { listTopics } from '../api/topics'
import type { Source, SourceType, Topic } from '../api/types'
import { ErrorMessage } from '../components/ErrorMessage'
import { formatDate } from '../utils/format'

const typeLabel: Record<SourceType, string> = {
  RSS: 'RSS/Atom',
  MANUAL: 'Texto colado',
}

export function SourcesSection() {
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
          ? `${result.articlesCreated} novo(s) de ${result.itemsFound}`
          : `Falhou: ${result.error}`,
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
      setFormError(new Error('Preencha nome, URL do feed e tema.'))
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
      <h2>Fontes de notícias</h2>
      <p className="hint">Fontes inativas deixam de ser consultadas na busca automática.</p>

      {loading ? (
        <p className="hint">Carregando fontes...</p>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Fonte</th>
                <th>Tipo</th>
                <th>Tema</th>
                <th>Última busca</th>
                <th>Ativa</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {sources.map((source) => (
                <tr key={source.id}>
                  <td>{source.name}</td>
                  <td>{typeLabel[source.type]}</td>
                  <td>{source.topicName ?? '—'}</td>
                  <td>{source.type === 'MANUAL' ? '—' : formatDate(source.lastFetchedAt, true) || 'Nunca'}</td>
                  <td>
                    {source.type === 'MANUAL' ? (
                      '—'
                    ) : (
                      <input
                        type="checkbox"
                        checked={source.active}
                        onChange={() => toggleActive(source)}
                        aria-label={`Ativar ou desativar ${source.name}`}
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
                          {fetchingId === source.id ? 'Buscando...' : 'Buscar'}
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

      <h3>Adicionar feed RSS ou Atom</h3>
      <form className="form-row" onSubmit={addRssSource} noValidate>
        <input placeholder="Nome (ex.: HLTV)" value={name} onChange={(e) => setName(e.target.value)} />
        <input
          placeholder="URL do feed (https://...)"
          value={url}
          onChange={(e) => setUrl(e.target.value)}
          type="url"
        />
        <select value={topicId} onChange={(e) => setTopicId(e.target.value)}>
          <option value="">Tema...</option>
          {topics.map((topic) => (
            <option key={topic.id} value={topic.id}>
              {topic.name}
            </option>
          ))}
        </select>
        <button type="submit" className="primary" disabled={creating}>
          {creating ? 'Adicionando...' : 'Adicionar'}
        </button>
      </form>
      <ErrorMessage error={formError} />
    </section>
  )
}
