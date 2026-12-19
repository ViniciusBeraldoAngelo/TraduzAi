import { useCallback, useEffect, useRef, useState } from 'react'
import type { KeyboardEvent } from 'react'

import { errorText } from '../components/errorText'
import { useI18n } from '../i18n/context'
import type { ArticleMeta, DailyGoalState, PracticeAdapter, Session } from './adapter'
import { CorrectionView } from './CorrectionView'
import { HelpText } from './HelpText'
import type { Direction, GlossaryEntry, RowState } from './types'

type SaveStatus = 'saved' | 'saving' | 'offline'
type Rows = Record<number, RowState>
type Mode = 'paragraph' | 'article'
/** Destino de um rascunho: um parágrafo (id) ou o artigo inteiro. */
type DraftTarget = number | 'article'

const FONT_SIZES = [15, 17, 19, 21, 23]
const DIRECTIONS: Direction[] = ['EN_PT', 'PT_EN']
const SAVE_DELAY_MS = 800
const FONT_KEY = 'traduzai.fontIndex'
const MODE_KEY = 'traduzai.practiceMode'
const MODES: Mode[] = ['paragraph', 'article']

interface LocalDraft {
  text: string
  at: number
}

function readLocal(key: string): LocalDraft | null {
  try {
    const raw = localStorage.getItem(key)
    return raw ? (JSON.parse(raw) as LocalDraft) : null
  } catch {
    return null
  }
}

function writeLocal(key: string, text: string) {
  try {
    localStorage.setItem(key, JSON.stringify({ text, at: Date.now() }))
  } catch {
    // sem armazenamento local: fica só o rascunho do servidor
  }
}

function removeLocal(key: string) {
  try {
    localStorage.removeItem(key)
  } catch {
    // ignora
  }
}

function initialFontIndex() {
  try {
    const raw = localStorage.getItem(FONT_KEY)
    const saved = raw === null ? NaN : Number(raw)
    return Number.isInteger(saved) && saved >= 0 && saved < FONT_SIZES.length ? saved : 1
  } catch {
    return 1
  }
}

function initialMode(): Mode {
  try {
    return localStorage.getItem(MODE_KEY) === 'article' ? 'article' : 'paragraph'
  } catch {
    return 'paragraph'
  }
}

/** Estado do artigo inteiro, usando a cópia local do rascunho quando ela for mais nova. */
function toArticleState(session: Session, prefix: string, direction: Direction): { row: RowState; pending: boolean } {
  const whole = session.wholeArticle
  const local = readLocal(`${prefix}.article.${direction}`)
  const serverAt = whole.draftUpdatedAt ? Date.parse(whole.draftUpdatedAt) : 0
  const useLocal = local !== null && local.at > serverAt && local.text !== whole.draft
  const draft = useLocal ? local.text : whole.draft
  return {
    row: {
      draft: draft || (whole.attempts.at(-1)?.text ?? ''),
      status: whole.attempts.length > 0 && !draft ? 'corrected' : 'editing',
      attempts: whole.attempts,
    },
    pending: useLocal,
  }
}

/** Converte a sessão em linhas, usando a cópia local do rascunho quando ela for mais nova. */
function toRows(session: Session, prefix: string, direction: Direction): { rows: Rows; pending: number[] } {
  const rows: Rows = {}
  const pending: number[] = []
  for (const p of session.paragraphs) {
    const local = readLocal(`${prefix}.${p.id}.${direction}`)
    const serverAt = p.draftUpdatedAt ? Date.parse(p.draftUpdatedAt) : 0
    const useLocal = local !== null && local.at > serverAt && local.text !== p.draft
    if (useLocal) pending.push(p.id)
    const draft = useLocal ? local.text : p.draft
    rows[p.id] = {
      draft: draft || (p.attempts.at(-1)?.text ?? ''),
      status: p.attempts.length > 0 && !draft ? 'corrected' : 'editing',
      attempts: p.attempts,
    }
  }
  return { rows, pending }
}

interface PracticeWorkspaceProps {
  meta: ArticleMeta
  adapter: PracticeAdapter
}

/**
 * Tela de prática validada no protótipo: original e tradução lado a lado (uma coluna no
 * celular), correção marcada no texto, rascunho salvo sozinho, nova tentativa, progresso,
 * modo ajuda (Alt+H), fonte ajustável e atalhos de teclado.
 */
export function PracticeWorkspace({ meta, adapter }: PracticeWorkspaceProps) {
  const { t, number } = useI18n()
  const [direction, setDirection] = useState<Direction>('EN_PT')
  const [mode, setMode] = useState<Mode>(initialMode)
  const [articleByDirection, setArticleByDirection] = useState<Partial<Record<Direction, RowState>>>({})
  const [articleMessage, setArticleMessage] = useState('')
  const [sessions, setSessions] = useState<Partial<Record<Direction, Session>>>({})
  const [rowsByDirection, setRowsByDirection] = useState<Partial<Record<Direction, Rows>>>({})
  const [loadError, setLoadError] = useState<unknown>(null)
  const [reloadKey, setReloadKey] = useState(0)
  const [dailyGoal, setDailyGoal] = useState<DailyGoalState | null>(null)
  const [goalReached, setGoalReached] = useState(false)

  const [helpOn, setHelpOn] = useState(false)
  const [glossaries, setGlossaries] = useState<Partial<Record<Direction, Record<number, GlossaryEntry[]>>>>({})
  const [glossaryError, setGlossaryError] = useState<unknown>(null)
  const [lookups, setLookups] = useState<Record<Direction, Record<number, Set<string>>>>({ EN_PT: {}, PT_EN: {} })

  const [fontIndex, setFontIndex] = useState(initialFontIndex)
  const [saveStatus, setSaveStatus] = useState<SaveStatus>('saved')
  const [savedWords, setSavedWords] = useState<Set<string>>(new Set())
  const [rowMessages, setRowMessages] = useState<Record<number, string>>({})

  const timers = useRef<Record<string, number>>({})
  const pendingSaves = useRef<Set<string>>(new Set())

  const session = sessions[direction]
  const rows = rowsByDirection[direction]
  const articleRow = articleByDirection[direction]
  const draftKey = useCallback(
    (target: DraftTarget, dir: Direction) => `${adapter.storagePrefix}.${target}.${dir}`,
    [adapter.storagePrefix],
  )

  const pushDraft = useCallback(
    async (target: DraftTarget, dir: Direction, text: string) => {
      const key = draftKey(target, dir)
      try {
        if (target === 'article') await adapter.saveArticleDraft(dir, text)
        else await adapter.saveDraft(target, dir, text)
        removeLocal(key)
        pendingSaves.current.delete(key)
        if (pendingSaves.current.size === 0) setSaveStatus('saved')
      } catch {
        pendingSaves.current.add(key)
        setSaveStatus('offline')
      }
    },
    [adapter, draftKey],
  )

  // Carrega a sessão do sentido escolhido na primeira vez (ou ao tentar de novo).
  useEffect(() => {
    if (sessions[direction]) return
    let cancelled = false
    adapter
      .loadSession(direction)
      .then((loaded) => {
        if (cancelled) return
        const { rows: loadedRows, pending } = toRows(loaded, adapter.storagePrefix, direction)
        setSessions((current) => ({ ...current, [direction]: loaded }))
        setRowsByDirection((current) => ({ ...current, [direction]: loadedRows }))
        const article = toArticleState(loaded, adapter.storagePrefix, direction)
        setArticleByDirection((current) => ({ ...current, [direction]: article.row }))
        setDailyGoal(loaded.dailyGoal)
        // rascunhos que só existiam neste aparelho sobem para o servidor
        pending.forEach((id) => void pushDraft(id, direction, loadedRows[id].draft))
        if (article.pending) void pushDraft('article', direction, article.row.draft)
      })
      .catch((e) => !cancelled && setLoadError(e))
    return () => {
      cancelled = true
    }
  }, [adapter, direction, sessions, reloadKey, pushDraft])

  // Glossário do modo ajuda: buscado uma vez por sentido, quando a ajuda é ligada.
  useEffect(() => {
    if (!helpOn || glossaries[direction] || !sessions[direction]) return
    let cancelled = false
    adapter
      .loadGlossary(direction)
      .then((loaded) => !cancelled && setGlossaries((current) => ({ ...current, [direction]: loaded })))
      .catch((e) => !cancelled && setGlossaryError(e))
    return () => {
      cancelled = true
    }
  }, [adapter, direction, helpOn, glossaries, sessions])

  // Alt+H liga e desliga o modo ajuda.
  useEffect(() => {
    const onKey = (event: globalThis.KeyboardEvent) => {
      if (event.altKey && event.code === 'KeyH') {
        event.preventDefault()
        setGlossaryError(null)
        setHelpOn((on) => !on)
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [])

  // Ao voltar a conexão, reenvia os rascunhos que ficaram só no aparelho.
  useEffect(() => {
    const onOnline = () => {
      for (const key of [...pendingSaves.current]) {
        const local = readLocal(key)
        const [, target, dir] = key.slice(adapter.storagePrefix.length).split('.')
        if (local) void pushDraft(target === 'article' ? 'article' : Number(target), dir as Direction, local.text)
      }
    }
    const onOffline = () => setSaveStatus('offline')
    window.addEventListener('online', onOnline)
    window.addEventListener('offline', onOffline)
    const pendingTimers = timers.current
    return () => {
      window.removeEventListener('online', onOnline)
      window.removeEventListener('offline', onOffline)
      Object.values(pendingTimers).forEach((id) => window.clearTimeout(id))
    }
  }, [adapter.storagePrefix, pushDraft])

  const updateRow = (dir: Direction, id: number, change: (row: RowState) => RowState) =>
    setRowsByDirection((current) => {
      const dirRows = current[dir]
      if (!dirRows) return current
      return { ...current, [dir]: { ...dirRows, [id]: change(dirRows[id]) } }
    })

  const changeDraft = (id: number, draft: string) => {
    const dir = direction
    updateRow(dir, id, (row) => ({ ...row, draft }))
    setRowMessages((current) => ({ ...current, [id]: '' }))
    const key = draftKey(id, dir)
    writeLocal(key, draft)
    pendingSaves.current.add(key)
    setSaveStatus(navigator.onLine ? 'saving' : 'offline')
    window.clearTimeout(timers.current[key])
    timers.current[key] = window.setTimeout(() => void pushDraft(id, dir, draft), SAVE_DELAY_MS)
  }

  const applyGoal = (next: DailyGoalState) =>
    setDailyGoal((previous) => {
      // Comemora só na correção que fez a meta ser batida, não a cada correção depois.
      if (previous && previous.done < previous.goal && next.done >= next.goal) {
        setGoalReached(true)
      }
      return next
    })

  const correct = async (id: number) => {
    const dir = direction
    const row = rowsByDirection[dir]?.[id]
    if (!row) return
    const text = row.draft.trim()
    if (!text) {
      setRowMessages((current) => ({ ...current, [id]: t('practice.emptyDraft') }))
      return
    }
    const key = draftKey(id, dir)
    window.clearTimeout(timers.current[key])
    updateRow(dir, id, (r) => ({ ...r, status: 'correcting' }))
    setRowMessages((current) => ({ ...current, [id]: '' }))
    try {
      const helpUsed = lookups[dir][id]?.size ?? 0
      const result = await adapter.correct(id, dir, text, helpUsed)
      removeLocal(key)
      pendingSaves.current.delete(key)
      if (pendingSaves.current.size === 0) setSaveStatus('saved')
      applyGoal(result.dailyGoal)
      setLookups((current) => ({ ...current, [dir]: { ...current[dir], [id]: new Set() } }))
      updateRow(dir, id, (r) => ({ draft: text, status: 'corrected', attempts: [...r.attempts, result.attempt] }))
    } catch (e) {
      updateRow(dir, id, (r) => ({ ...r, status: 'editing' }))
      setRowMessages((current) => ({ ...current, [id]: errorText(e) }))
    }
  }

  const changeMode = (next: Mode) => {
    setMode(next)
    try {
      localStorage.setItem(MODE_KEY, next)
    } catch {
      // ignora: a escolha vale só nesta visita
    }
  }

  const updateArticle = (dir: Direction, change: (row: RowState) => RowState) =>
    setArticleByDirection((current) => {
      const row = current[dir]
      return row ? { ...current, [dir]: change(row) } : current
    })

  const changeArticleDraft = (draft: string) => {
    const dir = direction
    updateArticle(dir, (row) => ({ ...row, draft }))
    setArticleMessage('')
    const key = draftKey('article', dir)
    writeLocal(key, draft)
    pendingSaves.current.add(key)
    setSaveStatus(navigator.onLine ? 'saving' : 'offline')
    window.clearTimeout(timers.current[key])
    timers.current[key] = window.setTimeout(() => void pushDraft('article', dir, draft), SAVE_DELAY_MS)
  }

  const correctArticle = async () => {
    const dir = direction
    const row = articleByDirection[dir]
    if (!row) return
    const text = row.draft.trim()
    if (!text) {
      setArticleMessage(t('practice.emptyDraft'))
      return
    }
    const key = draftKey('article', dir)
    window.clearTimeout(timers.current[key])
    updateArticle(dir, (r) => ({ ...r, status: 'correcting' }))
    setArticleMessage('')
    try {
      // No artigo inteiro, contam as palavras consultadas em qualquer parágrafo.
      const helpUsed = Object.values(lookups[dir]).reduce((sum, terms) => sum + terms.size, 0)
      const result = await adapter.correctArticle(dir, text, helpUsed)
      removeLocal(key)
      pendingSaves.current.delete(key)
      if (pendingSaves.current.size === 0) setSaveStatus('saved')
      applyGoal(result.dailyGoal)
      setLookups((current) => ({ ...current, [dir]: {} }))
      updateArticle(dir, (r) => ({ draft: text, status: 'corrected', attempts: [...r.attempts, result.attempt] }))
    } catch (e) {
      updateArticle(dir, (r) => ({ ...r, status: 'editing' }))
      setArticleMessage(errorText(e))
    }
  }

  const paragraphs = session?.paragraphs ?? []
  const pending = rows ? paragraphs.filter((p) => rows[p.id].status === 'editing' && rows[p.id].draft.trim()) : []

  // Corrige um por vez: evita estourar o limite de pedidos por minuto da IA.
  const correctAll = async () => {
    for (const p of pending) {
      await correct(p.id)
    }
  }

  const retry = (id: number) => updateRow(direction, id, (row) => ({ ...row, status: 'editing' }))
  const cancelRetry = (id: number) =>
    updateRow(direction, id, (row) => ({ ...row, status: 'corrected', draft: row.attempts.at(-1)?.text ?? row.draft }))

  const lookup = (paragraphId: number, term: string) =>
    setLookups((current) => {
      const terms = current[direction][paragraphId] ?? new Set<string>()
      if (terms.has(term)) return current
      return { ...current, [direction]: { ...current[direction], [paragraphId]: new Set(terms).add(term) } }
    })

  const saveWord = async (entry: GlossaryEntry, attemptId?: number) => {
    try {
      await adapter.saveWord(entry, attemptId)
      setSavedWords((current) => new Set(current).add(entry.term.toLowerCase()))
    } catch {
      // a palavra continua disponível para tentar salvar de novo
    }
  }

  const changeFont = (step: number) =>
    setFontIndex((i) => {
      const next = Math.min(FONT_SIZES.length - 1, Math.max(0, i + step))
      try {
        localStorage.setItem(FONT_KEY, String(next))
      } catch {
        // ignora
      }
      return next
    })

  const onDraftKeyDown = (event: KeyboardEvent<HTMLTextAreaElement>, index: number) => {
    if ((event.ctrlKey || event.metaKey) && event.key === 'Enter') {
      event.preventDefault()
      void correct(paragraphs[index].id)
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

  const corrected = rows ? paragraphs.filter((p) => rows[p.id].attempts.length > 0) : []
  const latestScores = corrected.map((p) => rows![p.id].attempts.at(-1)!.correction.score)
  const average = latestScores.length ? latestScores.reduce((a, b) => a + b, 0) / latestScores.length : null
  const progress = paragraphs.length ? corrected.length / paragraphs.length : 0
  const helpsUsed = Object.values(lookups[direction]).reduce((sum, terms) => sum + terms.size, 0)
  const sourceLang = direction === 'EN_PT' ? 'EN' : 'PT'
  const targetLang = direction === 'EN_PT' ? 'PT' : 'EN'
  const glossary = glossaries[direction]
  const articleLastScore = articleRow?.attempts.at(-1)?.correction.score

  return (
    <section className="practice" style={{ ['--reading-size' as string]: `${FONT_SIZES[fontIndex]}px` }}>
      {adapter.prototype && <p className="prototype-banner">{t('practice.prototype')}</p>}

      <header className="practice-header">
        <p className="article-meta">
          <span>{meta.source}</span>
          {meta.author && <span>{meta.author}</span>}
          {meta.externalUrl && (
            <a href={meta.externalUrl} target="_blank" rel="noreferrer">
              {t('practice.original')}
            </a>
          )}
        </p>
        <h1 className="article-title">{meta.title}</h1>
      </header>

      <div className="practice-toolbar">
        <div className="toolbar-row">
          <div className="segmented" role="group" aria-label={t('practice.direction')}>
            {DIRECTIONS.map((dir) => (
              <button
                key={dir}
                type="button"
                className={dir === direction ? 'on' : ''}
                aria-pressed={dir === direction}
                onClick={() => {
                  setLoadError(null)
                  setGlossaryError(null)
                  setDirection(dir)
                }}
              >
                {t(`practice.direction.${dir}`)}
              </button>
            ))}
          </div>

          <div className="segmented" role="group" aria-label={t('practice.mode')}>
            {MODES.map((m) => (
              <button
                key={m}
                type="button"
                className={m === mode ? 'on' : ''}
                aria-pressed={m === mode}
                onClick={() => changeMode(m)}
              >
                {t(`practice.mode.${m}`)}
              </button>
            ))}
          </div>

          <label className="switch" title="Alt+H">
            <input
              type="checkbox"
              checked={helpOn}
              onChange={(e) => {
                setGlossaryError(null)
                setHelpOn(e.target.checked)
              }}
            />
            <span className="switch-track" aria-hidden="true" />
            {t('practice.help')}
          </label>

          <div className="font-controls">
            <button type="button" onClick={() => changeFont(-1)} disabled={fontIndex === 0} aria-label={t('practice.fontSmaller')}>
              A−
            </button>
            <button
              type="button"
              onClick={() => changeFont(1)}
              disabled={fontIndex === FONT_SIZES.length - 1}
              aria-label={t('practice.fontLarger')}
            >
              A+
            </button>
          </div>

          <span className={`save-status ${saveStatus}`} aria-live="polite">
            {t(`practice.save.${saveStatus}`)}
          </span>
        </div>

        <div className="toolbar-row stats">
          {mode === 'paragraph' ? (
            <>
              <div className="progress">
                <span>{t('practice.progress', { done: corrected.length, total: paragraphs.length })}</span>
                <span className="progress-bar" aria-hidden="true">
                  <span style={{ width: `${progress * 100}%` }} />
                </span>
              </div>
              <span className="stat">
                {t('practice.average')}: <strong>{average === null ? '–' : number(average)}</strong>
              </span>
            </>
          ) : (
            <>
              <span className="stat">{t('practice.article.size', { n: paragraphs.length })}</span>
              <span className="stat">
                {t('practice.article.lastScore')}:{' '}
                <strong>{articleLastScore === undefined ? '–' : number(articleLastScore)}</strong>
              </span>
            </>
          )}
          <span className="stat">
            {t('practice.helpsUsed')}: <strong>{helpsUsed}</strong>
          </span>
          {dailyGoal && (
            <span className={dailyGoal.done >= dailyGoal.goal ? 'stat goal done' : 'stat goal'}>
              {t('practice.dailyGoal', { done: Math.min(dailyGoal.done, dailyGoal.goal), goal: dailyGoal.goal })}
            </span>
          )}
        </div>
        {goalReached && dailyGoal && (
          <p className="goal-toast" role="status">
            <span>{t('practice.goalReached', { goal: dailyGoal.goal })}</span>
            <button type="button" className="link-button" onClick={() => setGoalReached(false)} aria-label="OK">
              ✕
            </button>
          </p>
        )}
        {helpOn && (
          <p className="hint help-hint" role={glossaryError ? 'alert' : undefined}>
            {glossaryError
              ? `${t('practice.helpError')} ${errorText(glossaryError)}`
              : glossary
                ? t('practice.helpHint')
                : t('practice.helpLoading')}
          </p>
        )}
      </div>

      {loadError ? (
        <div className="card">
          <p className="error" role="alert">
            {t('practice.loadError')} {errorText(loadError)}
          </p>
          <div className="actions">
            <button
              type="button"
              className="secondary"
              onClick={() => {
                setLoadError(null)
                setReloadKey((k) => k + 1)
              }}
            >
              {t('practice.tryAgain')}
            </button>
          </div>
        </div>
      ) : !session || !rows || !articleRow ? (
        <p className="notice">{direction === 'PT_EN' ? t('practice.preparingPt') : t('practice.loading')}</p>
      ) : mode === 'article' ? (
        <>
          <div className="practice-columns-head" aria-hidden="true">
            <span>{t(`practice.col.original.${sourceLang}` as 'practice.col.original.EN')}</span>
            <span>{t(`practice.col.translation.${targetLang}` as 'practice.col.translation.PT')}</span>
          </div>
          <div className="practice-row whole-article">
            <ol className="whole-source">
              {paragraphs.map((paragraph, index) => (
                <li key={`${direction}-${paragraph.id}`} className="practice-source">
                  <span className="row-number">{index + 1}</span>
                  <HelpText
                    text={paragraph.sourceText}
                    glossary={glossary?.[paragraph.id] ?? []}
                    enabled={helpOn}
                    onLookup={(term) => lookup(paragraph.id, term)}
                  />
                </li>
              ))}
            </ol>

            <div className="practice-target whole-target">
              {articleRow.status === 'corrected' && articleRow.attempts.length > 0 ? (
                <CorrectionView
                  key={`${direction}-${articleRow.attempts.length}`}
                  attempt={articleRow.attempts.at(-1)!}
                  previousScores={articleRow.attempts.slice(0, -1).map((a) => a.correction.score)}
                  savedWords={savedWords}
                  onSaveWord={(entry) => void saveWord(entry, articleRow.attempts.at(-1)!.id)}
                  onRetry={() => updateArticle(direction, (row) => ({ ...row, status: 'editing' }))}
                />
              ) : (
                <>
                  <p className="hint whole-hint">{t('practice.article.hint')}</p>
                  <textarea
                    id="draft-article"
                    className="draft whole-draft"
                    value={articleRow.draft}
                    rows={Math.min(28, Math.max(10, paragraphs.length * 4))}
                    placeholder={t('practice.article.placeholder')}
                    disabled={articleRow.status === 'correcting'}
                    onChange={(e) => changeArticleDraft(e.target.value)}
                    onKeyDown={(e) => {
                      if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') {
                        e.preventDefault()
                        void correctArticle()
                      }
                    }}
                    aria-label={t('practice.article.placeholder')}
                  />
                  {articleMessage && (
                    <p className="error" role="alert">
                      {articleMessage}
                    </p>
                  )}
                  {articleRow.status === 'correcting' && (
                    <p className="hint" role="status">
                      {t('practice.article.correcting')}
                    </p>
                  )}
                  <div className="row-actions">
                    {articleRow.attempts.length > 0 && articleRow.status === 'editing' && (
                      <button
                        type="button"
                        className="secondary"
                        onClick={() =>
                          updateArticle(direction, (row) => ({
                            ...row,
                            status: 'corrected',
                            draft: row.attempts.at(-1)?.text ?? row.draft,
                          }))
                        }
                      >
                        {t('practice.cancelRetry')}
                      </button>
                    )}
                    <button
                      type="button"
                      className="primary"
                      disabled={articleRow.status === 'correcting'}
                      onClick={() => void correctArticle()}
                    >
                      {articleRow.status === 'correcting' ? t('practice.correcting') : t('practice.article.correct')}
                    </button>
                  </div>
                </>
              )}
            </div>
          </div>
          <p className="hint shortcuts">{t('practice.article.shortcuts')}</p>
        </>
      ) : (
        <>
          <div className="practice-columns-head" aria-hidden="true">
            <span>{t(`practice.col.original.${sourceLang}` as 'practice.col.original.EN')}</span>
            <span>{t(`practice.col.translation.${targetLang}` as 'practice.col.translation.PT')}</span>
          </div>

          <ol className="practice-rows">
            {paragraphs.map((paragraph, index) => {
              const row = rows[paragraph.id]
              const lastAttempt = row.attempts.at(-1)
              const message = rowMessages[paragraph.id]
              return (
                <li key={`${direction}-${paragraph.id}`} className="practice-row">
                  <div className="practice-source">
                    <span className="row-number">{index + 1}</span>
                    <HelpText
                      text={paragraph.sourceText}
                      glossary={glossary?.[paragraph.id] ?? []}
                      enabled={helpOn}
                      onLookup={(term) => lookup(paragraph.id, term)}
                    />
                  </div>

                  <div className="practice-target">
                    {row.status === 'corrected' && lastAttempt ? (
                      <CorrectionView
                        key={row.attempts.length}
                        attempt={lastAttempt}
                        previousScores={row.attempts.slice(0, -1).map((a) => a.correction.score)}
                        savedWords={savedWords}
                        onSaveWord={(entry) => void saveWord(entry, lastAttempt.id)}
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
                        {message && (
                          <p className="error" role="alert">
                            {message}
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
                            onClick={() => void correct(paragraph.id)}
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
            <button type="button" className="primary" disabled={pending.length === 0} onClick={() => void correctAll()}>
              {t('practice.correctAll', { n: pending.length })}
            </button>
            <p className="hint shortcuts">{t('practice.shortcuts')}</p>
          </div>
        </>
      )}
    </section>
  )
}
