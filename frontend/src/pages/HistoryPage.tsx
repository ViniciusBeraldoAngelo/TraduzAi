import { useEffect, useState } from 'react'
import { Link } from 'react-router'

import { getHistory } from '../api/practice'
import type { Direction, HistoryItem } from '../api/practice'
import { ErrorMessage } from '../components/ErrorMessage'
import { useI18n } from '../i18n/context'
import type { ErrorType } from '../practice/types'
import { DirectionFilter } from './DirectionFilter'

const PAGE_SIZE = 20

export function HistoryPage() {
  const { t } = useI18n()
  const [direction, setDirection] = useState<Direction | undefined>(undefined)
  const [items, setItems] = useState<HistoryItem[]>([])
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    let cancelled = false
    getHistory({ direction, page: 0, size: PAGE_SIZE })
      .then((result) => {
        if (cancelled) return
        setItems(result.content)
        setPage(0)
        setTotalPages(result.totalPages)
        setTotal(result.totalElements)
      })
      .catch((e) => !cancelled && setError(e))
      .finally(() => !cancelled && setLoading(false))
    return () => {
      cancelled = true
    }
  }, [direction])

  const changeDirection = (next: Direction | undefined) => {
    if (next === direction) return
    setLoading(true)
    setError(null)
    setItems([])
    setDirection(next)
  }

  const loadMore = async () => {
    setLoading(true)
    try {
      const result = await getHistory({ direction, page: page + 1, size: PAGE_SIZE })
      setItems((current) => [...current, ...result.content])
      setPage(result.page)
      setTotalPages(result.totalPages)
    } catch (e) {
      setError(e)
    } finally {
      setLoading(false)
    }
  }

  return (
    <section>
      <div className="page-header">
        <h1>{t('history.title')}</h1>
        {total > 0 && <span className="hint">{t('history.count', { n: total })}</span>}
      </div>
      <DirectionFilter value={direction} onChange={changeDirection} label={t('history.filter')} />
      <ErrorMessage error={error} />

      {!loading && !error && items.length === 0 && (
        <div className="card muted">
          <p>{direction ? t('history.emptyFiltered') : t('history.empty')}</p>
        </div>
      )}

      <ul className="history-list">
        {items.map((item) => (
          <HistoryCard key={item.attempt.id} item={item} />
        ))}
      </ul>

      {loading && <p className="hint">{t('common.loading')}</p>}
      {!loading && page + 1 < totalPages && (
        <div className="actions center">
          <button type="button" className="secondary" onClick={loadMore}>
            {t('common.loadMore')}
          </button>
        </div>
      )}
    </section>
  )
}

function scoreClass(score: number): string {
  if (score >= 8) return 'score-pill good'
  if (score >= 6) return 'score-pill ok'
  return 'score-pill low'
}

function HistoryCard({ item }: { item: HistoryItem }) {
  const { t, number, date } = useI18n()
  const [open, setOpen] = useState(false)
  const { attempt } = item
  const delta = item.previousScore === null ? null : attempt.score - item.previousScore
  const detailsId = `attempt-${attempt.id}`

  return (
    <li className="card history-card">
      <div className="history-head">
        <span className={scoreClass(attempt.score)} aria-label={`${t('practice.score')} ${number(attempt.score)}`}>
          {number(attempt.score)}
        </span>
        <div className="history-main">
          <div className="article-meta">
            <span>{date(attempt.createdAt, 'withTime')}</span>
            <span className="badge">{t(`practice.direction.${attempt.direction}`)}</span>
            {attempt.unit === 'ARTICLE' && (
              <span className="badge">{t('history.wholeArticle', { n: attempt.paragraphCount })}</span>
            )}
            <span>{t('history.attempt', { n: item.attemptNumber })}</span>
            {delta !== null && (
              <span className={delta > 0 ? 'delta up' : delta < 0 ? 'delta down' : 'delta'}>
                {delta === 0
                  ? t('history.same')
                  : t('history.delta', { delta: `${delta > 0 ? '+' : '−'}${number(Math.abs(delta))}` })}
              </span>
            )}
          </div>
          <h2 className="history-title">{item.articleTitle}</h2>
          <p className="history-snippet">{attempt.text}</p>
          <p className="hint">
            {attempt.errors.length === 0 ? t('history.noErrors') : t('history.errors', { n: attempt.errors.length })}
            {attempt.helpUsedCount > 0 && <> · {t('history.helps', { n: attempt.helpUsedCount })}</>}
          </p>
        </div>
      </div>

      <div className="history-actions">
        <button
          type="button"
          className="link-button"
          aria-expanded={open}
          aria-controls={detailsId}
          onClick={() => setOpen((v) => !v)}
        >
          {open ? t('history.hide') : t('history.details')}
        </button>
        {item.articleId !== null ? (
          <Link to={`/artigos/${item.articleId}/praticar`} className="link-button">
            {t('history.practiceAgain')}
          </Link>
        ) : (
          <span className="hint">{t('history.articleGone')}</span>
        )}
      </div>

      {open && (
        <div className="history-details" id={detailsId}>
          <div className="history-texts">
            <div>
              <h3>{t('history.source')}</h3>
              <p>{item.sourceText}</p>
            </div>
            <div>
              <h3>{t('history.yours')}</h3>
              <p>{attempt.text}</p>
            </div>
          </div>
          {attempt.errors.length > 0 && (
            <ul className="error-list">
              {attempt.errors.map((err, index) => (
                <li key={index}>
                  <span className="badge warn">{t(`error.${err.type as ErrorType}`)}</span>{' '}
                  <s>{err.excerpt}</s>
                  {err.correction && <> → <strong>{err.correction}</strong></>}
                  <p className="hint">{err.explanation}</p>
                </li>
              ))}
            </ul>
          )}
          {attempt.suggestedTranslation && (
            <div className="suggested">
              <h3>{t('practice.suggested')}</h3>
              <p>{attempt.suggestedTranslation}</p>
            </div>
          )}
        </div>
      )}
    </li>
  )
}
