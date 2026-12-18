import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router'

import { listArticles } from '../api/articles'
import { fetchAllSources } from '../api/sources'
import { listTopics } from '../api/topics'
import type { ArticleSummary, Topic } from '../api/types'
import { ErrorMessage } from '../components/ErrorMessage'
import { describeIngestion, formatDate } from '../utils/format'

const PAGE_SIZE = 20

export function FeedPage() {
  const [topics, setTopics] = useState<Topic[]>([])
  const [topicId, setTopicId] = useState<number | undefined>(undefined)
  const [articles, setArticles] = useState<ArticleSummary[]>([])
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<unknown>(null)
  const [fetching, setFetching] = useState(false)
  const [fetchMessage, setFetchMessage] = useState<string | null>(null)
  const [reloadKey, setReloadKey] = useState(0)

  const loadPage = useCallback(async (selectedTopic: number | undefined, pageToLoad: number) => {
    try {
      const result = await listArticles({ topicId: selectedTopic, page: pageToLoad, size: PAGE_SIZE })
      setArticles((current) => [...current, ...result.content])
      setPage(result.page)
      setTotalPages(result.totalPages)
    } catch (e) {
      setError(e)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    listTopics().then(setTopics).catch(setError)
  }, [])

  // Recarrega a primeira página quando o filtro muda ou após uma busca.
  // Quem dispara a mudança liga o "carregando" (selectTopic e fetchNow).
  useEffect(() => {
    let cancelled = false
    listArticles({ topicId, page: 0, size: PAGE_SIZE })
      .then((result) => {
        if (cancelled) return
        setArticles(result.content)
        setPage(result.page)
        setTotalPages(result.totalPages)
      })
      .catch((e) => !cancelled && setError(e))
      .finally(() => !cancelled && setLoading(false))
    return () => {
      cancelled = true
    }
  }, [topicId, reloadKey])

  const selectTopic = (id: number | undefined) => {
    if (id === topicId) return
    setLoading(true)
    setError(null)
    setArticles([])
    setTopicId(id)
  }

  const loadMore = () => {
    setLoading(true)
    void loadPage(topicId, page + 1)
  }

  const fetchNow = async () => {
    setFetching(true)
    setFetchMessage(null)
    setError(null)
    try {
      const results = await fetchAllSources()
      setFetchMessage(describeIngestion(results))
      setLoading(true)
      setReloadKey((key) => key + 1)
    } catch (e) {
      setError(e)
    } finally {
      setFetching(false)
    }
  }

  const selectedNames = topics.filter((t) => t.selected).map((t) => t.name)

  return (
    <section>
      <div className="page-header">
        <h1>Feed</h1>
        <div className="header-actions">
          <Link to="/artigos/novo" className="button secondary">
            Colar artigo
          </Link>
          <button type="button" className="primary" onClick={fetchNow} disabled={fetching}>
            {fetching ? 'Buscando...' : 'Buscar notícias agora'}
          </button>
        </div>
      </div>

      <div className="chips filter">
        <button type="button" className={topicId === undefined ? 'chip on' : 'chip'} onClick={() => selectTopic(undefined)}>
          {selectedNames.length > 0 ? 'Meus temas' : 'Todos'}
        </button>
        {topics.map((topic) => (
          <button
            key={topic.id}
            type="button"
            className={topicId === topic.id ? 'chip on' : 'chip'}
            onClick={() => selectTopic(topic.id)}
          >
            {topic.name}
          </button>
        ))}
      </div>
      {topicId === undefined && selectedNames.length > 0 && (
        <p className="hint">Mostrando: {selectedNames.join(', ')}.</p>
      )}

      {fetchMessage && <p className="notice">{fetchMessage}</p>}
      <ErrorMessage error={error} />

      {!loading && articles.length === 0 && !error && (
        <div className="card muted">
          <p>Nenhum artigo ainda. Clique em “Buscar notícias agora” ou cole um artigo.</p>
        </div>
      )}

      <ul className="article-list">
        {articles.map((article) => (
          <li key={article.id} className="card article-card">
            <div className="article-meta">
              <span>{article.sourceName}</span>
              {article.publishedAt && <span>{formatDate(article.publishedAt)}</span>}
              <span className={article.contentLevel === 'FULL' ? 'badge' : 'badge warn'}>
                {article.contentLevel === 'FULL' ? 'Texto completo' : 'Só resumo'}
              </span>
            </div>
            <h2>
              <Link to={`/artigos/${article.id}`}>{article.title}</Link>
            </h2>
            {article.summary && <p className="article-summary">{article.summary}</p>}
            {article.author && <p className="hint">Por {article.author}</p>}
          </li>
        ))}
      </ul>

      {loading && <p className="hint">Carregando...</p>}
      {!loading && page + 1 < totalPages && (
        <div className="actions center">
          <button type="button" className="secondary" onClick={loadMore}>
            Carregar mais
          </button>
        </div>
      )}
    </section>
  )
}
