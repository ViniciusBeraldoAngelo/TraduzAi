import { useCallback, useEffect, useRef, useState } from 'react'
import type { KeyboardEvent } from 'react'

import { useI18n } from '../i18n/context'
import { CorrectionView } from './CorrectionView'
import { HelpText } from './HelpText'
import { initialRows, mockArticle } from './mockArticle'
import { mockCorrect } from './mockCorrect'
import type { Direction, PracticeParagraph, RowState } from './types'

type SaveStatus = 'saved' | 'saving'

const FONT_SIZES = [15, 17, 19, 21, 23]
const DAILY_GOAL = 10
const PRACTICED_EARLIER_TODAY = 3

/**
 * Protótipo da tela de prática: mesma interface planejada para a fase 3, com o artigo
 * e a correção simulados. Não depende de rotas, para poder ser publicado sozinho.
 */
export function PracticePrototype() {
  const { t, number } = useI18n()
  const [direction, setDirection] = useState<Direction>('EN_PT')
  const [rowsByDirection, setRowsByDirection] = useState<Record<Direction, Record<number, RowState>>>(() => ({
    EN_PT: initialRows('EN_PT'),
    PT_EN: initialRows('PT_EN'),
  }))
  const [helpOn, setHelpOn] = useState(false)
  const [helpTerms, setHelpTerms] = useState<Record<Direction, Set<string>>>({ EN_PT: new Set(), PT_EN: new Set() })
  const [fontIndex, setFontIndex] = useState(1)
  const [saveStatus, setSaveStatus] = useState<SaveStatus>('saved')
  const [online, setOnline] = useState(() => navigator.onLine)
  const [savedWords, setSavedWords] = useState<Set<string>>(new Set())
  const [emptyWarning, setEmptyWarning] = useState<number | null>(null)
  const saveTimer = useRef<number | undefined>(undefined)

  const rows = rowsByDirection[direction]
  const paragraphs = mockArticle.paragraphs

  // Atalho global: Alt+H liga e desliga o modo ajuda.
  useEffect(() => {
    const onKey = (event: globalThis.KeyboardEvent) => {
      if (event.altKey && event.code === 'KeyH') {
        event.preventDefault()
        setHelpOn((on) => !on)
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [])

  useEffect(() => {
    const goOnline = () => setOnline(true)
    const goOffline = () => setOnline(false)
    window.addEventListener('online', goOnline)
    window.addEventListener('offline', goOffline)
    return () => {
      window.removeEventListener('online', goOnline)
      window.removeEventListener('offline', goOffline)
      window.clearTimeout(saveTimer.current)
    }
  }, [])

  const updateRow = useCallback(
    (dir: Direction, id: number, change: (row: RowState) => RowState) => {
      setRowsByDirection((current) => ({
        ...current,
        [dir]: { ...current[dir], [id]: change(current[dir][id]) },
      }))
    },
    [],
  )

  /** Simula o salvamento automático do rascunho no servidor. */
  const changeDraft = (id: number, draft: string) => {
    updateRow(direction, id, (row) => ({ ...row, draft }))
    if (emptyWarning === id) setEmptyWarning(null)
    setSaveStatus('saving')
    window.clearTimeout(saveTimer.current)
    saveTimer.current = window.setTimeout(() => setSaveStatus('saved'), 700)
  }

  const correct = async (paragraph: PracticeParagraph) => {
    const dir = direction
    const row = rowsByDirection[dir][paragraph.id]
    const text = row.draft.trim()
    if (!text) {
      setEmptyWarning(paragraph.id)
      return
    }
    updateRow(dir, paragraph.id, (r) => ({ ...r, status: 'correcting' }))
    const correction = await mockCorrect(paragraph, dir, text)
    updateRow(dir, paragraph.id, (r) => ({
      draft: text,
      status: 'corrected',
      attempts: [...r.attempts, { text, correction }],
    }))
  }

  const pending = paragraphs.filter((p) => rows[p.id].status === 'editing' && rows[p.id].draft.trim())
  const correctAll = () => pending.forEach((p) => void correct(p))

  const retry = (id: number) => updateRow(direction, id, (row) => ({ ...row, status: 'editing' }))
  const cancelRetry = (id: number) =>
    updateRow(direction, id, (row) => ({ ...row, status: 'corrected', draft: row.attempts.at(-1)?.text ?? row.draft }))

  const lookup = (term: string) =>
    setHelpTerms((current) => {
      if (current[direction].has(term)) return current
      return { ...current, [direction]: new Set(current[direction]).add(term) }
    })

  const onDraftKeyDown = (event: KeyboardEvent<HTMLTextAreaElement>, index: number) => {
    if ((event.ctrlKey || event.metaKey) && event.key === 'Enter') {
      event.preventDefault()
      void correct(paragraphs[index])
    } else if (event.altKey && (event.key === 'ArrowDown' || event.key === 'ArrowUp')) {
      event.preventDefault()
      const step = event.key === 'ArrowDown' ? 1 : -1
      for (let i = index + step; i >= 0 && i < paragraphs.length; i += step) {
        const next = document.getElementById(`draft-${paragraphs[i].id}`)
        if (next) {
          next.focus()
          break
        }
      }
    }
  }

  const corrected = paragraphs.filter((p) => rows[p.id].attempts.length > 0)
  const latestScores = corrected.map((p) => rows[p.id].attempts.at(-1)!.correction.score)
  const average = latestScores.length ? latestScores.reduce((a, b) => a + b, 0) / latestScores.length : null
  const progress = corrected.length / paragraphs.length
  const goalDone = Math.min(DAILY_GOAL, PRACTICED_EARLIER_TODAY + corrected.length)
  const sourceLang = direction === 'EN_PT' ? 'EN' : 'PT'
  const targetLang = direction === 'EN_PT' ? 'PT' : 'EN'

  return (
    <section className="practice" style={{ ['--reading-size' as string]: `${FONT_SIZES[fontIndex]}px` }}>
      <p className="prototype-banner">{t('practice.prototype')}</p>

      <header className="practice-header">
        <p className="article-meta">
          <span>{mockArticle.source}</span>
          <span>{mockArticle.author}</span>
        </p>
        <h1 className="article-title">{mockArticle.title}</h1>
      </header>

      <div className="practice-toolbar">
        <div className="toolbar-row">
          <div className="segmented" role="group" aria-label={t('practice.direction')}>
            {(['EN_PT', 'PT_EN'] as Direction[]).map((dir) => (
              <button
                key={dir}
                type="button"
                className={dir === direction ? 'on' : ''}
                aria-pressed={dir === direction}
                onClick={() => setDirection(dir)}
              >
                {t(`practice.direction.${dir}`)}
              </button>
            ))}
          </div>

          <label className="switch" title="Alt+H">
            <input type="checkbox" checked={helpOn} onChange={(e) => setHelpOn(e.target.checked)} />
            <span className="switch-track" aria-hidden="true" />
            {t('practice.help')}
          </label>

          <div className="font-controls">
            <button
              type="button"
              onClick={() => setFontIndex((i) => Math.max(0, i - 1))}
              disabled={fontIndex === 0}
              aria-label={t('practice.fontSmaller')}
            >
              A−
            </button>
            <button
              type="button"
              onClick={() => setFontIndex((i) => Math.min(FONT_SIZES.length - 1, i + 1))}
              disabled={fontIndex === FONT_SIZES.length - 1}
              aria-label={t('practice.fontLarger')}
            >
              A+
            </button>
          </div>

          <span className={`save-status ${online ? saveStatus : 'offline'}`} aria-live="polite">
            {!online ? t('practice.save.offline') : t(`practice.save.${saveStatus}`)}
          </span>
        </div>

        <div className="toolbar-row stats">
          <div className="progress">
            <span>{t('practice.progress', { done: corrected.length, total: paragraphs.length })}</span>
            <span className="progress-bar" aria-hidden="true">
              <span style={{ width: `${progress * 100}%` }} />
            </span>
          </div>
          <span className="stat">
            {t('practice.average')}: <strong>{average === null ? '–' : number(average)}</strong>
          </span>
          <span className="stat">
            {t('practice.helpsUsed')}: <strong>{helpTerms[direction].size}</strong>
          </span>
          <span className="stat goal">{t('practice.dailyGoal', { done: goalDone, goal: DAILY_GOAL })}</span>
        </div>
        {helpOn && <p className="hint help-hint">{t('practice.helpHint')}</p>}
      </div>

      <div className="practice-columns-head" aria-hidden="true">
        <span>{t(`practice.col.original.${sourceLang}` as 'practice.col.original.EN')}</span>
        <span>{t(`practice.col.translation.${targetLang}` as 'practice.col.translation.PT')}</span>
      </div>

      <ol className="practice-rows">
        {paragraphs.map((paragraph, index) => {
          const row = rows[paragraph.id]
          const lastAttempt = row.attempts.at(-1)
          return (
            <li key={`${direction}-${paragraph.id}`} className="practice-row">
              <div className="practice-source">
                <span className="row-number">{index + 1}</span>
                <HelpText
                  text={direction === 'EN_PT' ? paragraph.en : paragraph.pt}
                  glossary={direction === 'EN_PT' ? paragraph.glossaryEn : paragraph.glossaryPt}
                  enabled={helpOn}
                  onLookup={lookup}
                />
              </div>

              <div className="practice-target">
                {row.status === 'corrected' && lastAttempt ? (
                  <CorrectionView
                    key={row.attempts.length}
                    attempt={lastAttempt}
                    previousScores={row.attempts.slice(0, -1).map((a) => a.correction.score)}
                    savedWords={savedWords}
                    onSaveWord={(term) => setSavedWords((current) => new Set(current).add(term))}
                    onRetry={() => retry(paragraph.id)}
                  />
                ) : (
                  <>
                    <textarea
                      id={`draft-${paragraph.id}`}
                      className="draft"
                      value={row.draft}
                      rows={4}
                      placeholder={t('practice.placeholder')}
                      disabled={row.status === 'correcting'}
                      onChange={(e) => changeDraft(paragraph.id, e.target.value)}
                      onKeyDown={(e) => onDraftKeyDown(e, index)}
                      aria-label={`${t('practice.placeholder')} ${index + 1}`}
                    />
                    {emptyWarning === paragraph.id && (
                      <p className="error" role="alert">
                        {t('practice.emptyDraft')}
                      </p>
                    )}
                    <div className="row-actions">
                      {row.attempts.length > 0 && row.status === 'editing' && (
                        <button type="button" className="secondary" onClick={() => cancelRetry(paragraph.id)}>
                          {t('practice.cancelRetry')}
                        </button>
                      )}
                      <button
                        type="button"
                        className="primary"
                        disabled={row.status === 'correcting'}
                        onClick={() => void correct(paragraph)}
                      >
                        {row.status === 'correcting' ? t('practice.correcting') : t('practice.correct')}
                      </button>
                    </div>
                  </>
                )}
              </div>
            </li>
          )
        })}
      </ol>

      <div className="practice-footer">
        <button type="button" className="primary" disabled={pending.length === 0} onClick={correctAll}>
          {t('practice.correctAll', { n: pending.length })}
        </button>
        <p className="hint shortcuts">{t('practice.shortcuts')}</p>
      </div>
    </section>
  )
}
