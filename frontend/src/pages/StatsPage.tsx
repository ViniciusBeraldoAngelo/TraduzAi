import { useEffect, useState } from 'react'
import { Link } from 'react-router'

import type { Direction } from '../api/practice'
import { getStats } from '../api/stats'
import type { DayStat, StatsSummary } from '../api/stats'
import { ErrorMessage } from '../components/ErrorMessage'
import { useI18n } from '../i18n/context'
import { DailyChart } from '../stats/DailyChart'
import { DirectionFilter } from './DirectionFilter'

const PERIODS = [7, 30, 90]

export function StatsPage() {
  const { t, number } = useI18n()
  const [days, setDays] = useState(30)
  const [direction, setDirection] = useState<Direction | undefined>(undefined)
  const [stats, setStats] = useState<StatsSummary | null>(null)
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    let cancelled = false
    getStats(days, direction)
      .then((result) => !cancelled && setStats(result))
      .catch((e) => !cancelled && setError(e))
    return () => {
      cancelled = true
    }
  }, [days, direction])

  const changeDays = (next: number) => {
    setError(null)
    setDays(next)
  }
  const changeDirection = (next: Direction | undefined) => {
    setError(null)
    setDirection(next)
  }

  const maxErrors = stats ? Math.max(1, ...stats.errors.map((e) => e.count)) : 1
  const goalReached = stats ? stats.today.done >= stats.today.goal : false

  return (
    <section>
      <h1>{t('stats.title')}</h1>

      <div className="filters-row">
        <div className="chips" role="group" aria-label={t('stats.period')}>
          {PERIODS.map((period) => (
            <button
              key={period}
              type="button"
              className={days === period ? 'chip on' : 'chip'}
              aria-pressed={days === period}
              onClick={() => changeDays(period)}
            >
              {t('stats.days', { n: period })}
            </button>
          ))}
        </div>
        <DirectionFilter value={direction} onChange={changeDirection} label={t('history.filter')} />
      </div>

      <ErrorMessage error={error} />
      {!stats && !error && <p className="hint">{t('common.loading')}</p>}

      {stats && (
        <>
          <div className="tiles">
            <div className="tile">
              <span className="tile-label">{t('stats.streak')}</span>
              <span className="tile-value">{t('stats.streakValue', { n: stats.streak.current })}</span>
              <span className="hint">
                {stats.streak.current > 0 && !stats.streak.practicedToday
                  ? t('stats.streakTodayPending')
                  : t('stats.best', { n: stats.streak.best })}
              </span>
            </div>
            <div className="tile">
              <span className="tile-label">{t('stats.todayGoal')}</span>
              <span className="tile-value">
                {Math.min(stats.today.done, stats.today.goal)}/{stats.today.goal}
              </span>
              <span className="meter" aria-hidden="true">
                <span style={{ width: `${Math.min(100, (stats.today.done / stats.today.goal) * 100)}%` }} />
              </span>
              <span className={goalReached ? 'success' : 'hint'}>
                {goalReached ? t('stats.goalReached') : t('stats.goalLeft', { n: stats.today.goal - stats.today.done })}
              </span>
            </div>
            <div className="tile">
              <span className="tile-label">{t('stats.average')}</span>
              <span className="tile-value">
                {stats.period.averageScore === null ? '—' : number(stats.period.averageScore)}
              </span>
              <span className="hint">{t('stats.attempts', { n: stats.period.attempts })}</span>
            </div>
            <div className="tile">
              <span className="tile-label">{t('stats.paragraphs')}</span>
              <span className="tile-value">{stats.period.paragraphs}</span>
              <span className="hint">{t('stats.practicedDays', { n: stats.period.practicedDays })}</span>
            </div>
            <Link to="/vocabulario" className="tile tile-link">
              <span className="tile-label">{t('stats.vocab')}</span>
              <span className="tile-value">{stats.vocabularyCount}</span>
              <span className="hint">{t('vocab.title')} →</span>
            </Link>
          </div>

          {stats.period.attempts === 0 ? (
            <div className="card muted">
              <p>{t('stats.empty')}</p>
            </div>
          ) : (
            <>
              <div className="chart-grid-2">
                <ChartCard title={t('stats.chart.score')} days={stats.daily} kind="score" />
                <ChartCard
                  title={t('stats.chart.paragraphs')}
                  days={stats.daily}
                  kind="paragraphs"
                  goal={stats.today.goal}
                />
              </div>

              <section className="card">
                <h2>{t('stats.errors')}</h2>
                {stats.errors.length === 0 ? (
                  <p className="hint">{t('stats.errorsEmpty')}</p>
                ) : (
                  <ol className="error-ranking">
                    {stats.errors.map((err) => (
                      <li key={err.type}>
                        <div className="ranking-row">
                          <span className="ranking-label">{t(`error.${err.type}`)}</span>
                          <span className="ranking-track" aria-hidden="true">
                            <span style={{ width: `${(err.count / maxErrors) * 100}%` }} />
                          </span>
                          <span className="ranking-count">{err.count}</span>
                        </div>
                        {err.latest && (
                          <p className="hint ranking-example">
                            {t('stats.latest')} <s>{err.latest.excerpt}</s>
                            {err.latest.correction && <> → <strong>{err.latest.correction}</strong></>}
                            {' · '}
                            {err.latest.explanation}
                          </p>
                        )}
                      </li>
                    ))}
                  </ol>
                )}
              </section>
            </>
          )}
        </>
      )}
    </section>
  )
}

function ChartCard({
  title,
  days,
  kind,
  goal,
}: {
  title: string
  days: DayStat[]
  kind: 'score' | 'paragraphs'
  goal?: number
}) {
  const { t, number, date } = useI18n()
  const [table, setTable] = useState(false)

  return (
    <section className="card chart-card">
      <div className="chart-head">
        <h2>{title}</h2>
        <button type="button" className="link-button" aria-expanded={table} onClick={() => setTable((v) => !v)}>
          {table ? t('stats.chart.hideTable') : t('stats.chart.table')}
        </button>
      </div>
      <DailyChart kind={kind} days={days} goal={goal} label={title} />
      {table && (
        <div className="table-wrap chart-table">
          <table>
            <thead>
              <tr>
                <th>{t('stats.col.date')}</th>
                <th>{t('stats.col.paragraphs')}</th>
                <th>{t('stats.col.attempts')}</th>
                <th>{t('stats.col.average')}</th>
              </tr>
            </thead>
            <tbody>
              {[...days].reverse().map((d) => (
                <tr key={d.date}>
                  <td>{date(d.date, 'day')}</td>
                  <td>{d.paragraphs}</td>
                  <td>{d.attempts}</td>
                  <td>{d.averageScore === null ? '—' : number(d.averageScore)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}
